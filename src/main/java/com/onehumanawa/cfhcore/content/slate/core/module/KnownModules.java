package com.onehumanawa.cfhcore.content.slate.core.module;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;

public final class KnownModules {
   public static final String CORE = "slate";
   public static final String UI = "slate_menu";
   public static final String CONFIG = "slate_config";
   public static final String MULTIPLAYER = "slate_multiplayer";
   public static final String CHAT = "slate_chat";
   public static final String BUILDING = "slate_building";
   public static final String PROFILE = "slate_profile";
   public static final String TEAMS = "slate_teams";
   public static final String QUESTS = "slate_quests";
   public static final String CRAFTING = "slate_crafting";
   public static final String SERVER = "slate_server";
   public static final String BRIDGE = "slate_bridge";
   public static final String VEINMINER = "slate_veinminer";
   private static final String URL = "https://github.com/falling-colud/Slate";
   private static final List<KnownModule> ALL = List.of(
      entry("slate", Icon.SLATE),
      entry("slate_menu", Icon.HOME),
      entry("slate_config", Icon.SLIDERS),
      entry("slate_multiplayer", Icon.FRIENDS),
      entry("slate_chat", Icon.CHAT),
      entry("slate_building", Icon.BLOCK),
      entry("slate_profile", Icon.USER),
      entry("slate_teams", Icon.TEAM),
      entry("slate_quests", Icon.QUEST),
      entry("slate_crafting", Icon.GRID),
      entry("slate_server", Icon.SHIELD),
      entry("slate_bridge", Icon.LINK),
      entry("slate_veinminer", Icon.BOLT)
   );

   private static KnownModule entry(String id, Icon icon) {
      return new KnownModule(
         id,
         Component.translatable("slate.module." + id),
         icon,
         Component.translatable("slate.module." + id + ".pitch"),
         "https://github.com/falling-colud/Slate"
      );
   }

   public static List<KnownModule> all() {
      return ALL;
   }

   public static List<KnownModule> features() {
      return ALL.subList(1, ALL.size());
   }

   public static Optional<KnownModule> get(String id) {
      for (KnownModule m : ALL) {
         if (m.id().equals(id)) {
            return Optional.of(m);
         }
      }

      return Optional.empty();
   }

   public static Component name(String id) {
      return get(id).map(KnownModule::name).orElseGet(() -> Modules.get(id).map(SlateModule::displayName).orElse(Component.literal(id)));
   }

   public static boolean installed(String id) {
      return Modules.isLoaded(id);
   }

   private KnownModules() {
   }
}
