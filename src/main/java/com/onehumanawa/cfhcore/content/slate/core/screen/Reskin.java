package com.onehumanawa.cfhcore.content.slate.core.screen;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.config.CoreConfig;
import com.onehumanawa.cfhcore.content.slate.core.screen.reskin.BetterInventoryPalette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.jetbrains.annotations.Nullable;

public final class Reskin {
   private static Screen cachedScreen;
   private static boolean cachedResult;
   private static final List<String> OWN = new CopyOnWriteArrayList<>();
   private static int ownTooltips;
   private static final List<Predicate<Screen>> OTHERS = new CopyOnWriteArrayList<>();

   public static void own(String classPrefix) {
      if (classPrefix != null && !classPrefix.isEmpty() && !OWN.contains(classPrefix)) {
         OWN.add(classPrefix);
         invalidate();
      }
   }

   private static boolean slateOwn(Screen s) {
      return ownClass(s.getClass().getName());
   }

   public static boolean ownClass(String cls) {
      if (cls.startsWith("com.onehumanawa.cfhcore.content.slate.")) {
         return true;
      } else if (OWN.isEmpty()) {
         return false;
      } else {
         for (String prefix : OWN) {
            if (cls.startsWith(prefix)) {
               return true;
            }
         }

         return false;
      }
   }

   public static void leaveTo(Predicate<Screen> other) {
      OTHERS.add(other);
      invalidate();
   }

   public static boolean leftToOther(@Nullable Screen s) {
      if (s != null && !OTHERS.isEmpty()) {
         for (Predicate<Screen> other : OTHERS) {
            try {
               if (other.test(s)) {
                  return true;
               }
            } catch (RuntimeException var4) {
               Slate.LOGGER.warn("[Slate] asking whether another mod lays out {} failed: {}", s.getClass().getName(), var4.toString());
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static void beginOwnTooltip() {
      ownTooltips++;
   }

   public static void endOwnTooltip() {
      if (ownTooltips > 0) {
         ownTooltips--;
      }
   }

   public static boolean tooltip() {
      return ownTooltips > 0 ? !Theme.current().isVanilla() : dark();
   }

   public static boolean active() {
      Screen s = Minecraft.getInstance().screen;
      if (s == null) {
         return false;
      } else if (s == cachedScreen) {
         return cachedResult;
      } else {
         cachedScreen = s;
         cachedResult = inScope(s);
         return cachedResult;
      }
   }

   public static boolean dark() {
      return !Theme.current().isVanilla() && active();
   }

   public static boolean vanillaMotion() {
      return Theme.current().isVanilla() && active();
   }

   public static boolean inScope(@Nullable Screen s) {
      // CFH: Other screens already have their own rendering pipeline.
      if (s == null || !s.getClass().getName().startsWith("com.onehumanawa.cfhcore.content.slate.")) {
         return false;
      } else {
         CoreConfig cfg = Slate.config();
         String cls = s.getClass().getName();

         for (String deny : cfg.reskinDenylist) {
            if (!deny.isEmpty() && cls.startsWith(deny)) {
               return false;
            }
         }

         if (leftToOther(s)) {
            return false;
         } else if (BetterInventoryPalette.ownLook(s)) {
            return false;
         } else if (ScreenIds.isContainer(s)) {
            return containerScope(s, cfg);
         } else {
            String scope = cfg.reskinScope == null ? "" : cfg.reskinScope.toUpperCase(Locale.ROOT);
            {
               return switch (scope) {
                  case "NONE" -> false;
                  case "ALL_NON_CONTAINER" -> true;
                  case "VANILLA_AND_SLATE" -> ScreenIds.isVanilla(s) || slateOwn(s);
                  default -> {
                     if (!ScreenIds.isVanilla(s) && !slateOwn(s)) {
                        Iterator var6 = cfg.reskinAllowlist.iterator();

                        while (true) {
                           if (!var6.hasNext()) {
                              yield false;
                           }

                           String allow = (String)var6.next();
                           if (!allow.isEmpty() && (cls.startsWith(allow) || ScreenIds.guessNamespace(cls).equals(allow))) {
                              yield true;
                           }
                        }
                     } else {
                        yield true;
                     }
                  }
               };
            }
         }
      }
   }

   private static boolean containerScope(Screen s, CoreConfig cfg) {
      return cfg.reskinContainers;
   }

   public static boolean containers() {
      return Minecraft.getInstance().screen instanceof AbstractContainerScreen && active();
   }

   public static void invalidate() {
      cachedScreen = null;
   }

   private Reskin() {
   }
}
