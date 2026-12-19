package com.onehumanawa.cfhcore.content.slate.core.compat.maps;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.map.MapAction;
import com.onehumanawa.cfhcore.content.slate.core.map.MapSpots;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateLabel;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateToasts;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateToggle;
import com.onehumanawa.cfhcore.content.slate.core.widget.popup.MenuPopup;
import com.onehumanawa.cfhcore.content.slate.core.widget.popup.Popups;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import org.jetbrains.annotations.Nullable;

public final class MapMenus {
   public static MapSpots.Spot spot(String dimension, int x, int y, int z) {
      if (y != Integer.MIN_VALUE) {
         return new MapSpots.Spot(dimension, x, y, z);
      } else {
         ClientLevel level = Minecraft.getInstance().level;
         if (level != null
            && level.dimension().location().toString().equals(dimension)
            && level.hasChunk(x >> 4, z >> 4)
            && !level.dimensionType().hasCeiling()) {
            int top = level.getHeight(Types.MOTION_BLOCKING, x, z);
            if (top > level.getMinBuildHeight()) {
               return new MapSpots.Spot(dimension, x, top, z);
            }
         }

         return new MapSpots.Spot(dimension, x, Integer.MIN_VALUE, z);
      }
   }

   public static List<MapAction> at(MapSpots.Spot spot, @Nullable MapSpots.Area area) {
      return !MapSpots.any() ? List.of() : MapSpots.at(spot, area != null && area.chunks() > 1 ? area : null);
   }

   public static void run(MapAction action) {
      if (!action.enabled()) {
         if (action.tip() != null) {
            SlateToasts.show(action.label(), action.tip(), Icon.INFO);
         }
      } else {
         try {
            action.run().run();
         } catch (RuntimeException var2) {
            Slate.LOGGER.warn("[Slate] the map action {} threw: {}", action.id(), var2.toString());
         }
      }
   }

   public static String plain(MapAction action) {
      String label = action.label().getString();
      return action.enabled() ? label : Component.translatable("slate.maps.menu.unavailable", new Object[]{label}).getString();
   }

   public static List<MapAction> hideActions(MapPins.Pin pin) {
      String id = pin.id;
      String group = pin.group();
      return List.of(
         MapAction.of("hide", Component.translatable("slate.maps.hide.this"), Icon.EYE_OFF, () -> MapPins.setPlaceShown(id, false)),
         MapAction.of(
            "hide_group",
            Component.translatable("slate.maps.hide.group", new Object[]{MapPins.groupName(group)}),
            Icon.EYE_OFF,
            () -> MapPins.setShown(group, false)
         )
      );
   }

   public static Component hereLabel() {
      return Component.translatable("slate.maps.here");
   }

   public static Component placesLabel() {
      return Component.translatable("slate.maps.places");
   }

   public static void places() {
      Minecraft mc = Minecraft.getInstance();
      int x = (int)(mc.mouseHandler.xpos() * (double)mc.getWindow().getGuiScaledWidth() / (double)Math.max(1, mc.getWindow().getScreenWidth()));
      int y = (int)(mc.mouseHandler.ypos() * (double)mc.getWindow().getGuiScaledHeight() / (double)Math.max(1, mc.getWindow().getScreenHeight()));
      places(x, y, -1);
   }

   private static void places(int x, int y, int highlight) {
      List<String> groups = MapPins.groups();
      if (!groups.isEmpty()) {
         List<MenuPopup.Item> items = new ArrayList<>();

         for (int i = 0; i < groups.size(); i++) {
            String group = groups.get(i);
            boolean shown = MapPins.shown(group);
            int row = i;
            items.add(new MenuPopup.Item(MapPins.groupName(group), MapPins.groupIcon(group), true, shown, false, false, () -> {
               MapPins.setShown(group, !shown);
               places(x, y, row);
            }));
         }

         List<MapPins.Hidden> singles = MapPins.hiddenPlaces();
         if (!singles.isEmpty()) {
            items.add(MenuPopup.Item.sep());

            for (MapPins.Hidden one : singles) {
               items.add(
                  new MenuPopup.Item(
                     Component.translatable("slate.maps.places.show_one", new Object[]{one.name()}), Icon.EYE, true, false, false, false, () -> {
                        MapPins.setPlaceShown(one.id(), true);
                        places(x, y, -1);
                     }
                  )
               );
            }
         }

         if (MapsCompat.drawsInWorld()) {
            boolean on = MapPins.inWorld();
            int row = items.size() + 1;
            items.add(MenuPopup.Item.sep());
            items.add(new MenuPopup.Item(Component.translatable("slate.maps.places.in_world"), Icon.EYE, true, on, false, false, () -> {
               MapPins.setInWorld(!on);
               places(x, y, row);
            }));
         }

         Popups.open(new MenuPopup(x, y, items, 110).highlight(highlight));
      }
   }

   public static Component settingsTitle() {
      return Component.translatable("slate.maps.settings");
   }

   public static List<AbstractWidget> settingRows(int width) {
      if (MapsCompat.attached() && MapPins.any()) {
         List<AbstractWidget> rows = new ArrayList<>();
         rows.add(new SlateLabel(0, 0, width, Component.translatable("slate.maps.settings.hint")).style(SlateLabel.Style.MUTED).wrap(true));

         for (String group : MapPins.groups()) {
            rows.add(new SlateToggle(0, 0, width, MapPins.groupName(group), MapPins.shown(group), shown -> MapPins.setShown(group, shown)));
         }

         List<MapPins.Hidden> singles = MapPins.hiddenPlaces();
         if (!singles.isEmpty()) {
            rows.add(new SlateLabel(0, 0, width, Component.translatable("slate.maps.settings.hidden")).style(SlateLabel.Style.MUTED).wrap(true));

            for (MapPins.Hidden one : singles) {
               rows.add(new SlateToggle(0, 0, width, Component.literal(one.name()), false, shown -> MapPins.setPlaceShown(one.id(), shown)));
            }
         }

         if (MapsCompat.drawsInWorld()) {
            rows.add(
               new SlateToggle(0, 0, width, Component.translatable("slate.maps.places.in_world"), MapPins.inWorld(), MapPins::setInWorld)
                  .tip(Component.translatable("slate.maps.places.in_world.tip"))
            );
         }

         return rows;
      } else {
         return List.of();
      }
   }

   private MapMenus() {
   }
}
