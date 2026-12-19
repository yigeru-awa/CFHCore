package com.onehumanawa.cfhcore.content.slate.teams;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.layout.action.ActionType;
import com.onehumanawa.cfhcore.content.slate.core.module.SlateModule;
import com.onehumanawa.cfhcore.content.slate.core.module.SlateModule.HubEntry;
import com.onehumanawa.cfhcore.content.slate.core.platform.SlatePlatform;
import com.onehumanawa.cfhcore.content.slate.teams.client.TeamsClient;
import com.onehumanawa.cfhcore.content.slate.teams.net.TeamsNet;
import com.onehumanawa.cfhcore.content.slate.teams.server.TeamsServer;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SlateTeams implements SlateModule {
   public static final String MOD_ID = "slate_teams";
   public static final Logger LOGGER = LoggerFactory.getLogger("Slate Teams");
   public static final SlateTeams MODULE = new SlateTeams();

   private SlateTeams() {
   }

   public static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("slate_teams", path);
   }

   public String id() {
      return "slate_teams";
   }

   public Component displayName() {
      return Component.translatable("slate_teams.name");
   }

   public Icon icon() {
      return Icon.TEAM;
   }

   public void init() {
      Slate.init();
      TeamsNet.register();
      TeamsServer.init();
      LOGGER.info("[Slate Teams] init");
   }

   public void initClient() {
      SlateTeams.ClientSide.init();
   }

   public List<HubEntry> hubEntries() {
      return SlatePlatform.get().isClient() ? SlateTeams.ClientSide.hubEntries() : List.of();
   }

   public List<ActionType> actions() {
      return SlatePlatform.get().isClient() ? SlateTeams.ClientSide.actions() : List.of();
   }

   private static final class ClientSide {
      static void init() {
         TeamsClient.init();
      }

      static List<HubEntry> hubEntries() {
         return TeamsClient.hubEntries();
      }

      static List<ActionType> actions() {
         return TeamsClient.actions();
      }
   }
}
