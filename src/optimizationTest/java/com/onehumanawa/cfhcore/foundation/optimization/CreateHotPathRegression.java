package com.onehumanawa.cfhcore.foundation.optimization;

import com.onehumanawa.cfhcore.foundation.optimization.algorithm.ChainRouteBatch;
import com.onehumanawa.cfhcore.foundation.optimization.algorithm.ContraptionLightSections;
import com.onehumanawa.cfhcore.foundation.optimization.algorithm.IndexedCombinedInventory;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorRoutingTable;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorRoutingTable.RoutingTableEntry;
import it.unimi.dsi.fastutil.longs.LongArraySet;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;
import org.apache.commons.lang3.mutable.MutableInt;

/** Three fixed cases; Create itself supplies the untransformed routing reference. */
public final class CreateHotPathRegression {
    public static void main(String[] args) {
        routingAdvertisement();
        lightSectionOrder();
        combinedInventoryBoundary();
        System.out.println("PASS: routing advertisement, contraption light sections, combined inventory boundary (3 cases)");
    }

    private static void routingAdvertisement() {
        var source = new ChainConveyorRoutingTable();
        var step = new BlockPos(2, 0, -1);
        for (int i = 0; i < 16; i++) {
            source.entriesByDistance.add(new RoutingTableEntry("s" + i, i, BlockPos.ZERO, new MutableInt(40), true));
        }
        var original = destination(step);
        var batch = destination(step);
        var priorList = batch.entriesByDistance;
        var refreshed = priorList.getFirst().timeout();
        source.advertiseTo(step, original);
        require(ChainRouteBatch.advertise(source, batch, step) && batch.entriesByDistance == priorList
                && batch.changed == original.changed && batch.entriesByDistance.equals(original.entriesByDistance)
                && refreshed == batch.entriesByDistance.getFirst().timeout() && refreshed.intValue() == 100,
                "route ordering, expiry, or in-place update differs");
    }

    private static ChainConveyorRoutingTable destination(BlockPos step) {
        var table = new ChainConveyorRoutingTable();
        var back = step.multiply(-1);
        table.entriesByDistance.add(new RoutingTableEntry("s0", 1, back, new MutableInt(40), false));
        table.entriesByDistance.add(new RoutingTableEntry("obsolete", 1, back, new MutableInt(40), false));
        for (int i = 1; i < 16; i++) {
            table.entriesByDistance.add(new RoutingTableEntry("t" + i, i + 1, BlockPos.ZERO, new MutableInt(90), true));
        }
        return table;
    }

    private static void lightSectionOrder() {
        int edge = 1 << 21;
        var original = new LongArraySet();
        for (int x = edge - 1; x <= edge + 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    original.add(SectionPos.asLong(x, y, z));
                }
            }
        }
        var batch = ContraptionLightSections.collect(edge - 1, -1, -1, edge + 1, 1, 1);
        require(batch != null && Arrays.equals(original.toLongArray(), batch.toLongArray()), "section order differs");
    }

    private static void combinedInventoryBoundary() {
        var handlers = new IItemHandlerModifiable[9];
        for (int i = 0; i < handlers.length; i++) {
            handlers[i] = new Probe(i, i == 3 || i == 4 ? 0 : 2);
        }
        var original = new CombinedInvWrapper(handlers);
        var batch = IndexedCombinedInventory.create(handlers);
        require(batch instanceof IndexedCombinedInventory && original.getSlots() == batch.getSlots()
                && original.getSlotLimit(6) == batch.getSlotLimit(6), "slot after empty child inventories differs");
    }

    private record Probe(int index, int getSlots) implements IItemHandlerModifiable {
        @Override public int getSlotLimit(int slot) { return (index << 8) | slot; }
        @Override public ItemStack getStackInSlot(int slot) { throw new UnsupportedOperationException(); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { throw new UnsupportedOperationException(); }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { throw new UnsupportedOperationException(); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { throw new UnsupportedOperationException(); }
        @Override public void setStackInSlot(int slot, ItemStack stack) { throw new UnsupportedOperationException(); }
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
