package jjk.core;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.logic.BlockQueueLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Destruição de blocos distribuída por tick (JJKConfig.blocksPerTick). NUNCA quebra bloco com BlockEntity,
 * indestrutível (destroySpeed &lt; 0) ou acima de maxHardness. Respeita JJKConfig.blockDestruction.
 */
public final class BlockBreaker {
    private BlockBreaker() {}

    private static final double MAX_RADIUS = 32.0;
    private static final int MAX_QUEUE = 200_000;

    /** Item da fila; igualdade só por mundo + posição (FIFO sem duplicatas). */
    private static final class Job {
        final ServerLevel level;
        final BlockPos pos;
        final float maxHardness;
        final boolean drop;

        Job(ServerLevel level, BlockPos pos, float maxHardness, boolean drop) {
            this.level = level;
            this.pos = pos;
            this.maxHardness = maxHardness;
            this.drop = drop;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Job j && j.level == level && j.pos.equals(pos);
        }

        @Override
        public int hashCode() {
            return pos.hashCode() * 31 + System.identityHashCode(level);
        }
    }

    private static final class Temp {
        final ServerLevel level;
        final BlockPos pos;
        final BlockState original;
        long restoreAt;

        Temp(ServerLevel level, BlockPos pos, BlockState original, long restoreAt) {
            this.level = level;
            this.pos = pos;
            this.original = original;
            this.restoreAt = restoreAt;
        }
    }

    private static BlockQueueLogic<Job> queue = new BlockQueueLogic<>(JJKConfig.blocksPerTick);
    private static int queueBudget = JJKConfig.blocksPerTick;
    private static final List<Temp> TEMPS = new ArrayList<>();
    private static long tick;
    private static int fxCounter;

    public static boolean enabled() {
        return JJKConfig.blockDestruction;
    }

    private static boolean breakable(ServerLevel level, BlockPos pos, BlockState st, float maxHardness) {
        if (st.isAir()) return false;
        if (st.hasBlockEntity()) return false;
        if (st.getBlock() instanceof LiquidBlock) return false;
        float h = st.getDestroySpeed(level, pos);
        return h >= 0f && h <= maxHardness;
    }

    public static void queue(ServerLevel level, BlockPos pos, float maxHardness, boolean drop) {
        if (!enabled() || level == null || pos == null) return;
        try {
            if (level.isOutsideBuildHeight(pos)) return;
            if (!level.isLoaded(pos)) return;
            if (queue.size() >= MAX_QUEUE) return;
            BlockState st = level.getBlockState(pos);
            if (!breakable(level, pos, st, maxHardness)) return;
            queue.enqueue(new Job(level, pos.immutable(), maxHardness, drop));
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "BlockBreaker.queue", t);
        }
    }

    public static void sphere(ServerLevel level, Vec3 center, double radius, float maxHardness, boolean drop) {
        if (!enabled() || level == null || center == null || radius <= 0) return;
        double r = Math.min(MAX_RADIUS, radius);
        double r2 = r * r;
        int minX = (int) Math.floor(center.x - r), maxX = (int) Math.floor(center.x + r);
        int minY = (int) Math.floor(center.y - r), maxY = (int) Math.floor(center.y + r);
        int minZ = (int) Math.floor(center.z - r), maxZ = (int) Math.floor(center.z + r);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = maxY; y >= minY; y--) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    double dx = x + 0.5 - center.x, dy = y + 0.5 - center.y, dz = z + 0.5 - center.z;
                    if (dx * dx + dy * dy + dz * dz > r2) continue;
                    m.set(x, y, z);
                    queue(level, m, maxHardness, drop);
                }
            }
        }
    }

    public static void line(ServerLevel level, Vec3 from, Vec3 to, double radius, float maxHardness, boolean drop) {
        if (!enabled() || level == null || from == null || to == null) return;
        double r = Math.max(0.5, Math.min(MAX_RADIUS, radius));
        Vec3 d = to.subtract(from);
        double len = Math.min(256.0, d.length());
        if (len < 1.0E-4) {
            sphere(level, from, r, maxHardness, drop);
            return;
        }
        Vec3 dir = d.normalize();
        double step = Math.max(0.5, r * 0.6);
        for (double s = 0; s <= len; s += step) {
            sphere(level, from.add(dir.scale(s)), r, maxHardness, drop);
        }
        sphere(level, from.add(dir.scale(len)), r, maxHardness, drop);
    }

    public static void temp(ServerLevel level, BlockPos pos, BlockState replacement, int restoreAfterTicks) {
        if (!enabled() || level == null || pos == null || replacement == null) return;
        try {
            if (level.isOutsideBuildHeight(pos) || !level.isLoaded(pos)) return;
            BlockPos p = pos.immutable();
            long at = tick + Math.max(1, restoreAfterTicks);
            for (Temp t : TEMPS) {
                if (t.level == level && t.pos.equals(p)) { // já temporário: mantém o original, só renova
                    t.restoreAt = Math.max(t.restoreAt, at);
                    level.setBlock(p, replacement, 3);
                    return;
                }
            }
            BlockState original = level.getBlockState(p);
            if (original.hasBlockEntity()) return;
            if (!original.isAir() && original.getDestroySpeed(level, p) < 0f) return;
            if (original == replacement) return;
            TEMPS.add(new Temp(level, p, original, at));
            level.setBlock(p, replacement, 3);
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "BlockBreaker.temp", t);
        }
    }

    /** JJKEvents: processa a fila (JJKConfig.blocksPerTick por tick) e restaura temporários vencidos. */
    static void tick() {
        tick++;
        if (queueBudget != JJKConfig.blocksPerTick) { // config mudou: recria a fila preservando a ordem
            BlockQueueLogic<Job> old = queue;
            queueBudget = JJKConfig.blocksPerTick;
            queue = new BlockQueueLogic<>(queueBudget);
            int guard = 0;
            while (old.size() > 0 && guard++ < 1_000_000) {
                List<Job> part = old.drain();
                if (part.isEmpty()) break;
                for (Job j : part) queue.enqueue(j);
            }
        }
        if (queue.size() > 0) {
            List<Job> jobs = queue.drain();
            if (enabled()) {
                for (Job j : jobs) {
                    try {
                        breakNow(j);
                    } catch (Throwable t) {
                        JJKMod.LOGGER.error(JJKIds.LOG + "falha ao quebrar bloco " + j.pos, t);
                    }
                }
            }
        }
        if (!TEMPS.isEmpty()) {
            for (Iterator<Temp> it = TEMPS.iterator(); it.hasNext(); ) {
                Temp t = it.next();
                if (tick < t.restoreAt) continue;
                it.remove();
                restore(t);
            }
        }
    }

    private static void breakNow(Job j) {
        if (!j.level.isLoaded(j.pos)) return;
        BlockState st = j.level.getBlockState(j.pos);
        if (!breakable(j.level, j.pos, st, j.maxHardness)) return;
        for (Temp t : TEMPS) {
            if (t.level == j.level && t.pos.equals(j.pos)) return; // não destrói bloco temporário (seria restaurado)
        }
        if (j.drop) {
            j.level.destroyBlock(j.pos, true);
        } else {
            j.level.setBlock(j.pos, Blocks.AIR.defaultBlockState(), 3);
            if ((fxCounter++ & 3) == 0) j.level.levelEvent(2001, j.pos, Block.getId(st)); // partícula+som de quebra, 1 a cada 4
        }
    }

    private static void restore(Temp t) {
        try {
            t.level.setBlock(t.pos, t.original, 3);
        } catch (Throwable ex) {
            JJKMod.LOGGER.error(JJKIds.LOG + "falha ao restaurar bloco temporário " + t.pos, ex);
        }
    }

    /** SERVER_STOPPING: devolve todos os blocos temporários antes de salvar o mundo. */
    static void restoreAll() {
        List<Temp> all = new ArrayList<>(TEMPS);
        TEMPS.clear();
        for (Temp t : all) restore(t);
        queue = new BlockQueueLogic<>(JJKConfig.blocksPerTick);
        queueBudget = JJKConfig.blocksPerTick;
    }
}
