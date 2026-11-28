package jjk.technique.gojo;

import jjk.JJKIds;
import jjk.core.BlockBreaker;
import jjk.core.Combat;
import jjk.core.FX;
import jjk.entity.EffectEntity;
import jjk.logic.Interactions;
import jjk.logic.Specs;
import jjk.technique.TechniqueContext;
import jjk.technique.TechniqueRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

/** Lapso: AZUL — atração. blue, blue_charged, blue_self, blue_chain, blue_fist, blue_orbital, sky_fall. */
final class GojoBlue {
    private GojoBlue() {}

    static void register() {
        TechniqueRegistry.instant(Specs.BLUE, ctx -> GojoUtil.run("blue", ctx, GojoBlue::blue));
        TechniqueRegistry.instant(Specs.BLUE_CHARGED, ctx -> GojoUtil.run("blue_charged", ctx, GojoBlue::blueCharged));
        TechniqueRegistry.instant(Specs.BLUE_SELF, ctx -> GojoUtil.run("blue_self", ctx, GojoBlue::blueSelf));
        TechniqueRegistry.instant(Specs.BLUE_CHAIN, ctx -> GojoUtil.run("blue_chain", ctx, GojoBlue::blueChain));
        TechniqueRegistry.instant(Specs.BLUE_FIST, ctx -> GojoUtil.run("blue_fist", ctx, GojoBlue::blueFist));
        TechniqueRegistry.instant(Specs.BLUE_ORBITAL, ctx -> GojoUtil.run("blue_orbital", ctx, GojoBlue::blueOrbital));
        TechniqueRegistry.instant(Specs.SKY_FALL, ctx -> GojoUtil.run("sky_fall", ctx, GojoBlue::skyFall));
    }

    // ------------------------------------------------------------------ núcleo do Azul

    /** Puxa mobs, itens, projéteis e as flechas de fogo do Sukuna (Azul puxa a Fuga) para o ponto. */
    static void pullAll(TechniqueContext ctx, Vec3 point, double radius, double strength) {
        ServerLevel level = ctx.level;
        for (LivingEntity e : ctx.near(point, radius)) {
            double d = GojoUtil.center(e).distanceTo(point);
            if (d < 0.7) continue;
            Combat.pull(e, point, strength * (0.45 + 0.55 * (1.0 - Math.min(1.0, d / radius))));
        }
        for (Entity e : level.getEntities(ctx.caster, GojoUtil.box(point, radius),
                x -> x instanceof ItemEntity || x instanceof Projectile)) {
            double d = e.position().distanceTo(point);
            if (d > radius || d < 0.5) continue;
            Combat.pull(e, point, strength * 0.9);
        }
        if (Interactions.bluePullsFuga()) {
            for (EffectEntity arrow : GojoUtil.effects(level, point, radius, JJKIds.FX_FUGA_ARROW)) {
                Vec3 pos = arrow.position();
                double d = pos.distanceTo(point);
                arrow.velocity(d < 0.9 ? Vec3.ZERO : GojoUtil.dir(pos, point).scale(Math.min(1.4, 0.35 + d * 0.3)));
                FX.particles(level, "fuga_flame", pos, 2, 0.15, 0.01);
                FX.particles(level, "blue", pos, 1, 0.1, 0.0);
            }
        }
    }

    /** Poço de atração: esfera FX_BLUE_ORB + puxão por tick + esmagamento no centro (dps = dano por segundo). */
    static EffectEntity well(TechniqueContext ctx, Vec3 point, float scale, double radius, int life,
                             float dps, double pull, boolean rip) {
        ServerLevel level = ctx.level;
        LivingEntity caster = ctx.caster;
        float power = ctx.power;
        EffectEntity orb = GojoUtil.fx(level, JJKIds.FX_BLUE_ORB, point, 0f, 0f, scale, life, caster);
        double core = Math.max(1.8, radius * 0.25);
        GojoUtil.repeat(level, life, "blue.well", t -> {
            if (!caster.isAlive()) { GojoUtil.discard(orb); return false; }
            pullAll(ctx, point, radius, pull);
            if (t % 2 == 0) {
                for (int i = 0; i < 3; i++) {
                    double a = t * 0.45 + i * 2.0944;
                    double r = radius * 0.6 * (1.0 - (t % 16) / 16.0) + 0.4;
                    FX.particles(level, "blue", point.add(Math.cos(a) * r, Math.sin(a * 0.6) * 0.6, Math.sin(a) * r), 1, 0.05, 0.0);
                }
            }
            if (t % 10 == 5) {
                for (LivingEntity e : ctx.near(point, core)) {
                    Combat.hurt(caster, e, dps * 0.5f * power, Combat.TECHNIQUE | Combat.NO_KNOCKBACK);
                }
                FX.particles(level, "blue", point, 10, core * 0.4, 0.02);
            }
            if (t % 20 == 0) FX.sound(level, point, "blue", 0.7f, 0.85f + (t / 20) * 0.05f);
            if (rip && t % 8 == 0) {
                BlockBreaker.sphere(level, point, Math.min(radius * 0.4, 2.0 + t * 0.04), 1.5f, true);
            }
            return true;
        });
        return orb;
    }

    // ------------------------------------------------------------------ técnicas

    private static boolean blue(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        Vec3 point = ctx.aim(GojoUtil.range(ctx, 24.0));
        ctx.anim(JJKIds.ANIM_CAST_FORWARD);
        FX.sound(level, point, ctx.spec.sound(), 1f, 1f);
        FX.line(level, "blue", GojoUtil.hand(c, ctx.look(), 0.35), point, 1.2);
        FX.sphere(level, "blue", point, 1.2, 20);
        well(ctx, point, 1.2f, 7.0, 60, 6f, 0.32, false);
        GojoQuotes.maybe(c, "blue", 0.55f);
        return true;
    }

    private static boolean blueCharged(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        float ch = Math.max(0.25f, ctx.charge);
        Vec3 point = ctx.aim(GojoUtil.range(ctx, 28.0));
        double radius = 10.0 + 8.0 * ch;
        int life = 80 + (int) (60 * ch);
        ctx.anim(JJKIds.ANIM_CAST_BOTH);
        FX.sound(level, point, ctx.spec.sound(), 1.3f, 0.9f);
        FX.sound(level, c.position(), "blue", 1f, 0.7f);
        FX.line(level, "blue", GojoUtil.hand(c, ctx.look(), 0.0), point, 0.8);
        FX.sphere(level, "blue", point, 2.5, 40);
        FX.screenNear(level, point, 24.0, JJKIds.SFX_SHAKE, 0.4f + 0.4f * ch, 20);
        well(ctx, point, 2.0f + 2.0f * ch, radius, life, 8f + 6f * ch, 0.5 + 0.3 * ch, true);
        // colapso final: implosão no centro
        GojoUtil.later(level, life, "blue_charged.collapse", () -> {
            if (!c.isAlive()) return;
            for (LivingEntity e : ctx.near(point, 4.0)) {
                Combat.hurt(c, e, 8f * ctx.power, Combat.TECHNIQUE);
                Combat.knockback(e, GojoUtil.dir(point, GojoUtil.center(e)), 1.0);
            }
            GojoUtil.fx(level, JJKIds.FX_SHOCKWAVE, point, 0f, 0f, 5f, 14, c);
            FX.particles(level, "blue", point, 40, 2.0, 0.15);
            FX.sound(level, point, "impact", 1.2f, 0.8f);
            FX.screenNear(level, point, 20.0, JJKIds.SFX_SHAKE, 0.7f, 10);
        });
        GojoQuotes.maybe(c, "blue_max", 0.8f);
        return true;
    }

    private static boolean blueSelf(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        Vec3 point = ctx.aim(GojoUtil.range(ctx, 30.0));
        if (GojoUtil.center(c).distanceTo(point) < 3.0) return ctx.fail("msg.jjk.gojo.too_close");
        ctx.anim(JJKIds.ANIM_CAST_FORWARD);
        FX.sound(level, c.position(), ctx.spec.sound(), 1f, 1.3f);
        FX.sound(level, c.position(), "dash", 0.8f, 1.1f);
        GojoUtil.fx(level, JJKIds.FX_BLUE_ORB, point, 0f, 0f, 0.8f, 26, c);
        FX.line(level, "blue", GojoUtil.center(c), point, 1.0);
        GojoUtil.repeat(level, 26, "blue_self", t -> {
            if (!c.isAlive()) return false;
            Vec3 body = GojoUtil.center(c);
            double d = body.distanceTo(point);
            c.resetFallDistance();
            if (d < 2.2) {
                FX.particles(level, "blue", body, 16, 0.5, 0.08);
                return false;
            }
            Combat.pull(c, point, Math.min(2.4, 0.6 + d * 0.22));
            FX.particles(level, "blue", body, 3, 0.25, 0.01);
            return true;
        });
        // sem dano de queda depois do voo
        GojoUtil.repeat(level, 80, "blue_self.fall", t -> {
            if (!c.isAlive()) return false;
            c.resetFallDistance();
            return !(t > 28 && c.onGround());
        });
        return true;
    }

    private static boolean blueChain(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        Vec3 eye = ctx.eye();
        Vec3 look = ctx.look();
        double max = Math.max(9.0, eye.distanceTo(ctx.aim(GojoUtil.range(ctx, 24.0))));
        Vec3[] pts = new Vec3[3];
        for (int i = 0; i < 3; i++) pts[i] = eye.add(look.scale(max * (i + 1) / 3.0));
        ctx.anim(JJKIds.ANIM_CAST_BOTH);
        FX.sound(level, eye, ctx.spec.sound(), 1f, 1.1f);
        GojoQuotes.pick(c, 0.5f, "blue", "too_slow");
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            GojoUtil.later(level, 1 + i * 10, "blue_chain.open", () -> {
                if (!c.isAlive()) return;
                Vec3 p = pts[idx];
                FX.sound(level, p, "blue", 1f, 0.9f + idx * 0.2f);
                FX.sphere(level, "blue", p, 1.0, 16);
                well(ctx, p, 0.9f + idx * 0.2f, 6.5, 10, 10f, 0.55, false);
            });
            GojoUtil.later(level, 10 + i * 10, "blue_chain.fling", () -> {
                if (!c.isAlive()) return;
                Vec3 p = pts[idx];
                for (LivingEntity e : ctx.near(p, 3.5)) {
                    Vec3 at = GojoUtil.center(e);
                    if (idx < 2) {
                        Combat.knockback(e, GojoUtil.dir(at, pts[idx + 1]), 1.5);
                        FX.line(level, "blue", at, pts[idx + 1], 0.8);
                    } else {
                        Combat.hurt(c, e, 9f * ctx.power, Combat.TECHNIQUE);
                        Combat.knockback(e, GojoUtil.UP, 0.9);
                    }
                }
                if (idx == 2) {
                    GojoUtil.fx(level, JJKIds.FX_SHOCKWAVE, p, 0f, 0f, 4f, 12, c);
                    FX.particles(level, "blue", p, 30, 1.2, 0.12);
                    FX.sound(level, p, "impact", 1f, 1.1f);
                    FX.screenNear(level, p, 16.0, JJKIds.SFX_SHAKE, 0.6f, 8);
                }
            });
        }
        return true;
    }

    private static boolean blueFist(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        LivingEntity target = ctx.target();
        if (target == null || target.distanceTo(c) > 6.0f) {
            target = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity e : ctx.near(ctx.eye().add(ctx.look().scale(2.5)), 3.5)) {
                double d = e.distanceToSqr(c);
                if (d < best) { best = d; target = e; }
            }
        }
        if (target == null) return ctx.fail("msg.jjk.gojo.no_target");
        final LivingEntity victim = target;
        ctx.anim(JJKIds.ANIM_PUNCH_COMBO);
        final float[] dmg = {4f, 4f, 5f, 7f};
        for (int i = 0; i < 4; i++) {
            final int n = i;
            GojoUtil.later(level, 1 + i * 6, "blue_fist.hit", () -> {
                if (!c.isAlive() || !victim.isAlive()) return;
                Vec3 look = ctx.look();
                Vec3 flat = new Vec3(look.x, 0.0, look.z);
                Vec3 spot = c.position().add(flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize().scale(1.6)).add(0.0, 0.2, 0.0);
                double dist = victim.distanceTo(c);
                if (dist > 7.0) { // escapou: só o puxão do Azul
                    Combat.pull(victim, spot, 1.2);
                    FX.line(level, "blue", GojoUtil.center(victim), spot, 0.7);
                    return;
                }
                Vec3 hit = GojoUtil.center(victim);
                Combat.hurt(c, victim, dmg[n] * ctx.power, Combat.MELEE | Combat.TECHNIQUE);
                FX.particles(level, "blue", hit, 8, 0.3, 0.05);
                FX.sound(level, hit, ctx.spec.sound(), 1f, 0.9f + n * 0.12f);
                if (n < 3) {
                    Combat.knockback(victim, look, 0.45);
                    GojoUtil.later(level, 3, "blue_fist.pull", () -> {
                        if (!c.isAlive() || !victim.isAlive()) return;
                        Combat.pull(victim, spot, 0.85);
                        FX.line(level, "blue", GojoUtil.center(victim), spot, 0.6);
                        FX.sound(level, spot, "blue", 0.5f, 1.5f);
                    });
                } else {
                    Combat.knockback(victim, look.add(0.0, 0.3, 0.0).normalize(), 1.8);
                    FX.sound(level, hit, "impact", 1f, 1f);
                    FX.particles(level, "impact", hit, 10, 0.4, 0.1);
                    ServerPlayer sp = ctx.player();
                    if (sp != null) FX.screen(sp, JJKIds.SFX_SHAKE, 0.5f, 6);
                }
            });
        }
        GojoQuotes.pick(c, 0.4f, "fist", "weak");
        return true;
    }

    private static boolean blueOrbital(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        ctx.anim(JJKIds.ANIM_CAST_BOTH);
        FX.sound(level, c.position(), ctx.spec.sound(), 1f, 1.2f);
        final EffectEntity[] orbs = new EffectEntity[3];
        final Vec3[] spots = new Vec3[3];
        for (int i = 0; i < 3; i++) {
            spots[i] = orbit(c, 0, i);
            orbs[i] = GojoUtil.fx(level, JJKIds.FX_BLUE_ORB, spots[i], 0f, 0f, 0.6f, 202, c);
        }
        GojoUtil.repeat(level, 200, "blue_orbital", t -> {
            if (!c.isAlive()) {
                for (EffectEntity o : orbs) GojoUtil.discard(o);
                return false;
            }
            for (int i = 0; i < 3; i++) {
                spots[i] = orbit(c, t, i);
                GojoUtil.move(orbs[i], spots[i]);
                if (t % 2 == 0) FX.particles(level, "blue", spots[i], 1, 0.08, 0.0);
            }
            Vec3 mid = GojoUtil.center(c);
            for (LivingEntity e : ctx.near(mid, 5.0)) {
                Vec3 at = GojoUtil.center(e);
                int nearest = 0;
                double best = Double.MAX_VALUE;
                for (int i = 0; i < 3; i++) {
                    double d = at.distanceToSqr(spots[i]);
                    if (d < best) { best = d; nearest = i; }
                }
                Combat.pull(e, spots[nearest], 0.22);
                if (t % 10 == 0 && best < 2.6 * 2.6) {
                    Combat.hurt(c, e, 4f * ctx.power, Combat.TECHNIQUE | Combat.NO_KNOCKBACK);
                    FX.particles(level, "blue", at, 6, 0.3, 0.04);
                }
            }
            if (t % 40 == 0) FX.sound(level, mid, "blue", 0.5f, 1.4f);
            if (t == 199) {
                for (EffectEntity o : orbs) GojoUtil.discard(o);
            }
            return true;
        });
        GojoQuotes.pick(c, 0.4f, "orbital", "touch");
        return true;
    }

    private static Vec3 orbit(LivingEntity c, int t, int i) {
        double a = t * 0.25 + i * 2.0944;
        return c.position().add(Math.cos(a) * 2.2, c.getBbHeight() * 0.55 + Math.sin(t * 0.1 + i) * 0.3, Math.sin(a) * 2.2);
    }

    private static boolean skyFall(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        if (c.onGround()) return ctx.fail("msg.jjk.gojo.need_air");
        Vec3 raw = GojoUtil.dir(c.position(), ctx.aim(40.0));
        final Vec3 dive = raw.y > -0.35 ? new Vec3(raw.x * 0.6, -0.85, raw.z * 0.6).normalize() : raw;
        ctx.anim(JJKIds.ANIM_SLAM);
        FX.sound(level, c.position(), "dash", 1f, 0.7f);
        Combat.knockback(c, dive, 2.4);
        GojoQuotes.maybe(c, "sky_fall", 0.5f);
        GojoUtil.repeat(level, 70, "sky_fall", t -> {
            if (!c.isAlive()) return false;
            c.resetFallDistance();
            if (t > 2 && c.onGround()) {
                impact(ctx, c.position());
                return false;
            }
            if (t < 12) Combat.knockback(c, dive, 2.4);
            FX.particles(level, "blue", GojoUtil.center(c), 4, 0.3, 0.02);
            return true;
        });
        return true;
    }

    private static void impact(TechniqueContext ctx, Vec3 p) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        ctx.anim(JJKIds.ANIM_SLAM);
        GojoUtil.fx(level, JJKIds.FX_SHOCKWAVE, p.add(0.0, 0.1, 0.0), 0f, 0f, 6f, 16, c);
        FX.sound(level, p, ctx.spec.sound(), 1.4f, 0.8f);
        FX.sound(level, p, "blue", 1f, 0.8f);
        FX.particles(level, "impact", p, 30, 2.0, 0.15);
        FX.ring(level, "blue", p.add(0.0, 0.2, 0.0), 5.0, 32);
        FX.screenNear(level, p, 24.0, JJKIds.SFX_SHAKE, 1.0f, 14);
        for (LivingEntity e : ctx.near(p, 6.0)) {
            double d = GojoUtil.center(e).distanceTo(p);
            float fall = (float) (1.0 - 0.5 * Math.min(1.0, d / 6.0));
            Combat.hurt(c, e, 12f * fall * ctx.power, Combat.TECHNIQUE);
            Combat.knockback(e, GojoUtil.UP, 0.7);
        }
        BlockBreaker.sphere(level, p.add(0.0, -0.5, 0.0), 3.5, 3.0f, false);
        // o Azul do impacto puxa tudo para a cratera
        well(ctx, p.add(0.0, 1.2, 0.0), 1.4f, 9.0, 30, 6f, 0.5, false);
    }
}
