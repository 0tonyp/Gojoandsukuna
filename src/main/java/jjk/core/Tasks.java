package jjk.core;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import jjk.JJKIds;
import jjk.JJKMod;
import net.minecraft.server.level.ServerLevel;

/** Agendador simples de servidor (tick em JJKEvents). Não persiste entre reinícios. */
public final class Tasks {
    private Tasks() {}

    public interface TickTask {
        boolean tick(int t); // false = parar
    }

    private static final class Entry {
        final ServerLevel level;
        int delay;
        final int duration;
        final TickTask task;
        final Runnable once;
        int t;

        Entry(ServerLevel level, int delay, int duration, TickTask task, Runnable once) {
            this.level = level;
            this.delay = delay;
            this.duration = duration;
            this.task = task;
            this.once = once;
        }
    }

    private static final List<Entry> ACTIVE = new ArrayList<>();
    private static final List<Entry> PENDING = new ArrayList<>();

    public static void later(ServerLevel level, int delayTicks, Runnable r) {
        if (r == null) return;
        PENDING.add(new Entry(level, Math.max(0, delayTicks), 0, null, r));
    }

    public static void repeat(ServerLevel level, int durationTicks, TickTask task) {
        if (task == null || durationTicks <= 0) return;
        PENDING.add(new Entry(level, 0, durationTicks, task, null));
    }

    /** JJKEvents: um passo por tick de servidor. */
    static void tick() {
        if (!PENDING.isEmpty()) {
            ACTIVE.addAll(PENDING);
            PENDING.clear();
        }
        for (Iterator<Entry> it = ACTIVE.iterator(); it.hasNext(); ) {
            Entry e = it.next();
            boolean done;
            try {
                if (e.once != null) {
                    if (e.delay-- > 0) continue;
                    e.once.run();
                    done = true;
                } else {
                    boolean go = e.task.tick(e.t);
                    e.t++;
                    done = !go || e.t >= e.duration;
                }
            } catch (Throwable t) {
                JJKMod.LOGGER.error(JJKIds.LOG + "task falhou (removida)", t);
                done = true;
            }
            if (done) it.remove();
        }
    }

    static void clear() {
        ACTIVE.clear();
        PENDING.clear();
    }
}
