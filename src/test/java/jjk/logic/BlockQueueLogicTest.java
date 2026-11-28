package jjk.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Fila de blocos: orçamento por tick, duplicatas, ordem. */
class BlockQueueLogicTest {

    @Test
    void filaVaziaDrenaListaVazia() {
        BlockQueueLogic<String> q = new BlockQueueLogic<>(4);
        assertEquals(0, q.size());
        assertTrue(q.isEmpty());
        assertTrue(q.drain().isEmpty());
        assertEquals(0, q.size());
    }

    @Test
    void respeitaOOrcamentoPorTick() {
        BlockQueueLogic<Integer> q = new BlockQueueLogic<>(64);
        for (int i = 0; i < 200; i++) assertTrue(q.enqueue(i));
        assertEquals(200, q.size());
        assertEquals(64, q.drain().size());
        assertEquals(136, q.size());
        assertEquals(64, q.drain().size());
        assertEquals(64, q.drain().size());
        assertEquals(8, q.drain().size());
        assertEquals(0, q.size());
        assertTrue(q.drain().isEmpty());
    }

    @Test
    void drenaEmOrdemDeChegada() {
        BlockQueueLogic<Integer> q = new BlockQueueLogic<>(3);
        for (int i = 0; i < 8; i++) q.enqueue(i);
        assertEquals(List.of(0, 1, 2), q.drain());
        assertEquals(List.of(3, 4, 5), q.drain());
        assertEquals(List.of(6, 7), q.drain());
    }

    @Test
    void ordemGlobalEFifoMesmoIntercalandoEnqueueEDrain() {
        BlockQueueLogic<Integer> q = new BlockQueueLogic<>(5);
        List<Integer> saida = new ArrayList<>();
        int next = 0;
        for (int tick = 0; tick < 40; tick++) {
            for (int k = 0; k < (tick % 4) * 3; k++) q.enqueue(next++);
            List<Integer> lote = q.drain();
            assertTrue(lote.size() <= 5);
            saida.addAll(lote);
        }
        while (q.size() > 0) saida.addAll(q.drain());
        assertEquals(next, saida.size());
        for (int i = 0; i < saida.size(); i++) assertEquals(i, saida.get(i).intValue());
    }

    @Test
    void recusaDuplicatas() {
        BlockQueueLogic<String> q = new BlockQueueLogic<>(10);
        assertTrue(q.enqueue("a"));
        assertTrue(q.enqueue("b"));
        assertFalse(q.enqueue("a"));
        assertFalse(q.enqueue("b"));
        assertEquals(2, q.size());
        assertEquals(List.of("a", "b"), q.drain());
    }

    @Test
    void duplicataNaoMudaAPosicaoOriginal() {
        BlockQueueLogic<String> q = new BlockQueueLogic<>(10);
        q.enqueue("a");
        q.enqueue("b");
        q.enqueue("c");
        assertFalse(q.enqueue("a"));
        assertEquals(List.of("a", "b", "c"), q.drain());
    }

    @Test
    void duplicataUsaEqualsNaoIdentidade() {
        record Pos(int x, int y, int z) {}
        BlockQueueLogic<Pos> q = new BlockQueueLogic<>(10);
        assertTrue(q.enqueue(new Pos(1, 2, 3)));
        assertFalse(q.enqueue(new Pos(1, 2, 3)));
        assertTrue(q.enqueue(new Pos(1, 2, 4)));
        assertEquals(2, q.size());
    }

    @Test
    void itemDrenadoPodeVoltarParaAFila() {
        BlockQueueLogic<String> q = new BlockQueueLogic<>(1);
        q.enqueue("a");
        q.enqueue("b");
        assertEquals(List.of("a"), q.drain());
        assertTrue(q.enqueue("a"));
        assertFalse(q.enqueue("b"));
        assertEquals(List.of("b"), q.drain());
        assertEquals(List.of("a"), q.drain());
    }

    @Test
    void nullNaoEntra() {
        BlockQueueLogic<String> q = new BlockQueueLogic<>(2);
        assertFalse(q.enqueue(null));
        assertEquals(0, q.size());
        assertFalse(q.contains(null));
    }

    @Test
    void orcamentoInvalidoViraUm() {
        BlockQueueLogic<Integer> zero = new BlockQueueLogic<>(0);
        BlockQueueLogic<Integer> neg = new BlockQueueLogic<>(-7);
        assertEquals(1, zero.budget());
        assertEquals(1, neg.budget());
        for (int i = 0; i < 3; i++) {
            zero.enqueue(i);
            neg.enqueue(i);
        }
        assertEquals(List.of(0), zero.drain());
        assertEquals(List.of(0), neg.drain());
        assertEquals(2, zero.size());
    }

    @Test
    void drainComOrcamentoExplicito() {
        BlockQueueLogic<Integer> q = new BlockQueueLogic<>(64);
        for (int i = 0; i < 10; i++) q.enqueue(i);
        assertEquals(List.of(0, 1), q.drain(2));
        assertTrue(q.drain(0).isEmpty());
        assertTrue(q.drain(-1).isEmpty());
        assertEquals(8, q.size());
        assertEquals(8, q.drain(1000).size());
    }

    @Test
    void containsEClear() {
        BlockQueueLogic<String> q = new BlockQueueLogic<>(2);
        q.enqueue("a");
        assertTrue(q.contains("a"));
        assertFalse(q.contains("z"));
        q.clear();
        assertEquals(0, q.size());
        assertFalse(q.contains("a"));
        assertTrue(q.enqueue("a"));
    }

    @Test
    void listaDrenadaEIndependenteDaFila() {
        BlockQueueLogic<String> q = new BlockQueueLogic<>(2);
        q.enqueue("a");
        List<String> lote = q.drain();
        lote.add("x");
        assertEquals(0, q.size());
    }

    @Test
    void esferaGrandeEsvaziaNoNumeroCertoDeTicks() {
        BlockQueueLogic<Long> q = new BlockQueueLogic<>(64);
        int total = 0;
        int r = 8;
        for (int x = -r; x <= r; x++) for (int y = -r; y <= r; y++) for (int z = -r; z <= r; z++) {
            if (x * x + y * y + z * z <= r * r) {
                long key = ((long) (x + 512) << 40) | ((long) (y + 512) << 20) | (z + 512);
                assertTrue(q.enqueue(key));
                total++;
            }
        }
        int ticks = 0;
        int drenados = 0;
        while (q.size() > 0) {
            List<Long> lote = q.drain();
            assertTrue(lote.size() <= 64);
            drenados += lote.size();
            ticks++;
        }
        assertEquals(total, drenados);
        assertEquals((total + 63) / 64, ticks);
    }
}
