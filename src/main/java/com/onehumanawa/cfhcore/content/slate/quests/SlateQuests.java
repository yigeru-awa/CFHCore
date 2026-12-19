package com.onehumanawa.cfhcore.content.slate.quests;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.layout.action.ActionType;
import com.onehumanawa.cfhcore.content.slate.core.module.SlateModule;
import com.onehumanawa.cfhcore.content.slate.core.module.SlateModule.HubEntry;
import com.onehumanawa.cfhcore.content.slate.core.platform.SlatePlatform;
import com.onehumanawa.cfhcore.content.slate.quests.client.QuestsClient;
import com.onehumanawa.cfhcore.content.slate.quests.net.QuestsNet;
import com.onehumanawa.cfhcore.content.slate.quests.server.QuestsServer;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SlateQuests implements SlateModule {
   public static final String MOD_ID = "slate_quests";
   public static final Logger LOGGER = LoggerFactory.getLogger("Slate Quests");
   public static final SlateQuests MODULE = new SlateQuests();

   private SlateQuests() {
   }

   public static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("slate_quests", path);
   }

   public String id() {
      return "slate_quests";
   }

   public Component displayName() {
      return Component.translatable("slate_quests.name");
   }

   public Icon icon() {
      return Icon.QUEST;
   }

   public void init() {
      Slate.init();
      QuestsNet.register();
      QuestsServer.init();
      LOGGER.info("[Slate Quests] init");
   }

   public void initClient() {
      SlateQuests.ClientSide.init();
   }

   public List<HubEntry> hubEntries() {
      return SlatePlatform.get().isClient() ? SlateQuests.ClientSide.hubEntries() : List.of();
   }

   public List<ActionType> actions() {
      return SlatePlatform.get().isClient() ? SlateQuests.ClientSide.actions() : List.of();
   }

   private static final class ClientSide {
      static void init() {
         QuestsClient.init();
      }

      static List<HubEntry> hubEntries() {
         return QuestsClient.hubEntries();
      }

      static List<ActionType> actions() {
         return QuestsClient.actions();
      }
   }
}
