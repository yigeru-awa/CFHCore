package com.onehumanawa.cfhcore.content.slate.core.config;

import com.onehumanawa.cfhcore.content.slate.core.screen.slot.Layout;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.Style;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.jetbrains.annotations.Nullable;

public final class CoreConfig {
   public String layout = "OVERHAUL";
   public Map<String, CoreConfig.ScreenOverride> screens = defaultScreens();
   public boolean customLayout = true;
   public boolean layoutMigrated = true;
   public boolean setupDone = true; // CFH: Keep the pack's own startup flow.
   public boolean yieldToMenuMods = true;
   public String skin = "DARK";
   public String accent = "#8A1C1C";
   public boolean accentMigrated = false;
   public double motion = 1.0;
   public boolean transitions = true;
   public String containerOpen = "POP";
   public int containerOpenMs = 110;
   public boolean quickActions = true;
   public boolean uiSounds = true;
   public boolean toasts = true;
   public int radius = 3;
   public boolean smoothCorners = true;
   public String cursor = "SYSTEM";
   public boolean blurInGame = true;
   public boolean translucentPanels = true;
   public boolean compactAutoScale = true;
   public String menuBackground = "title";
   public String startupScene = "factory";
   public boolean startupTimer = true;
   public boolean devMode = false;
   public boolean devGrid = true;
   public int devSnap = 4;
   public String devPencil = "BOTTOM_RIGHT";
   public String reskinScope = "ALLOWLIST";
   public List<String> reskinAllowlist = new ArrayList<>(
      List.of(
         "me.shedaniel.clothconfig2",
         "dev.isxander.yacl3",
         "com.mrcrayfish.configured",
         "net.neoforged.neoforge.client.gui",
         "com.terraformersmc.modmenu",
         "com.blamejared.controlling",
         "com.mojang.realmsclient",
         "net.caffeinemc.mods.sodium.client.gui",
         "net.irisshaders.iris.gui"
      )
   );
   public List<String> reskinDenylist = new ArrayList<>(List.of("de.keksuccino.fancymenu", "mezz.jei", "com.simibubi.create"));
   public boolean xaeroMigrated = false;
   public boolean reskinContainers = true;
   public String betterInventoryStyle = "SLATE";

   private static Map<String, CoreConfig.ScreenOverride> defaultScreens() {
      Map<String, CoreConfig.ScreenOverride> screens = new LinkedHashMap<>();

      for (String slot : new String[]{"minecraft:disconnected", "slate_quests:book"}) {
         CoreConfig.ScreenOverride custom = new CoreConfig.ScreenOverride();
         custom.layout = "CUSTOM";
         screens.put(slot, custom);
      }

      return screens;
   }

   public Layout layout() {
      return Layout.parse(this.layout, Layout.CUSTOM);
   }

   public void setLayout(Layout l) {
      this.layout = l.name();
      this.customLayout = l != Layout.VANILLA;
   }

   public boolean hasCustomLayout() {
      return this.layout() != Layout.VANILLA;
   }

   public void setCustomLayout(boolean on) {
      this.setLayout(on ? (this.layout() == Layout.VANILLA ? Layout.CUSTOM : this.layout()) : Layout.VANILLA);
   }

   @Nullable
   public CoreConfig.ScreenOverride override(String slotId) {
      return this.screens == null ? null : this.screens.get(slotId);
   }

   public CoreConfig.ScreenOverride overrideOrCreate(String slotId) {
      if (this.screens == null) {
         this.screens = new LinkedHashMap<>();
      }

      return this.screens.computeIfAbsent(slotId, k -> new CoreConfig.ScreenOverride());
   }

   public void clearEmptyOverrides() {
      if (this.screens != null) {
         Iterator<Entry<String, CoreConfig.ScreenOverride>> it = this.screens.entrySet().iterator();

         while (it.hasNext()) {
            CoreConfig.ScreenOverride o = it.next().getValue();
            if (o == null || o.isEmpty()) {
               it.remove();
            }
         }
      }
   }

   public static boolean settle(JsonConfig<CoreConfig> file) {
      CoreConfig c = file.get();
      c.layoutMigrated = !file.fileHas("customLayout") || file.fileHas("layout");
      return c.migrate();
   }

   public boolean migrate() {
      boolean changed = false;
      if (!this.accentMigrated) {
         if ("#D9805E".equalsIgnoreCase(this.accent)) {
            this.accent = (new CoreConfig()).accent;
         }

         this.accentMigrated = true;
         changed = true;
      }

      if (!this.xaeroMigrated) {
         if (this.reskinDenylist != null) {
            this.reskinDenylist.remove("xaero");
         }

         this.xaeroMigrated = true;
         changed = true;
      }

      if (this.layoutMigrated) {
         return changed;
      } else {
         this.setLayout(this.customLayout ? Layout.CUSTOM : Layout.VANILLA);
         this.layoutMigrated = true;
         return true;
      }
   }

   public boolean isVanillaSkin() {
      return "VANILLA".equalsIgnoreCase(this.skin);
   }

   public Style style() {
      return this.isVanillaSkin() ? Style.VANILLA : Style.SLATE;
   }

   public void setStyle(Style s) {
      this.skin = s == Style.VANILLA ? "VANILLA" : "DARK";
   }

   public boolean customStyle() {
      return !this.isVanillaSkin();
   }

   public void setCustomStyle(boolean on) {
      this.skin = on ? "DARK" : "VANILLA";
   }

   public static final class ScreenOverride {
      @Nullable
      public String layout;
      @Nullable
      public String style;

      public boolean isEmpty() {
         return this.layout == null && this.style == null;
      }
   }
}
