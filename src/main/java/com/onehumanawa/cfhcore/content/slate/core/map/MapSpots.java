package com.onehumanawa.cfhcore.content.slate.core.map;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jetbrains.annotations.Nullable;

public final class MapSpots {
   public static final int NO_Y = Integer.MIN_VALUE;
   private static final List<MapSpots.Provider> PROVIDERS = new CopyOnWriteArrayList<>();

   public static void register(MapSpots.Provider provider) {
      PROVIDERS.add(provider);
   }

   public static boolean any() {
      return !PROVIDERS.isEmpty();
   }

   public static List<MapAction> in(MapSpots.Area area) {
      List<MapAction> out = new ArrayList<>();

      for (MapSpots.Provider p : PROVIDERS) {
         try {
            out.addAll(p.in(area));
         } catch (RuntimeException var5) {
            Slate.LOGGER.warn("[Slate] map selection actions of {} threw: {}", p.id(), var5.toString());
         }
      }

      return out;
   }

   public static List<MapAction> at(MapSpots.Spot spot) {
      List<MapAction> out = new ArrayList<>();

      for (MapSpots.Provider p : PROVIDERS) {
         try {
            out.addAll(p.at(spot));
         } catch (RuntimeException var5) {
            Slate.LOGGER.warn("[Slate] map spot actions of {} threw: {}", p.id(), var5.toString());
         }
      }

      return out;
   }

   public static List<MapAction> at(MapSpots.Spot spot, @Nullable MapSpots.Area area) {
      List<MapAction> out = new ArrayList<>();
      Map<MapSpots.Provider, Set<String>> marked = new IdentityHashMap<>();
      if (area != null) {
         for (MapSpots.Provider p : PROVIDERS) {
            try {
               List<MapAction> offered = p.in(area);
               if (!offered.isEmpty()) {
                  Set<String> ids = new HashSet<>();

                  for (MapAction a : offered) {
                     ids.add(a.id());
                  }

                  out.addAll(offered);
                  marked.put(p, ids);
               }
            } catch (RuntimeException var11) {
               Slate.LOGGER.warn("[Slate] map selection actions of {} threw: {}", p.id(), var11.toString());
            }
         }
      }

      for (MapSpots.Provider p : PROVIDERS) {
         try {
            Set<String> ids = marked.get(p);

            for (MapAction a : p.at(spot)) {
               if (ids == null || !ids.contains(a.id())) {
                  out.add(a);
               }
            }
         } catch (RuntimeException var10) {
            Slate.LOGGER.warn("[Slate] map spot actions of {} threw: {}", p.id(), var10.toString());
         }
      }

      return out;
   }

   private MapSpots() {
   }

   public static record Area(String dimension, int minChunkX, int minChunkZ, int maxChunkX, int maxChunkZ) {
      public int chunks() {
         return (this.maxChunkX - this.minChunkX + 1) * (this.maxChunkZ - this.minChunkZ + 1);
      }
   }

   public interface Provider {
      String id();

      List<MapAction> at(MapSpots.Spot var1);

      default List<MapAction> in(MapSpots.Area area) {
         return List.of();
      }
   }

   public static record Spot(String dimension, int x, int y, int z) {
      public boolean hasY() {
         return this.y != Integer.MIN_VALUE;
      }

      public int chunkX() {
         return this.x >> 4;
      }

      public int chunkZ() {
         return this.z >> 4;
      }
   }
}
