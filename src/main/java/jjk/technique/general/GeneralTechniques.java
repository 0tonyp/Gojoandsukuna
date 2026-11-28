package jjk.technique.general;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import jjk.JJKIds;
import jjk.core.Combat;
import jjk.core.FX;
import jjk.core.JJKData;
import jjk.entity.EffectEntity;
import jjk.logic.Specs;
import jjk.logic.TechniqueSpec;
import jjk.technique.ChannelAction;
import jjk.technique.TechniqueContext;
import jjk.technique.TechniqueRegistry;
import jjk.technique.ToggleAction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

/** Técnicas gerais de feitiçaria (owner GENERAL) — Gojo e Sukuna usam. 10 técnicas. */
public final class GeneralTechniques {
    private GeneralTechniques() {}

    public static void register() {
        TechniqueRegistry.toggle(Specs.REINFORCEMENT, JJKIds.FLAG_REINFORCE, REINFORCEMENT);
        TechniqueRegistry.passive(Specs.BLACK_FLASH, GeneralTechniques::blackFlashAura);
        TechniqueRegistry.channel(Specs.REVERSE_TECHNIQUE, REVERSE);
        TechniqueRegistry.passive(Specs.AUTO_REVERSE, GeneralTechniques::autoReverse);
        TechniqueRegistry.toggle(Specs.SIMPLE_DOMAIN, JJKIds.FLAG_SIMPLE_DOMAIN, SIMPLE_DOMAIN);
        TechniqueRegistry.toggle(Specs.DOMAIN_AMPLIFICATION, JJKIds.FLAG_AMPLIFICATION, AMPLIFICATION);
        TechniqueRegistry.instant(Specs.VEIL, TechUtil.guard(Specs.VEIL, GeneralTechniques::veil));
        TechniqueRegistry.instant(Specs.DASH, TechUtil.guard(Specs.DASH, GeneralTechniques::dash));
        TechniqueRegistry.instant(Specs.CURSED_LEAP, TechUtil.guard(Specs.CURSED_LEAP, GeneralTechniques::cursedLeap));
        TechniqueRegistry.instant(Specs.SENSE_ENERGY, TechUtil.guard(Specs.SENSE_ENERGY, GeneralTechniques::senseEnergy));
    }

    // ================================================================== 1. Reforço de Energia Amaldiçoada
    private static final ToggleAction REINFORCEMENT = new ToggleAction() {
        @Override
        public void set(TechniqueContext ctx, boolean on) {
            try {
                LivingEntity c = ctx.caster;
                Vec3 mid = TechUtil.center(c);
                if (on) {
                    buffs(c);
                    FX.sound(ctx.level, mid, "reinforce", 1.0f, 1.0f);
                    FX.particles(ctx.level, "energy", mid, 30, 0.5, 0.12);
                    FX.ring(ctx.level, "energy", c.position().add(0, 0.1, 0), 1.2, 16);
                } else {
                    c.removeEffect(MobEffects.STRENGTH);
                    c.removeEffect(MobEffects.SPEED);
                    c.removeEffect(MobEffects.RESISTANCE);
                    FX.sound(ctx.level, mid, "reinforce", 0.6f, 0.7f);
                    FX.particles(ctx.level, "energy", mid, 8, 0.4, 0.02);
                }
            } catch (Throwable ex) {
                TechUtil.log("reinforcement.set", ex);
            }
        }

        @Override
        public void tick(TechniqueContext ctx, int ticksOn) {
            try {
                LivingEntity c = ctx.caster;
                if (ticksOn % 20 == 0) buffs(c);
                if (ticksOn % 4 == 0) FX.particles(ctx.level, "energy", TechUtil.center(c), 2, 0.35, 0.03);
            } catch (Throwable ex) {
                TechUtil.log("reinforcement.tick", ex);
            }
        }
    };

    private static void buffs(LivingEntity c) {
        TechUtil.effect(c, MobEffects.STRENGTH, 50, 1);
        TechUtil.effect(c, MobEffects.SPEED, 50, 1);
        TechUtil.effect(c, MobEffects.RESISTANCE, 50, 0);
    }

    // ================================================================== 2. Black Flash (visual da Zona)
    private static void blackFlashAura(ServerLevel level, LivingEntity e) {
        try {
            if (!e.isAlive() || !JJKData.flag(e, JJKIds.FLAG_ZONE)) return;
            Vec3 mid = TechUtil.center(e);
            FX.particles(level, "black_flash", mid, 3, 0.45, 0.04);
            // faíscas nos punhos
            double yaw = Math.toRadians(e.getYRot());
            Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
            Vec3 right = TechUtil.right(fwd);
            Vec3 hands = e.position().add(0, e.getBbHeight() * 0.48, 0).add(fwd.scale(0.2));
            FX.particles(level, "black_flash", hands.add(right.scale(0.42)), 1, 0.06, 0.01);
            FX.particles(level, "black_flash", hands.subtract(right.scale(0.42)), 1, 0.06, 0.01);
        } catch (Throwable ex) {
            TechUtil.log("black_flash", ex);
        }
    }

    // ================================================================== 3. Técnica Reversa (canal)
    private static final ChannelAction REVERSE = new ChannelAction() {
        @Override
        public boolean tick(TechniqueContext ctx, int tick) {
            try {
                LivingEntity c = ctx.caster;
                if (!c.isAlive()) return false;
                c.heal(0.5f);
                if (tick % 20 == 0) {
                    ctx.anim(JJKIds.ANIM_HEAL);
                    FX.sound(ctx.level, c.position(), "heal", 0.6f, 1.0f);
                }
                if (tick % 40 == 0 && ctx.player() != null) FX.screen(ctx.player(), JJKIds.SFX_HEAL, 0.35f, 30);
                if (tick % 2 == 0) FX.particles(ctx.level, "heal", TechUtil.center(c), 2, 0.35, 0.02);
                return true;
            } catch (Throwable ex) {
                TechUtil.log("reverse_technique", ex);
                return false;
            }
        }
    };

    // ================================================================== 4. Reversa Automática (passiva)
    private static void autoReverse(ServerLevel level, LivingEntity e) {
        try {
            if (!e.isAlive() || e.getHealth() <= 0f) return;
            float max = e.getMaxHealth();
            if (e.getHealth() >= max * 0.2f) return;
            if (JJKData.cooldownLeft(e, Specs.AUTO_REVERSE) > 0) return;
            TechniqueSpec spec = Specs.get(Specs.AUTO_REVERSE);
            float cost = spec != null ? spec.cost() : 100f;
            int cd = spec != null ? spec.cooldown() : 2400;
            if (JJKData.energy(e) < cost) return;
            if (!JJKData.drain(e, cost)) return;
            JJKData.setCooldown(e, Specs.AUTO_REVERSE, cd);
            e.heal(max * 0.4f);
            TechUtil.removeHarmful(e);
            JJKData.playAnim(e, JJKIds.ANIM_HEAL);
            Vec3 mid = TechUtil.center(e);
            FX.sound(level, mid, "heal", 1.4f, 1.3f);
            FX.particles(level, "heal", mid, 40, 0.6, 0.1);
            FX.sphere(level, "heal", mid, 1.3, 24);
            if (e instanceof ServerPlayer sp) {
                FX.screen(sp, JJKIds.SFX_FLASH_WHITE, 0.5f, 6);
                FX.screen(sp, JJKIds.SFX_HEAL, 1.0f, 40);
                TechUtil.actionbar(sp, Component.translatable("msg.jjk.auto_reverse"));
            }
        } catch (Throwable ex) {
            TechUtil.log("auto_reverse", ex);
        }
    }

    // ================================================================== efeito que segue o caster enquanto a flag está ligada
    private static final Map<UUID, EffectEntity> CIRCLES = new ConcurrentHashMap<>();
    private static final Map<UUID, EffectEntity> AURAS = new ConcurrentHashMap<>();
    private static final Map<UUID, Vec3> LAST_POS = new ConcurrentHashMap<>();

    private static void follow(Map<UUID, EffectEntity> map, TechniqueContext ctx, int kind, float scale, int flag, double yOff) {
        LivingEntity c = ctx.caster;
        EffectEntity old = map.get(c.getUUID());
        if (old != null && !old.isRemoved()) return;
        EffectEntity fx = FX.effect(ctx.level, kind, c.position().add(0, yOff, 0), c.getYRot(), 0f, scale, 20 * 60 * 10, c);
        if (fx == null) return;
        map.put(c.getUUID(), fx);
        TechUtil.onTick(fx, "follow", e -> {
            LivingEntity o = e.owner();
            if (o == null || !o.isAlive() || !JJKData.flag(o, flag) || o.level() != e.level()) {
                e.discard();
                return;
            }
            e.setPos(o.getX(), o.getY() + yOff, o.getZ());
        });
    }

    private static void unfollow(Map<UUID, EffectEntity> map, LivingEntity c) {
        EffectEntity fx = map.remove(c.getUUID());
        if (fx != null && !fx.isRemoved()) fx.discard();
    }

    // ================================================================== 5. Domínio Simples
    private static final ToggleAction SIMPLE_DOMAIN = new ToggleAction() {
        @Override
        public void set(TechniqueContext ctx, boolean on) {
            try {
                LivingEntity c = ctx.caster;
                Vec3 pos = c.position();
                if (on) {
                    LAST_POS.put(c.getUUID(), pos);
                    follow(CIRCLES, ctx, JJKIds.FX_SIMPLE_DOMAIN, 2.5f, JJKIds.FLAG_SIMPLE_DOMAIN, 0.05);
                    ctx.anim(JJKIds.ANIM_SLAM);
                    FX.sound(ctx.level, pos, "simple_domain", 1.0f, 1.0f);
                    FX.ring(ctx.level, "simple_domain", pos.add(0, 0.1, 0), 2.5, 32);
                } else {
                    LAST_POS.remove(c.getUUID());
                    unfollow(CIRCLES, c);
                    FX.sound(ctx.level, pos, "simple_domain", 0.6f, 0.6f);
                    FX.ring(ctx.level, "simple_domain", pos.add(0, 0.1, 0), 2.5, 12);
                }
            } catch (Throwable ex) {
                TechUtil.log("simple_domain.set", ex);
            }
        }

        @Override
        public void tick(TechniqueContext ctx, int ticksOn) {
            try {
                final LivingEntity c = ctx.caster;
                Vec3 pos = c.position();
                Vec3 last = LAST_POS.put(c.getUUID(), pos);
                if (ticksOn % 20 == 0) follow(CIRCLES, ctx, JJKIds.FX_SIMPLE_DOMAIN, 2.5f, JJKIds.FLAG_SIMPLE_DOMAIN, 0.05);
                if (ticksOn % 10 == 0) FX.ring(ctx.level, "simple_domain", pos.add(0, 0.1, 0), 2.5, 16);
                boolean fast = c.isSprinting();
                if (last != null && ticksOn > 2) {
                    double dx = pos.x - last.x, dz = pos.z - last.z;
                    if (dx * dx + dz * dz > 0.25 * 0.25) fast = true;
                }
                if (fast) {
                    // postura quebrada: desliga no próximo tick (fora da iteração do registro)
                    TechUtil.later(ctx.level, 1, "simple_domain.break", () -> {
                        if (!JJKData.flag(c, JJKIds.FLAG_SIMPLE_DOMAIN)) return;
                        TechniqueRegistry.setToggle(c, Specs.SIMPLE_DOMAIN, false);
                        TechUtil.actionbar(c, Component.translatable("msg.jjk.simple_domain_broken"));
                    });
                }
            } catch (Throwable ex) {
                TechUtil.log("simple_domain.tick", ex);
            }
        }
    };

    // ================================================================== 6. Amplificação de Domínio
    private static final ToggleAction AMPLIFICATION = new ToggleAction() {
        @Override
        public void set(TechniqueContext ctx, boolean on) {
            try {
                LivingEntity c = ctx.caster;
                Vec3 mid = TechUtil.center(c);
                if (on) {
                    follow(AURAS, ctx, JJKIds.FX_AMPLIFICATION, 1.0f, JJKIds.FLAG_AMPLIFICATION, 0.0);
                    FX.sound(ctx.level, mid, "amplification", 1.0f, 1.0f);
                    FX.particles(ctx.level, "amplification", mid, 30, 0.5, 0.08);
                } else {
                    unfollow(AURAS, c);
                    FX.sound(ctx.level, mid, "amplification", 0.6f, 0.6f);
                    FX.particles(ctx.level, "amplification", mid, 8, 0.4, 0.02);
                }
            } catch (Throwable ex) {
                TechUtil.log("domain_amplification.set", ex);
            }
        }

        @Override
        public void tick(TechniqueContext ctx, int ticksOn) {
            try {
                LivingEntity c = ctx.caster;
                if (ticksOn % 20 == 0) follow(AURAS, ctx, JJKIds.FX_AMPLIFICATION, 1.0f, JJKIds.FLAG_AMPLIFICATION, 0.0);
                if (ticksOn % 3 == 0) FX.particles(ctx.level, "amplification", TechUtil.center(c), 2, 0.4, 0.02);
            } catch (Throwable ex) {
                TechUtil.log("domain_amplification.tick", ex);
            }
        }
    };

    // ================================================================== 7. Véu
    private static final float VEIL_RADIUS = 16f;
    private static final int VEIL_TICKS = 1200;

    private static boolean veil(TechniqueContext ctx) {
        final ServerLevel level = ctx.level;
        final LivingEntity c = ctx.caster;
        final Vec3 center = c.position();
        ctx.anim(JJKIds.ANIM_CAST_BOTH);
        ctx.quote("quote.jjk.general.veil");
        FX.sound(level, center, "veil", 1.6f, 1.0f);
        final EffectEntity dome = FX.effect(level, JJKIds.FX_VEIL, center, 0f, 0f, VEIL_RADIUS, VEIL_TICKS, c);
        FX.ring(level, "veil", center.add(0, 0.2, 0), VEIL_RADIUS, 96);
        final double r2 = VEIL_RADIUS * VEIL_RADIUS;
        TechUtil.repeat(level, VEIL_TICKS, "veil", t -> {
            if (t >= VEIL_TICKS) return false;
            if (dome != null && dome.isRemoved()) return false;
            if (t % 10 != 0) return true;
            List<LivingEntity> all = TechUtil.allNear(level, null, center, VEIL_RADIUS + 28.0);
            for (LivingEntity e : all) {
                boolean inside = e.position().distanceToSqr(center) <= r2;
                if (inside && !JJKData.isJJK(e)) TechUtil.effect(e, MobEffects.DARKNESS, 60, 0);
                if (!inside && e instanceof Mob m && m instanceof Enemy) {
                    LivingEntity tgt = m.getTarget();
                    if (tgt != null && tgt.position().distanceToSqr(center) <= r2) m.setTarget(null);
                }
            }
            if (t % 40 == 0) FX.ring(level, "veil", center.add(0, 0.2, 0), VEIL_RADIUS, 48);
            return true;
        });
        return true;
    }

    // ================================================================== 8. Investida
    private static boolean dash(TechniqueContext ctx) {
        final ServerLevel level = ctx.level;
        final LivingEntity c = ctx.caster;
        final float power = ctx.power;
        Vec3 look = ctx.look();
        Vec3 dir = c.onGround() ? new Vec3(look.x, Math.max(look.y, 0.12), look.z).normalize() : look;
        TechUtil.launch(c, dir.scale(1.9));
        c.invulnerableTime = Math.max(c.invulnerableTime, 10);
        c.resetFallDistance();
        ctx.anim(JJKIds.ANIM_CAST_FORWARD);
        FX.sound(level, c.position(), "dash", 1.0f, 1.0f + c.getRandom().nextFloat() * 0.2f);
        FX.particles(level, "energy", TechUtil.center(c), 14, 0.4, 0.08);
        final Set<Integer> hit = new HashSet<>();
        final Vec3[] last = {TechUtil.center(c)};
        TechUtil.repeat(level, 8, "dash", t -> {
            if (t >= 7 || !c.isAlive()) return false;
            Vec3 now = TechUtil.center(c);
            FX.line(level, "energy", last[0], now, 0.4);
            c.resetFallDistance();
            for (LivingEntity e : TechUtil.near(level, c, now.add(last[0]).scale(0.5), now.distanceTo(last[0]) * 0.5 + 1.8)) {
                if (hit.contains(e.getId())) continue;
                if (TechUtil.distToSegment(TechUtil.center(e), last[0], now) > 1.4 + e.getBbWidth() * 0.5) continue;
                hit.add(e.getId());
                Combat.hurt(c, e, 5f * power, Combat.MELEE | Combat.NO_KNOCKBACK);
                FX.particles(level, "impact", TechUtil.center(e), 6, 0.3, 0.06);
                FX.sound(level, TechUtil.center(e), "punch", 0.8f, 1.2f);
            }
            last[0] = now;
            return true;
        });
        return true;
    }

    // ================================================================== 9. Salto Amaldiçoado
    private static boolean cursedLeap(TechniqueContext ctx) {
        final ServerLevel level = ctx.level;
        final LivingEntity c = ctx.caster;
        final float power = ctx.power;
        Vec3 f = TechUtil.flat(ctx.look());
        Vec3 look = ctx.look();
        double h = Math.sqrt(look.x * look.x + look.z * look.z);
        TechUtil.launch(c, new Vec3(f.x * 0.9 * h, 1.3, f.z * 0.9 * h));
        c.resetFallDistance();
        FX.sound(level, c.position(), "leap", 1.0f, 1.1f);
        FX.particles(level, "impact", c.position(), 14, 0.5, 0.1);
        FX.ring(level, "energy", c.position().add(0, 0.1, 0), 1.0, 14);
        TechUtil.repeat(level, 140, "cursed_leap", t -> {
            if (!c.isAlive()) return false;
            c.resetFallDistance();                       // sem dano de queda
            if (t % 2 == 0) FX.particles(level, "energy", c.position(), 1, 0.15, 0.01);
            if (t < 6) return true;
            if (!c.onGround() && !c.isInWater() && t < 138) return true;
            Vec3 pos = c.position();
            JJKData.playAnim(c, JJKIds.ANIM_SLAM);
            FX.effect(level, JJKIds.FX_SHOCKWAVE, pos.add(0, 0.1, 0), 0f, 0f, 5f, 16, c);
            FX.sound(level, pos, "impact", 1.4f, 1.0f);
            FX.particles(level, "impact", pos, 30, 1.4, 0.15);
            FX.screenNear(level, pos, 12, JJKIds.SFX_SHAKE, 0.6f, 10);
            for (LivingEntity e : TechUtil.near(level, c, pos, 5.0)) {
                Combat.hurt(c, e, 3f * power, Combat.MELEE | Combat.NO_KNOCKBACK);
                Vec3 away = TechUtil.flat(e.position().subtract(pos));
                TechUtil.launch(e, new Vec3(away.x * 1.1, 0.8, away.z * 1.1));
            }
            return false;
        });
        return true;
    }

    // ================================================================== 10. Sentir Energia
    private static final Map<UUID, Long> SENSE_UNTIL = new ConcurrentHashMap<>();
    private static final int SENSE_TICKS = 300;

    private static boolean senseEnergy(TechniqueContext ctx) {
        final ServerLevel level = ctx.level;
        final LivingEntity c = ctx.caster;
        Vec3 pos = c.position();
        JJKData.setFlag(c, JJKIds.FLAG_SENSE, true);
        final long until = level.getGameTime() + SENSE_TICKS;
        SENSE_UNTIL.put(c.getUUID(), until);
        TechUtil.later(level, SENSE_TICKS, "sense_energy", () -> {
            Long u = SENSE_UNTIL.get(c.getUUID());
            if (u != null && u > until) return;          // reativado no meio: o novo timer cuida
            SENSE_UNTIL.remove(c.getUUID());
            JJKData.setFlag(c, JJKIds.FLAG_SENSE, false);
        });
        ctx.anim(JJKIds.ANIM_CAST_BOTH);
        FX.sound(level, pos, "sense", 1.0f, 1.0f);
        FX.ring(level, "sense", pos.add(0, 0.3, 0), 2.0, 24);
        FX.ring(level, "sense", pos.add(0, 0.3, 0), 6.0, 48);
        int count = 0;
        LivingEntity strongest = null;
        for (LivingEntity e : TechUtil.allNear(level, c, pos, 32.0)) {
            TechUtil.effect(e, MobEffects.GLOWING, SENSE_TICKS, 0);
            FX.particles(level, "sense", TechUtil.center(e), 3, 0.3, 0.01);
            count++;
            if (strongest == null || e.getMaxHealth() > strongest.getMaxHealth()) strongest = e;
        }
        if (strongest == null) {
            TechUtil.actionbar(c, Component.translatable("msg.jjk.sense_none"));
        } else {
            TechUtil.actionbar(c, Component.translatable("msg.jjk.sense", count, strongest.getDisplayName(),
                    (int) strongest.getMaxHealth()));
        }
        return true;
    }
}
