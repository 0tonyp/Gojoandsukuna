package jjk.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Choque de domínios. */
class DomainClashTest {
    private static final float EPS = 1e-3f;

    private static DomainClash.Side gojo(float energy, boolean sixEyes) {
        return new DomainClash.Side(energy, 1.0f + (sixEyes ? 0.5f : 0f));
    }

    private static DomainClash.Side sukuna(float energy, int fingers) {
        return new DomainClash.Side(energy, 0.5f + fingers * 0.03f);
    }

    @Test
    void scoreEEnergiaVezesMeioMaisRefinamento() {
        assertEquals(1500f, DomainClash.score(new DomainClash.Side(1000f, 1.0f)), EPS);
        assertEquals(2000f, DomainClash.score(new DomainClash.Side(1000f, 1.5f)), EPS);
        assertEquals(500f, DomainClash.score(new DomainClash.Side(1000f, 0f)), EPS);
        assertEquals(2400f, DomainClash.score(sukuna(1500f, 20)), EPS);
        assertEquals(0f, DomainClash.score(new DomainClash.Side(0f, 3f)), EPS);
        assertEquals(0f, DomainClash.score(null), EPS);
    }

    @Test
    void scoreNuncaNegativo() {
        assertEquals(0f, DomainClash.score(new DomainClash.Side(-100f, 1f)), EPS);
        assertEquals(50f, DomainClash.score(new DomainClash.Side(100f, -4f)), EPS);
    }

    @Test
    void maiorScoreVence() {
        DomainClash.Side forte = new DomainClash.Side(1000f, 1f);
        DomainClash.Side fraco = new DomainClash.Side(400f, 1f);
        assertEquals(-1, DomainClash.resolve(forte, fraco));
        assertEquals(1, DomainClash.resolve(fraco, forte));
    }

    @Test
    void resolveEAntissimetrico() {
        float[] energias = {0f, 50f, 300f, 999f, 1000f, 1500f};
        float[] refs = {0.5f, 0.8f, 1.0f, 1.1f, 1.5f};
        for (float ea : energias) for (float ra : refs) for (float eb : energias) for (float rb : refs) {
            DomainClash.Side a = new DomainClash.Side(ea, ra);
            DomainClash.Side b = new DomainClash.Side(eb, rb);
            assertEquals(-DomainClash.resolve(a, b), DomainClash.resolve(b, a));
        }
    }

    @Test
    void empateQuandoIguaisOuQuaseIguais() {
        DomainClash.Side a = new DomainClash.Side(800f, 1f);
        assertEquals(0, DomainClash.resolve(a, new DomainClash.Side(800f, 1f)));
        assertEquals(0, DomainClash.resolve(a, new DomainClash.Side(790f, 1f)));   // 1,25% de diferença
        assertEquals(-1, DomainClash.resolve(a, new DomainClash.Side(700f, 1f)));
        assertEquals(0, DomainClash.resolve(new DomainClash.Side(0f, 1f), new DomainClash.Side(0f, 0.5f)));
        assertEquals(0, DomainClash.resolve(null, null));
    }

    @Test
    void refinamentoCompensaMenosEnergia() {
        // 600 * (0.5 + 1.5) = 1200  >  1000 * (0.5 + 0.5) = 1000
        assertEquals(-1, DomainClash.resolve(new DomainClash.Side(600f, 1.5f), new DomainClash.Side(1000f, 0.5f)));
    }

    @Test
    void gojoContraSukunaNosMarcos() {
        // Gojo cheio sem Seis Olhos: 1500. Sukuna 15 dedos cheio: 1200 * (0.5 + 0.95) = 1740 → Sukuna.
        assertEquals(1, DomainClash.resolve(gojo(1000f, false), sukuna(EnergyMath.maxEnergy(CharacterType.SUKUNA, 15), 15)));
        // Gojo cheio com Seis Olhos: 2000 > 1740 → Gojo.
        assertEquals(-1, DomainClash.resolve(gojo(1000f, true), sukuna(EnergyMath.maxEnergy(CharacterType.SUKUNA, 15), 15)));
        // Sukuna completo (2400) vence até o Gojo de Seis Olhos (2000).
        assertEquals(1, DomainClash.resolve(gojo(1000f, true), sukuna(EnergyMath.maxEnergy(CharacterType.SUKUNA, 20), 20)));
        // ...mas perde se estiver quase sem energia.
        assertEquals(-1, DomainClash.resolve(gojo(1000f, true), sukuna(300f, 20)));
    }

    @Test
    void quemEstaSemEnergiaPerde() {
        assertEquals(1, DomainClash.resolve(new DomainClash.Side(0f, 2f), new DomainClash.Side(10f, 0f)));
    }

    @Test
    void drenoPorSegundo() {
        assertEquals(20f, DomainClash.drainPerSecond(0f), EPS);
        assertEquals(44f, DomainClash.drainPerSecond(12f), EPS);
        assertEquals(84f, DomainClash.drainPerSecond(32f), EPS);
        assertEquals(20f, DomainClash.drainPerSecond(-5f), EPS);
        assertTrue(DomainClash.drainPerSecond(24f) > DomainClash.drainPerSecond(12f));
    }

    @Test
    void tresSegundosDeChoqueNaoZeramUmDominioRecemAberto() {
        float restante = EnergyMath.maxEnergy(CharacterType.GOJO, 0) - Specs.get(Specs.UNLIMITED_VOID).cost();
        assertTrue(restante - 3 * DomainClash.drainPerSecond(12f) > 0f);
    }
}
