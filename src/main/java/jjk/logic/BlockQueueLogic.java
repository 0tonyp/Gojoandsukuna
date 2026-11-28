package jjk.logic;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Fila FIFO sem duplicatas com orçamento por tick (usada pelo BlockBreaker para distribuir a quebra de blocos).
 * Não é thread-safe: use só na thread do servidor. Sem Minecraft.
 */
public final class BlockQueueLogic<T> {
    private final int perTickBudget;
    private final LinkedHashSet<T> queue = new LinkedHashSet<>();

    /** perTickBudget &lt; 1 é tratado como 1 (a fila sempre anda). */
    public BlockQueueLogic(int perTickBudget) {
        this.perTickBudget = Math.max(1, perTickBudget);
    }

    /** false se o item é null ou já está na fila (a posição original é mantida). */
    public boolean enqueue(T item) {
        if (item == null) return false;
        return queue.add(item);
    }

    /** Remove e devolve, em ordem de chegada, no máximo perTickBudget itens. */
    public List<T> drain() {
        return drain(perTickBudget);
    }

    /** Igual a drain(), mas com orçamento explícito (ex.: config alterada em jogo). max &lt;= 0 → lista vazia. */
    public List<T> drain(int max) {
        int n = Math.min(Math.max(0, max), queue.size());
        List<T> out = new ArrayList<>(n);
        Iterator<T> it = queue.iterator();
        while (out.size() < n && it.hasNext()) {
            out.add(it.next());
            it.remove();
        }
        return out;
    }

    public int size() {
        return queue.size();
    }

    public boolean isEmpty() {
        return queue.isEmpty();
    }

    public boolean contains(T item) {
        return item != null && queue.contains(item);
    }

    public int budget() {
        return perTickBudget;
    }

    public void clear() {
        queue.clear();
    }
}
