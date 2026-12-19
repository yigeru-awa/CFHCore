package com.onehumanawa.cfhcore.content.slate.core.client;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateToasts;
import java.lang.management.ManagementFactory;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.resources.ReloadInstance;
import org.jetbrains.annotations.Nullable;

public final class StartupTime {
   private static final String MARK = "slate.startup.mark.";
   private static boolean done;
   private static long tookMs = -1L;
   private static final Map<String, Long> slowed = new HashMap<>();
   @Nullable
   private static Field reloadField;
   private static boolean reloadFieldLooked;

   public static boolean running() {
      return !done;
   }

   public static long took() {
      return tookMs;
   }

   public static void mark(String stage) {
      String key = "slate.startup.mark." + stage;
      if (System.getProperty(key) == null) {
         long began = processStart();
         if (began > 0L) {
            System.setProperty(key, Long.toString(Math.max(0L, System.currentTimeMillis() - began)));
         }
      }
   }

   static void screenSet(@Nullable Screen screen) {
      if (screen != null && !done && System.getProperty("slate.startup.mark.end") == null) {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.getOverlay() != null) {
            if (mc.getOverlay() instanceof LoadingOverlay overlay && !reloadDone(overlay)) {
               Slate.LOGGER.debug("[Slate] a screen was set during the start's resource reload ({}): not yet its end", screen.getClass().getName());
               return;
            }

            mark("end");
            Slate.LOGGER.info("[Slate] the start's first screen is set ({}): the loading screens' bar is full", screen.getClass().getName());
         }
      }
   }

   private static boolean reloadDone(LoadingOverlay overlay) {
      try {
         if (!reloadFieldLooked) {
            reloadFieldLooked = true;

            for (Field f : LoadingOverlay.class.getDeclaredFields()) {
               if (f.getType() == ReloadInstance.class && !Modifier.isStatic(f.getModifiers())) {
                  f.setAccessible(true);
                  reloadField = f;
               }
            }
         }

         return reloadField == null || !(reloadField.get(overlay) instanceof ReloadInstance reload) || reload.isDone();
      } catch (RuntimeException | ReflectiveOperationException var5) {
         return true;
      }
   }

   static void tick(Minecraft mc) {
      if (!done && mc.getOverlay() == null && mc.screen != null) {
         done = true;
         long began = processStart();
         if (began > 0L) {
            tookMs = Math.max(0L, System.currentTimeMillis() - began);
            long tenths = tookMs / 100L;
            String time = String.format(Locale.ROOT, "%d:%02d.%d", tenths / 600L, tenths / 10L % 60L, tenths % 10L);
            Slate.LOGGER.info("[Slate] the game took {} to start (from its process start to the first screen)", time);
            if (Slate.config().startupTimer) {
               SlateToasts.show(
                  Component.translatable("slate.startup.done.title"), Component.translatable("slate.startup.done", new Object[]{time}), Icon.CLOCK
               );
            }
         }
      }
   }

   public static void slow(String stage) {
      slow(stage, Long.MAX_VALUE);
   }

   public static void slow(String stage, long slice) {
      String spec = System.getProperty("slate.startupSlow");
      if (spec != null && !spec.isBlank()) {
         long ms;
         synchronized (slowed) {
            Long left = slowed.get(stage);
            if (left == null) {
               left = 0L;

               for (String part : spec.split("[;,]")) {
                  int colon = part.indexOf(58);
                  if (colon >= 0 && part.substring(0, colon).trim().equalsIgnoreCase(stage)) {
                     try {
                        left = Math.max(0L, Math.min(Long.parseLong(part.substring(colon + 1).trim()), 300000L));
                        Slate.LOGGER.info("[Slate] development: the start's {} stage is made {} ms slower (slate.startupSlow)", stage, left);
                     } catch (NumberFormatException var16) {
                        Slate.LOGGER.warn("[Slate] slate.startupSlow: not a number of milliseconds for {}: {}", stage, part);
                     }
                     break;
                  }
               }
            }

            ms = Math.min(left, slice);
            slowed.put(stage, left - ms);
         }

         if (ms > 0L) {
            try {
               Thread.sleep(ms);
            } catch (InterruptedException var15) {
               Thread.currentThread().interrupt();
            }
         }
      }
   }

   private static long processStart() {
      try {
         return ManagementFactory.getRuntimeMXBean().getStartTime();
      } catch (LinkageError | RuntimeException var1) {
         return 0L;
      }
   }

   private StartupTime() {
   }
}
