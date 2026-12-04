package com.onehumanawa.cfhcore.foundation.optimization.algorithm;

import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorRoutingTable;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorRoutingTable.RoutingTableEntry;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import org.apache.commons.lang3.mutable.MutableInt;

/** Bulk merge for Create's ordered advertisement lists. Small lists stay on Create's path. */
public final class ChainRouteBatch {
    private static final int MIN_SOURCE = 8;
    private static final int MIN_DESTINATION = 16;

    private ChainRouteBatch() {}

    public static boolean advertise(ChainConveyorRoutingTable from, ChainConveyorRoutingTable to, BlockPos connection) {
        List<RoutingTableEntry> source = from.entriesByDistance;
        List<RoutingTableEntry> destination = to.entriesByDistance;
        if (source == null || destination == null || source == destination
                || source.getClass() != ArrayList.class || destination.getClass() != ArrayList.class
                || connection == null || connection.getClass() != BlockPos.class
                || source.size() < MIN_SOURCE || destination.size() < MIN_DESTINATION
                || !supported(source, true) || !supported(destination, false)) {
            return false;
        }

        BlockPos back = connection.multiply(-1);
        var firstByPort = new Object2ObjectOpenHashMap<String, RoutingTableEntry>(destination.size());
        for (RoutingTableEntry old : destination) {
            firstByPort.putIfAbsent(old.port(), old);
        }

        ArrayList<RoutingTableEntry> accepted = null;
        for (RoutingTableEntry entry : source) {
            if (!entry.endOfRoute() && connection.equals(entry.nextConnection())) {
                continue;
            }
            int distance = entry.distance() + 1;
            RoutingTableEntry first = firstByPort.get(entry.port());
            if (first != null && first.distance() <= distance) {
                if (first.distance() == distance && first.nextConnection().equals(back)) {
                    first.timeout().setValue(ChainConveyorRoutingTable.ENTRY_TIMEOUT);
                }
                continue;
            }

            RoutingTableEntry next = entry.copyForNeighbour(connection);
            if (accepted == null) {
                accepted = new ArrayList<>();
            }
            accepted.add(next);
            firstByPort.put(next.port(), next);
        }

        if (accepted != null) {
            // Append once and merge backwards into the same list. Equal-distance old entries
            // precede the new entries, so on a reverse traversal the new entries are written first.
            int oldSize = destination.size();
            ((ArrayList<RoutingTableEntry>) destination).ensureCapacity(oldSize + accepted.size());
            for (RoutingTableEntry next : accepted) {
                destination.add(next);
            }
            int oldIndex = oldSize - 1;
            int newIndex = accepted.size() - 1;
            int output = destination.size() - 1;
            while (newIndex >= 0) {
                RoutingTableEntry next = accepted.get(newIndex);
                if (oldIndex >= 0 && destination.get(oldIndex).distance() > next.distance()) {
                    destination.set(output--, destination.get(oldIndex--));
                } else {
                    destination.set(output--, next);
                    newIndex--;
                }
            }
            to.changed = true;
        }

        destination.removeIf(entry -> entry.timeout().intValue() < ChainConveyorRoutingTable.ENTRY_TIMEOUT
                && !entry.endOfRoute() && back.equals(entry.nextConnection()));
        return true;
    }

    private static boolean supported(List<RoutingTableEntry> entries, boolean forNeighbour) {
        int previous = Integer.MIN_VALUE;
        for (RoutingTableEntry entry : entries) {
            if (entry == null || entry.distance() < previous || (forNeighbour && entry.distance() == Integer.MAX_VALUE)
                    || entry.port() == null || entry.nextConnection() == null
                    || entry.nextConnection().getClass() != BlockPos.class
                    || entry.timeout() == null || entry.timeout().getClass() != MutableInt.class) {
                return false;
            }
            previous = entry.distance();
        }
        return true;
    }
}
