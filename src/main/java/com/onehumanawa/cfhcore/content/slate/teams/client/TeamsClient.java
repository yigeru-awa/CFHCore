package com.onehumanawa.cfhcore.content.slate.teams.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.onehumanawa.cfhcore.content.slate.core.client.CoreActions;
import com.onehumanawa.cfhcore.content.slate.core.client.invrow.InventoryRow;
import com.onehumanawa.cfhcore.content.slate.core.client.invrow.InventoryRow.Entry;
import com.onehumanawa.cfhcore.content.slate.core.event.SlateEvents;
import com.onehumanawa.cfhcore.content.slate.core.event.SlateKeys;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.layout.action.ActionType;
import com.onehumanawa.cfhcore.content.slate.core.layout.action.ActionType.Arg;
import com.onehumanawa.cfhcore.content.slate.core.module.SlateModule.HubEntry;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlots;
import com.onehumanawa.cfhcore.content.slate.teams.SlateTeams;
import com.onehumanawa.cfhcore.content.slate.teams.TeamsConfig;
import com.onehumanawa.cfhcore.content.slate.teams.client.hud.TeamsHud;
import com.onehumanawa.cfhcore.content.slate.teams.client.overhaul.OverhaulTeams;
import com.onehumanawa.cfhcore.content.slate.teams.client.ui.TeamsUi;
import com.onehumanawa.cfhcore.content.slate.teams.client.vanilla.VanillaTeams;
import com.onehumanawa.cfhcore.content.slate.teams.compat.TeamsCompat;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class TeamsClient {
   public static final String OVERVIEW = "overview";
   public static final String MEMBERS = "members";
   public static final String LAND = "land";
   public static final String ALLIES = "allies";
   public static final String WAYPOINTS = "waypoints";
   public static final String BROWSE = "browse";
   public static final String SETTINGS = "settings";
   public static final List<String> PAGES = List.of("overview", "members", "land", "allies", "waypoints", "browse", "settings");
   public static final KeyMapping HUB_KEY = new KeyMapping("key.slate_teams.hub", Type.KEYSYM, 75, "key.categories.slate");
   public static final KeyMapping PING_KEY = new KeyMapping("key.slate_teams.ping", Type.KEYSYM, 88, "key.categories.slate");
   public static final KeyMapping CHAT_KEY = new KeyMapping("key.slate_teams.chat", Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories.slate");
   private static boolean initialised;
   @Nullable
   private static String pendingPage;

   public static synchronized void init() {
      if (!initialised) {
         initialised = true;
         TeamsConfig.file();
         SlateKeys.register(HUB_KEY);
         SlateKeys.register(PING_KEY);
         SlateKeys.register(CHAT_KEY);
         CoreActions.SCREEN_FACTORIES.put("slate_teams:hub", p -> MenuSlots.create("slate_teams:hub", p));

         for (String page : PAGES) {
            CoreActions.SCREEN_FACTORIES.put("slate_teams:hub/" + page, p -> {
               pendingPage = page;
               return MenuSlots.create("slate_teams:hub", p);
            });
         }

         SlateEvents.CLIENT_TICK_END.register(TeamsClient::tick);
         SlateEvents.CLIENT_LEFT_SERVER.register((Runnable)() -> {
            TeamActions.reset();
            TeamsState.disconnected();
         });
         TeamsUi.init();
         VanillaTeams.init();
         OverhaulTeams.init();
         TeamsHud.init();
         InventoryRow.register(
            new Entry(
               "slate_teams:hub",
               Icon.TEAM,
               () -> Component.translatable("slate_teams.hub.team"),
               () -> HUB_KEY,
               400,
               () -> TeamsConfig.get().inventoryButton && TeamsState.available(),
               () -> open(null),
               null
            )
         );
         // CFH: Omit the optional external UI hook.
         TeamsState.ensurePreview();
         SlateTeams.LOGGER.info("[Slate Teams] client ready");
      }
   }

   private static void tick() {
      while (HUB_KEY.consumeClick()) {
         if (Minecraft.getInstance().screen == null) {
            open(null);
         }
      }
   }

   public static void open(@Nullable String page) {
      pendingPage = page;
      MenuSlots.open("slate_teams:hub", Minecraft.getInstance().screen);
   }

   @Nullable
   public static String takePendingPage() {
      String p = pendingPage;
      pendingPage = null;
      return p;
   }

   public static List<HubEntry> hubEntries() {
      return List.of(
         new HubEntry(Component.translatable("slate_teams.hub.team"), Icon.TEAM, () -> open("overview")),
         new HubEntry(Component.translatable("slate_teams.hub.land"), Icon.MAP, () -> open("land"))
      );
   }

   public static List<ActionType> actions() {
      return List.of(
         new ActionType(
            "slate_teams:open",
            Component.translatable("slate_teams.action.open"),
            List.of(Arg.choice("page", Component.translatable("slate_teams.action.arg.page"), "overview", PAGES)),
            a -> open(a.getOrDefault("page", "overview"))
         )
      );
   }

   private TeamsClient() {
   }
}
