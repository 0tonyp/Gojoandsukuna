package jjk.logic;

/** Choque de domínios: quem tem mais energia x refinamento vence. Sem Minecraft. */
public final class DomainClash {
    private DomainClash() {}

    /** Diferença relativa abaixo da qual o choque é empate (os dois domínios quebram). */
    public static final float TIE_MARGIN = 0.02f;

    /** refinamento: Gojo 1.0 + Seis Olhos; Sukuna 0.5 + dedos*0.03 */
    public record Side(float energy, float refinement) {}

    /** energy * (0.5 + refinement); nunca negativo. */
    public static float score(Side s) {
        if (s == null) return 0f;
        float energy = Math.max(0f, s.energy());
        float refinement = Math.max(0f, s.refinement());
        return energy * (0.5f + refinement);
    }

    /** -1 = a vence, 1 = b vence, 0 = empate (os dois quebram). */
    public static int resolve(Side a, Side b) {
        float sa = score(a);
        float sb = score(b);
        float top = Math.max(sa, sb);
        if (top <= 0f) return 0;
        if (Math.abs(sa - sb) <= top * TIE_MARGIN) return 0;
        return sa > sb ? -1 : 1;
    }

    /** Energia drenada de cada lado por segundo de choque: 20 + raio*2. */
    public static float drainPerSecond(float radius) {
        return 20f + Math.max(0f, radius) * 2f;
    }
}
