package com.onehumanawa.cfhcore.content.slate.core.compat.maps;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.event.SlateEvents;
import com.onehumanawa.cfhcore.content.slate.core.platform.SlatePlatform;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class MapsCompat {
   private static final String[] MINIMAP_MODS = new String[]{"xaerominimap", "xaerominimapfair", "xaerobetterpvp", "xaerobetterpvpfair"};
   private static final List<PlaceBridge> WAITING = new CopyOnWriteArrayList<>();
   private static final List<PlaceBridge> ATTACHED = new CopyOnWriteArrayList<>();
   private static boolean listening;
   private static volatile boolean inWorld;
   private static boolean menuBroken;



   public static void register(PlaceBridge bridge) {
      WAITING.add(bridge);
      listen();
   }

   private static synchronized void listen() {
      if (!listening) {
         listening = true;
         SlateEvents.CLIENT_TICK_END.register(MapsCompat::tick);
      }
   }

   private static void add(String id, Supplier<PlaceBridge> make) {
      try {
         WAITING.add(make.get());
      } catch (Throwable var3) {
         Slate.LOGGER.warn("[Slate] {} is installed but not as this version knows it; Slate's places are not shown on its map ({})", id, var3.toString());
      }
   }

   private static void tick() {
      for (PlaceBridge bridge : WAITING) {
         try {
            if (bridge.attach()) {
               WAITING.remove(bridge);
               ATTACHED.add(bridge);
               if (bridge instanceof MapsCompat.WorldPins) {
                  inWorld = true;
               }

               Slate.LOGGER.info("[Slate] places and map actions are on {}", bridge.id());
            }
         } catch (Throwable var3) {
            fail(bridge, var3);
         }
      }

      if (!ATTACHED.isEmpty()) {
         if (MapPins.update()) {
            each(PlaceBridge::pinsChanged);
            if (MapPins.pins().isEmpty()) {
               PinImages.clear();
            }
         }

         each(PlaceBridge::tick);
      }
   }

   private static void each(Consumer<PlaceBridge> call) {
      for (PlaceBridge bridge : ATTACHED) {
         try {
            call.accept(bridge);
         } catch (Throwable var4) {
            fail(bridge, var4);
         }
      }
   }

   private static void fail(PlaceBridge bridge, Throwable t) {
      WAITING.remove(bridge);
      ATTACHED.remove(bridge);
      Slate.LOGGER.warn("[Slate] {} has changed since this version was made; Slate's places are no longer shown on its map ({})", bridge.id(), t.toString());

      try {
         bridge.abandon();
      } catch (Throwable var5) {
      }

      boolean world = false;

      for (PlaceBridge b : ATTACHED) {
         world |= b instanceof MapsCompat.WorldPins;
      }

      inWorld = world;
   }

   public static boolean drawsInWorld() {
      return inWorld;
   }

   static boolean attached() {
      return !ATTACHED.isEmpty();
   }

   @Nullable
   static PlaceBridge bridge(String id) {
      for (PlaceBridge b : ATTACHED) {
         if (b.id().equals(id)) {
            return b;
         }
      }

      for (PlaceBridge bx : WAITING) {
         if (bx.id().equals(id)) {
            return bx;
         }
      }

      return null;
   }

   static String describe() {
      StringBuilder out = new StringBuilder();
      out.append(MapPins.pins().size()).append(" pins in groups ").append(MapPins.groups());

      for (PlaceBridge b : ATTACHED) {
         String holds = b.describe();
         out.append("; ").append(b.id()).append(holds.isEmpty() ? " (draws what there is)" : ": " + holds);
      }

      for (PlaceBridge b : WAITING) {
         out.append("; ").append(b.id()).append(": waiting for its mod");
      }

      return out.toString();
   }

   public static void xaeroMapMenu(Object screen, ArrayList<?> options, int x, int y, int z, @Nullable ResourceKey<Level> dimension, @Nullable int[] selection) {
      if (!menuBroken) {
         if (bridge("xaeroworldmap") instanceof MapsCompat.XaeroMenu menu) {
            try {
               menu.menu(screen, options, x, y, z, dimension, selection);
            } catch (Throwable var10) {
               menuBroken = true;
               Slate.LOGGER
                  .warn("[Slate] Xaero's World Map has changed since this version was made; Slate adds nothing to its right-click menu ({})", var10.toString());
            }
         }
      }
   }

   private MapsCompat() {
   }

   public interface WorldPins {
   }



   public interface XaeroMenu {
      void menu(Object var1, ArrayList<?> var2, int var3, int var4, int var5, @Nullable ResourceKey<Level> var6, @Nullable int[] var7);
   }
}
