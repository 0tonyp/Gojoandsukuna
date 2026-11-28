package jjk.technique.general;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntPredicate;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.core.BlockBreaker;
import jjk.core.Combat;
import jjk.core.Tasks;
import jjk.entity.EffectEntity;
import jjk.technique.TechniqueAction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Helpers compartilhados pelas técnicas do agente C (Sukuna + gerais). */
public final class TechUtil {
    private TechUtil() {}

    // ------------------------------------------------------------------ vetores
    public static float yaw(Vec3 d) { return (float) Math.toDegrees(Math.atan2(-d.x, d.z)); }

    public static float pitch(Vec3 d) {
        double h = Math.sqrt(d.x * d.x + d.z * d.z);
        return (float) -Math.toDegrees(Math.atan2(d.y, h));
    }

    public static Vec3 center(Entity e) { return e.position().add(0, e.getBbHeight() * 0.5, 0); }

    /** Direção horizontal normalizada (cai para +X se o vetor for vertical). */
    public static Vec3 flat(Vec3 d) {
        Vec3 f = new Vec3(d.x, 0, d.z);
        return f.lengthSqr() < 1.0e-6 ? new Vec3(1, 0, 0) : f.normalize();
    }

    /** Gira em torno do eixo Y (graus). */
    public static Vec3 rotY(Vec3 d, double degrees) {
        double a = Math.toRadians(degrees);
        double c = Math.cos(a), s = Math.sin(a);
        return new Vec3(d.x * c - d.z * s, d.y, d.x * s + d.z * c);
    }

    /** Vetor "direita" horizontal de quem olha em {@code look}. */
    public static Vec3 right(Vec3 look) {
        Vec3 r = new Vec3(-look.z, 0, look.x);
        return r.lengthSqr() < 1.0e-6 ? new Vec3(1, 0, 0) : r.normalize();
    }

    public static double distToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double len2 = ab.lengthSqr();
        if (len2 < 1.0e-8) return p.distanceTo(a);
        double t = p.subtract(a).dot(ab) / len2;
        t = Math.max(0, Math.min(1, t));
        return p.distanceTo(a.add(ab.scale(t)));
    }

    public static double distToSegmentXZ(Vec3 p, Vec3 a, Vec3 b) {
        return distToSegment(new Vec3(p.x, 0, p.z), new Vec3(a.x, 0, a.z), new Vec3(b.x, 0, b.z));
    }

    // ------------------------------------------------------------------ entidades
    /** Vivos, != caster, Combat.canTarget, dentro da esfera. */
    public static List<LivingEntity> near(ServerLevel level, LivingEntity caster, Vec3 c, double r) {
        List<LivingEntity> out = new ArrayList<>();
        AABB box = new AABB(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r).inflate(1.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (e == caster || !e.isAlive()) continue;
            double reach = r + e.getBbWidth() * 0.5;
            if (center(e).distanceToSqr(c) > reach * reach) continue;
            if (caster != null && !Combat.canTarget(caster, e)) continue;
            out.add(e);
        }
        return out;
    }

    /** Todos os vivos na esfera (sem filtro de alvo) — para efeitos neutros (Glowing, contagem). */
    public static List<LivingEntity> allNear(ServerLevel level, LivingEntity except, Vec3 c, double r) {
        List<LivingEntity> out = new ArrayList<>();
        AABB box = new AABB(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (e == except || !e.isAlive()) continue;
            if (e.position().distanceToSqr(c) > r * r) continue;
            out.add(e);
        }
        return out;
    }

    public static void launch(Entity e, Vec3 velocity) {
        e.setDeltaMovement(velocity);
        e.hurtMarked = true;
    }

    public static void effect(LivingEntity e, Holder<MobEffect> effect, int ticks, int amplifier) {
        e.addEffect(new MobEffectInstance(effect, ticks, amplifier, true, false, true));
    }

    /** Remove todos os efeitos negativos; devolve quantos removeu. */
    public static int removeHarmful(LivingEntity e) {
        List<Holder<MobEffect>> rm = new ArrayList<>();
        for (MobEffectInstance i : e.getActiveEffects()) {
            if (i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) rm.add(i.getEffect());
        }
        for (Holder<MobEffect> h : rm) e.removeEffect(h);
        return rm.size();
    }

    public static void actionbar(LivingEntity e, Component msg) {
        if (e instanceof ServerPlayer p) p.displayClientMessage(msg, true);
    }

    // ------------------------------------------------------------------ blocos
    public static boolean solid(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        return !s.isAir() && !s.getCollisionShape(level, pos).isEmpty();
    }

    /** Bloco não-ar com dureza 0..max (indestrutível = -1 nunca passa). */
    public static boolean fragile(ServerLevel level, BlockPos pos, float maxHardness) {
        BlockState s = level.getBlockState(pos);
        if (s.isAir() || !s.getFluidState().isEmpty()) return false;
        float h = s.getDestroySpeed(level, pos);
        return h >= 0f && h <= maxHardness;
    }

    /** Fogo temporário no primeiro espaço de ar com chão sólido perto de {@code around}. */
    public static boolean fireAt(ServerLevel level, Vec3 around, int ticks) {
        BlockPos p = BlockPos.containing(around.x, around.y + 3, around.z);
        for (int i = 0; i < 9; i++) {
            if (level.getBlockState(p).isAir() && solid(level, p.below())) {
                BlockBreaker.temp(level, p, Blocks.FIRE.defaultBlockState(), ticks);
                return true;
            }
            p = p.below();
        }
        return false;
    }

    // ------------------------------------------------------------------ tarefas seguras
    /** Tasks.repeat com contador próprio (0,1,2...) e try/catch. */
    public static void repeat(ServerLevel level, int duration, String what, IntPredicate body) {
        final int[] n = {0};
        Tasks.repeat(level, duration, t -> {
            try {
                return body.test(n[0]++);
            } catch (Throwable ex) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro na tarefa " + what, ex);
                return false;
            }
        });
    }

    public static void later(ServerLevel level, int delay, String what, Runnable r) {
        Tasks.later(level, delay, () -> {
            try {
                r.run();
            } catch (Throwable ex) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro na tarefa " + what, ex);
            }
        });
    }

    public static void onTick(EffectEntity fx, String what, Consumer<EffectEntity> cb) {
        if (fx == null) return;
        fx.onTick(e -> {
            try {
                cb.accept(e);
            } catch (Throwable ex) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro no efeito " + what, ex);
                e.discard();
            }
        });
    }

    /** Envolve a ação: exceção vira log + false (não gasta). */
    public static TechniqueAction guard(String id, TechniqueAction a) {
        return ctx -> {
            try {
                return a.run(ctx);
            } catch (Throwable ex) {
                JJKMod.LOGGER.error(JJKIds.LOG + "erro na técnica " + id, ex);
                return false;
            }
        };
    }

    public static void log(String what, Throwable ex) {
        JJKMod.LOGGER.error(JJKIds.LOG + "erro em " + what, ex);
    }
}
