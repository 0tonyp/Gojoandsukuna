package jjk.entity.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.util.RandomSource;

/** Seleção de ataque por pesos. O boss monta a lista conforme distância/fase/estado e sorteia entre os que estão prontos. */
public final class AttackPicker {

    /**
     * @param id           id da técnica em {@code Specs}
     * @param weight       peso no sorteio
     * @param big          ataque grande: é telegrafado (boss para ~15 ticks com animação antes)
     * @param anim         {@code JJKIds.ANIM_*} tocada no telégrafo/canal (0 = a própria técnica anima)
     * @param channelTicks &gt; 0 = técnica de canal mantida por esse tempo
     * @param chargeBase   != null = técnica carregada: usa {@code TechniqueRegistry.use(boss, chargeBase, 40, CHARGED)}
     * @param domain       expansão de domínio (enche o medidor antes)
     */
    public record Attack(String id, int weight, boolean big, int anim, int channelTicks, String chargeBase, boolean domain) {
        public boolean telegraph() { return big || domain || chargeBase != null; }
    }

    private final List<Attack> options = new ArrayList<>();

    /** Técnica rápida, sem telégrafo. */
    public AttackPicker quick(String id, int weight) {
        options.add(new Attack(id, weight, false, 0, 0, null, false));
        return this;
    }

    /** Técnica grande, telegrafada. */
    public AttackPicker big(String id, int weight, int anim) {
        options.add(new Attack(id, weight, true, anim, 0, null, false));
        return this;
    }

    /** Técnica carregada (CHARGE) — telegrafada com tempo maior. {@code base} é a técnica-base da variante CHARGED. */
    public AttackPicker charged(String id, String base, int weight, int anim) {
        options.add(new Attack(id, weight, true, anim, 0, base, false));
        return this;
    }

    /** Técnica de canal mantida por {@code ticks}. */
    public AttackPicker channel(String id, int weight, int ticks, int anim) {
        options.add(new Attack(id, weight, false, anim, Math.max(1, ticks), null, false));
        return this;
    }

    /** Expansão de domínio. */
    public AttackPicker domain(String id, int weight, int anim) {
        options.add(new Attack(id, weight, true, anim, 0, null, true));
        return this;
    }

    public boolean isEmpty() { return options.isEmpty(); }

    /** Sorteia por peso entre as técnicas prontas (sem cooldown). null se nenhuma estiver pronta. */
    public Attack pick(RandomSource rng, Predicate<String> ready) {
        int total = 0;
        List<Attack> usable = new ArrayList<>();
        for (Attack a : options) {
            if (a.weight() <= 0 || !ready.test(a.id())) continue;
            usable.add(a);
            total += a.weight();
        }
        if (usable.isEmpty() || total <= 0) return null;
        int roll = rng.nextInt(total);
        for (Attack a : usable) {
            roll -= a.weight();
            if (roll < 0) return a;
        }
        return usable.get(usable.size() - 1);
    }
}
