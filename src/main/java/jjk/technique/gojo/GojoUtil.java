package jjk.technique.gojo;

import java.util.ArrayList;
import java.util.List;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.core.FX;
import jjk.core.JJKData;
import jjk.core.Tasks;
import jjk.entity.EffectEntity;
import jjk.technique.TechniqueAction;
import jjk.technique.TechniqueContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Helpers privados do pacote do Gojo (nada daqui é contrato). */
final class GojoUtil {
    private GojoUtil() {}

    static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

    /** Passo de voo de um projétil-efeito: false = parar (o efeito é descartado). */
    interface Flight { boolean step(Vec3 prev, Vec3 cur, int t); }

    static void log(String what, Throwable t) {
        JJKMod.LOGGER.error(JJKIds.LOG + "Gojo/" + what, t);
    }

    static void safe(String what, Runnable r) {
        try { r.run(); } catch (Throwable t) { log(what, t); }
    }

    /** Executa a ação de uma técnica sem deixar exceção vazar para o registro. */
    static boolean run(String what, TechniqueContext ctx, TechniqueAction a) {
        try { return a.run(ctx); } catch (Throwable t) { log(what, t); return false; }
    }

    static void later(ServerLevel level, int delay, String what, Runnable r) {
        Tasks.later(level, Math.max(1, delay), () -> safe(what, r));
    }

    static void repeat(ServerLevel level, int duration, String what, Tasks.TickTask task) {
        Tasks.repeat(level, duration, t -> {
            try { return task.tick(t); } catch (Throwable ex) { log(what, ex); return false; }
        });
    }

    static boolean isBoss(TechniqueContext ctx) { return ctx.player() == null; }

    static Vec3 dir(Vec3 from, Vec3 to) {
        Vec3 d = to.subtract(from);
        return d.lengthSqr() < 1.0E-6 ? UP : d.normalize();
    }

    static Vec3 center(Entity e) { return e.getBoundingBox().getCenter(); }

    static AABB box(Vec3 c, double r) {
        return new AABB(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r);
    }

    static boolean inCone(Vec3 origin, Vec3 look, Vec3 point, double range, double cosHalfAngle) {
        Vec3 d = point.subtract(origin);
        double len = d.length();
        if (len > range) return false;
        if (len < 1.0E-3) return true;
        return d.scale(1.0 / len).dot(look) >= cosHalfAngle;
    }

    static Vec3 right(Vec3 look) {
        Vec3 r = look.cross(UP);
        return r.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : r.normalize();
    }

    /** Posição aproximada da mão: side > 0 = direita, side < 0 = esquerda. */
    static Vec3 hand(LivingEntity c, Vec3 look, double side) {
        return c.getEyePosition().add(0.0, -0.35, 0.0).add(look.scale(0.7)).add(right(look).scale(side));
    }

    static float yaw(Vec3 d) { return (float) Math.toDegrees(Math.atan2(-d.x, d.z)); }

    static float pitch(Vec3 d) {
        double y = d.lengthSqr() < 1.0E-6 ? 0.0 : d.normalize().y;
        return (float) -Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, y))));
    }

    /** Seis Olhos descobertos: +25% de alcance de mira nas técnicas do Gojo. */
    static double range(TechniqueContext ctx, double base) {
        return JJKData.eyeMode(ctx.caster) == JJKIds.EYE_UNCOVERED ? base * 1.25 : base;
    }

    static double segDist(Vec3 a, Vec3 b, Vec3 p) {
        Vec3 ab = b.subtract(a);
        double len2 = ab.lengthSqr();
        if (len2 < 1.0E-6) return p.distanceTo(a);
        double k = Math.max(0.0, Math.min(1.0, p.subtract(a).dot(ab) / len2));
        return p.distanceTo(a.add(ab.scale(k)));
    }

    static List<EffectEntity> effects(ServerLevel level, Vec3 c, double r, int kind) {
        List<EffectEntity> out = new ArrayList<>();
        for (EffectEntity e : level.getEntitiesOfClass(EffectEntity.class, box(c, r), x -> x.kind() == kind)) {
            if (!e.isRemoved() && e.position().distanceTo(c) <= r) out.add(e);
        }
        return out;
    }

    /** Ponto de colisão com bloco no segmento, ou null se livre. */
    static Vec3 blockHit(ServerLevel level, LivingEntity caster, Vec3 from, Vec3 to) {
        BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return hit.getType() == HitResult.Type.MISS ? null : hit.getLocation();
    }

    /** FX.effect que nunca lança (null se falhar). */
    static EffectEntity fx(ServerLevel level, int kind, Vec3 pos, float yaw, float pitch, float scale, int life, LivingEntity owner) {
        try { return FX.effect(level, kind, pos, yaw, pitch, scale, life, owner); } catch (Throwable t) { log("fx", t); return null; }
    }

    static void discard(EffectEntity e) {
        if (e != null && !e.isRemoved()) e.discard();
    }

    /** Leva o efeito até a posição desejada no próximo tick (usa a velocity do contrato). */
    static void move(EffectEntity e, Vec3 desired) {
        if (e != null && !e.isRemoved()) e.velocity(desired.subtract(e.position()));
    }

    static void actionbar(LivingEntity e, String key) {
        if (e instanceof ServerPlayer sp) sp.sendSystemMessage(Component.translatable(key), true);
    }

    /**
     * Projétil visual (EffectEntity com velocity) + lógica por tick via onTick. Se o efeito não puder ser criado,
     * a mesma lógica roda numa Task com posições analíticas (a técnica nunca fica sem mecânica).
     */
    static EffectEntity projectile(ServerLevel level, LivingEntity owner, int kind, Vec3 start, Vec3 vel,
                                   float scale, int life, String what, Flight flight) {
        EffectEntity fx = fx(level, kind, start, yaw(vel), pitch(vel), scale, life, owner);
        if (fx != null) {
            final int[] tick = {0};
            final Vec3[] last = {start};
            final boolean[] done = {false};
            fx.velocity(vel);
            fx.onTick(e -> {
                if (done[0]) return;
                try {
                    Vec3 cur = e.position();
                    boolean go = flight.step(last[0], cur, tick[0]++);
                    last[0] = cur;
                    if (!go) { done[0] = true; e.discard(); }
                } catch (Throwable ex) {
                    done[0] = true;
                    log(what, ex);
                    e.discard();
                }
            });
        } else {
            repeat(level, life, what, t -> flight.step(start.add(vel.scale(t)), start.add(vel.scale(t + 1.0)), t));
        }
        return fx;
    }
}
