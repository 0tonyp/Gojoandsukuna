package jjk.technique.gojo;

/**
 * Ponto de entrada do agente B: registra as 26 técnicas de dono GOJO da tabela {@link jjk.logic.Specs}.
 * Passivas/utilidade (6) + Azul (7) + Vermelho (4) + Roxo (4) + Mobilidade (3) + Domínio (2) = 26.
 */
public final class GojoTechniques {
    private GojoTechniques() {}

    public static void register() {
        GojoUtil.safe("register.passives", GojoPassives::register); // infinity, six_eyes, auto_infinity, infinity_counter, teaching_time, awakening
        GojoUtil.safe("register.blue", GojoBlue::register);         // blue, blue_charged, blue_self, blue_chain, blue_fist, blue_orbital, sky_fall
        GojoUtil.safe("register.red", GojoRed::register);           // red, red_charged, red_point_blank, red_long_range
        GojoUtil.safe("register.purple", GojoPurple::register);     // purple, purple_200, purple_instant, purple_rain
        GojoUtil.safe("register.mobility", GojoMobility::register); // blink, return_mark, levitation
        GojoUtil.safe("register.domain", GojoDomain::register);     // unlimited_void, void_02
    }
}
