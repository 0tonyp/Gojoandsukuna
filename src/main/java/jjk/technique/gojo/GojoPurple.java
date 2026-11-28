package jjk.technique.gojo;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import jjk.JJKIds;
import jjk.core.BlockBreaker;
import jjk.core.Combat;
import jjk.core.FX;
import jjk.core.JJKData;
import jjk.entity.EffectEntity;
import jjk.logic.Specs;
import jjk.technique.TechniqueContext;
import jjk.technique.TechniqueRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Vazio: ROXO — Azul + Vermelho. purple, purple_200, purple_instant, purple_rain. */
final class GojoPurple {
    private GojoPurple() {}

    /** dureza máxima apagada pelo Roxo (o BlockBreaker nunca quebra indestrutível/BlockEntity) */
    private static final float ERASE = 100f;

    static void register() {
        TechniqueRegistry.instant(Specs.PURPLE, ctx -> GojoUtil.run("purple", ctx, GojoPurple::purple));
        TechniqueRegistry.instant(Specs.PURPLE_200, ctx -> GojoUtil.run("purple_200", ctx, GojoPurple::purple200));
        TechniqueRegistry.instant(Specs.PURPLE_INSTANT, ctx -> GojoUtil.run("purple_instant", ctx, GojoPurple::purpleInstant));
        TechniqueRegistry.instant(Specs.PURPLE_RAIN, ctx -> GojoUtil.run("purple_rain", ctx, GojoPurple::purpleRain));
    }

    // ------------------------------------------------------------------ núcleo do Roxo

    /** Esfera roxa em linha reta: apaga blocos (BlockBreaker.line) e fere tudo no caminho, uma vez por alvo. */
    static void fire(TechniqueContext ctx, Vec3 origin, Vec3 dir, double radius, double range, float damage,
                     double speed, float scale, float flash) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        float power = ctx.power;
        FX.sound(level, origin, "purple_fire", 1.4f, radius > 3.0 ? 0.7f : 1f);
        FX.screenNear(level, origin, 48.0, JJKIds.SFX_PURPLE_FLASH, flash, 14);
        FX.screenNear(level, origin, 32.0, JJKIds.SFX_SHAKE, flash, 16);
        Set<UUID> hit = new HashSet<>();
        int life = (int) Math.ceil(range / speed) + 1;
        double reach = radius + 0.9;
        GojoUtil.projectile(level, c, JJKIds.FX_PURPLE_ORB, origin, dir.scale(speed), scale, life, "purple.flight", (prev, cur, t) -> {
            if (cur.distanceTo(origin) > range + speed) return false;
            BlockBreaker.line(level, prev, cur, radius, ERASE, false);
            Vec3 mid = prev.add(cur).scale(0.5);
            for (LivingEntity e : ctx.near(mid, reach + speed)) {
                Vec3 at = GojoUtil.center(e);
                if (GojoUtil.segDist(prev, cur, at) > reach + e.getBbWidth() * 0.5) continue;
                if (!hit.add(e.getUUID())) continue;
                Combat.hurt(c, e, damage * power, Combat.TECHNIQUE);
                Combat.knockback(e, dir, 1.2);
                FX.particles(level, "purple", at, 12, 0.4, 0.08);
            }
            // o Roxo apaga outras técnicas no caminho (cortes, flechas e pilares de fogo)
            for (EffectEntity other : level.getEntitiesOfClass(EffectEntity.class, GojoUtil.box(mid, reach + speed),
                    x -> x.kind() == JJKIds.FX_SLASH || x.kind() == JJKIds.FX_FUGA_ARROW || x.kind() == JJKIds.FX_FIRE_PILLAR)) {
                if (other.owner() != c) other.discard();
            }
            FX.line(level, "purple", prev, cur, Math.max(0.5, radius * 0.4));
            FX.particles(level, "purple", cur, (int) (6 + radius * 4), radius * 0.5, 0.03);
            if (t % 4 == 0) {
                FX.sound(level, cur, "purple_impact", 1f, 0.9f);
                FX.screenNear(level, cur, 16.0 + radius * 2.0, JJKIds.SFX_SHAKE, 0.5f, 6);
            }
            return true;
        });
    }

    /** Carga: Azul e Vermelho nas mãos convergem, zoom na tela, encantamento; depois o peteleco dispara. */
    private static void chargeAndFire(TechniqueContext ctx, int chargeTicks, double radius, double range, float damage,
                                      double speed, float scale, String shout) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        ctx.anim(JJKIds.ANIM_CHARGE);
        FX.sound(level, c.position(), "purple_charge", 1.2f, chargeTicks > 30 ? 0.8f : 1f);
        FX.sound(level, c.position(), "blue_charge", 0.6f, 1.2f);
        FX.sound(level, c.position(), "red_charge", 0.6f, 1.2f);
        JJKData.setFlag(c, JJKIds.FLAG_CHARGING, true);
        ServerPlayer sp = ctx.player();
        if (sp != null) FX.screen(sp, JJKIds.SFX_ZOOM, 0.8f, chargeTicks);
        GojoQuotes.say(c, "purple_chant");
        Vec3 look0 = ctx.look();
        EffectEntity blue = GojoUtil.fx(level, JJKIds.FX_BLUE_ORB, GojoUtil.hand(c, look0, -1.2), 0f, 0f, 0.45f, chargeTicks + 2, c);
        EffectEntity red = GojoUtil.fx(level, JJKIds.FX_RED_ORB, GojoUtil.hand(c, look0, 1.2), 0f, 0f, 0.45f, chargeTicks + 2, c);
        // rede de segurança: a flag de carga nunca fica presa
        GojoUtil.later(level, chargeTicks + 5, "purple.unflag", () -> JJKData.setFlag(c, JJKIds.FLAG_CHARGING, false));
        GojoUtil.repeat(level, chargeTicks + 1, "purple.charge", t -> {
            if (!c.isAlive()) {
                GojoUtil.discard(blue);
                GojoUtil.discard(red);
                JJKData.setFlag(c, JJKIds.FLAG_CHARGING, false);
                return false;
            }
            Vec3 look = ctx.look();
            Vec3 focus = c.getEyePosition().add(look.scale(1.4));
            Vec3 right = GojoUtil.right(look);
            double spread = 1.2 * (1.0 - (double) t / chargeTicks);
            Vec3 pb = focus.add(right.scale(-spread));
            Vec3 pr = focus.add(right.scale(spread));
            GojoUtil.move(blue, pb);
            GojoUtil.move(red, pr);
            FX.particles(level, "blue", pb, 2, 0.1, 0.01);
            FX.particles(level, "red", pr, 2, 0.1, 0.01);
            if (t > chargeTicks / 2) FX.particles(level, "purple", focus, 3, 0.15, 0.02);
            if (t % 10 == 5) FX.screenNear(level, focus, 16.0, JJKIds.SFX_SHAKE, 0.2f + 0.3f * t / chargeTicks, 8);
            if (t >= chargeTicks) {
                GojoUtil.discard(blue);
                GojoUtil.discard(red);
                JJKData.setFlag(c, JJKIds.FLAG_CHARGING, false);
                ctx.anim(JJKIds.ANIM_FLICK);
                GojoQuotes.say(c, shout);
                FX.particles(level, "purple", focus, 30, 0.6, 0.2);
                fire(ctx, focus, look, radius, range, damage, speed, scale, 1f);
                return false;
            }
            return true;
        });
    }

    // ------------------------------------------------------------------ técnicas

    private static boolean purple(TechniqueContext ctx) {
        // jogador precisa segurar (o toque rápido vira purple_instant); boss usa direto via useFree
        if (!GojoUtil.isBoss(ctx) && ctx.heldTicks < 10) return ctx.fail("msg.jjk.gojo.purple_hold");
        chargeAndFire(ctx, 25, 2.5, 60.0, 60f, 2.0, 2.5f, "purple");
        return true;
    }

    private static boolean purple200(TechniqueContext ctx) {
        LivingEntity c = ctx.caster;
        if (!GojoUtil.isBoss(ctx) && JJKData.energy(c) < JJKData.maxEnergy(c) * 0.99f) {
            return ctx.fail("msg.jjk.gojo.purple_200_energy");
        }
        FX.screenNear(ctx.level, c.position(), 32.0, JJKIds.SFX_SHAKE, 0.4f, 45);
        chargeAndFire(ctx, 45, 5.0, 90.0, 140f, 2.0, 5.0f, "purple_200");
        return true;
    }

    private static boolean purpleInstant(TechniqueContext ctx) {
        LivingEntity c = ctx.caster;
        Vec3 look = ctx.look();
        Vec3 origin = ctx.eye().add(look.scale(1.2));
        ctx.anim(JJKIds.ANIM_FLICK);
        FX.sound(ctx.level, origin, ctx.spec.sound(), 1f, 1.3f);
        FX.particles(ctx.level, "purple", origin, 12, 0.3, 0.1);
        fire(ctx, origin, look, 1.2, 30.0, 28f, 2.5, 1.0f, 0.4f);
        GojoQuotes.maybe(c, "purple_instant", 0.6f);
        return true;
    }

    private static boolean purpleRain(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        float power = ctx.power;
        Vec3 center = ctx.aim(GojoUtil.range(ctx, 40.0));
        ctx.anim(JJKIds.ANIM_CAST_BOTH);
        FX.sound(level, c.position(), ctx.spec.sound(), 1.3f, 0.8f);
        FX.sound(level, center, "purple_charge", 1f, 1.2f);
        FX.ring(level, "purple", center.add(0.0, 0.3, 0.0), 8.0, 48);
        FX.screenNear(level, center, 40.0, JJKIds.SFX_PURPLE_FLASH, 0.5f, 10);
        GojoQuotes.say(c, "purple_rain");
        for (int i = 0; i < 7; i++) {
            final int n = i;
            GojoUtil.later(level, 8 + i * 6, "purple_rain.drop", () -> {
                if (!c.isAlive()) return;
                double a = c.getRandom().nextDouble() * Math.PI * 2.0;
                double r = n == 0 ? 0.0 : Math.sqrt(c.getRandom().nextDouble()) * 8.0;
                Vec3 target = center.add(Math.cos(a) * r, 0.0, Math.sin(a) * r);
                Vec3 start = target.add((c.getRandom().nextDouble() - 0.5) * 6.0, 26.0, (c.getRandom().nextDouble() - 0.5) * 6.0);
                Vec3 vel = GojoUtil.dir(start, target).scale(1.6);
                FX.sound(level, start, "purple_fire", 0.8f, 1.1f + n * 0.05f);
                GojoUtil.projectile(level, c, JJKIds.FX_PURPLE_ORB, start, vel, 1.6f, 24, "purple_rain.flight", (prev, cur, t) -> {
                    FX.line(level, "purple", prev, cur, 0.7);
                    if (cur.y <= target.y + 0.6 || t >= 22) {
                        rainBurst(ctx, new Vec3(cur.x, Math.max(cur.y, target.y), cur.z), power);
                        return false;
                    }
                    return true;
                });
            });
        }
        return true;
    }

    private static void rainBurst(TechniqueContext ctx, Vec3 p, float power) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        BlockBreaker.sphere(level, p, 3.2, ERASE, false);
        GojoUtil.fx(level, JJKIds.FX_PURPLE_ORB, p, 0f, 0f, 3.2f, 6, c);
        GojoUtil.fx(level, JJKIds.FX_SHOCKWAVE, p, 0f, 0f, 4.5f, 12, c);
        FX.particles(level, "purple", p, 40, 1.6, 0.2);
        FX.sound(level, p, "purple_impact", 1.3f, 1f);
        FX.screenNear(level, p, 20.0, JJKIds.SFX_SHAKE, 0.7f, 8);
        for (LivingEntity e : ctx.near(p, 4.5)) {
            Vec3 at = GojoUtil.center(e);
            Combat.hurt(c, e, 22f * power, Combat.TECHNIQUE);
            Combat.knockback(e, GojoUtil.dir(p, at).add(0.0, 0.3, 0.0).normalize(), 1.0);
        }
    }
}
