package jjk.logic;

/** Metadados puros de uma técnica. custo: INSTANT/CHARGE por uso; TOGGLE/CHANNEL por SEGUNDO. cooldown em ticks. */
public record TechniqueSpec(String id, CharacterType owner, int fingers, float cost, int cooldown,
                            TechniqueKind kind, String sound, String particle) {
    public String nameKey() { return "technique.jjk." + id; }
    public String descKey() { return "technique.jjk." + id + ".desc"; }
}
