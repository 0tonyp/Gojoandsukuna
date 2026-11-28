package jjk.technique.gojo;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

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

/** Reversão: VERMELHO — repulsão. red, red_charged, red_point_blank, red_long_range. */
final class GojoRed {
    private GojoRed() {}

    /** cortes já rebatidos (para a onda carregada não inverter o mesmo corte duas vezes) */
    private static final Set<EffectEntity> REFLECTED = Collections.newSetFromMap(new WeakHashMap<>());

    static void register() {
        TechniqueRegistry.instant(Specs.RED, ctx -> GojoUtil.run("red", ctx, GojoRed::red));
        TechniqueRegistry.instant(Specs.RED_CHARGED, ctx -> GojoUtil.run("red_charged", ctx, GojoRed::redCharged));
        TechniqueRegistry.instant(Specs.RED_POINT_BLANK, ctx -> GojoUtil.run("red_point_blank", ctx, GojoRed::redPointBlank));
        TechniqueRegistry.instant(Specs.RED_LONG_RANGE, ctx -> GojoUtil.run("red_long_range", ctx, GojoRed::redLongRange));
    }

    // ------------------------------------------------------------------ núcleo do Vermelho

    /** Dano + repulsão em cone até a distância {@code front}; cada alvo só uma vez (conjunto hit). */
    static int blast(TechniqueContext ctx, Vec3 origin, Vec3 dir, double range, double cos, float damage,
                     double knock, Set<UUID> hit, double front) {
        int n = 0;
        for (LivingEntity e : ctx.near(origin.add(dir.scale(range * 0.5)), range)) {
            Vec3 p = GojoUtil.center(e);
            double d = p.distanceTo(origin);
            if (d > front) continue;
            if (d > 1.5 && !GojoUtil.inCone(origin, dir, p, range, cos)) continue;
            if (!hit.add(e.getUUID())) continue;
            float fall = (float) (1.0 - 0.4 * Math.min(1.0, d / range));
            Combat.hurt(ctx.caster, e, damage * fall * ctx.power, Combat.TECHNIQUE);
            Combat.knockback(e, GojoUtil.dir(origin, p).add(dir).add(0.0, 0.25, 0.0).normalize(), knock * fall);
            FX.particles(ctx.level, "red", p, 6, 0.3, 0.05);
            n++;
        }
        return n;
    }

    /** Vermelho rebate o Desmantelar (FX_SLASH) e devolve projéteis/itens que estão no cone. */
    static void deflect(TechniqueContext ctx, Vec3 origin, Vec3 dir, double range, double cos) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        Vec3 mid = origin.add(dir.scale(range * 0.5));
        if (Interactions.redDeflectsDismantle()) {
            for (EffectEntity s : GojoUtil.effects(level, mid, range, JJKIds.FX_SLASH)) {
                if (s.owner() == c) continue;
                if (!GojoUtil.inCone(origin, dir, s.position(), range, cos)) continue;
                reflectSlash(ctx, s, dir);
            }
        }
        for (Entity e : level.getEntities(c, GojoUtil.box(mid, range), x -> x instanceof Projectile || x instanceof ItemEntity)) {
            if (!GojoUtil.inCone(origin, dir, e.position(), range, cos)) continue;
            if (e instanceof Projectile p) {
                if (p.getOwner() == c) continue;
                p.setOwner(c);
                p.shoot(dir.x, dir.y, dir.z, 2.2f, 2f);
            } else {
                Combat.knockback(e, dir, 1.2);
            }
            FX.particles(level, "red", e.position(), 3, 0.1, 0.02);
        }
    }

    private static void reflectSlash(TechniqueContext ctx, EffectEntity s, Vec3 dir) {
        if (!REFLECTED.add(s)) return;
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        // o contrato não expõe a velocidade do efeito: usa o deslocamento real do último tick
        Vec3 moved = new Vec3(s.getX() - s.xo, s.getY() - s.yo, s.getZ() - s.zo);
        double measured = moved.length();
        final double speed = measured > 0.05 ? measured : 1.5;
        s.velocity(measured > 0.05 ? moved.scale(-1.0) : dir.scale(speed));
        s.setRoll(s.roll() + 180f);
        FX.particles(level, "red", s.position(), 10, 0.4, 0.08);
        FX.sound(level, s.position(), "slash", 0.9f, 1.6f);
        FX.sound(level, s.position(), "infinity_block", 0.8f, 1.2f);
        LivingEntity owner = s.owner();
        if (owner == null || owner == c || !owner.isAlive() || !Combat.canTarget(c, owner)) return;
        double d = GojoUtil.center(owner).distanceTo(s.position());
        if (d > 32.0) return;
        int delay = Math.min(60, Math.max(1, (int) Math.ceil(d / speed)));
        float power = ctx.power;
        GojoUtil.later(level, delay, "red.reflect", () -> {
            if (!owner.isAlive() || s.isRemoved()) return;
            if (GojoUtil.center(owner).distanceTo(s.position()) > 4.0) return;
            Combat.hurt(c, owner, 8f * power, Combat.TECHNIQUE);
            FX.particles(level, "slash", GojoUtil.center(owner), 10, 0.4, 0.1);
            FX.sound(level, owner.position(), "slash", 1f, 0.8f);
            s.discard();
        });
    }

    // ------------------------------------------------------------------ técnicas

    private static boolean red(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        Vec3 eye = ctx.eye();
        Vec3 look = ctx.look();
        ctx.anim(JJKIds.ANIM_CAST_FORWARD);
        FX.sound(level, eye, ctx.spec.sound(), 1f, 1f);
        EffectEntity orb = GojoUtil.fx(level, JJKIds.FX_RED_ORB, GojoUtil.hand(c, look, 0.35),
                GojoUtil.yaw(look), GojoUtil.pitch(look), 0.7f, 8, c);
        if (orb != null) orb.velocity(look.scale(0.9));
        for (int k = 1; k <= 7; k++) {
            FX.particles(level, "red", eye.add(look.scale(k)), 4 + k * 2, 0.15 * k, 0.04);
        }
        blast(ctx, eye, look, 7.0, 0.55, 14f, 2.4, new HashSet<>(), 7.0);
        deflect(ctx, eye, look, 9.0, 0.5);
        FX.screenNear(level, eye.add(look.scale(3.0)), 14.0, JJKIds.SFX_SHAKE, 0.6f, 8);
        GojoQuotes.maybe(c, "red", 0.55f);
        return true;
    }

    private static boolean redCharged(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        float ch = Math.max(0.25f, ctx.charge);
        double range = 12.0 + 14.0 * ch;
        float damage = 16f + 14f * ch; // até 30
        double knock = 2.6 + 2.0 * ch;
        double step = 2.5;
        Vec3 eye = ctx.eye();
        Vec3 look = ctx.look();
        ctx.anim(JJKIds.ANIM_CAST_BOTH);
        FX.sound(level, eye, ctx.spec.sound(), 1.3f, 0.9f);
        FX.sound(level, eye, "red", 1.2f, 0.7f);
        int ticks = (int) Math.ceil(range / step);
        EffectEntity orb = GojoUtil.fx(level, JJKIds.FX_RED_ORB, eye.add(look.scale(1.2)),
                GojoUtil.yaw(look), GojoUtil.pitch(look), 1.2f + 1.6f * ch, ticks + 1, c);
        if (orb != null) orb.velocity(look.scale(step));
        ServerPlayer sp = ctx.player();
        if (sp != null) FX.screen(sp, JJKIds.SFX_SHAKE, 0.5f + 0.4f * ch, 12);
        Set<UUID> hit = new HashSet<>();
        GojoUtil.repeat(level, ticks + 1, "red_charged", t -> {
            double front = Math.min(range, (t + 1) * step);
            Vec3 p = eye.add(look.scale(front));
            double width = 0.8 + front * 0.35;
            FX.particles(level, "red", p, 20, width * 0.5, 0.06);
            blast(ctx, eye, look, range, 0.72, damage, knock, hit, front + 1.0);
            deflect(ctx, eye, look, front + 1.0, 0.72);
            BlockBreaker.sphere(level, p, Math.min(4.5, width), 1.0f, false); // só blocos frágeis
            if (t % 3 == 0) {
                FX.sound(level, p, "red", 0.8f, 0.7f);
                FX.screenNear(level, p, 12.0, JJKIds.SFX_SHAKE, 0.5f, 6);
            }
            return front < range;
        });
        GojoQuotes.maybe(c, "red_max", 0.8f);
        return true;
    }

    private static boolean redPointBlank(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        Vec3 look = ctx.look();
        LivingEntity target = ctx.target();
        if (target == null || target.distanceTo(c) > 3.5f) {
            target = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity e : ctx.near(ctx.eye().add(look.scale(1.8)), 2.5)) {
                double d = e.distanceToSqr(c);
                if (d < best && e.distanceTo(c) <= 3.5f) { best = d; target = e; }
            }
        }
        if (target == null) return ctx.fail("msg.jjk.gojo.no_target");
        final LivingEntity victim = target;
        float power = ctx.power;
        Vec3 at = GojoUtil.center(victim);
        ctx.anim(JJKIds.ANIM_CAST_FORWARD);
        FX.sound(level, at, ctx.spec.sound(), 1.2f, 1.4f);
        FX.sound(level, at, "impact", 1f, 1.2f);
        GojoUtil.fx(level, JJKIds.FX_RED_ORB, at, 0f, 0f, 1.2f, 6, c);
        FX.particles(level, "red", at, 24, 0.5, 0.2);
        Combat.hurt(c, victim, 10f * power, Combat.TECHNIQUE | Combat.NO_KNOCKBACK);
        final Vec3 fling = look.add(0.0, 0.35, 0.0).normalize();
        Combat.knockback(victim, fling, 5.0);
        ServerPlayer sp = ctx.player();
        if (sp != null) FX.screen(sp, JJKIds.SFX_SHAKE, 0.8f, 8);
        GojoUtil.repeat(level, 50, "red_point_blank", t -> {
            if (!victim.isAlive()) return false;
            Vec3 pos = GojoUtil.center(victim);
            FX.particles(level, "red", pos, 2, 0.2, 0.01);
            if (t < 2) return true;
            if (victim.horizontalCollision) { // bateu na parede em pleno voo
                Combat.hurt(c, victim, 12f * power, Combat.TECHNIQUE | Combat.NO_KNOCKBACK);
                GojoUtil.fx(level, JJKIds.FX_SHOCKWAVE, pos, 0f, 0f, 3f, 10, c);
                FX.particles(level, "impact", pos, 20, 0.6, 0.15);
                FX.sound(level, pos, "impact", 1.3f, 0.8f);
                FX.screenNear(level, pos, 14.0, JJKIds.SFX_SHAKE, 0.7f, 8);
                BlockBreaker.sphere(level, pos.add(fling.x, 0.0, fling.z), 1.6, 1.5f, false);
                return false;
            }
            if (t > 5 && victim.onGround()) { // pousou sem parede: dano de aterrissagem
                Combat.hurt(c, victim, 6f * power, Combat.TECHNIQUE | Combat.NO_KNOCKBACK);
                FX.particles(level, "impact", victim.position(), 12, 0.5, 0.1);
                FX.sound(level, victim.position(), "impact", 0.9f, 1f);
                return false;
            }
            return true;
        });
        GojoQuotes.pick(c, 0.45f, "red", "weak", "dont_worry");
        return true;
    }

    private static boolean redLongRange(TechniqueContext ctx) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        Vec3 look = ctx.look();
        Vec3 start = ctx.eye().add(look.scale(1.2));
        ctx.anim(JJKIds.ANIM_FLICK);
        FX.sound(level, start, ctx.spec.sound(), 1f, 1.3f);
        GojoUtil.projectile(level, c, JJKIds.FX_RED_ORB, start, look.scale(1.8), 0.6f, 40, "red_long_range", (prev, cur, t) -> {
            FX.line(level, "red", prev, cur, 0.6);
            Vec3 wall = GojoUtil.blockHit(level, c, prev, cur);
            if (wall != null) { burst(ctx, wall); return false; }
            for (LivingEntity e : ctx.near(cur, 3.0)) {
                if (GojoUtil.segDist(prev, cur, GojoUtil.center(e)) <= 1.0 + e.getBbWidth() * 0.5) {
                    burst(ctx, GojoUtil.center(e));
                    return false;
                }
            }
            if (t >= 38) { burst(ctx, cur); return false; }
            return true;
        });
        GojoQuotes.maybe(c, "red", 0.4f);
        return true;
    }

    private static void burst(TechniqueContext ctx, Vec3 p) {
        ServerLevel level = ctx.level;
        LivingEntity c = ctx.caster;
        GojoUtil.fx(level, JJKIds.FX_SHOCKWAVE, p, 0f, 0f, 5f, 14, c);
        GojoUtil.fx(level, JJKIds.FX_RED_ORB, p, 0f, 0f, 3f, 6, c);
        FX.particles(level, "red", p, 40, 1.5, 0.25);
        FX.sound(level, p, "red", 1.4f, 0.8f);
        FX.sound(level, p, "impact", 1.2f, 0.9f);
        FX.screenNear(level, p, 18.0, JJKIds.SFX_SHAKE, 0.8f, 10);
        for (LivingEntity e : ctx.near(p, 5.0)) {
            Vec3 at = GojoUtil.center(e);
            float fall = (float) (1.0 - 0.5 * Math.min(1.0, at.distanceTo(p) / 5.0));
            Combat.hurt(c, e, 14f * fall * ctx.power, Combat.TECHNIQUE);
            Combat.knockback(e, GojoUtil.dir(p, at).add(0.0, 0.3, 0.0).normalize(), 2.0 * fall);
        }
        BlockBreaker.sphere(level, p, 2.0, 1.5f, false);
    }
}
