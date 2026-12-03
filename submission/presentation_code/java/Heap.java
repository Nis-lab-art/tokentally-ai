package tokentally.util;

import java.util.ArrayList;
import java.util.Comparator;

/**
 * Binary heap ordered by a comparator. The item the comparator puts first is always on top, so
 * the same class is a min heap or a max heap depending on the comparator.
 *
 * <p>Four features use it through {@link #top}: spell checking (closest words), word completion
 * (most frequent words), page ranking (best pages) and the cost calculator (cheapest models).
 *
 * @author Nishan Giri
 */
public class Heap<T> {

    // the tree is stored in a list: the children of index i are 2i+1 and 2i+2
    private final ArrayList<T> items = new ArrayList<>();
    private final Comparator<T> order;

    /**
     * An empty heap.
     *
     * @param order the item this comparator puts first comes out first
     */
    public Heap(Comparator<T> order) {
        this.order = order;
    }

    /** Number of items in the heap. */
    public int size() {
        return items.size();
    }

    /** Whether the heap has no items. */
    public boolean isEmpty() {
        return items.isEmpty();
    }

    /** The top item without taking it out, or {@code null} when the heap is empty. */
    public T peek() {
        return items.isEmpty() ? null : items.get(0);
    }

    /**
     * Adds an item: put it at the end, then swap it with its parent while it comes before the
     * parent ("sift up"). O(log n).
     */
    public void push(T item) {
        items.add(item);
        int i = items.size() - 1;
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (order.compare(items.get(i), items.get(parent)) >= 0) {
                break;
            }
            swap(i, parent);
            i = parent;
        }
    }

    /**
     * Takes the top item out: move the last item to the top, then swap it with its better child
     * until both children come after it ("sift down"). O(log n).
     *
     * @return the top item, or {@code null} when the heap is empty
     */
    public T pop() {
        if (items.isEmpty()) {
            return null;
        }
        T top = items.get(0);
        T last = items.remove(items.size() - 1);
        if (!items.isEmpty()) {
            items.set(0, last);
            int i = 0;
            while (true) {
                int left = 2 * i + 1;
                int right = left + 1;
                int best = i;
                if (left < items.size() && order.compare(items.get(left), items.get(best)) < 0) {
                    best = left;
                }
                if (right < items.size() && order.compare(items.get(right), items.get(best)) < 0) {
                    best = right;
                }
                if (best == i) {
                    break;
                }
                swap(i, best);
                i = best;
            }
        }
        return top;
    }

    /**
     * The k best items, best first ("top k"). The heap never holds more than k items: it keeps the
     * worst of the current best k on top, and when an item makes it hold k + 1, that worst one is
     * popped. So n items cost O(n log k) time and O(k) memory, not O(n log n) like sorting them all.
     *
     * @param items the candidates
     * @param k how many to keep; 0 or less gives an empty list
     * @param best puts the better item first
     * @return at most k items, the best first
     */
    public static <T> ArrayList<T> top(Iterable<T> items, int k, Comparator<T> best) {
        ArrayList<T> out = new ArrayList<>();
        if (k <= 0) {
            return out;
        }
        // reversed order: the worst of the kept items is on top, ready to drop out
        Heap<T> kept = new Heap<>(best.reversed());
        for (T item : items) {
            kept.push(item);
            if (kept.size() > k) {
                kept.pop();
            }
        }
        // the heap gives the worst first, so fill the list from the back
        for (int i = 0; i < kept.size(); i++) {
            out.add(null);
        }
        for (int i = out.size() - 1; i >= 0; i--) {
            out.set(i, kept.pop());
        }
        return out;
    }

    private void swap(int a, int b) {
        T t = items.get(a);
        items.set(a, items.get(b));
        items.set(b, t);
    }
}
