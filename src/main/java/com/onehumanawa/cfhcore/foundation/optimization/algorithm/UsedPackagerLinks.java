package com.onehumanawa.cfhcore.foundation.optimization.algorithm;

import com.simibubi.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import java.util.ArrayList;
import java.util.IdentityHashMap;

/** Append-only scratch list inside the order planner, indexed after the small-list cutoff. */
public final class UsedPackagerLinks extends ArrayList<LogisticallyLinkedBehaviour> {
    private static final int INDEX_THRESHOLD = 16;
    private IdentityHashMap<LogisticallyLinkedBehaviour, Integer> firstIndex;

    @Override
    public int indexOf(Object queried) {
        if (size() < INDEX_THRESHOLD || queried == null || queried.getClass() != LogisticallyLinkedBehaviour.class) {
            return super.indexOf(queried);
        }
        if (firstIndex == null) {
            var index = new IdentityHashMap<LogisticallyLinkedBehaviour, Integer>(size());
            for (int i = 0; i < size(); i++) {
                index.putIfAbsent(get(i), i);
            }
            firstIndex = index;
        }
        return firstIndex.getOrDefault(queried, -1);
    }

    @Override
    public boolean add(LogisticallyLinkedBehaviour link) {
        int index = size();
        boolean added = super.add(link);
        if (firstIndex != null) {
            firstIndex.putIfAbsent(link, index);
        }
        return added;
    }
}
