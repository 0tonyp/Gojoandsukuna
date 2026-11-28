package jjk.entity;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.core.FX;
import jjk.core.Tasks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * A batalha de Shinjuku: Gojo x Sukuna, com cinemática de títulos e choque de domínios.
 * "O mais forte de hoje" vs "o mais forte da história".
 */
public final class Shinjuku {
    private Shinjuku() {}

    /** distância inicial entre os dois. */
    public static final double START_DISTANCE = 16.0;
    /** duração da cinemática antes dos domínios (5s). */
    public static final int INTRO_TICKS = 100;
    private static final double TITLE_RADIUS = 96.0;

    /** Invoca Gojo e Sukuna como rivais em volta de {@code center} e roda a cinemática. */
    public static void start(ServerLevel level, Vec3 center) {
        try {
            Vec3 gojoPos = ground(level, center.add(-START_DISTANCE / 2.0, 0, 0));
            Vec3 sukunaPos = ground(level, center.add(START_DISTANCE / 2.0, 0, 0));

            GojoBoss gojo = new GojoBoss(JJKEntities.GOJO, level);
            SukunaBoss sukuna = new SukunaBoss(JJKEntities.SUKUNA, level);
            place(gojo, gojoPos, sukunaPos);
            place(sukuna, sukunaPos, gojoPos);
            gojo.setRival(sukuna);
            sukuna.setRival(gojo);
            gojo.hold(INTRO_TICKS + 5);
            sukuna.hold(INTRO_TICKS + 5);
            level.addFreshEntity(gojo);
            level.addFreshEntity(sukuna);
            gojo.setTarget(sukuna);
            sukuna.setTarget(gojo);

            // ---- títulos de cinemática
            FX.title(level, center, TITLE_RADIUS, "title.jjk.shinjuku.today", "title.jjk.shinjuku.today.sub");
            FX.sound(level, center, "domain_void", 2.0f, 0.7f);
            FX.screenNear(level, center, TITLE_RADIUS, JJKIds.SFX_VIGNETTE, 0.8f, INTRO_TICKS);

            Tasks.later(level, 35, () -> safe(() -> {
                FX.title(level, center, TITLE_RADIUS, "title.jjk.shinjuku.vs", "title.jjk.shinjuku.vs.sub");
                FX.sound(level, center, "impact", 2.0f, 0.6f);
                FX.screenNear(level, center, TITLE_RADIUS, JJKIds.SFX_SHAKE, 0.4f, 8);
            }));
            Tasks.later(level, 65, () -> safe(() -> {
                FX.title(level, center, TITLE_RADIUS, "title.jjk.shinjuku.history", "title.jjk.shinjuku.history.sub");
                FX.sound(level, center, "domain_shrine", 2.0f, 0.7f);
            }));

            // ---- falas trocadas
            Tasks.later(level, 15, () -> safe(() -> { if (gojo.isAlive()) gojo.sayForce("rival1"); }));
            Tasks.later(level, 45, () -> safe(() -> { if (sukuna.isAlive()) sukuna.sayForce("rival1"); }));
            Tasks.later(level, 70, () -> safe(() -> { if (gojo.isAlive()) gojo.sayForce("rival2"); }));
            Tasks.later(level, 88, () -> safe(() -> { if (sukuna.isAlive()) sukuna.sayForce("rival2"); }));

            // ---- avançam um contra o outro (para os domínios se cobrirem) e abrem os domínios: CHOQUE
            Tasks.later(level, INTRO_TICKS - 8, () -> safe(() -> {
                if (!gojo.isAlive() || !sukuna.isAlive()) return;
                rush(level, gojo, ground(level, center.add(-4.5, 0, 0)), sukuna, "teleport", "infinity");
                rush(level, sukuna, ground(level, center.add(4.5, 0, 0)), gojo, "dash", "shrine_blood");
            }));
            Tasks.later(level, INTRO_TICKS, () -> safe(() -> {
                if (!gojo.isAlive() || !sukuna.isAlive()) return;
                gojo.setTarget(sukuna);
                sukuna.setTarget(gojo);
                FX.title(level, center, TITLE_RADIUS, "title.jjk.shinjuku.clash", "title.jjk.shinjuku.clash.sub");
                FX.sound(level, center, "domain_clash", 2.5f, 1.0f);
                FX.screenNear(level, center, TITLE_RADIUS, JJKIds.SFX_CLASH, 1.0f, 40);
                gojo.openDomain();
                sukuna.openDomain();
            }));
            Tasks.later(level, INTRO_TICKS + 40, () -> safe(() -> {
                if (gojo.isAlive()) gojo.sayForce("rival3");
            }));
            Tasks.later(level, INTRO_TICKS + 80, () -> safe(() -> {
                if (sukuna.isAlive()) sukuna.sayForce("rival3");
            }));
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro ao iniciar a batalha de Shinjuku", t);
        }
    }

    /** true se os dois estão marcados como rivais de duelo (batalha de Shinjuku). */
    public static boolean isRival(LivingEntity a, LivingEntity b) {
        if (!(a instanceof JJKBoss ba) || !(b instanceof JJKBoss bb)) return false;
        return ba.isRivalOf(bb) || bb.isRivalOf(ba);
    }

    // ------------------------------------------------------------------ helpers
    private static void safe(Runnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "erro na cinemática de Shinjuku", t);
        }
    }

    /** chão sólido mais próximo da altura pedida (heightmap se estiver a até 12 blocos; senão a própria altura). */
    private static Vec3 ground(ServerLevel level, Vec3 pos) {
        BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(pos));
        double y = Math.abs(top.getY() - pos.y) <= 12.0 ? top.getY() : pos.y;
        return new Vec3(pos.x, y, pos.z);
    }

    private static float yawTo(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * (180.0 / Math.PI)) - 90.0f;
    }

    private static void place(JJKBoss boss, Vec3 pos, Vec3 lookAt) {
        float yaw = yawTo(pos, lookAt);
        boss.setPos(pos.x, pos.y, pos.z);
        boss.setYRot(yaw);
        boss.setXRot(0.0f);
        boss.setYHeadRot(yaw);
        boss.setYBodyRot(yaw);
    }

    /** investida instantânea até {@code dest}, com rastro de partículas e som. */
    private static void rush(ServerLevel level, JJKBoss boss, Vec3 dest, JJKBoss other, String sound, String particle) {
        Vec3 from = boss.position().add(0, 1.0, 0);
        boss.teleportTo(dest.x, dest.y, dest.z);
        FX.line(level, particle, from, dest.add(0, 1.0, 0), 0.4);
        FX.sound(level, dest, sound, 1.5f, 1.0f);
        boss.face(other);
    }
}
