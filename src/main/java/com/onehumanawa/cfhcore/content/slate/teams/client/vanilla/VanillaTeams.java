package com.onehumanawa.cfhcore.content.slate.teams.client.vanilla;

import com.onehumanawa.cfhcore.content.slate.core.client.CoreActions;
import com.onehumanawa.cfhcore.content.slate.core.screen.ScreenIds;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.Layout;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlots;

public final class VanillaTeams {
   public static void init() {
      ScreenIds.register(VanillaTeamsScreen.class, "slate_teams:hub_vanilla", "Teams (vanilla layout)");
      ScreenIds.register(VanillaFormScreen.class, "slate_teams:form", "Teams form");
      ScreenIds.register(VanillaPrefsScreen.class, "slate_teams:preferences", "Teams preferences");
      MenuSlots.provide("slate_teams:hub", Layout.VANILLA, VanillaTeamsScreen::new);
      CoreActions.SCREEN_FACTORIES.put("slate_teams:preferences", VanillaPrefsScreen::new);
   }

   private VanillaTeams() {
   }
}
