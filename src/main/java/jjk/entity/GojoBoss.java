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
import net.minecraft.world.phys.Vec3;

/**
 * Gojo Satoru — "O Mais Forte". 3 fases:
 * F1 de venda, brincando (blink/blue/red/blue_fist/dash); F2 tira a venda (blue_charged, red_long_range, blue_chain,
 * purple_instant, levitar + queda, técnica reversa); F3 Vazio Infinito, Roxo carregado, chuva de Roxo e Despertar.
 * O Infinito fica sempre ligado, mas cai por 3s depois de técnicas grandes — a abertura para o jogador.
 */
public class GojoBoss extends JJKBoss {
    private static final int INFINITY_WINDOW_TICKS = 60;

    private int infinityOffUntil = -1;
    private boolean awakeningUsed;
    private int skyTicks;
    private int nextHealAt;

    public GojoBoss(EntityType<? extends GojoBoss> type, Level level) {
        super(type, level);
        this.xpReward = 500;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 500.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.ARMOR_TOUGHNESS, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.FALL_DAMAGE_MULTIPLIER, 0.0);
    }

    @Override protected CharacterType characterType() { return CharacterType.GOJO; }
    @Override protected String bossKey() { return "gojo"; }
    @Override protected BossEvent.BossBarColor barColor() { return BossEvent.BossBarColor.BLUE; }
    @Override protected ChatFormatting barFormat() { return ChatFormatting.AQUA; }
    @Override protected String domainId() { return Specs.UNLIMITED_VOID; }
    @Override protected int domainAnim() { return JJKIds.ANIM_SIGN_GOJO; }
    @Override protected String auraParticle() { return "infinity"; }
    @Override protected String telegraphSound() { return "blue_charge"; }
    @Override protected float spacingChance() { return phase() == 1 ? 0.6f : 0.45f; }

    @Override
    protected void setupCharacter(ServerLevel level) {
        JJKData.setCharacter(this, CharacterType.GOJO);
        JJKData.setEyeMode(this, phase() >= 2 ? JJKIds.EYE_UNCOVERED : JJKIds.EYE_BLINDFOLD);
        TechniqueRegistry.setToggle(this, Specs.INFINITY, true);
        infinityOffUntil = -1;
    }

    // ------------------------------------------------------------------ fases
    @Override
    protected void onPhase(ServerLevel level, int phase) {
        JJKData.setEyeMode(this, JJKIds.EYE_UNCOVERED); // tira a venda: agora é sério
        if (phase == 2) {
            sayForce("phase2");
            FX.sound(level, position(), "sense", 1.4f, 1.2f);
            FX.sphere(level, "sense", position().add(0, 1.0, 0), 2.5, 40);
            FX.screenNear(level, position(), 32.0, JJKIds.SFX_FLASH_WHITE, 0.5f, 8);
        } else if (phase == 3) {
            sayForce("phase3");
            FX.sound(level, position(), "awaken", 1.4f, 0.8f);
            FX.screenNear(level, position(), 32.0, JJKIds.SFX_VIGNETTE, 0.8f, 60);
            queueDomain();
        }
    }

    // ------------------------------------------------------------------ manutenção por tick
    @Override
    protected void upkeep(ServerLevel level) {
        // janelas do Infinito
        if (infinityOffUntil >= 0) {
            if (tickCount >= infinityOffUntil) {
                infinityOffUntil = -1;
                TechniqueRegistry.setToggle(this, Specs.INFINITY, true);
            }
        } else if (tickCount % 40 == 0 && !JJKData.flag(this, JJKIds.FLAG_INFINITY)) {
            TechniqueRegistry.setToggle(this, Specs.INFINITY, true);
        }

        // combo de levitação interrompido (alvo sumiu)
        if (skyTicks > 0) {
            LivingEntity t = getTarget();
            if (t == null || !t.isAlive()) endSky();
        }

        // Despertar: uma vez, abaixo de 20% de vida (requisito da técnica: energia ≥ 90% e vida ≤ 35%)
        if (!awakeningUsed && getHealth() <= getMaxHealth() * 0.2f) {
            awakeningUsed = true;
            JJKData.setEnergy(this, JJKData.maxEnergy(this));
            boolean ok = TechniqueRegistry.useFree(this, Specs.AWAKENING);
            if (!ok) { // registro recusou: aplica um despertar equivalente simples
                heal(getMaxHealth() * 0.15f);
                FX.sound(level, position(), "awaken", 1.6f, 1.0f);
                FX.sphere(level, "awaken", position().add(0, 1.0, 0), 3.0, 60);
            }
            sayForce("awaken");
            FX.screenNear(level, position(), 32.0, JJKIds.SFX_FLASH_WHITE, 0.9f, 12);
        }
    }

    // ------------------------------------------------------------------ seleção de ataque
    @Override
    protected void buildAttacks(ServerLevel level, LivingEntity target, double dist, AttackPicker p) {
        int ph = phase();
        boolean close = dist <= 5.0;
        boolean far = dist > 14.0;
        float hp = getHealth() / getMaxHealth();

        // F1: brincando
        if (close) {
            p.quick(Specs.BLUE_FIST, 6).quick(Specs.RED, 2).quick(Specs.BLINK, 2).quick(Specs.DASH, 1);
        } else if (far) {
            p.quick(Specs.BLINK, 5).quick(Specs.DASH, 3).quick(Specs.RED, 2).quick(Specs.BLUE, 2);
        } else {
            p.quick(Specs.BLUE, 4).quick(Specs.RED, 4).quick(Specs.BLINK, 1).quick(Specs.DASH, 1);
        }

        // F2: sério
        if (ph >= 2) {
            if (!close) {
                p.charged(Specs.BLUE_CHARGED, Specs.BLUE, 3, JJKIds.ANIM_CHARGE);
                p.quick(Specs.BLUE_CHAIN, 3);
                p.big(Specs.PURPLE_INSTANT, 2, JJKIds.ANIM_FLICK);
            }
            if (far) p.quick(Specs.RED_LONG_RANGE, 5);
            if (!far && onGround()) p.quick(Specs.SKY_FALL, 2); // vira o combo levitar + queda (ver begin)
            if (hp < 0.6f && tickCount >= nextHealAt) p.channel(Specs.REVERSE_TECHNIQUE, 5, 40, JJKIds.ANIM_HEAL);
        }

        // F3: tudo
        if (ph >= 3) {
            if (!Domains.hasDomain(this)) p.domain(Specs.UNLIMITED_VOID, 8, JJKIds.ANIM_SIGN_GOJO);
            if (!close) {
                p.charged(Specs.PURPLE, Specs.PURPLE, 4, JJKIds.ANIM_CHARGE);
                p.big(Specs.PURPLE_RAIN, 3, JJKIds.ANIM_CAST_BOTH);
            }
        }
    }

    @Override
    protected void begin(ServerLevel sl, AttackPicker.Attack a, LivingEntity target) {
        if (Specs.SKY_FALL.equals(a.id())) {
            startSky(target);
            return;
        }
        if (Specs.REVERSE_TECHNIQUE.equals(a.id())) {
            nextHealAt = tickCount + 500;
            say("heal");
        }
        super.begin(sl, a, target);
    }

    @Override
    protected void onFired(ServerLevel level, AttackPicker.Attack a, LivingEntity target) {
        // técnica grande (ou a cada 3 técnicas): o Infinito cai por 3s
        if (a.telegraph() || techCount % 3 == 0) openInfinityWindow();
    }

    private void openInfinityWindow() {
        TechniqueRegistry.setToggle(this, Specs.INFINITY, false);
        infinityOffUntil = tickCount + INFINITY_WINDOW_TICKS;
    }

    // ------------------------------------------------------------------ levitação + queda do céu
    private void startSky(LivingEntity target) {
        face(target);
        TechniqueRegistry.setToggle(this, Specs.LEVITATION, true);
        JJKData.playAnim(this, JJKIds.ANIM_LEVITATE);
        Vec3 dm = getDeltaMovement();
        setDeltaMovement(dm.x * 0.2, 1.05, dm.z * 0.2);
        skyTicks = 16;
        setCasting(true);
    }

    private void endSky() {
        skyTicks = 0;
        TechniqueRegistry.setToggle(this, Specs.LEVITATION, false);
        setCasting(false);
    }

    @Override
    protected boolean tickSpecial(ServerLevel level, LivingEntity target) {
        if (skyTicks <= 0) return false;
        face(target);
        setCasting(true);
        if (--skyTicks <= 0) {
            JJKData.setEnergy(this, JJKData.maxEnergy(this));
            boolean ok = TechniqueRegistry.useFree(this, Specs.SKY_FALL);
            endSky();
            setGlobalCooldown(cooldownBase() + this.random.nextInt(11));
            if (ok) {
                techCount++;
                openInfinityWindow();
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ drops
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        spawnAtLocation(level, new ItemStack(JJKItems.BLINDFOLD));
    }

    @Override
    protected void saveBoss(ValueOutput output) {
        output.putBoolean("JJKAwakened", awakeningUsed);
    }

    @Override
    protected void loadBoss(ValueInput input) {
        awakeningUsed = input.getBooleanOr("JJKAwakened", false);
    }
}
