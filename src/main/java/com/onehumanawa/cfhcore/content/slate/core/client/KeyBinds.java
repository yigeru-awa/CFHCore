package com.onehumanawa.cfhcore.content.slate.core.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

public final class KeyBinds {
   @Nullable
   private static KeyBinds.Modifiers modifiers;

   private KeyBinds() {
   }

   public static void install(KeyBinds.Modifiers impl) {
      modifiers = impl;
   }

   public static boolean supported() {
      return modifiers != null;
   }

   public static String modifier(KeyMapping mapping) {
      return modifiers == null ? "" : modifiers.of(mapping);
   }

   public static String defaultModifier(KeyMapping mapping) {
      return modifiers == null ? "" : modifiers.defaultOf(mapping);
   }

   public static void bind(KeyMapping mapping, Key key, String modifier) {
      if (modifiers != null) {
         modifiers.bind(mapping, key, modifier);
      } else {
         mapping.setKey(key);
      }
   }

   public static void reset(KeyMapping mapping) {
      bind(mapping, mapping.getDefaultKey(), defaultModifier(mapping));
   }

   public static String modifierOf(int keyCode) {
      return switch (keyCode) {
         case 340, 344 -> "shift";
         case 341, 345 -> "ctrl";
         case 342, 346 -> "alt";
         default -> "";
      };
   }

   public static String held() {
      return Screen.hasControlDown() ? "ctrl" : (Screen.hasShiftDown() ? "shift" : (Screen.hasAltDown() ? "alt" : ""));
   }

   public static String save(KeyMapping mapping) {
      String modifier = modifier(mapping);
      return modifier.isEmpty() ? mapping.saveString() : mapping.saveString() + ":" + modifier;
   }

   public static String saveDefault(KeyMapping mapping) {
      String modifier = defaultModifier(mapping);
      return modifier.isEmpty() ? mapping.getDefaultKey().getName() : mapping.getDefaultKey().getName() + ":" + modifier;
   }

   public static Key key(@Nullable String saved) {
      if (saved != null && !saved.isEmpty()) {
         int colon = saved.indexOf(58);

         try {
            return InputConstants.getKey(colon < 0 ? saved : saved.substring(0, colon));
         } catch (RuntimeException var3) {
            return InputConstants.UNKNOWN;
         }
      } else {
         return InputConstants.UNKNOWN;
      }
   }

   public static String modifier(@Nullable String saved) {
      if (saved == null) {
         return "";
      } else {
         int colon = saved.indexOf(58);
         String name = colon < 0 ? "" : saved.substring(colon + 1).trim().toLowerCase(Locale.ROOT);
         return !name.equals("shift") && !name.equals("ctrl") && !name.equals("alt") ? (name.equals("control") ? "ctrl" : "") : name;
      }
   }

   public interface Modifiers {
      String of(KeyMapping var1);

      String defaultOf(KeyMapping var1);

      void bind(KeyMapping var1, Key var2, String var3);
   }
}
