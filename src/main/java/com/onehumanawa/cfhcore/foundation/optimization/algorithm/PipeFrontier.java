package com.onehumanawa.cfhcore.foundation.optimization.algorithm;

import java.util.ArrayDeque;
import java.util.ArrayList;

/** List-shaped adapter for Create's pipe and track BFS work queues. */
public final class PipeFrontier<E> extends ArrayList<E> {
	private final ArrayDeque<E> queue = new ArrayDeque<>(8);

	@Override public boolean add(E value) { return queue.offerLast(value); }
	@Override public boolean isEmpty() { return queue.isEmpty(); }
	@Override public int size() { return queue.size(); }
	@Override public void clear() { queue.clear(); }

	@Override
	public E remove(int index) {
		if (index != 0 || queue.isEmpty()) {
			throw new IndexOutOfBoundsException(index);
		}
		return queue.removeFirst();
	}
}
