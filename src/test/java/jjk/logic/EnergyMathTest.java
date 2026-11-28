package jjk.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Custo, cooldown e energia (EnergyMath) + sanidade da tabela Specs. */
class EnergyMathTest {
    private static final float EPS = 1e-4f;

    // ------------------------------------------------------------------ energia
    @Test
    void maxEnergyPorPersonagem() {
        assertEquals(1000f, EnergyMath.maxEnergy(CharacterType.GOJO, 0), EPS);
        assertEquals(1000f, EnergyMath.maxEnergy(CharacterType.GOJO, 20), EPS);
        assertEquals(300f, EnergyMath.maxEnergy(CharacterType.SUKUNA, 0), EPS);
        assertEquals(360f, EnergyMath.maxEnergy(CharacterType.SUKUNA, 1), EPS);
        assertEquals(900f, EnergyMath.maxEnergy(CharacterType.SUKUNA, 10), EPS);
        assertEquals(1500f, EnergyMath.maxEnergy(CharacterType.SUKUNA, 20), EPS);
        assertEquals(0f, EnergyMath.maxEnergy(CharacterType.NONE, 20), EPS);
        assertEquals(0f, EnergyMath.maxEnergy(CharacterType.GENERAL, 20), EPS);
    }

    @Test
    void maxEnergyLimitaDedosEntre0e20() {
        assertEquals(300f, EnergyMath.maxEnergy(CharacterType.SUKUNA, -5), EPS);
        assertEquals(1500f, EnergyMath.maxEnergy(CharacterType.SUKUNA, 99), EPS);
    }

    @Test
    void maxEnergyDoSukunaCresceACadaDedo() {
        for (int f = 1; f <= 20; f++) {
            assertTrue(EnergyMath.maxEnergy(CharacterType.SUKUNA, f) > EnergyMath.maxEnergy(CharacterType.SUKUNA, f - 1));
        }
    }

    @Test
    void regenPorTick() {
        assertEquals(1.2f, EnergyMath.regenPerTick(CharacterType.GOJO, 0, false), EPS);
        assertEquals(0.4f, EnergyMath.regenPerTick(CharacterType.SUKUNA, 0, false), EPS);
        assertEquals(0.9f, EnergyMath.regenPerTick(CharacterType.SUKUNA, 10, false), EPS);
        assertEquals(1.4f, EnergyMath.regenPerTick(CharacterType.SUKUNA, 20, false), EPS);
        assertEquals(0f, EnergyMath.regenPerTick(CharacterType.NONE, 20, false), EPS);
    }

    @Test
    void regenExaustoEUmQuarto() {
        assertEquals(0.3f, EnergyMath.regenPerTick(CharacterType.GOJO, 0, true), EPS);
        assertEquals(0.35f, EnergyMath.regenPerTick(CharacterType.SUKUNA, 20, true), EPS);
        assertEquals(0f, EnergyMath.regenPerTick(CharacterType.NONE, 0, true), EPS);
    }

    // ------------------------------------------------------------------ custo
    @Test
    void custoBaseSemModificadores() {
        for (TechniqueSpec s : Specs.ALL) {
            assertEquals(s.cost(), EnergyMath.effectiveCost(s, false, false, false), EPS, s.id());
        }
    }

    @Test
    void custoComSeisOlhosZonaEDespertar() {
        TechniqueSpec purple = Specs.get(Specs.PURPLE);
        assertEquals(300f, purple.cost(), EPS);
        assertEquals(180f, EnergyMath.effectiveCost(purple, true, false, false), EPS);
        assertEquals(210f, EnergyMath.effectiveCost(purple, false, true, false), EPS);
        assertEquals(126f, EnergyMath.effectiveCost(purple, true, true, false), EPS);
        assertEquals(0f, EnergyMath.effectiveCost(purple, false, false, true), EPS);
        assertEquals(0f, EnergyMath.effectiveCost(purple, true, true, true), EPS);
    }

    @Test
    void custoEfetivoNuncaNegativoNemMaiorQueOBase() {
        boolean[] bools = {false, true};
        for (TechniqueSpec s : Specs.ALL) {
            for (boolean six : bools) for (boolean zone : bools) for (boolean awakened : bools) {
                float c = EnergyMath.effectiveCost(s, six, zone, awakened);
                assertTrue(c >= 0f, s.id());
                assertTrue(c <= s.cost() + EPS, s.id());
            }
        }
    }

    @Test
    void custoDeSpecNulaEZero() {
        assertEquals(0f, EnergyMath.effectiveCost(null, false, false, false), EPS);
    }

    // ------------------------------------------------------------------ cooldown
    @Test
    void cooldownBaseEZona() {
        TechniqueSpec blue = Specs.get(Specs.BLUE);
        assertEquals(80, blue.cooldown());
        assertEquals(80, EnergyMath.effectiveCooldown(blue, 1f, false));
        assertEquals(64, EnergyMath.effectiveCooldown(blue, 1f, true));
        assertEquals(40, EnergyMath.effectiveCooldown(blue, 0.5f, false));
        assertEquals(32, EnergyMath.effectiveCooldown(blue, 0.5f, true));
        assertEquals(160, EnergyMath.effectiveCooldown(blue, 2f, false));
    }

    @Test
    void cooldownZeroContinuaZero() {
        TechniqueSpec passive = Specs.get(Specs.BLACK_FLASH);
        assertEquals(0, passive.cooldown());
        assertEquals(0, EnergyMath.effectiveCooldown(passive, 1f, false));
        assertEquals(0, EnergyMath.effectiveCooldown(passive, 5f, true));
        assertEquals(0, EnergyMath.effectiveCooldown(null, 1f, false));
    }

    @Test
    void cooldownComMultiplicadorZeroOuInvalido() {
        TechniqueSpec blue = Specs.get(Specs.BLUE);
        assertEquals(0, EnergyMath.effectiveCooldown(blue, 0f, false));
        assertEquals(0, EnergyMath.effectiveCooldown(blue, -3f, true));
        assertEquals(80, EnergyMath.effectiveCooldown(blue, Float.NaN, false));
    }

    @Test
    void cooldownMinimoDeUmTickQuandoHaCooldown() {
        TechniqueSpec infinity = Specs.get(Specs.INFINITY);
        assertEquals(10, infinity.cooldown());
        assertEquals(1, EnergyMath.effectiveCooldown(infinity, 0.01f, true));
    }

    @Test
    void cooldownNuncaNegativoEmTodaATabela() {
        for (TechniqueSpec s : Specs.ALL) {
            assertTrue(EnergyMath.effectiveCooldown(s, 1f, false) >= 0, s.id());
            assertTrue(EnergyMath.effectiveCooldown(s, 1f, true) <= EnergyMath.effectiveCooldown(s, 1f, false), s.id());
        }
    }

    // ------------------------------------------------------------------ carga
    @Test
    void cargaDe0a1Em40Ticks() {
        assertEquals(0f, EnergyMath.charge(0), EPS);
        assertEquals(0f, EnergyMath.charge(-10), EPS);
        assertEquals(0.25f, EnergyMath.charge(10), EPS);
        assertEquals(0.5f, EnergyMath.charge(20), EPS);
        assertEquals(1f, EnergyMath.charge(40), EPS);
        assertEquals(1f, EnergyMath.charge(4000), EPS);
    }

    // ------------------------------------------------------------------ tabela Specs
    @Test
    void tabelaTem60TecnicasComIdsUnicos() {
        assertEquals(60, Specs.ALL.size());
        Set<String> ids = new HashSet<>();
        for (TechniqueSpec s : Specs.ALL) {
            assertTrue(ids.add(s.id()), "id duplicado: " + s.id());
            assertTrue(s.id().matches("[a-z0-9_]+"), "id inválido: " + s.id());
            assertTrue(Specs.exists(s.id()));
            assertEquals(s, Specs.get(s.id()));
        }
        assertFalse(Specs.exists("nao_existe"));
        assertFalse(Specs.exists(null));
    }

    @Test
    void todaSpecTemCustoCooldownEDedosValidos() {
        for (TechniqueSpec s : Specs.ALL) {
            assertTrue(s.cost() >= 0f, "custo negativo: " + s.id());
            assertTrue(s.cooldown() >= 0, "cooldown negativo: " + s.id());
            assertTrue(s.fingers() >= 0 && s.fingers() <= 20, "dedos fora de 0..20: " + s.id());
            assertNotNull(s.kind(), s.id());
            assertNotNull(s.owner(), s.id());
            assertTrue(s.owner() != CharacterType.NONE, "dono NONE: " + s.id());
            assertFalse(s.sound().isEmpty(), "sem som: " + s.id());
            assertFalse(s.particle().isEmpty(), "sem partícula: " + s.id());
            assertEquals("technique.jjk." + s.id(), s.nameKey());
            assertEquals("technique.jjk." + s.id() + ".desc", s.descKey());
        }
    }

    @Test
    void custoCabeNaEnergiaMaximaDoDono() {
        for (TechniqueSpec s : Specs.ALL) {
            if (s.owner() == CharacterType.GOJO) {
                assertTrue(s.cost() <= EnergyMath.maxEnergy(CharacterType.GOJO, 0), s.id());
            } else if (s.owner() == CharacterType.SUKUNA) {
                assertTrue(s.cost() <= EnergyMath.maxEnergy(CharacterType.SUKUNA, s.fingers()),
                        s.id() + " custa mais que a energia máxima com " + s.fingers() + " dedos");
            } else {
                assertTrue(s.cost() <= EnergyMath.maxEnergy(CharacterType.SUKUNA, 0), s.id());
            }
        }
    }

    @Test
    void variantesApontamParaIdsExistentesDoMesmoDono() {
        int total = 0;
        for (TechniqueSpec base : Specs.ALL) {
            Map<Variant, String> vs = Specs.variants(base.id());
            for (Map.Entry<Variant, String> e : vs.entrySet()) {
                total++;
                assertTrue(e.getKey() != Variant.BASE, base.id() + " declara variante BASE");
                TechniqueSpec target = Specs.get(e.getValue());
                assertNotNull(target, base.id() + "/" + e.getKey() + " → " + e.getValue() + " não existe");
                assertTrue(target.owner() == base.owner() || target.owner() == CharacterType.GENERAL,
                        base.id() + "/" + e.getKey() + " aponta para técnica de outro personagem");
                assertEquals(e.getValue(), Specs.resolve(base.id(), e.getKey()));
            }
        }
        assertTrue(total >= 25, "poucas variantes: " + total);
    }

    @Test
    void resolveSemVarianteDevolveABase() {
        assertEquals("blue", Specs.resolve("blue", Variant.BASE));
        assertEquals("blue", Specs.resolve("blue", null));
        assertEquals("blue", Specs.resolve("blue", Variant.TAP));
        assertEquals("blue_charged", Specs.resolve("blue", Variant.CHARGED));
        assertEquals("roar", Specs.resolve("roar", Variant.SHIFT));
        assertEquals("dismantle_barrage", Specs.resolve("dismantle", Variant.CHARGED));
        assertTrue(Specs.variants("roar").isEmpty());
    }

    @Test
    void varianteTapSoExisteEmBaseDeCarga() {
        for (TechniqueSpec base : Specs.ALL) {
            if (Specs.variants(base.id()).containsKey(Variant.TAP)) {
                assertEquals(TechniqueKind.CHARGE, base.kind(), base.id());
            }
        }
    }

    @Test
    void loadoutsPadraoSaoValidos() {
        for (CharacterType c : new CharacterType[] {CharacterType.GOJO, CharacterType.SUKUNA}) {
            String[] slots = Specs.defaultLoadout(c);
            assertEquals(12, slots.length, c.name());
            Set<String> seen = new HashSet<>();
            for (String id : slots) {
                TechniqueSpec s = Specs.get(id);
                assertNotNull(s, c + ": slot com id inexistente '" + id + "'");
                assertTrue(s.owner() == c || s.owner() == CharacterType.GENERAL, c + ": " + id + " é de outro personagem");
                assertTrue(s.kind() != TechniqueKind.PASSIVE, c + ": passiva no loadout: " + id);
                assertTrue(seen.add(id), c + ": técnica repetida no loadout: " + id);
                assertTrue(FingerProgression.unlocked(s, c, 20, false), c + ": " + id);
            }
        }
        String[] none = Specs.defaultLoadout(CharacterType.NONE);
        assertEquals(12, none.length);
        for (String id : none) assertEquals("", id);
    }

    @Test
    void loadoutPadraoEClone() {
        String[] a = Specs.defaultLoadout(CharacterType.GOJO);
        a[0] = "zzz";
        assertEquals("blue", Specs.defaultLoadout(CharacterType.GOJO)[0]);
    }

    @Test
    void primeiroLoadoutDoSukunaComecaComTecnicaDeUmDedo() {
        TechniqueSpec first = Specs.get(Specs.defaultLoadout(CharacterType.SUKUNA)[0]);
        assertEquals(Specs.DISMANTLE, first.id());
        assertEquals(1, first.fingers());
    }

    @Test
    void dominioDeCadaPersonagem() {
        assertEquals(Specs.UNLIMITED_VOID, Specs.domainOf(CharacterType.GOJO));
        assertEquals(Specs.MALEVOLENT_SHRINE, Specs.domainOf(CharacterType.SUKUNA));
        assertEquals("", Specs.domainOf(CharacterType.NONE));
        assertEquals(CharacterType.GOJO, Specs.get(Specs.domainOf(CharacterType.GOJO)).owner());
        assertEquals(CharacterType.SUKUNA, Specs.get(Specs.domainOf(CharacterType.SUKUNA)).owner());
    }

    @Test
    void contagemPorDono() {
        assertEquals(10, Specs.of(CharacterType.GENERAL).size());
        assertEquals(26, Specs.of(CharacterType.GOJO).size());
        assertEquals(24, Specs.of(CharacterType.SUKUNA).size());
        assertEquals(36, Specs.usableBy(CharacterType.GOJO).size());
        assertEquals(34, Specs.usableBy(CharacterType.SUKUNA).size());
        assertTrue(Specs.usableBy(CharacterType.NONE).isEmpty());
    }
}
