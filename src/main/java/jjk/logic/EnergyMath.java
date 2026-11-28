package jjk.logic;

/** Contas puras de energia amaldiçoada, custo e cooldown. Sem Minecraft. */
public final class EnergyMath {
    private EnergyMath() {}

    public static final float GOJO_MAX = 1000f;
    public static final float SUKUNA_BASE = 300f;
    public static final float SUKUNA_PER_FINGER = 60f;
    public static final float GOJO_REGEN = 1.2f;
    public static final float SUKUNA_REGEN_BASE = 0.4f;
    public static final float SUKUNA_REGEN_PER_FINGER = 0.05f;
    public static final float EXHAUSTED_MULT = 0.25f;
    public static final float SIX_EYES_COST_MULT = 0.6f;
    public static final float ZONE_COST_MULT = 0.7f;
    public static final float ZONE_COOLDOWN_MULT = 0.8f;
    public static final int FULL_CHARGE_TICKS = 40;
    public static final int MAX_FINGERS = 20;

    static int clampFingers(int fingers) {
        return fingers < 0 ? 0 : Math.min(fingers, MAX_FINGERS);
    }

    /** GOJO 1000; SUKUNA 300 + 60*dedos (20 → 1500); NONE/GENERAL 0. */
    public static float maxEnergy(CharacterType c, int fingers) {
        if (c == CharacterType.GOJO) return GOJO_MAX;
        if (c == CharacterType.SUKUNA) return SUKUNA_BASE + SUKUNA_PER_FINGER * clampFingers(fingers);
        return 0f;
    }

    /** GOJO 1.2; SUKUNA 0.4 + 0.05*dedos; exausto x0.25; NONE/GENERAL 0. */
    public static float regenPerTick(CharacterType c, int fingers, boolean exhausted) {
        float base;
        if (c == CharacterType.GOJO) base = GOJO_REGEN;
        else if (c == CharacterType.SUKUNA) base = SUKUNA_REGEN_BASE + SUKUNA_REGEN_PER_FINGER * clampFingers(fingers);
        else return 0f;
        return exhausted ? base * EXHAUSTED_MULT : base;
    }

    /** Seis Olhos x0.6, Zona x0.7 (acumulam), Despertar → 0. Nunca negativo. */
    public static float effectiveCost(TechniqueSpec s, boolean sixEyes, boolean zone, boolean awakened) {
        if (s == null || awakened) return 0f;
        float cost = Math.max(0f, s.cost());
        if (sixEyes) cost *= SIX_EYES_COST_MULT;
        if (zone) cost *= ZONE_COST_MULT;
        return cost;
    }

    /** cooldown da spec x multiplicador da config (negativo = 0), Zona x0.8, arredondado; mínimo 1 tick se a spec tem cooldown e o mult > 0. */
    public static int effectiveCooldown(TechniqueSpec s, float configMult, boolean zone) {
        if (s == null || s.cooldown() <= 0) return 0;
        float mult = Float.isNaN(configMult) ? 1f : Math.max(0f, configMult);
        if (mult == 0f) return 0;
        float cd = s.cooldown() * mult;
        if (zone) cd *= ZONE_COOLDOWN_MULT;
        return Math.max(1, Math.round(cd));
    }

    /** 0..1 (40 ticks = 1). */
    public static float charge(int heldTicks) {
        if (heldTicks <= 0) return 0f;
        if (heldTicks >= FULL_CHARGE_TICKS) return 1f;
        return heldTicks / (float) FULL_CHARGE_TICKS;
    }
}
