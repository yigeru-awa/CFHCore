package com.onehumanawa.cfhcore.foundation.optimization.algorithm;

import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;

/** Search the same exclusive slot endpoints captured by NeoForge's constructor. */
public final class IndexedCombinedInventory extends CombinedInvWrapper {
    private final boolean monotonic;

    public static CombinedInvWrapper create(IItemHandlerModifiable[] handlers) {
        return handlers.length < 8 ? new CombinedInvWrapper(handlers) : new IndexedCombinedInventory(handlers);
    }

    private IndexedCombinedInventory(IItemHandlerModifiable[] handlers) {
        super(handlers);
        int previous = 0;
        boolean ordered = true;
        for (int end : baseIndex) {
            if (end < previous) {
                ordered = false;
                break;
            }
            previous = end;
        }
        monotonic = ordered;
    }

    @Override
    protected int getIndexForSlot(int slot) {
        if (!monotonic) {
            return super.getIndexForSlot(slot);
        }
        if (slot < 0 || slot >= slotCount) {
            return -1;
        }
        int lo = 0;
        int hi = baseIndex.length - 1;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (slot < baseIndex[mid]) {
                hi = mid;
            } else {
                lo = mid + 1;
            }
        }
        return lo;
    }
}
