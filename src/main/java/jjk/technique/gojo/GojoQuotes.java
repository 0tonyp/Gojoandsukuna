package jjk.technique.gojo;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import jjk.core.FX;
import net.minecraft.world.entity.LivingEntity;

/** Falas do Gojo (chaves quote.jjk.gojo.*), com cooldown por caster para não spammar. */
final class GojoQuotes {
    private GojoQuotes() {}

    static final String PREFIX = "quote.jjk.gojo.";
    /** intervalo mínimo (ticks) entre falas opcionais do mesmo caster */
    private static final int GAP = 120;
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private static final String[] TAUNTS = {
            "strongest", "weak", "touch", "win", "boring", "try_harder", "too_slow", "fun", "dont_worry", "see_all"};

    /** Fala marcante: sempre dispara (e reinicia o cooldown). */
    static void say(LivingEntity e, String name) {
        try {
            if (LAST.size() > 256) LAST.clear();
            LAST.put(e.getUUID(), e.level().getGameTime());
            FX.quote(e, PREFIX + name);
        } catch (Throwable t) {
            GojoUtil.log("quote", t);
        }
    }

    /** Fala opcional: respeita o cooldown e a probabilidade. */
    static boolean maybe(LivingEntity e, String name, float chance) {
        try {
            long now = e.level().getGameTime();
            Long last = LAST.get(e.getUUID());
            if (last != null && now >= last && now - last < GAP) return false;
            if (e.getRandom().nextFloat() > chance) return false;
            say(e, name);
            return true;
        } catch (Throwable t) {
            GojoUtil.log("quote", t);
            return false;
        }
    }

    /** Escolhe uma das falas ao acaso. */
    static boolean pick(LivingEntity e, float chance, String... names) {
        if (names.length == 0) return false;
        return maybe(e, names[e.getRandom().nextInt(names.length)], chance);
    }

    /** Provocação aleatória. */
    static boolean taunt(LivingEntity e, float chance) {
        return pick(e, chance, TAUNTS);
    }
}
