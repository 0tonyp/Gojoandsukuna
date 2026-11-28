package jjk.entity;

import jjk.JJKIds;
import jjk.core.Domains;
import jjk.core.FX;
import jjk.core.JJKData;
import jjk.entity.ai.AttackPicker;
import jjk.item.JJKItems;
import jjk.logic.CharacterType;
import jjk.logic.Specs;
import jjk.technique.TechniqueRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Ryomen Sukuna — "Rei das Maldições" (forma verdadeira, 20 dedos). 3 fases:
 * F1 entediado (dismantle, dismantle_fan, cleave, grab_throw, dash); F2 (barragem, grade, teia, salto do rei,
 * lâmina de fogo, rugido, reversa superior); F3 Santuário Malevolente, Fuga, combo de quatro braços,
 * Corte do Mundo contra quem estiver com Infinito e regeneração total uma vez.
 */
public class SukunaBoss extends JJKBoss {
    private boolean regenUsed;
    private int nextHealAt;

    public SukunaBoss(EntityType<? extends SukunaBoss> type, Level level) {
        super(type, level);
        this.xpReward = 600;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 600.0)
                .add(Attributes.ARMOR, 14.0)
                .add(Attributes.ARMOR_TOUGHNESS, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.MOVEMENT_SPEED, 0.31)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.FALL_DAMAGE_MULTIPLIER, 0.0);
    }

    @Override protected CharacterType characterType() { return CharacterType.SUKUNA; }
    @Override protected String bossKey() { return "sukuna"; }
    @Override protected BossEvent.BossBarColor barColor() { return BossEvent.BossBarColor.RED; }
    @Override protected ChatFormatting barFormat() { return ChatFormatting.DARK_RED; }
    @Override protected String domainId() { return Specs.MALEVOLENT_SHRINE; }
    @Override protected int domainAnim() { return JJKIds.ANIM_SIGN_SUKUNA; }
    @Override protected String auraParticle() { return "shrine_blood"; }
    @Override protected String telegraphSound() { return "slash_heavy"; }
    @Override protected float spacingChance() { return phase() == 1 ? 0.45f : 0.3f; }

    @Override
    protected void setupCharacter(ServerLevel level) {
        JJKData.setCharacter(this, CharacterType.SUKUNA);
        JJKData.setFingers(this, 20);
        TechniqueRegistry.setToggle(this, Specs.TRUE_FORM, true);
    }

    // ------------------------------------------------------------------ fases
    @Override
    protected void onPhase(ServerLevel level, int phase) {
        if (phase == 2) {
            sayForce("phase2");
            FX.sound(level, position(), "laugh", 1.5f, 1.0f);
            FX.screenNear(level, position(), 32.0, JJKIds.SFX_SHAKE, 0.6f, 12);
        } else if (phase == 3) {
            sayForce("phase3");
            FX.sound(level, position(), "roar", 1.6f, 0.8f);
            FX.screenNear(level, position(), 32.0, JJKIds.SFX_SHRINE_TINT, 0.8f, 60);
            queueDomain();
        }
    }

    // ------------------------------------------------------------------ manutenção por tick
    @Override
    protected void upkeep(ServerLevel level) {
        if (tickCount % 100 == 0 && !JJKData.flag(this, JJKIds.FLAG_TRUE_FORM)) {
            TechniqueRegistry.setToggle(this, Specs.TRUE_FORM, true);
        }
        // regeneração total: uma vez, quase morto
        if (!regenUsed && phase() >= 3 && getHealth() <= getMaxHealth() * 0.15f) {
            regenUsed = true;
            JJKData.setEnergy(this, JJKData.maxEnergy(this));
            JJKData.playAnim(this, JJKIds.ANIM_HEAL);
            boolean ok = TechniqueRegistry.useFree(this, Specs.TOTAL_REGEN);
            if (!ok) { // registro recusou: cura equivalente simples
                heal(getMaxHealth() * 0.3f);
                FX.sound(level, position(), "heal", 1.4f, 0.8f);
                FX.sphere(level, "heal", position().add(0, 1.3, 0), 2.5, 50);
            }
            sayForce("regen");
        }
    }

    // ------------------------------------------------------------------ seleção de ataque
    @Override
    protected void buildAttacks(ServerLevel level, LivingEntity target, double dist, AttackPicker p) {
        int ph = phase();
        boolean close = dist <= 5.0;
        boolean far = dist > 14.0;
        float hp = getHealth() / getMaxHealth();

        // F1: entediado
        if (close) {
            p.quick(Specs.CLEAVE, 6).quick(Specs.GRAB_THROW, 3).quick(Specs.DISMANTLE, 2);
        } else if (far) {
            p.quick(Specs.DISMANTLE, 4).quick(Specs.DISMANTLE_FAN, 3).quick(Specs.DASH, 4);
        } else {
            p.quick(Specs.DISMANTLE, 5).quick(Specs.DISMANTLE_FAN, 4).quick(Specs.DASH, 2);
        }

        // F2
        if (ph >= 2) {
            if (!close) {
                p.channel(Specs.DISMANTLE_BARRAGE, 3, 40, JJKIds.ANIM_CAST_BOTH); // canal por 2s
                p.big(Specs.DISMANTLE_GRID, 3, JJKIds.ANIM_SLASH);
                p.quick(Specs.FIRE_BLADE, 3);
            }
            if (!far) p.big(Specs.SPIDER_WEB, 3, JJKIds.ANIM_SLAM);
            if (far) p.quick(Specs.KING_LEAP, 5);
            if (close) p.big(Specs.ROAR, 2, JJKIds.ANIM_ROAR);
            if (hp < 0.6f && tickCount >= nextHealAt) p.channel(Specs.SUPERIOR_REVERSE, 5, 40, JJKIds.ANIM_HEAL);
        }

        // F3
        if (ph >= 3) {
            if (!Domains.hasDomain(this)) p.domain(Specs.MALEVOLENT_SHRINE, 8, JJKIds.ANIM_SIGN_SUKUNA);
            if (!close) {
                p.charged(Specs.FUGA, Specs.FUGA, 4, JJKIds.ANIM_BOW_FUGA);
                p.big(Specs.FUGA_SCATTER, 3, JJKIds.ANIM_BOW_FUGA);
            }
            if (close) p.quick(Specs.FOUR_ARM_COMBO, 6);
            // o Corte do Mundo ignora o Infinito: usado quando o alvo se esconde atrás dele
            if (JJKData.flag(target, JJKIds.FLAG_INFINITY)) {
                p.charged(Specs.WORLD_SLASH, Specs.WORLD_SLASH, 12, JJKIds.ANIM_SLASH);
            }
        }
    }

    @Override
    protected void begin(ServerLevel sl, AttackPicker.Attack a, LivingEntity target) {
        if (Specs.SUPERIOR_REVERSE.equals(a.id())) {
            nextHealAt = tickCount + 500;
            say("heal");
        } else if (Specs.WORLD_SLASH.equals(a.id())) {
            sayForce("world_slash");
        }
        super.begin(sl, a, target);
    }

    // ------------------------------------------------------------------ drops
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        spawnAtLocation(level, new ItemStack(JJKItems.FINGER, 1 + this.random.nextInt(3)));
    }

    @Override
    protected void saveBoss(ValueOutput output) {
        output.putBoolean("JJKRegen", regenUsed);
    }

    @Override
    protected void loadBoss(ValueInput input) {
        regenUsed = input.getBooleanOr("JJKRegen", false);
    }
}
