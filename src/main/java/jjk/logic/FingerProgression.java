package jjk.logic;

/** Progressão do Sukuna por dedos + regra pura de desbloqueio de técnicas. Sem Minecraft. */
public final class FingerProgression {
    private FingerProgression() {}

    public static final int MAX_FINGERS = 20;
    public static final float DAMAGE_PER_FINGER = 0.06f;

    private static int clamp(int fingers) {
        return fingers < 0 ? 0 : Math.min(fingers, MAX_FINGERS);
    }

    /**
     * Dono certo (técnica do próprio personagem ou GENERAL) + dedos suficientes.
     * unlockAll dispensa só o requisito de dedos — nunca libera técnica de outro personagem.
     * NONE/GENERAL como personagem → nada liberado.
     */
    public static boolean unlocked(TechniqueSpec s, CharacterType c, int fingers, boolean unlockAll) {
        if (s == null || c == null || c == CharacterType.NONE || c == CharacterType.GENERAL) return false;
        if (s.owner() != c && s.owner() != CharacterType.GENERAL) return false;
        if (unlockAll) return true;
        return clamp(fingers) >= s.fingers();
    }

    /** 1 + 0.06*dedos (20 dedos → 2.2). */
    public static float damageMultiplier(int fingers) {
        return 1f + DAMAGE_PER_FINGER * clamp(fingers);
    }

    /** 0 nada; 1 (1-4); 2 (5-9); 3 (10-14); 4 (15-19); 5 (20: olhos extras). */
    public static int marksStage(int fingers) {
        int f = clamp(fingers);
        if (f <= 0) return 0;
        if (f >= MAX_FINGERS) return 5;
        return 1 + f / 5;
    }

    /** Forma Verdadeira só com os 20 dedos. */
    public static boolean trueForm(int fingers) {
        return fingers >= MAX_FINGERS;
    }
}
