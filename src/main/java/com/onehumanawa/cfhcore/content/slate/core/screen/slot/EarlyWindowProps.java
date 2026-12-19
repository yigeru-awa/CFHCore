package com.onehumanawa.cfhcore.content.slate.core.screen.slot;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.config.CoreConfig;
import com.onehumanawa.cfhcore.content.slate.core.config.JsonConfig;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class EarlyWindowProps {
   public static final String FILE = "earlywindow.properties";
   private static String last;

   public static synchronized void write() {
      CoreConfig cfg = Slate.config();
      Layout layout = MenuSlots.effective("slate:loading");
      Style style = MenuSlots.style("slate:loading");
      String text = "# Written by Slate whenever its settings change; read by the NeoForge start-up window (slate-earlywindow).\n# Do not edit: change the settings in the game instead.\nlayout="
         + layout.name()
         + "\nstyle="
         + style.name()
         + "\nloadingScreens="
         + (layout != Layout.VANILLA)
         + "\naccent="
         + (cfg.accent == null ? "" : cfg.accent.trim())
         + "\nradius="
         + cfg.radius
         + "\nstartupScene="
         + ("island".equalsIgnoreCase(cfg.startupScene == null ? "" : cfg.startupScene.trim()) ? "island" : "factory")
         + "\nstartupTimer="
         + cfg.startupTimer
         + "\ntitleLayout="
         + MenuSlots.effective("minecraft:title").name()
         + "\n";
      if (!text.equals(last)) {
         Path file = JsonConfig.dir().resolve("earlywindow.properties");

         try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling("earlywindow.properties.tmp");
            Files.writeString(tmp, text, StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            last = text;
         } catch (IOException var6) {
            Slate.LOGGER.warn("[Slate] could not write {}: {}", file, var6.toString());
         }
      }
   }

   private EarlyWindowProps() {
   }
}
