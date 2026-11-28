#!/usr/bin/env python3
"""Fonte única da verdade das técnicas. Gera:
  - tools/techniques.json            (usado por ícones, validador, README, lang)
  - src/main/java/jjk/logic/Specs.java (+ enums/record)
Uso: python3 tools/gen_specs.py
"""
import json, os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LOGIC = os.path.join(ROOT, "src/main/java/jjk/logic")

# id, dono, dedos, custo, cooldown(ticks), tipo, som, partícula, nome PT, nome EN
# custo: INSTANT/CHARGE = por uso; TOGGLE/CHANNEL = energia por SEGUNDO; PASSIVE = por disparo (se houver)
ROWS = [
 # ---------- GERAIS ----------
 ("reinforcement","GENERAL",0,8,20,"TOGGLE","reinforce","energy","Reforço de Energia","Cursed Energy Reinforcement"),
 ("black_flash","GENERAL",0,0,0,"PASSIVE","black_flash","black_flash","Black Flash (Kokusen)","Black Flash (Kokusen)"),
 ("reverse_technique","GENERAL",0,60,20,"CHANNEL","heal","heal","Técnica Reversa","Reverse Cursed Technique"),
 ("auto_reverse","GENERAL",0,100,2400,"PASSIVE","heal","heal","Reversa Automática","Automatic Reverse"),
 ("simple_domain","GENERAL",0,15,100,"TOGGLE","simple_domain","simple_domain","Domínio Simples","Simple Domain"),
 ("domain_amplification","GENERAL",0,12,60,"TOGGLE","amplification","amplification","Amplificação de Domínio","Domain Amplification"),
 ("veil","GENERAL",0,60,600,"INSTANT","veil","veil","Véu (Cortina)","Veil (Curtain)"),
 ("dash","GENERAL",0,10,30,"INSTANT","dash","energy","Investida","Dash"),
 ("cursed_leap","GENERAL",0,15,60,"INSTANT","leap","impact","Salto Amaldiçoado","Cursed Leap"),
 ("sense_energy","GENERAL",0,5,100,"INSTANT","sense","sense","Sentir Energia","Sense Energy"),
 # ---------- GOJO ----------
 ("infinity","GOJO",0,4,10,"TOGGLE","infinity_on","infinity","Infinito","Infinity"),
 ("six_eyes","GOJO",0,0,0,"PASSIVE","sense","sense","Seis Olhos","Six Eyes"),
 ("auto_infinity","GOJO",0,30,40,"PASSIVE","infinity_block","infinity","Infinito Automático","Automatic Infinity"),
 ("blue","GOJO",0,40,80,"INSTANT","blue","blue","Azul","Blue"),
 ("blue_charged","GOJO",0,90,160,"CHARGE","blue_charge","blue","Azul Carregado","Charged Blue"),
 ("blue_self","GOJO",0,20,40,"INSTANT","blue","blue","Azul em Mim","Blue: Self Pull"),
 ("blue_chain","GOJO",0,70,200,"INSTANT","blue","blue","Azul em Cadeia","Blue Chain"),
 ("blue_fist","GOJO",0,30,60,"INSTANT","punch","blue","Punho Azul","Blue Fist"),
 ("blue_orbital","GOJO",0,60,300,"INSTANT","blue_charge","blue","Azul Orbital","Orbital Blue"),
 ("red","GOJO",0,60,100,"INSTANT","red","red","Vermelho","Red"),
 ("red_charged","GOJO",0,130,240,"CHARGE","red_charge","red","Vermelho Carregado","Charged Red"),
 ("red_point_blank","GOJO",0,50,120,"INSTANT","red","red","Vermelho à Queima-Roupa","Point-Blank Red"),
 ("red_long_range","GOJO",0,70,140,"INSTANT","red","red","Vermelho de Longo Alcance","Long-Range Red"),
 ("purple","GOJO",0,300,600,"CHARGE","purple_charge","purple","Roxo","Hollow Purple"),
 ("purple_200","GOJO",0,1000,2400,"CHARGE","purple_charge","purple","Roxo 200%","200% Hollow Purple"),
 ("purple_instant","GOJO",0,150,300,"INSTANT","purple_fire","purple","Roxo Instantâneo","Instant Purple"),
 ("purple_rain","GOJO",0,400,1200,"INSTANT","purple_fire","purple","Chuva Roxa","Purple Rain"),
 ("blink","GOJO",0,15,20,"INSTANT","teleport","infinity","Blink","Blink"),
 ("return_mark","GOJO",0,25,100,"INSTANT","teleport","infinity","Marca de Retorno","Return Mark"),
 ("levitation","GOJO",0,6,20,"TOGGLE","infinity_on","infinity","Levitação","Levitation"),
 ("sky_fall","GOJO",0,50,160,"INSTANT","impact","blue","Queda do Céu","Sky Fall"),
 ("infinity_counter","GOJO",0,40,120,"INSTANT","infinity_block","infinity","Contra-Ataque do Infinito","Infinity Counter"),
 ("unlimited_void","GOJO",0,400,3600,"INSTANT","domain_void","void_star","Expansão de Domínio: Vazio Infinito","Domain Expansion: Unlimited Void"),
 ("void_02","GOJO",0,200,1200,"INSTANT","domain_void","void_star","Domínio de 0,2 Segundo","0.2-Second Domain"),
 ("teaching_time","GOJO",0,80,900,"INSTANT","awaken","energy","Hora do Ensino","Teaching Time"),
 ("awakening","GOJO",0,0,6000,"INSTANT","awaken","awaken","Despertar","Awakening"),
 # ---------- SUKUNA ----------
 ("king_aura","SUKUNA",1,0,0,"PASSIVE","roar","shrine_blood","Aura do Rei","King's Aura"),
 ("superior_regen","SUKUNA",1,0,0,"PASSIVE","heal","heal","Regeneração Superior","Superior Regeneration"),
 ("finger_hunger","SUKUNA",1,0,0,"PASSIVE","finger_eat","shrine_blood","Fome de Dedos","Finger Hunger"),
 ("dismantle","SUKUNA",1,20,20,"INSTANT","slash","slash","Desmantelar","Dismantle"),
 ("dismantle_fan","SUKUNA",2,45,80,"INSTANT","slash","slash","Leque de Cortes","Slash Fan"),
 ("dismantle_barrage","SUKUNA",4,90,100,"CHANNEL","slash","slash","Rajada de Desmantelar","Dismantle Barrage"),
 ("dismantle_grid","SUKUNA",8,90,200,"INSTANT","slash_heavy","slash","Grade de Cortes","Slash Grid"),
 ("terrain_cut","SUKUNA",12,120,300,"INSTANT","slash_heavy","slash","Corte de Terreno","Terrain Cut"),
 ("cleave","SUKUNA",3,35,60,"INSTANT","cleave","slash","Clivar","Cleave"),
 ("cleave_charged","SUKUNA",7,80,160,"CHARGE","cleave","slash","Clivar Carregado","Charged Cleave"),
 ("spider_web","SUKUNA",9,100,240,"INSTANT","cleave","impact","Teia de Aranha","Spiderweb"),
 ("fuga","SUKUNA",10,250,600,"CHARGE","fuga_charge","fuga_flame","Fuga — \"Abrir\"","Fuga — \"Open\""),
 ("fuga_scatter","SUKUNA",14,300,800,"INSTANT","fuga_fire","fuga_flame","Fuga Dispersa","Scattered Fuga"),
 ("fire_blade","SUKUNA",6,60,120,"INSTANT","fuga_fire","fuga_flame","Lâmina de Fogo","Fire Blade"),
 ("superior_reverse","SUKUNA",6,50,20,"CHANNEL","heal","heal","Técnica Reversa Superior","Superior Reverse Technique"),
 ("total_regen","SUKUNA",16,400,3600,"INSTANT","heal","heal","Regeneração Total","Total Regeneration"),
 ("malevolent_shrine","SUKUNA",15,500,3600,"INSTANT","domain_shrine","shrine_slash","Expansão de Domínio: Santuário Malevolente","Domain Expansion: Malevolent Shrine"),
 ("shrine_fuga","SUKUNA",18,700,4800,"INSTANT","domain_shrine","fuga_flame","Santuário + Fuga","Shrine + Fuga"),
 ("true_form","SUKUNA",20,0,100,"TOGGLE","roar","shrine_blood","Forma Verdadeira","True Form"),
 ("four_arm_combo","SUKUNA",20,80,200,"INSTANT","punch","black_flash","Combo de 4 Braços","Four-Arm Combo"),
 ("world_slash","SUKUNA",20,600,2400,"CHARGE","world_slash","slash","Corte do Mundo","World-Cutting Slash"),
 ("king_leap","SUKUNA",5,40,100,"INSTANT","leap","impact","Salto do Rei","King's Leap"),
 ("grab_throw","SUKUNA",5,30,80,"INSTANT","punch","impact","Agarrar e Arremessar","Grab and Throw"),
 ("roar","SUKUNA",11,60,400,"INSTANT","roar","shrine_blood","Rugido","Roar"),
]

# técnica-base do slot -> variantes (tecla segurada / Shift / no ar / correndo / toque rápido em técnica CHARGE)
VARIANTS = {
 "blue": {"CHARGED":"blue_charged","SHIFT":"blue_self","AIR":"sky_fall","SPRINT":"blue_fist"},
 "red": {"CHARGED":"red_charged","SHIFT":"red_point_blank","AIR":"red_long_range","SPRINT":"red_point_blank"},
 "purple": {"TAP":"purple_instant","SHIFT":"purple_200","AIR":"purple_rain"},
 "blink": {"SHIFT":"return_mark","CHARGED":"blue_self"},
 "infinity": {"SHIFT":"infinity_counter"},
 "unlimited_void": {"SHIFT":"void_02"},
 "dismantle": {"CHARGED":"dismantle_barrage","SHIFT":"dismantle_fan","AIR":"dismantle_grid","SPRINT":"terrain_cut"},
 "cleave": {"CHARGED":"cleave_charged","SHIFT":"grab_throw","AIR":"king_leap","SPRINT":"four_arm_combo"},
 "fuga": {"TAP":"fire_blade","SHIFT":"fuga_scatter"},
 "spider_web": {"SHIFT":"roar","AIR":"king_leap"},
 "malevolent_shrine": {"SHIFT":"shrine_fuga"},
 "dash": {"AIR":"cursed_leap","SHIFT":"cursed_leap"},
}

LOADOUTS = {
 "GOJO": ["blue","red","purple","blink",  "blue_orbital","blue_chain","levitation","teaching_time",  "dash","sense_energy","simple_domain","domain_amplification"],
 "SUKUNA": ["dismantle","cleave","fuga","spider_web",  "king_leap","grab_throw","roar","world_slash",  "dash","total_regen","simple_domain","domain_amplification"],
}

def main():
    os.makedirs(LOGIC, exist_ok=True)
    data = {"techniques": [dict(id=r[0], owner=r[1], fingers=r[2], cost=r[3], cooldown=r[4], kind=r[5], sound=r[6],
                                particle=r[7], pt=r[8], en=r[9]) for r in ROWS],
            "variants": VARIANTS, "loadouts": LOADOUTS}
    with open(os.path.join(ROOT, "tools/techniques.json"), "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)

    def w(name, body):
        with open(os.path.join(LOGIC, name), "w", encoding="utf-8") as f:
            f.write(body)

    w("CharacterType.java", "package jjk.logic;\n\n/** Personagem (GENERAL = técnica usável por qualquer personagem). */\npublic enum CharacterType { NONE, GOJO, SUKUNA, GENERAL }\n")
    w("TechniqueKind.java", "package jjk.logic;\n\n/** INSTANT: toque. CHARGE: segurar e soltar. CHANNEL: contínua enquanto segura. TOGGLE: liga/desliga. PASSIVE: automática. */\npublic enum TechniqueKind { INSTANT, CHARGE, CHANNEL, TOGGLE, PASSIVE }\n")
    w("Variant.java", "package jjk.logic;\n\n/** Variante resolvida pela forma de apertar a tecla. */\npublic enum Variant { BASE, TAP, CHARGED, SHIFT, AIR, SPRINT }\n")
    w("TechniqueSpec.java", "package jjk.logic;\n\n/** Metadados puros de uma técnica. custo: INSTANT/CHARGE por uso; TOGGLE/CHANNEL por SEGUNDO. cooldown em ticks. */\npublic record TechniqueSpec(String id, CharacterType owner, int fingers, float cost, int cooldown,\n                            TechniqueKind kind, String sound, String particle) {\n    public String nameKey() { return \"technique.jjk.\" + id; }\n    public String descKey() { return \"technique.jjk.\" + id + \".desc\"; }\n}\n")

    consts = "\n".join(f'    public static final String {r[0].upper()} = "{r[0]}";' for r in ROWS)
    table = ",\n".join(f'        new TechniqueSpec("{r[0]}", CharacterType.{r[1]}, {r[2]}, {r[3]}f, {r[4]}, TechniqueKind.{r[5]}, "{r[6]}", "{r[7]}")' for r in ROWS)
    vlines = "\n".join(f'        v("{b}", Variant.{k}, "{t}");' for b, m in VARIANTS.items() for k, t in m.items())
    lo = "\n".join(f'    private static final String[] LOADOUT_{c} = {{{", ".join(chr(34)+x+chr(34) for x in ids)}}};' for c, ids in LOADOUTS.items())
    w("Specs.java", f'''package jjk.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** GERADO por tools/gen_specs.py — NÃO editar à mão. Tabela de TODAS as técnicas ({len(ROWS)}). */
public final class Specs {{
    private Specs() {{}}

{consts}

    public static final List<TechniqueSpec> ALL = List.of(
{table}
    );

    private static final Map<String, TechniqueSpec> BY_ID = new LinkedHashMap<>();
    private static final Map<String, Map<Variant, String>> VARIANTS = new HashMap<>();
{lo}

    private static void v(String base, Variant variant, String target) {{
        VARIANTS.computeIfAbsent(base, k -> new EnumMap<>(Variant.class)).put(variant, target);
    }}

    static {{
        for (TechniqueSpec s : ALL) BY_ID.put(s.id(), s);
{vlines}
    }}

    /** null se não existir. */
    public static TechniqueSpec get(String id) {{ return id == null ? null : BY_ID.get(id); }}

    public static boolean exists(String id) {{ return id != null && BY_ID.containsKey(id); }}

    /** Variantes declaradas da técnica-base (mapa vazio se não houver). */
    public static Map<Variant, String> variants(String baseId) {{
        Map<Variant, String> m = VARIANTS.get(baseId);
        return m == null ? Collections.emptyMap() : Collections.unmodifiableMap(m);
    }}

    /** Id da técnica para a variante pedida; devolve a própria base se não houver variante. */
    public static String resolve(String baseId, Variant variant) {{
        if (variant == null || variant == Variant.BASE) return baseId;
        Map<Variant, String> m = VARIANTS.get(baseId);
        if (m == null) return baseId;
        return m.getOrDefault(variant, baseId);
    }}

    /** Técnicas de um dono (GOJO, SUKUNA ou GENERAL), na ordem da tabela. */
    public static List<TechniqueSpec> of(CharacterType owner) {{
        List<TechniqueSpec> out = new ArrayList<>();
        for (TechniqueSpec s : ALL) if (s.owner() == owner) out.add(s);
        return out;
    }}

    /** Técnicas que o personagem pode ter: as dele + as gerais. */
    public static List<TechniqueSpec> usableBy(CharacterType c) {{
        List<TechniqueSpec> out = new ArrayList<>();
        if (c == CharacterType.NONE || c == CharacterType.GENERAL) return out;
        for (TechniqueSpec s : ALL) if (s.owner() == c || s.owner() == CharacterType.GENERAL) out.add(s);
        return out;
    }}

    /** 12 ids: 3 loadouts x 4 slots. */
    public static String[] defaultLoadout(CharacterType c) {{
        if (c == CharacterType.GOJO) return LOADOUT_GOJO.clone();
        if (c == CharacterType.SUKUNA) return LOADOUT_SUKUNA.clone();
        return new String[] {{"", "", "", "", "", "", "", "", "", "", "", ""}};
    }}

    /** Técnica da tecla X (Expansão de Domínio). */
    public static String domainOf(CharacterType c) {{
        return c == CharacterType.GOJO ? UNLIMITED_VOID : c == CharacterType.SUKUNA ? MALEVOLENT_SHRINE : "";
    }}
}}
''')
    print("ok:", len(ROWS), "tecnicas")

if __name__ == "__main__":
    main()
