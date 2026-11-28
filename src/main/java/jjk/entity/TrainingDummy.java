package jjk.entity;

import java.util.Locale;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.core.FX;
import jjk.item.JJKItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Boneco de treino que MOSTRA O DANO: nunca morre, imóvel, sem knockback. A cada golpe atualiza o nome visível
 * ("−12.5  |  DPS 34.2  |  total 250") e solta partículas; cura total após 3s sem apanhar; zera o medidor após 5s.
 * Shift + clique (esquerdo ou direito) de jogador quebra e devolve o item.
 */
public class TrainingDummy extends LivingEntity {
    private static final int HEAL_AFTER_TICKS = 60;
    private static final int RESET_AFTER_TICKS = 100;

    private float total;
    private int firstHitTick = -1;
    private int lastHitTick = -1;
    private boolean cleanedName;

    public TrainingDummy(EntityType<? extends TrainingDummy> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FALL_DAMAGE_MULTIPLIER, 0.0);
    }

    @Override
    public HumanoidArm getMainArm() { return HumanoidArm.RIGHT; }

    @Override
    public boolean isPushable() { return false; }

    // ------------------------------------------------------------------ dano
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (isRemoved()) return false;
        try {
            if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) { // /kill, vazio
                discard();
                return true;
            }
            if (source.getEntity() instanceof Player player && player.isShiftKeyDown()) {
                breakBy(player);
                return true;
            }
            if (amount <= 0.0f || Float.isNaN(amount)) return false;

            this.invulnerableTime = 0; // todo golpe conta (sem i-frames)
            float max = getMaxHealth();
            float applied = Math.min(amount, max - 1.0f);
            if (getHealth() - applied < 1.0f) setHealth(max); // nunca morre
            boolean ok = super.hurtServer(level, source, applied);
            if (getHealth() < 1.0f) setHealth(max);
            if (!ok) return false;
            recordHit(level, amount);
            return true;
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro no boneco de treino", t);
            return false;
        }
    }

    private void recordHit(ServerLevel level, float amount) {
        if (firstHitTick < 0) {
            firstHitTick = tickCount;
            total = 0.0f;
        }
        lastHitTick = tickCount;
        total += amount;
        float seconds = Math.max(1.0f, (lastHitTick - firstHitTick) / 20.0f);
        float dps = total / seconds;

        setCustomName(Component.translatable("gui.jjk.dummy.readout",
                String.format(Locale.ROOT, "%.1f", amount),
                String.format(Locale.ROOT, "%.1f", dps),
                String.format(Locale.ROOT, "%.0f", total)).withStyle(ChatFormatting.GOLD));
        setCustomNameVisible(true);

        Vec3 mid = position().add(0, getBbHeight() * 0.6, 0);
        int count = Math.max(1, Math.min(20, (int) (amount / 2.0f)));
        level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, mid.x, mid.y, mid.z, count, 0.25, 0.3, 0.25, 0.15);
        FX.particles(level, "impact", mid, Math.max(2, count / 2), 0.3, 0.05);
    }

    private void resetReadout() {
        firstHitTick = -1;
        lastHitTick = -1;
        total = 0.0f;
        setCustomName(null);
        setCustomNameVisible(false);
    }

    // ------------------------------------------------------------------ tick
    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) return;
        try {
            // imóvel: só a gravidade age
            Vec3 dm = getDeltaMovement();
            if (dm.x != 0.0 || dm.z != 0.0) setDeltaMovement(0.0, dm.y, 0.0);

            if (!cleanedName) { // leitura antiga salva no disco
                cleanedName = true;
                if (firstHitTick < 0 && hasCustomName()) resetReadout();
            }
            if (lastHitTick >= 0) {
                int since = tickCount - lastHitTick;
                if (since == HEAL_AFTER_TICKS) setHealth(getMaxHealth());
                if (since >= RESET_AFTER_TICKS) {
                    setHealth(getMaxHealth());
                    resetReadout();
                }
            }
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro no tick do boneco de treino", t);
        }
    }

    // ------------------------------------------------------------------ quebrar
    /** Quebra o boneco e devolve o item ao jogador (no chão se o inventário estiver cheio; nada no criativo). */
    public void breakBy(Player player) {
        if (isRemoved() || !(level() instanceof ServerLevel level)) return;
        Vec3 mid = position().add(0, getBbHeight() * 0.5, 0);
        level.sendParticles(ParticleTypes.POOF, mid.x, mid.y, mid.z, 12, 0.3, 0.5, 0.3, 0.02);
        FX.sound(level, mid, "impact", 1.0f, 1.3f);
        if (player == null || !player.getAbilities().instabuild) {
            ItemStack stack = new ItemStack(JJKItems.DUMMY);
            if (player == null || !player.getInventory().add(stack)) {
                spawnAtLocation(level, stack);
            }
        }
        discard();
    }
}
