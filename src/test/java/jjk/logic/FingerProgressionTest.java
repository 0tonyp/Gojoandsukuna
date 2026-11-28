package jjk.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Requisitos de dedos: marcos de cada técnica do Sukuna, unlockAll, multiplicador e estágios das marcas. */
class FingerProgressionTest {
    private static final float EPS = 1e-4f;

    /** Marcos esperados (dedos) de cada técnica do Sukuna — espelho de tools/gen_specs.py. */
    private static Map<String, Integer> marcos() {
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put(Specs.KING_AURA, 1);
        m.put(Specs.SUPERIOR_REGEN, 1);
        m.put(Specs.FINGER_HUNGER, 1);
        m.put(Specs.DISMANTLE, 1);
        m.put(Specs.DISMANTLE_FAN, 2);
        m.put(Specs.CLEAVE, 3);
        m.put(Specs.DISMANTLE_BARRAGE, 4);
        m.put(Specs.KING_LEAP, 5);
        m.put(Specs.GRAB_THROW, 5);
        m.put(Specs.FIRE_BLADE, 6);
        m.put(Specs.SUPERIOR_REVERSE, 6);
        m.put(Specs.CLEAVE_CHARGED, 7);
        m.put(Specs.DISMANTLE_GRID, 8);
        m.put(Specs.SPIDER_WEB, 9);
        m.put(Specs.FUGA, 10);
        m.put(Specs.ROAR, 11);
        m.put(Specs.TERRAIN_CUT, 12);
        m.put(Specs.FUGA_SCATTER, 14);
        m.put(Specs.MALEVOLENT_SHRINE, 15);
        m.put(Specs.TOTAL_REGEN, 16);
        m.put(Specs.SHRINE_FUGA, 18);
        m.put(Specs.TRUE_FORM, 20);
        m.put(Specs.FOUR_ARM_COMBO, 20);
        m.put(Specs.WORLD_SLASH, 20);
        return m;
    }

    @Test
    void marcosCobremTodasAsTecnicasDoSukuna() {
        Map<String, Integer> m = marcos();
        assertEquals(Specs.of(CharacterType.SUKUNA).size(), m.size());
        for (TechniqueSpec s : Specs.of(CharacterType.SUKUNA)) {
            assertTrue(m.containsKey(s.id()), "sem marco no teste: " + s.id());
            assertEquals(m.get(s.id()).intValue(), s.fingers(), s.id());
        }
    }

    @Test
    void cadaTecnicaDoSukunaLiberaExatamenteNoSeuMarco() {
        for (TechniqueSpec s : Specs.of(CharacterType.SUKUNA)) {
            int need = s.fingers();
            assertTrue(need >= 1, s.id() + " deveria exigir pelo menos 1 dedo");
            assertFalse(FingerProgression.unlocked(s, CharacterType.SUKUNA, need - 1, false), s.id() + " liberou cedo");
            assertTrue(FingerProgression.unlocked(s, CharacterType.SUKUNA, need, false), s.id() + " não liberou no marco");
            assertTrue(FingerProgression.unlocked(s, CharacterType.SUKUNA, 20, false), s.id());
        }
    }

    @Test
    void desbloqueioEMonotonicoNosDedos() {
        for (TechniqueSpec s : Specs.ALL) {
            boolean before = false;
            for (int f = 0; f <= 20; f++) {
                boolean now = FingerProgression.unlocked(s, CharacterType.SUKUNA, f, false);
                assertTrue(!before || now, s.id() + " bloqueou de novo com " + f + " dedos");
                before = now;
            }
        }
    }

    @Test
    void contagemDeTecnicasDoSukunaPorMarco() {
        int[] dedos = {0, 1, 5, 10, 15, 20};
        int[] esperado = {0, 4, 9, 15, 19, 24};
        for (int i = 0; i < dedos.length; i++) {
            int n = 0;
            for (TechniqueSpec s : Specs.of(CharacterType.SUKUNA)) {
                if (FingerProgression.unlocked(s, CharacterType.SUKUNA, dedos[i], false)) n++;
            }
            assertEquals(esperado[i], n, dedos[i] + " dedos");
        }
    }

    @Test
    void sukunaSemDedosSoTemAsGerais() {
        for (TechniqueSpec s : Specs.ALL) {
            boolean u = FingerProgression.unlocked(s, CharacterType.SUKUNA, 0, false);
            assertEquals(s.owner() == CharacterType.GENERAL, u, s.id());
        }
    }

    @Test
    void gojoTemTudoDeleEAsGeraisSemDedos() {
        for (TechniqueSpec s : Specs.ALL) {
            boolean u = FingerProgression.unlocked(s, CharacterType.GOJO, 0, false);
            assertEquals(s.owner() == CharacterType.GOJO || s.owner() == CharacterType.GENERAL, u, s.id());
        }
    }

    @Test
    void tecnicaDeOutroPersonagemNuncaLibera() {
        TechniqueSpec blue = Specs.get(Specs.BLUE);
        TechniqueSpec dismantle = Specs.get(Specs.DISMANTLE);
        assertFalse(FingerProgression.unlocked(blue, CharacterType.SUKUNA, 20, false));
        assertFalse(FingerProgression.unlocked(blue, CharacterType.SUKUNA, 20, true));
        assertFalse(FingerProgression.unlocked(dismantle, CharacterType.GOJO, 20, false));
        assertFalse(FingerProgression.unlocked(dismantle, CharacterType.GOJO, 20, true));
    }

    @Test
    void semPersonagemNadaLibera() {
        for (TechniqueSpec s : Specs.ALL) {
            assertFalse(FingerProgression.unlocked(s, CharacterType.NONE, 20, false), s.id());
            assertFalse(FingerProgression.unlocked(s, CharacterType.NONE, 20, true), s.id());
            assertFalse(FingerProgression.unlocked(s, CharacterType.GENERAL, 20, true), s.id());
            assertFalse(FingerProgression.unlocked(s, null, 20, true), s.id());
        }
        assertFalse(FingerProgression.unlocked(null, CharacterType.GOJO, 20, true));
    }

    @Test
    void unlockAllDispensaOsDedos() {
        for (TechniqueSpec s : Specs.usableBy(CharacterType.SUKUNA)) {
            assertTrue(FingerProgression.unlocked(s, CharacterType.SUKUNA, 0, true), s.id());
        }
        for (TechniqueSpec s : Specs.usableBy(CharacterType.GOJO)) {
            assertTrue(FingerProgression.unlocked(s, CharacterType.GOJO, 0, true), s.id());
        }
        TechniqueSpec world = Specs.get(Specs.WORLD_SLASH);
        assertFalse(FingerProgression.unlocked(world, CharacterType.SUKUNA, 19, false));
        assertTrue(FingerProgression.unlocked(world, CharacterType.SUKUNA, 19, true));
    }

    /** Regra do contrato: variante bloqueada → cai na base. */
    private static String efetiva(String baseId, Variant variant, CharacterType c, int fingers) {
        String target = Specs.resolve(baseId, variant);
        return FingerProgression.unlocked(Specs.get(target), c, fingers, false) ? target : baseId;
    }

    @Test
    void varianteBloqueadaCaiNaBaseELiberaNoMarcoDela() {
        for (TechniqueSpec base : Specs.of(CharacterType.SUKUNA)) {
            for (Map.Entry<Variant, String> e : Specs.variants(base.id()).entrySet()) {
                TechniqueSpec v = Specs.get(e.getValue());
                for (int f = 0; f <= 20; f++) {
                    String usada = efetiva(base.id(), e.getKey(), CharacterType.SUKUNA, f);
                    assertEquals(f >= v.fingers() ? v.id() : base.id(), usada,
                            base.id() + "/" + e.getKey() + " com " + f + " dedos");
                }
            }
        }
        // exemplos concretos
        assertEquals("dismantle", efetiva("dismantle", Variant.CHARGED, CharacterType.SUKUNA, 3));
        assertEquals("dismantle_barrage", efetiva("dismantle", Variant.CHARGED, CharacterType.SUKUNA, 4));
        assertEquals("cleave", efetiva("cleave", Variant.SPRINT, CharacterType.SUKUNA, 19));
        assertEquals("four_arm_combo", efetiva("cleave", Variant.SPRINT, CharacterType.SUKUNA, 20));
        assertEquals("malevolent_shrine", efetiva("malevolent_shrine", Variant.SHIFT, CharacterType.SUKUNA, 17));
        assertEquals("shrine_fuga", efetiva("malevolent_shrine", Variant.SHIFT, CharacterType.SUKUNA, 18));
    }

    @Test
    void multiplicadorDeDano() {
        assertEquals(1.0f, FingerProgression.damageMultiplier(0), EPS);
        assertEquals(1.06f, FingerProgression.damageMultiplier(1), EPS);
        assertEquals(1.6f, FingerProgression.damageMultiplier(10), EPS);
        assertEquals(2.2f, FingerProgression.damageMultiplier(20), EPS);
        assertEquals(1.0f, FingerProgression.damageMultiplier(-3), EPS);
        assertEquals(2.2f, FingerProgression.damageMultiplier(50), EPS);
    }

    @Test
    void estagiosDasMarcas() {
        int[] esperado = {0, 1, 1, 1, 1, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 4, 4, 4, 4, 4, 5};
        for (int f = 0; f <= 20; f++) {
            assertEquals(esperado[f], FingerProgression.marksStage(f), f + " dedos");
        }
        assertEquals(0, FingerProgression.marksStage(-1));
        assertEquals(5, FingerProgression.marksStage(21));
    }

    @Test
    void formaVerdadeiraSoCom20Dedos() {
        for (int f = 0; f < 20; f++) assertFalse(FingerProgression.trueForm(f), f + " dedos");
        assertTrue(FingerProgression.trueForm(20));
        assertTrue(FingerProgression.trueForm(25));
        assertEquals(20, Specs.get(Specs.TRUE_FORM).fingers());
    }
}
