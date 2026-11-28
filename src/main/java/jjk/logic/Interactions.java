package jjk.logic;

/** Regras puras de interação entre técnicas (Infinito, Amplificação, Domínio Simples, Black Flash). Sem Minecraft. */
public final class Interactions {
    private Interactions() {}

    public static final float BLACK_FLASH_CRIT = 0.12f;
    public static final float BLACK_FLASH_CRIT_ZONE = 0.40f;
    public static final float BLACK_FLASH_ZONE_NO_CRIT = 0.08f;
    public static final float BLACK_FLASH_MULTIPLIER = 2.5f;

    /** Infinito do alvo bloqueia, salvo atacante com Amplificação de Domínio ou golpe que ignora o Infinito (Corte do Mundo). */
    public static boolean infinityBlocks(boolean targetInfinity, boolean attackerAmplification, boolean ignoresInfinity) {
        return targetInfinity && !attackerAmplification && !ignoresInfinity;
    }

    /** Acerto garantido de domínio entra, salvo alvo com Domínio Simples (a não ser que o golpe o ignore). */
    public static boolean sureHitLands(boolean targetSimpleDomain, boolean ignoresSimpleDomain) {
        return !targetSimpleDomain || ignoresSimpleDomain;
    }

    /** Amplificação de Domínio do alvo neutraliza técnicas inatas (não neutraliza golpes físicos). */
    public static boolean techniqueNeutralized(boolean targetAmplification, boolean isInnateTechnique) {
        return targetAmplification && isInnateTechnique;
    }

    /** crítico 0.12; crítico em Zona 0.40; sem crítico 0 (em Zona sem crítico 0.08). */
    public static float blackFlashChance(boolean critical, boolean inZone) {
        if (critical) return inZone ? BLACK_FLASH_CRIT_ZONE : BLACK_FLASH_CRIT;
        return inZone ? BLACK_FLASH_ZONE_NO_CRIT : 0f;
    }

    /** 2.5 */
    public static float blackFlashMultiplier() {
        return BLACK_FLASH_MULTIPLIER;
    }

    /** O Azul puxa a flecha de Fuga (desvia o projétil para o ponto de atração). */
    public static boolean bluePullsFuga() {
        return true;
    }

    /** O Vermelho repele os cortes de Desmantelar. */
    public static boolean redDeflectsDismantle() {
        return true;
    }
}
