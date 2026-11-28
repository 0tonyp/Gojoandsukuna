package jjk.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Infinito x Amplificação x Corte do Mundo; Domínio Simples x acerto garantido; Black Flash. */
class InteractionsTest {
    private static final float EPS = 1e-5f;

    // ------------------------------------------------------------------ Infinito
    @Test
    void infinitoBloqueiaAtaqueComum() {
        assertTrue(Interactions.infinityBlocks(true, false, false));
    }

    @Test
    void semInfinitoNadaEBloqueado() {
        assertFalse(Interactions.infinityBlocks(false, false, false));
        assertFalse(Interactions.infinityBlocks(false, true, false));
        assertFalse(Interactions.infinityBlocks(false, false, true));
        assertFalse(Interactions.infinityBlocks(false, true, true));
    }

    @Test
    void amplificacaoDoAtacanteAtravessaOInfinito() {
        assertFalse(Interactions.infinityBlocks(true, true, false));
    }

    @Test
    void corteDoMundoIgnoraOInfinito() {
        assertFalse(Interactions.infinityBlocks(true, false, true));
        assertFalse(Interactions.infinityBlocks(true, true, true));
    }

    @Test
    void tabelaVerdadeCompletaDoInfinito() {
        boolean[] b = {false, true};
        for (boolean inf : b) for (boolean amp : b) for (boolean ign : b) {
            assertEquals(inf && !amp && !ign, Interactions.infinityBlocks(inf, amp, ign),
                    "inf=" + inf + " amp=" + amp + " ign=" + ign);
        }
    }

    // ------------------------------------------------------------------ Amplificação neutraliza técnica
    @Test
    void amplificacaoDoAlvoNeutralizaTecnicaInata() {
        assertTrue(Interactions.techniqueNeutralized(true, true));
    }

    @Test
    void amplificacaoNaoNeutralizaGolpeFisico() {
        assertFalse(Interactions.techniqueNeutralized(true, false));
    }

    @Test
    void semAmplificacaoATecnicaPassa() {
        assertFalse(Interactions.techniqueNeutralized(false, true));
        assertFalse(Interactions.techniqueNeutralized(false, false));
    }

    @Test
    void trianguloInfinitoAmplificacaoCorteDoMundo() {
        // Sukuna com Amplificação socando o Gojo com Infinito: o soco entra (não é técnica inata, atravessa o Infinito).
        assertFalse(Interactions.infinityBlocks(true, true, false));
        assertFalse(Interactions.techniqueNeutralized(false, false));
        // Gojo responde com Azul no Sukuna amplificado: a técnica inata é neutralizada.
        assertTrue(Interactions.techniqueNeutralized(true, true));
        // Corte do Mundo no Gojo com Infinito: passa mesmo sem Amplificação.
        assertFalse(Interactions.infinityBlocks(true, false, true));
        // Desmantelar comum no Gojo com Infinito: bloqueado.
        assertTrue(Interactions.infinityBlocks(true, false, false));
    }

    // ------------------------------------------------------------------ Domínio Simples x acerto garantido
    @Test
    void acertoGarantidoEntraSemDominioSimples() {
        assertTrue(Interactions.sureHitLands(false, false));
        assertTrue(Interactions.sureHitLands(false, true));
    }

    @Test
    void dominioSimplesAnulaOAcertoGarantido() {
        assertFalse(Interactions.sureHitLands(true, false));
    }

    @Test
    void golpeQueIgnoraDominioSimplesEntra() {
        assertTrue(Interactions.sureHitLands(true, true));
    }

    // ------------------------------------------------------------------ Black Flash
    @Test
    void chanceDeBlackFlash() {
        assertEquals(0.12f, Interactions.blackFlashChance(true, false), EPS);
        assertEquals(0.40f, Interactions.blackFlashChance(true, true), EPS);
        assertEquals(0f, Interactions.blackFlashChance(false, false), EPS);
        assertEquals(0.08f, Interactions.blackFlashChance(false, true), EPS);
    }

    @Test
    void chanceEProbabilidadeValidaEZonaSempreAjuda() {
        boolean[] b = {false, true};
        for (boolean crit : b) for (boolean zone : b) {
            float p = Interactions.blackFlashChance(crit, zone);
            assertTrue(p >= 0f && p <= 1f);
        }
        assertTrue(Interactions.blackFlashChance(true, true) > Interactions.blackFlashChance(true, false));
        assertTrue(Interactions.blackFlashChance(false, true) > Interactions.blackFlashChance(false, false));
        assertTrue(Interactions.blackFlashChance(true, false) > Interactions.blackFlashChance(false, true));
    }

    @Test
    void multiplicadorDoBlackFlash() {
        assertEquals(2.5f, Interactions.blackFlashMultiplier(), EPS);
    }

    // ------------------------------------------------------------------ interações entre técnicas
    @Test
    void azulPuxaFugaEVermelhoDesviaDesmantelar() {
        assertTrue(Interactions.bluePullsFuga());
        assertTrue(Interactions.redDeflectsDismantle());
    }
}
