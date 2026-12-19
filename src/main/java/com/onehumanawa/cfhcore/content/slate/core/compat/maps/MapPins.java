package com.onehumanawa.cfhcore.content.slate.core.compat.maps;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.map.MapPoint;
import com.onehumanawa.cfhcore.content.slate.core.map.MapPoints;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

public final class MapPins {
   private static final Map<String, MapPins.Pin> BY_ID = new HashMap<>();
   private static List<MapPins.Pin> pins = List.of();
   private static List<String> groups = List.of();
   private static List<MapPins.Hidden> hidden = List.of();
   private static int seen = -1;
   private static boolean choiceChanged;
   private static int version;

   public static List<MapPins.Pin> pins() {
      return pins;
   }

   public static List<String> groups() {
      return groups;
   }

   public static List<MapPins.Hidden> hiddenPlaces() {
      if (hidden.isEmpty()) {
         return hidden;
      } else {
         List<String> ones = MapPlacesConfig.get().hiddenPlaces;
         List<MapPins.Hidden> now = new ArrayList<>(hidden.size());

         for (MapPins.Hidden one : hidden) {
            if (ones.contains(one.id())) {
               now.add(one);
            }
         }

         return now;
      }
   }

   public static int version() {
      return version;
   }

   public static boolean any() {
      return !groups.isEmpty();
   }

   static boolean update() {
      int revision = MapPoints.revision();
      if (revision == seen && !choiceChanged) {
         return false;
      } else {
         seen = revision;
         choiceChanged = false;
         List<MapPoint> points = MapPoints.all();
         List<String> known = new ArrayList<>();
         List<String> own = new ArrayList<>();
         List<MapPins.Pin> next = new ArrayList<>(points.size());
         Map<String, MapPins.Pin> keep = new HashMap<>();
         MapPlacesConfig choice = points.isEmpty() ? null : MapPlacesConfig.get();
         List<String> hiddenGroups = choice == null ? List.of() : choice.hiddenGroups;
         List<String> hiddenOnes = choice == null ? List.of() : choice.hiddenPlaces;
         List<MapPins.Hidden> single = new ArrayList<>();
         boolean changed = false;

         for (MapPoint point : points) {
            if (point != null && point.id() != null && !keep.containsKey(point.id())) {
               String group = point.group();
               if (!known.contains(group) && !own.contains(group)) {
                  (order(group) < 4 ? known : own).add(group);
               }

               if (!hiddenGroups.contains(group)) {
                  if (hiddenOnes.contains(point.id())) {
                     single.add(new MapPins.Hidden(point.id(), point.label().getString(), group));
                  } else {
                     MapPins.Pin pin = BY_ID.get(point.id());
                     if (pin == null) {
                        pin = new MapPins.Pin(point);
                        changed = true;
                     } else if (!pin.point.equals(point)) {
                        pin.set(point);
                        changed = true;
                     }

                     keep.put(pin.id, pin);
                     next.add(pin);
                  }
               }
            }
         }

         known.sort((a, b) -> Integer.compare(order(a), order(b)));
         known.addAll(own);
         changed |= next.size() != pins.size() || !known.equals(groups) || !single.equals(hidden);

         for (int i = 0; !changed && i < next.size(); i++) {
            changed = next.get(i) != pins.get(i);
         }

         BY_ID.clear();
         BY_ID.putAll(keep);
         pins = List.copyOf(next);
         groups = List.copyOf(known);
         hidden = List.copyOf(single);
         if (changed) {
            version++;
         }

         return changed;
      }
   }

   private static int order(String group) {
      return switch (group) {
         case "homes" -> 0;
         case "warps" -> 1;
         case "spawn" -> 2;
         case "deaths" -> 3;
         default -> 4;
      };
   }

   public static boolean shown(String group) {
      return !MapPlacesConfig.get().hiddenGroups.contains(group);
   }

   public static void setShown(String group, boolean shown) {
      MapPlacesConfig config = MapPlacesConfig.get();
      if (shown != !config.hiddenGroups.contains(group)) {
         if (shown) {
            config.hiddenGroups.remove(group);
         } else {
            config.hiddenGroups.add(group);
         }

         MapPlacesConfig.save();
         choiceChanged = true;
      }
   }

   public static boolean placeShown(String id) {
      return !MapPlacesConfig.get().hiddenPlaces.contains(id);
   }

   public static void setPlaceShown(String id, boolean shown) {
      MapPlacesConfig config = MapPlacesConfig.get();
      if (shown != !config.hiddenPlaces.contains(id)) {
         if (shown) {
            config.hiddenPlaces.remove(id);
         } else {
            config.hiddenPlaces.add(id);
         }

         MapPlacesConfig.save();
         choiceChanged = true;
      }
   }

   public static boolean inWorld() {
      return !any() || MapPlacesConfig.get().inWorld;
   }

   public static void setInWorld(boolean on) {
      MapPlacesConfig config = MapPlacesConfig.get();
      if (config.inWorld != on) {
         config.inWorld = on;
         MapPlacesConfig.save();
      }
   }

   public static Component groupName(String group) {
      Component named = MapPoints.groupName(group);
      if (!(named.getContents() instanceof PlainTextContents plain) || !plain.text().equals(group) || !named.getSiblings().isEmpty()) {
         return named;
      }

      if (order(group) < 4) {
         return Component.translatable("slate.maps.group." + group);
      } else {
         String word = group.substring(group.lastIndexOf(58) + 1).replace('_', ' ');
         return Component.literal(word.isEmpty() ? group : word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1));
      }
   }

   public static Icon groupIcon(String group) {
      return switch (group) {
         case "homes" -> Icon.HOME;
         case "warps" -> Icon.COMPASS;
         case "spawn" -> Icon.WORLD;
         case "deaths" -> Icon.CLOSE;
         default -> Icon.PIN;
      };
   }

   public static double distance(MapPins.Pin pin) {
      Minecraft mc = Minecraft.getInstance();
      Entity from = (Entity)(mc.getCameraEntity() != null ? mc.getCameraEntity() : mc.player);
      if (from != null && mc.level != null && mc.level.dimension().location().toString().equals(pin.dimension())) {
         double dx = pin.x() - from.getX();
         double dy = pin.y() - from.getY();
         double dz = pin.z() - from.getZ();
         return Math.sqrt(dx * dx + dy * dy + dz * dz);
      } else {
         return -1.0;
      }
   }

   @Nullable
   public static Component distanceText(MapPins.Pin pin) {
      double d = distance(pin);
      if (d < 0.0) {
         return null;
      } else {
         return d < 999.5
            ? Component.translatable("slate.maps.distance.m", new Object[]{Math.round(d)})
            : Component.translatable("slate.maps.distance.km", new Object[]{String.format(Locale.ROOT, "%.1f", d / 1000.0)});
      }
   }

   public static Component describe(MapPins.Pin pin) {
      Component distance = distanceText(pin);
      return distance == null ? Component.literal(pin.name()) : Component.translatable("slate.maps.label", new Object[]{pin.name(), distance});
   }

   @Nullable
   public static MapPins.Pin byId(String id) {
      return BY_ID.get(id);
   }

   private MapPins() {
   }

   public static record Hidden(String id, String name, String group) {
   }

   public static final class Pin {
      public final String id;
      private MapPoint point;
      private Icon icon;
      private String name;
      @Nullable
      private ResourceLocation rest;
      @Nullable
      private ResourceLocation lit;
      private int pictures = -1;

      private Pin(MapPoint point) {
         this.id = point.id();
         this.set(point);
      }

      private void set(MapPoint point) {
         this.point = point;
         this.icon = point.icon() != null ? point.icon() : MapPins.groupIcon(point.group());
         this.name = point.label().getString();
         this.rest = null;
         this.lit = null;
      }

      ResourceLocation picture(boolean pointedAt) {
         if (this.pictures != PinImages.generation()) {
            this.pictures = PinImages.generation();
            this.rest = null;
            this.lit = null;
         }

         if (pointedAt) {
            return this.lit != null ? this.lit : (this.lit = PinImages.of(this.icon, this.rgb(), true));
         } else {
            return this.rest != null ? this.rest : (this.rest = PinImages.of(this.icon, this.rgb(), false));
         }
      }

      public MapPoint point() {
         return this.point;
      }

      public String name() {
         return this.name;
      }

      public String group() {
         return this.point.group();
      }

      public String dimension() {
         return this.point.dimension();
      }

      public double x() {
         return this.point.x();
      }

      public double y() {
         return this.point.y();
      }

      public double z() {
         return this.point.z();
      }

      public int rgb() {
         return this.point.rgb() & 16777215;
      }

      public Icon icon() {
         return this.icon;
      }
   }
}
