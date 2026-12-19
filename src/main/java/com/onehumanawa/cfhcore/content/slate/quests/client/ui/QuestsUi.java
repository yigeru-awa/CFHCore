package com.onehumanawa.cfhcore.content.slate.quests.client.ui;

import com.onehumanawa.cfhcore.content.slate.core.platform.SlatePlatform;
import com.onehumanawa.cfhcore.content.slate.core.screen.ScreenIds;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.Layout;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlots;
import com.onehumanawa.cfhcore.content.slate.quests.client.QuestsClient;
import com.onehumanawa.cfhcore.content.slate.quests.client.view.BookStats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

public final class QuestsUi {
   public static void init() {
      BookStats.revision();
      ScreenIds.register(QuestBookScreen.class, "slate_quests:book", "Quest book");
      MenuSlots.provide(
         "slate_quests:book", Layout.CUSTOM, parent -> new QuestBookScreen(parent instanceof QuestBookScreen open ? open.parentScreen() : parent)
      );


      EmergencyItems.init();
      StressBook.init();
      BookShots.init();
   }

   public static void show(@Nullable String chapter, @Nullable String quest) {
      if (Minecraft.getInstance().screen instanceof QuestBookScreen open) {
         open.show(chapter, quest);
      } else {
         QuestsClient.open(chapter, quest);
      }
   }

   public static boolean hasSettings() {
      return false;
   }

   public static void openSettings(@Nullable Screen parent) {
      Screen settings = settingsScreen(parent);
      if (settings != null) {
         Minecraft.getInstance().setScreen(settings);
      }
   }

   @Nullable
   public static Screen settingsScreen(@Nullable Screen parent) {
      return null;
   }

   private QuestsUi() {
   }


}
