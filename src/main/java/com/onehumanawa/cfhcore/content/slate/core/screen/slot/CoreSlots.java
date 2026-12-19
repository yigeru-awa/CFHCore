package com.onehumanawa.cfhcore.content.slate.core.screen.slot;

import com.onehumanawa.cfhcore.content.slate.core.client.SlateHubScreen;
import com.onehumanawa.cfhcore.content.slate.core.client.setup.SlateSetupScreen;
import com.onehumanawa.cfhcore.content.slate.core.platform.SlatePlatform;
import com.onehumanawa.cfhcore.content.slate.core.screen.reskin.BetterInventoryPalette;
import net.minecraft.network.chat.Component;

public final class CoreSlots {
   private static final String SCREENS = "net.minecraft.client.gui.screens.";
   public static final String TITLE = "minecraft:title";
   public static final String WORLDS = "minecraft:select_world";
   public static final String SERVERS = "minecraft:multiplayer";
   public static final String CREATE_WORLD = "minecraft:create_world";
   public static final String OPTIONS = "minecraft:options";
   public static final String PAUSE = "minecraft:pause";
   public static final String DEATH = "minecraft:death";
   public static final String CREATIVE = "minecraft:creative_inventory";
   public static final String DISCONNECTED = "minecraft:disconnected";
   public static final String LOADING = "slate:loading";
   public static final String LEVEL_LOADING = "minecraft:level_loading";
   public static final String SCREENSHOTS = "slate_menu:screenshots";
   public static final String FRIENDS = "slate_multiplayer:hub";
   public static final String PROFILE = "slate_profile:profile";
   public static final String TEAMS = "slate_teams:hub";
   public static final String QUESTS = "slate_quests:book";
   public static final String ADVANCEMENTS = "minecraft:advancements";
   public static final String STATS = "minecraft:stats";
   public static final String SERVER_HUB = "slate_server:hub";
   public static final String SERVER_ADMIN = "slate_server:admin";
   public static final String SETUP = "slate:setup";
   public static final String HUB = "slate:hub";
   public static final String XAERO_MINIMAP = "xaero:minimap";
   public static final String XAERO_WORLD_MAP = "xaero:world_map";
   public static final String VOICECHAT = "voicechat:menu";
   public static final String JOURNEYMAP = "journeymap:fullscreen";
   public static final String JOURNEYMAP_MINIMAP = "journeymap:minimap";
   public static final String BETTER_INVENTORY = "betterinventory:inventory";
   public static final String DEBUG = "minecraft:debug";

   static void register() {
      MenuSlots.register(MenuSlot.vanilla("minecraft:title", name("title"), "slate_menu", "net.minecraft.client.gui.screens.TitleScreen"));
      MenuSlots.register(
         MenuSlot.vanilla("minecraft:select_world", name("select_world"), "slate_menu", "net.minecraft.client.gui.screens.worldselection.SelectWorldScreen")
      );
      MenuSlots.register(
         MenuSlot.vanilla("minecraft:multiplayer", name("multiplayer"), "slate_menu", "net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen")
      );
      MenuSlots.register(
         MenuSlot.vanilla("minecraft:create_world", name("create_world"), "slate_menu", "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen")
      );
      MenuSlots.register(MenuSlot.vanilla("minecraft:options", name("options"), "slate_config", "net.minecraft.client.gui.screens.options.OptionsScreen"));
      MenuSlots.register(MenuSlot.vanilla("minecraft:pause", name("pause"), "slate_menu", "net.minecraft.client.gui.screens.PauseScreen"));
      MenuSlots.register(MenuSlot.vanilla("minecraft:death", name("death"), "slate_menu", "net.minecraft.client.gui.screens.DeathScreen"));
      MenuSlots.register(
         MenuSlot.vanilla(
            "minecraft:creative_inventory", name("creative"), "slate_menu", "net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen"
         )
      );
      MenuSlots.register(MenuSlot.vanilla("minecraft:disconnected", name("disconnected"), "slate_menu", "net.minecraft.client.gui.screens.DisconnectedScreen"));
      MenuSlots.register(MenuSlot.vanilla("slate:loading", name("loading"), "slate_menu"));
      MenuSlots.register(MenuSlot.vanilla("minecraft:level_loading", name("level_loading"), "slate_menu"));
      MenuSlots.register(MenuSlot.custom("slate_menu:screenshots", name("screenshots"), "slate_menu"));
      MenuSlots.register(MenuSlot.custom("slate_multiplayer:hub", name("friends"), "slate_multiplayer"));
      MenuSlots.register(MenuSlot.custom("slate_profile:profile", name("profile"), "slate_profile"));
      MenuSlots.register(MenuSlot.custom("slate_teams:hub", name("teams"), "slate_teams"));
      MenuSlots.register(MenuSlot.custom("slate_quests:book", name("quests"), "slate_quests"));
      MenuSlots.register(
         MenuSlot.vanilla("minecraft:advancements", name("advancements"), "slate_quests", "net.minecraft.client.gui.screens.advancements.AdvancementsScreen")
      );
      MenuSlots.register(MenuSlot.vanilla("minecraft:stats", name("stats"), "slate_menu", "net.minecraft.client.gui.screens.achievement.StatsScreen"));
      MenuSlots.register(MenuSlot.custom("slate_server:hub", name("server_hub"), "slate_server"));
      MenuSlots.register(MenuSlot.custom("slate_server:admin", name("server_admin"), "slate_server"));
      MenuSlots.register(MenuSlot.custom("slate:setup", name("setup"), "slate"));
      MenuSlots.register(MenuSlot.custom("slate:hub", name("hub"), "slate"));
      if (SlatePlatform.get().isModLoaded("slate_menu")) {
         MenuSlots.registerStyleOnly(MenuSlot.vanilla("minecraft:debug", name("debug"), "slate_menu"));
      }





      if (SlatePlatform.get().isModLoaded("journeymap")) {
         MenuSlots.registerStyleOnly(MenuSlot.vanilla("journeymap:fullscreen", name("journeymap"), "slate"));
         MenuSlots.registerStyleOnly(MenuSlot.vanilla("journeymap:minimap", name("journeymap_minimap"), "slate"));
      }



      if (BetterInventoryPalette.installed()) {
         MenuSlots.registerStyleOnly(MenuSlot.vanilla("betterinventory:inventory", name("better_inventory"), "slate"));
      }

      MenuSlots.provide("slate:setup", Layout.CUSTOM, SlateSetupScreen::new);
      MenuSlots.provide("slate:hub", Layout.CUSTOM, SlateHubScreen::new);
   }

   private static Component name(String key) {
      return Component.translatable("slate.slot." + key);
   }

   private CoreSlots() {
   }
}
