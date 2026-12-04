package com.onehumanawa.cfhcore.foundation.optimization.algorithm;

import java.util.ArrayDeque;
import java.util.ArrayList;

/** List-shaped adapter for the two private BFS work queues; they only use add, isEmpty and remove(0). */
public final class PipeFrontier<E> extends ArrayList<E> {
    private final ArrayDeque<E> queue = new ArrayDeque<>(8);

    @Override public boolean add(E value) { return queue.offerLast(value); }
    @Override public boolean isEmpty() { return queue.isEmpty(); }
    @Override public int size() { return queue.size(); }

    @Override
    public E remove(int index) {
        if (index != 0 || queue.isEmpty()) {
            throw new IndexOutOfBoundsException(index);
        }
        return queue.removeFirst();
    }
}
