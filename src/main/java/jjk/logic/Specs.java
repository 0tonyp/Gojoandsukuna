package jjk.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** GERADO por tools/gen_specs.py — NÃO editar à mão. Tabela de TODAS as técnicas (60). */
public final class Specs {
    private Specs() {}

    public static final String REINFORCEMENT = "reinforcement";
    public static final String BLACK_FLASH = "black_flash";
    public static final String REVERSE_TECHNIQUE = "reverse_technique";
    public static final String AUTO_REVERSE = "auto_reverse";
    public static final String SIMPLE_DOMAIN = "simple_domain";
    public static final String DOMAIN_AMPLIFICATION = "domain_amplification";
    public static final String VEIL = "veil";
    public static final String DASH = "dash";
    public static final String CURSED_LEAP = "cursed_leap";
    public static final String SENSE_ENERGY = "sense_energy";
    public static final String INFINITY = "infinity";
    public static final String SIX_EYES = "six_eyes";
    public static final String AUTO_INFINITY = "auto_infinity";
    public static final String BLUE = "blue";
    public static final String BLUE_CHARGED = "blue_charged";
    public static final String BLUE_SELF = "blue_self";
    public static final String BLUE_CHAIN = "blue_chain";
    public static final String BLUE_FIST = "blue_fist";
    public static final String BLUE_ORBITAL = "blue_orbital";
    public static final String RED = "red";
    public static final String RED_CHARGED = "red_charged";
    public static final String RED_POINT_BLANK = "red_point_blank";
    public static final String RED_LONG_RANGE = "red_long_range";
    public static final String PURPLE = "purple";
    public static final String PURPLE_200 = "purple_200";
    public static final String PURPLE_INSTANT = "purple_instant";
    public static final String PURPLE_RAIN = "purple_rain";
    public static final String BLINK = "blink";
    public static final String RETURN_MARK = "return_mark";
    public static final String LEVITATION = "levitation";
    public static final String SKY_FALL = "sky_fall";
    public static final String INFINITY_COUNTER = "infinity_counter";
    public static final String UNLIMITED_VOID = "unlimited_void";
    public static final String VOID_02 = "void_02";
    public static final String TEACHING_TIME = "teaching_time";
    public static final String AWAKENING = "awakening";
    public static final String KING_AURA = "king_aura";
    public static final String SUPERIOR_REGEN = "superior_regen";
    public static final String FINGER_HUNGER = "finger_hunger";
    public static final String DISMANTLE = "dismantle";
    public static final String DISMANTLE_FAN = "dismantle_fan";
    public static final String DISMANTLE_BARRAGE = "dismantle_barrage";
    public static final String DISMANTLE_GRID = "dismantle_grid";
    public static final String TERRAIN_CUT = "terrain_cut";
    public static final String CLEAVE = "cleave";
    public static final String CLEAVE_CHARGED = "cleave_charged";
    public static final String SPIDER_WEB = "spider_web";
    public static final String FUGA = "fuga";
    public static final String FUGA_SCATTER = "fuga_scatter";
    public static final String FIRE_BLADE = "fire_blade";
    public static final String SUPERIOR_REVERSE = "superior_reverse";
    public static final String TOTAL_REGEN = "total_regen";
    public static final String MALEVOLENT_SHRINE = "malevolent_shrine";
    public static final String SHRINE_FUGA = "shrine_fuga";
    public static final String TRUE_FORM = "true_form";
    public static final String FOUR_ARM_COMBO = "four_arm_combo";
    public static final String WORLD_SLASH = "world_slash";
    public static final String KING_LEAP = "king_leap";
    public static final String GRAB_THROW = "grab_throw";
    public static final String ROAR = "roar";

    public static final List<TechniqueSpec> ALL = List.of(
        new TechniqueSpec("reinforcement", CharacterType.GENERAL, 0, 8f, 20, TechniqueKind.TOGGLE, "reinforce", "energy"),
        new TechniqueSpec("black_flash", CharacterType.GENERAL, 0, 0f, 0, TechniqueKind.PASSIVE, "black_flash", "black_flash"),
        new TechniqueSpec("reverse_technique", CharacterType.GENERAL, 0, 60f, 20, TechniqueKind.CHANNEL, "heal", "heal"),
        new TechniqueSpec("auto_reverse", CharacterType.GENERAL, 0, 100f, 2400, TechniqueKind.PASSIVE, "heal", "heal"),
        new TechniqueSpec("simple_domain", CharacterType.GENERAL, 0, 15f, 100, TechniqueKind.TOGGLE, "simple_domain", "simple_domain"),
        new TechniqueSpec("domain_amplification", CharacterType.GENERAL, 0, 12f, 60, TechniqueKind.TOGGLE, "amplification", "amplification"),
        new TechniqueSpec("veil", CharacterType.GENERAL, 0, 60f, 600, TechniqueKind.INSTANT, "veil", "veil"),
        new TechniqueSpec("dash", CharacterType.GENERAL, 0, 10f, 30, TechniqueKind.INSTANT, "dash", "energy"),
        new TechniqueSpec("cursed_leap", CharacterType.GENERAL, 0, 15f, 60, TechniqueKind.INSTANT, "leap", "impact"),
        new TechniqueSpec("sense_energy", CharacterType.GENERAL, 0, 5f, 100, TechniqueKind.INSTANT, "sense", "sense"),
        new TechniqueSpec("infinity", CharacterType.GOJO, 0, 4f, 10, TechniqueKind.TOGGLE, "infinity_on", "infinity"),
        new TechniqueSpec("six_eyes", CharacterType.GOJO, 0, 0f, 0, TechniqueKind.PASSIVE, "sense", "sense"),
        new TechniqueSpec("auto_infinity", CharacterType.GOJO, 0, 30f, 40, TechniqueKind.PASSIVE, "infinity_block", "infinity"),
        new TechniqueSpec("blue", CharacterType.GOJO, 0, 40f, 80, TechniqueKind.INSTANT, "blue", "blue"),
        new TechniqueSpec("blue_charged", CharacterType.GOJO, 0, 90f, 160, TechniqueKind.CHARGE, "blue_charge", "blue"),
        new TechniqueSpec("blue_self", CharacterType.GOJO, 0, 20f, 40, TechniqueKind.INSTANT, "blue", "blue"),
        new TechniqueSpec("blue_chain", CharacterType.GOJO, 0, 70f, 200, TechniqueKind.INSTANT, "blue", "blue"),
        new TechniqueSpec("blue_fist", CharacterType.GOJO, 0, 30f, 60, TechniqueKind.INSTANT, "punch", "blue"),
        new TechniqueSpec("blue_orbital", CharacterType.GOJO, 0, 60f, 300, TechniqueKind.INSTANT, "blue_charge", "blue"),
        new TechniqueSpec("red", CharacterType.GOJO, 0, 60f, 100, TechniqueKind.INSTANT, "red", "red"),
        new TechniqueSpec("red_charged", CharacterType.GOJO, 0, 130f, 240, TechniqueKind.CHARGE, "red_charge", "red"),
        new TechniqueSpec("red_point_blank", CharacterType.GOJO, 0, 50f, 120, TechniqueKind.INSTANT, "red", "red"),
        new TechniqueSpec("red_long_range", CharacterType.GOJO, 0, 70f, 140, TechniqueKind.INSTANT, "red", "red"),
        new TechniqueSpec("purple", CharacterType.GOJO, 0, 300f, 600, TechniqueKind.CHARGE, "purple_charge", "purple"),
        new TechniqueSpec("purple_200", CharacterType.GOJO, 0, 1000f, 2400, TechniqueKind.CHARGE, "purple_charge", "purple"),
        new TechniqueSpec("purple_instant", CharacterType.GOJO, 0, 150f, 300, TechniqueKind.INSTANT, "purple_fire", "purple"),
        new TechniqueSpec("purple_rain", CharacterType.GOJO, 0, 400f, 1200, TechniqueKind.INSTANT, "purple_fire", "purple"),
        new TechniqueSpec("blink", CharacterType.GOJO, 0, 15f, 20, TechniqueKind.INSTANT, "teleport", "infinity"),
        new TechniqueSpec("return_mark", CharacterType.GOJO, 0, 25f, 100, TechniqueKind.INSTANT, "teleport", "infinity"),
        new TechniqueSpec("levitation", CharacterType.GOJO, 0, 6f, 20, TechniqueKind.TOGGLE, "infinity_on", "infinity"),
        new TechniqueSpec("sky_fall", CharacterType.GOJO, 0, 50f, 160, TechniqueKind.INSTANT, "impact", "blue"),
        new TechniqueSpec("infinity_counter", CharacterType.GOJO, 0, 40f, 120, TechniqueKind.INSTANT, "infinity_block", "infinity"),
        new TechniqueSpec("unlimited_void", CharacterType.GOJO, 0, 400f, 3600, TechniqueKind.INSTANT, "domain_void", "void_star"),
        new TechniqueSpec("void_02", CharacterType.GOJO, 0, 200f, 1200, TechniqueKind.INSTANT, "domain_void", "void_star"),
        new TechniqueSpec("teaching_time", CharacterType.GOJO, 0, 80f, 900, TechniqueKind.INSTANT, "awaken", "energy"),
        new TechniqueSpec("awakening", CharacterType.GOJO, 0, 0f, 6000, TechniqueKind.INSTANT, "awaken", "awaken"),
        new TechniqueSpec("king_aura", CharacterType.SUKUNA, 1, 0f, 0, TechniqueKind.PASSIVE, "roar", "shrine_blood"),
        new TechniqueSpec("superior_regen", CharacterType.SUKUNA, 1, 0f, 0, TechniqueKind.PASSIVE, "heal", "heal"),
        new TechniqueSpec("finger_hunger", CharacterType.SUKUNA, 1, 0f, 0, TechniqueKind.PASSIVE, "finger_eat", "shrine_blood"),
        new TechniqueSpec("dismantle", CharacterType.SUKUNA, 1, 20f, 20, TechniqueKind.INSTANT, "slash", "slash"),
        new TechniqueSpec("dismantle_fan", CharacterType.SUKUNA, 2, 45f, 80, TechniqueKind.INSTANT, "slash", "slash"),
        new TechniqueSpec("dismantle_barrage", CharacterType.SUKUNA, 4, 90f, 100, TechniqueKind.CHANNEL, "slash", "slash"),
        new TechniqueSpec("dismantle_grid", CharacterType.SUKUNA, 8, 90f, 200, TechniqueKind.INSTANT, "slash_heavy", "slash"),
        new TechniqueSpec("terrain_cut", CharacterType.SUKUNA, 12, 120f, 300, TechniqueKind.INSTANT, "slash_heavy", "slash"),
        new TechniqueSpec("cleave", CharacterType.SUKUNA, 3, 35f, 60, TechniqueKind.INSTANT, "cleave", "slash"),
        new TechniqueSpec("cleave_charged", CharacterType.SUKUNA, 7, 80f, 160, TechniqueKind.CHARGE, "cleave", "slash"),
        new TechniqueSpec("spider_web", CharacterType.SUKUNA, 9, 100f, 240, TechniqueKind.INSTANT, "cleave", "impact"),
        new TechniqueSpec("fuga", CharacterType.SUKUNA, 10, 250f, 600, TechniqueKind.CHARGE, "fuga_charge", "fuga_flame"),
        new TechniqueSpec("fuga_scatter", CharacterType.SUKUNA, 14, 300f, 800, TechniqueKind.INSTANT, "fuga_fire", "fuga_flame"),
        new TechniqueSpec("fire_blade", CharacterType.SUKUNA, 6, 60f, 120, TechniqueKind.INSTANT, "fuga_fire", "fuga_flame"),
        new TechniqueSpec("superior_reverse", CharacterType.SUKUNA, 6, 50f, 20, TechniqueKind.CHANNEL, "heal", "heal"),
        new TechniqueSpec("total_regen", CharacterType.SUKUNA, 16, 400f, 3600, TechniqueKind.INSTANT, "heal", "heal"),
        new TechniqueSpec("malevolent_shrine", CharacterType.SUKUNA, 15, 500f, 3600, TechniqueKind.INSTANT, "domain_shrine", "shrine_slash"),
        new TechniqueSpec("shrine_fuga", CharacterType.SUKUNA, 18, 700f, 4800, TechniqueKind.INSTANT, "domain_shrine", "fuga_flame"),
        new TechniqueSpec("true_form", CharacterType.SUKUNA, 20, 0f, 100, TechniqueKind.TOGGLE, "roar", "shrine_blood"),
        new TechniqueSpec("four_arm_combo", CharacterType.SUKUNA, 20, 80f, 200, TechniqueKind.INSTANT, "punch", "black_flash"),
        new TechniqueSpec("world_slash", CharacterType.SUKUNA, 20, 600f, 2400, TechniqueKind.CHARGE, "world_slash", "slash"),
        new TechniqueSpec("king_leap", CharacterType.SUKUNA, 5, 40f, 100, TechniqueKind.INSTANT, "leap", "impact"),
        new TechniqueSpec("grab_throw", CharacterType.SUKUNA, 5, 30f, 80, TechniqueKind.INSTANT, "punch", "impact"),
        new TechniqueSpec("roar", CharacterType.SUKUNA, 11, 60f, 400, TechniqueKind.INSTANT, "roar", "shrine_blood")
    );

    private static final Map<String, TechniqueSpec> BY_ID = new LinkedHashMap<>();
    private static final Map<String, Map<Variant, String>> VARIANTS = new HashMap<>();
    private static final String[] LOADOUT_GOJO = {"blue", "red", "purple", "blink", "blue_orbital", "blue_chain", "levitation", "teaching_time", "dash", "sense_energy", "simple_domain", "domain_amplification"};
    private static final String[] LOADOUT_SUKUNA = {"dismantle", "cleave", "fuga", "spider_web", "king_leap", "grab_throw", "roar", "world_slash", "dash", "total_regen", "simple_domain", "domain_amplification"};

    private static void v(String base, Variant variant, String target) {
        VARIANTS.computeIfAbsent(base, k -> new EnumMap<>(Variant.class)).put(variant, target);
    }

    static {
        for (TechniqueSpec s : ALL) BY_ID.put(s.id(), s);
        v("blue", Variant.CHARGED, "blue_charged");
        v("blue", Variant.SHIFT, "blue_self");
        v("blue", Variant.AIR, "sky_fall");
        v("blue", Variant.SPRINT, "blue_fist");
        v("red", Variant.CHARGED, "red_charged");
        v("red", Variant.SHIFT, "red_point_blank");
        v("red", Variant.AIR, "red_long_range");
        v("red", Variant.SPRINT, "red_point_blank");
        v("purple", Variant.TAP, "purple_instant");
        v("purple", Variant.SHIFT, "purple_200");
        v("purple", Variant.AIR, "purple_rain");
        v("blink", Variant.SHIFT, "return_mark");
        v("blink", Variant.CHARGED, "blue_self");
        v("infinity", Variant.SHIFT, "infinity_counter");
        v("unlimited_void", Variant.SHIFT, "void_02");
        v("dismantle", Variant.CHARGED, "dismantle_barrage");
        v("dismantle", Variant.SHIFT, "dismantle_fan");
        v("dismantle", Variant.AIR, "dismantle_grid");
        v("dismantle", Variant.SPRINT, "terrain_cut");
        v("cleave", Variant.CHARGED, "cleave_charged");
        v("cleave", Variant.SHIFT, "grab_throw");
        v("cleave", Variant.AIR, "king_leap");
        v("cleave", Variant.SPRINT, "four_arm_combo");
        v("fuga", Variant.TAP, "fire_blade");
        v("fuga", Variant.SHIFT, "fuga_scatter");
        v("spider_web", Variant.SHIFT, "roar");
        v("spider_web", Variant.AIR, "king_leap");
        v("malevolent_shrine", Variant.SHIFT, "shrine_fuga");
        v("dash", Variant.AIR, "cursed_leap");
        v("dash", Variant.SHIFT, "cursed_leap");
    }

    /** null se não existir. */
    public static TechniqueSpec get(String id) { return id == null ? null : BY_ID.get(id); }

    public static boolean exists(String id) { return id != null && BY_ID.containsKey(id); }

    /** Variantes declaradas da técnica-base (mapa vazio se não houver). */
    public static Map<Variant, String> variants(String baseId) {
        Map<Variant, String> m = VARIANTS.get(baseId);
        return m == null ? Collections.emptyMap() : Collections.unmodifiableMap(m);
    }

    /** Id da técnica para a variante pedida; devolve a própria base se não houver variante. */
    public static String resolve(String baseId, Variant variant) {
        if (variant == null || variant == Variant.BASE) return baseId;
        Map<Variant, String> m = VARIANTS.get(baseId);
        if (m == null) return baseId;
        return m.getOrDefault(variant, baseId);
    }

    /** Técnicas de um dono (GOJO, SUKUNA ou GENERAL), na ordem da tabela. */
    public static List<TechniqueSpec> of(CharacterType owner) {
        List<TechniqueSpec> out = new ArrayList<>();
        for (TechniqueSpec s : ALL) if (s.owner() == owner) out.add(s);
        return out;
    }

    /** Técnicas que o personagem pode ter: as dele + as gerais. */
    public static List<TechniqueSpec> usableBy(CharacterType c) {
        List<TechniqueSpec> out = new ArrayList<>();
        if (c == CharacterType.NONE || c == CharacterType.GENERAL) return out;
        for (TechniqueSpec s : ALL) if (s.owner() == c || s.owner() == CharacterType.GENERAL) out.add(s);
        return out;
    }

    /** 12 ids: 3 loadouts x 4 slots. */
    public static String[] defaultLoadout(CharacterType c) {
        if (c == CharacterType.GOJO) return LOADOUT_GOJO.clone();
        if (c == CharacterType.SUKUNA) return LOADOUT_SUKUNA.clone();
        return new String[] {"", "", "", "", "", "", "", "", "", "", "", ""};
    }

    /** Técnica da tecla X (Expansão de Domínio). */
    public static String domainOf(CharacterType c) {
        return c == CharacterType.GOJO ? UNLIMITED_VOID : c == CharacterType.SUKUNA ? MALEVOLENT_SHRINE : "";
    }
}
