package com.onehumanawa.cfhcore.content.slate.quests.client.overhaul;

import com.onehumanawa.cfhcore.content.slate.core.screen.slot.Layout;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlots;
import com.onehumanawa.cfhcore.content.slate.quests.client.ui.QuestBookScreen;

public final class OverhaulQuests {
   public static void init() {
      MenuSlots.provide(
         "slate_quests:book",
         Layout.OVERHAUL,
         parent -> new QuestBookScreen(parent instanceof QuestBookScreen open ? open.parentScreen() : parent, IslandView::new)
      );
      IslandShots.init();
   }

   private OverhaulQuests() {
   }
}
