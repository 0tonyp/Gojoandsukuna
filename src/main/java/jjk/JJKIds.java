package jjk;

import net.minecraft.resources.Identifier;

/**
 * FONTE ÚNICA DA VERDADE dos identificadores do mod (namespace {@code jjk}).
 * Ids de técnicas ficam em {@link jjk.logic.Specs} (gerado por tools/gen_specs.py).
 * Ninguém cria Identifier "na mão" fora daqui.
 */
public final class JJKIds {
    private JJKIds() {}

    public static final String MOD_ID = "jjk";
    public static final String LOG = "[JJK] ";

    public static Identifier id(String path) { return Identifier.fromNamespaceAndPath(MOD_ID, path); }

    // ------------------------------------------------------------------ attachments
    public static final Identifier ATT_PROFILE = id("profile"); // persistente, sincroniza p/ todos (raro)
    public static final Identifier ATT_VITALS = id("vitals");   // persistente, sincroniza p/ todos (throttle)

    // ------------------------------------------------------------------ payloads
    public static final Identifier PKT_KEY_ACTION = id("key_action");     // C2S (byte action, boolean pressed, byte mods)
    public static final Identifier PKT_SET_SLOT = id("set_slot");         // C2S (int loadout, int slot, String technique)
    public static final Identifier PKT_USE_DIRECT = id("use_direct");     // C2S (String technique)
    public static final Identifier PKT_SET_EYE_MODE = id("set_eye_mode"); // C2S (int mode)
    public static final Identifier PKT_CONFIG_C2S = id("config_c2s");     // C2S (String json) — só op
    public static final Identifier PKT_SCREEN_FX = id("screen_fx");       // S2C (int type, float intensity, int ticks)
    public static final Identifier PKT_QUOTE = id("quote");               // S2C (int speakerId, String langKey, int style)
    public static final Identifier PKT_CONFIG_S2C = id("config_s2c");     // S2C (String json)

    // ------------------------------------------------------------------ ações de tecla (PKT_KEY_ACTION.action)
    public static final int ACT_SLOT_1 = 0, ACT_SLOT_2 = 1, ACT_SLOT_3 = 2, ACT_SLOT_4 = 3;
    public static final int ACT_DOMAIN = 4;   // X
    public static final int ACT_REVERSE = 5;  // C
    public static final int ACT_GUARD = 6;    // B  (Gojo: Infinito / Shift: Reforço — Sukuna: Reforço / Shift: Forma Verdadeira)
    public static final int ACT_LOADOUT = 7;  // Z
    /** bits de PKT_KEY_ACTION.mods */
    public static final int MOD_SHIFT = 1, MOD_AIR = 2, MOD_SPRINT = 4;

    // ------------------------------------------------------------------ keybinds
    public static final Identifier KEY_CATEGORY = id("main"); // tradução: key.category.jjk.main
    public static final String KEY_SLOT_1 = "key.jjk.slot_1";   // R
    public static final String KEY_SLOT_2 = "key.jjk.slot_2";   // F
    public static final String KEY_SLOT_3 = "key.jjk.slot_3";   // G
    public static final String KEY_SLOT_4 = "key.jjk.slot_4";   // V
    public static final String KEY_LOADOUT = "key.jjk.loadout"; // Z
    public static final String KEY_DOMAIN = "key.jjk.domain";   // X
    public static final String KEY_REVERSE = "key.jjk.reverse"; // C
    public static final String KEY_GUARD = "key.jjk.guard";     // B
    public static final String KEY_WHEEL = "key.jjk.wheel";     // H
    public static final String KEY_STATUS = "key.jjk.status";   // J (tela de status)

    // ------------------------------------------------------------------ flags (Profile.flags, bitmask)
    public static final int FLAG_INFINITY = 1;
    public static final int FLAG_REINFORCE = 1 << 1;
    public static final int FLAG_ZONE = 1 << 2;
    public static final int FLAG_DOMAIN = 1 << 3;
    public static final int FLAG_AMPLIFICATION = 1 << 4;
    public static final int FLAG_SIMPLE_DOMAIN = 1 << 5;
    public static final int FLAG_LEVITATION = 1 << 6;
    public static final int FLAG_AWAKENED = 1 << 7;
    public static final int FLAG_TRUE_FORM = 1 << 8;
    public static final int FLAG_EXHAUSTED = 1 << 9;
    public static final int FLAG_CHARGING = 1 << 10;
    public static final int FLAG_SENSE = 1 << 11;
    public static final int FLAG_PARALYZED = 1 << 12; // preso no Vazio Infinito
    public static final int FLAG_SURGE = 1 << 13;     // pico de poder após comer dedo

    // ------------------------------------------------------------------ modos de olho do Gojo
    public static final int EYE_BLINDFOLD = 0, EYE_GLASSES = 1, EYE_UNCOVERED = 2;

    // ------------------------------------------------------------------ animações (Profile.animId)
    public static final int ANIM_NONE = 0;
    public static final int ANIM_CAST_FORWARD = 1;   // um braço estendido
    public static final int ANIM_CAST_BOTH = 2;      // dois braços à frente
    public static final int ANIM_CHARGE = 3;         // braço erguido carregando esfera
    public static final int ANIM_SIGN_GOJO = 4;      // dedos cruzados (Vazio Infinito)
    public static final int ANIM_SIGN_SUKUNA = 5;    // mãos unidas (Santuário Malevolente)
    public static final int ANIM_SLASH = 6;          // braço cortando
    public static final int ANIM_PUNCH_COMBO = 7;
    public static final int ANIM_HEAL = 8;
    public static final int ANIM_LEVITATE = 9;
    public static final int ANIM_SLAM = 10;          // impacto no chão
    public static final int ANIM_FLICK = 11;         // peteleco (Roxo)
    public static final int ANIM_ROAR = 12;
    public static final int ANIM_EAT = 13;
    public static final int ANIM_BOW_FUGA = 14;      // puxar arco de fogo
    /** duração padrão (ticks) de cada animação, índice = ANIM_* */
    public static final int[] ANIM_TICKS = {0, 10, 12, 30, 40, 40, 8, 24, 20, 20, 12, 10, 30, 24, 30};

    // ------------------------------------------------------------------ EffectEntity.kind (jjk:effect)
    public static final int FX_BLUE_ORB = 1;
    public static final int FX_RED_ORB = 2;
    public static final int FX_PURPLE_ORB = 3;
    public static final int FX_FUGA_ARROW = 4;
    public static final int FX_SLASH = 5;           // crescente de Desmantelar (roll = inclinação)
    public static final int FX_CLEAVE = 6;          // malha de cortes de contato
    public static final int FX_WORLD_SLASH = 7;     // corte gigante que distorce o ar
    public static final int FX_SLASH_GRID = 8;
    public static final int FX_WEB_CRACK = 9;       // teia no chão
    public static final int FX_SIMPLE_DOMAIN = 10;  // círculo no chão
    public static final int FX_VEIL = 11;           // cúpula escura (scale = raio)
    public static final int FX_VOID_DOMAIN = 12;    // esfera cósmica (scale = raio)
    public static final int FX_SHRINE_DOMAIN = 13;  // santuário + poça + céu vermelho (scale = raio)
    public static final int FX_BLACK_FLASH = 14;    // faíscas preto/vermelho
    public static final int FX_SHOCKWAVE = 15;      // anel de impacto no chão
    public static final int FX_FIRE_PILLAR = 16;
    public static final int FX_RETURN_MARK = 17;
    public static final int FX_DOMAIN_SHATTER = 18; // estilhaços do domínio perdedor
    public static final int FX_INFINITY_BARRIER = 19; // ondulação onde o Infinito bloqueou
    public static final int FX_AMPLIFICATION = 20;

    // ------------------------------------------------------------------ efeitos de tela (PKT_SCREEN_FX.type)
    public static final int SFX_SHAKE = 1;
    public static final int SFX_FLASH_WHITE = 2;
    public static final int SFX_BLACK_FLASH = 3;   // flash + distorção preto/vermelho
    public static final int SFX_VOID_OVERLOAD = 4; // sobrecarga de informação
    public static final int SFX_SHRINE_TINT = 5;   // céu/tela avermelhados
    public static final int SFX_ZOOM = 6;          // zoom do Roxo
    public static final int SFX_VIGNETTE = 7;
    public static final int SFX_CLASH = 8;         // choque de domínios
    public static final int SFX_SHATTER = 9;       // domínio estilhaçando
    public static final int SFX_HEAL = 10;
    public static final int SFX_PURPLE_FLASH = 11;

    // ------------------------------------------------------------------ domínios
    public static final int DOMAIN_VOID = 1, DOMAIN_SHRINE = 2;

    // ------------------------------------------------------------------ entidades
    public static final Identifier ENT_GOJO = id("gojo");
    public static final Identifier ENT_SUKUNA = id("sukuna");
    public static final Identifier ENT_EFFECT = id("effect");
    public static final Identifier ENT_DUMMY = id("training_dummy");

    // ------------------------------------------------------------------ itens
    public static final Identifier ITEM_BLINDFOLD = id("gojo_blindfold");
    public static final Identifier ITEM_FINGER = id("sukuna_finger");
    public static final Identifier ITEM_TALISMAN = id("purification_talisman"); // volta ao normal
    public static final Identifier ITEM_GOJO_EGG = id("gojo_spawn_egg");
    public static final Identifier ITEM_SUKUNA_EGG = id("sukuna_spawn_egg");
    public static final Identifier ITEM_DUMMY = id("training_dummy");
    public static final Identifier TAB_MAIN = id("main");
    public static final String[] ITEMS = {"gojo_blindfold", "sukuna_finger", "purification_talisman",
            "gojo_spawn_egg", "sukuna_spawn_egg", "training_dummy"};

    // ------------------------------------------------------------------ sons (assets/jjk/sounds/<nome>.ogg, evento jjk:<nome>)
    public static final String[] SOUNDS = {
            "blue", "blue_charge", "red", "red_charge", "purple_charge", "purple_fire", "purple_impact",
            "slash", "slash_heavy", "cleave", "world_slash", "fuga_charge", "fuga_fire", "fuga_explode",
            "domain_void", "domain_shrine", "domain_clash", "domain_shatter", "black_flash", "heal",
            "dash", "leap", "impact", "teleport", "infinity_on", "infinity_off", "infinity_block",
            "reinforce", "simple_domain", "amplification", "veil", "sense", "roar", "laugh", "finger_eat",
            "punch", "awaken", "ui_select", "ui_wheel", "exhausted"};

    // ------------------------------------------------------------------ partículas (tipo jjk:<nome>)
    public static final String[] PARTICLES = {
            "blue", "red", "purple", "void_star", "shrine_slash", "shrine_blood", "fuga_flame",
            "black_flash", "energy", "heal", "infinity", "slash", "simple_domain", "amplification",
            "veil", "sense", "impact", "awaken"};

    // ------------------------------------------------------------------ texturas
    /** Ícone 32x32 de técnica: assets/jjk/textures/gui/technique/&lt;id&gt;.png */
    public static Identifier icon(String techniqueId) { return id("textures/gui/technique/" + techniqueId + ".png"); }
    /** Ícone 16x16 de status do HUD: infinity, zone, domain, reinforce, amplification, simple_domain, levitation, awakened, true_form, exhausted, surge, paralyzed */
    public static Identifier status(String name) { return id("textures/gui/status/" + name + ".png"); }
    public static final String[] STATUS_ICONS = {"infinity", "zone", "domain", "reinforce", "amplification",
            "simple_domain", "levitation", "awakened", "true_form", "exhausted", "surge", "paralyzed"};
    public static final Identifier TEX_LOCK = id("textures/gui/lock.png");               // 16x16
    public static final Identifier TEX_WHEEL_BG = id("textures/gui/wheel_bg.png");       // 256x256
    public static final Identifier TEX_FINGER_ICON = id("textures/gui/finger.png");      // 16x16
    public static final Identifier TEX_PORTRAIT_GOJO = id("textures/gui/portrait_gojo.png");     // 32x32
    public static final Identifier TEX_PORTRAIT_SUKUNA = id("textures/gui/portrait_sukuna.png"); // 32x32
    /** Texturas de entidade/camadas (dono: D1): assets/jjk/textures/entity/&lt;nome&gt;.png */
    public static Identifier entityTex(String name) { return id("textures/entity/" + name + ".png"); }
    /** Texturas de efeitos/domínios (dono: D2): assets/jjk/textures/fx/&lt;nome&gt;.png */
    public static Identifier fxTex(String name) { return id("textures/fx/" + name + ".png"); }

    // ------------------------------------------------------------------ model layers (ModelLayerLocation(id(nome), "main"))
    public static final String LAYER_GOJO_HAIR = "gojo_hair";
    public static final String LAYER_GOJO_FACE = "gojo_face";       // venda / óculos / Seis Olhos
    public static final String LAYER_GOJO_UNIFORM = "gojo_uniform";
    public static final String LAYER_SUKUNA_HAIR = "sukuna_hair";
    public static final String LAYER_SUKUNA_MARKS = "sukuna_marks";
    public static final String LAYER_SUKUNA_TRUE_ARMS = "sukuna_true_arms"; // braços extras no jogador
    public static final String LAYER_GOJO_BOSS = "gojo_boss";
    public static final String LAYER_SUKUNA_BOSS = "sukuna_boss";
    public static final String LAYER_DUMMY = "training_dummy";
    public static final String LAYER_SHRINE = "shrine";

    // ------------------------------------------------------------------ estatísticas (Profile.stats)
    public static final String STAT_BLACK_FLASH = "black_flash";
    public static final String STAT_KILLS = "kills";
    public static final String STAT_DOMAINS = "domains";
    public static final String STAT_CLASH_WINS = "clash_wins";
    public static final String STAT_TECHNIQUES = "techniques";
    public static final String STAT_DAMAGE = "damage";
}
