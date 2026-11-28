package jjk.technique.sukuna;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import jjk.core.Combat;
import jjk.core.FX;
import jjk.core.JJKData;
import net.minecraft.world.entity.LivingEntity;

/** Personalidade do Sukuna: falas com variação e cooldown por caster. */
final class SukunaVoice {
    private SukunaVoice() {}

    private static final Map<UUID, Long> NEXT = new ConcurrentHashMap<>();
    private static final int COOLDOWN = 70;

    static final String[] SCORN = {
            "quote.jjk.sukuna.pathetic", "quote.jjk.sukuna.know_place", "quote.jjk.sukuna.slice_three",
            "quote.jjk.sukuna.bored", "quote.jjk.sukuna.weak", "quote.jjk.sukuna.insect",
            "quote.jjk.sukuna.is_that_all", "quote.jjk.sukuna.entertain", "quote.jjk.sukuna.kneel",
            "quote.jjk.sukuna.laugh"};
    static final String[] KILL = {
            "quote.jjk.sukuna.pathetic", "quote.jjk.sukuna.bored", "quote.jjk.sukuna.dont_die",
            "quote.jjk.sukuna.insect", "quote.jjk.sukuna.laugh", "quote.jjk.sukuna.weak"};

    /** Fala obrigatória (nome de técnica): sempre sai e reinicia o cooldown. */
    static void say(LivingEntity who, String key) {
        FX.quote(who, key);
        NEXT.put(who.getUUID(), who.level().getGameTime() + COOLDOWN);
    }

    /** Fala opcional: respeita o cooldown do caster e a chance; escolhe uma das chaves. */
    static void maybe(LivingEntity who, float chance, String... keys) {
        if (keys.length == 0) return;
        long now = who.level().getGameTime();
        Long next = NEXT.get(who.getUUID());
        if (next != null && now < next) return;
        if (who.getRandom().nextFloat() > chance) return;
        FX.quote(who, keys[who.getRandom().nextInt(keys.length)]);
        NEXT.put(who.getUUID(), now + COOLDOWN);
    }

    /** Dano via Combat.hurt + reação do Rei quando o alvo morre. */
    static boolean strike(LivingEntity caster, LivingEntity target, float amount, int flags) {
        boolean ok = Combat.hurt(caster, target, amount, flags);
        if (ok && !target.isAlive()) {
            if (target.getMaxHealth() >= 80f || JJKData.isJJK(target)) say(caster, "quote.jjk.sukuna.magnificent");
            else maybe(caster, 0.5f, KILL);
        }
        return ok;
    }
}
