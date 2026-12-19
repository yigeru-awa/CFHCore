package com.onehumanawa.cfhcore.content.slate.quests.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.onehumanawa.cfhcore.content.slate.core.client.CoreActions;
import com.onehumanawa.cfhcore.content.slate.core.event.SlateEvents;
import com.onehumanawa.cfhcore.content.slate.core.event.SlateKeys;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.layout.action.ActionType;
import com.onehumanawa.cfhcore.content.slate.core.layout.action.ActionType.Arg;
import com.onehumanawa.cfhcore.content.slate.core.module.SlateModule.HubEntry;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlots;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateToasts;
import com.onehumanawa.cfhcore.content.slate.quests.QuestsConfig;
import com.onehumanawa.cfhcore.content.slate.quests.SlateQuests;
import com.onehumanawa.cfhcore.content.slate.quests.client.dev.DevTools;
import com.onehumanawa.cfhcore.content.slate.quests.client.editor.QuestEditor;
import com.onehumanawa.cfhcore.content.slate.quests.client.hud.QuestsHud;
import com.onehumanawa.cfhcore.content.slate.quests.client.overhaul.OverhaulQuests;
import com.onehumanawa.cfhcore.content.slate.quests.client.ui.QuestsUi;
import com.onehumanawa.cfhcore.content.slate.quests.client.vanilla.VanillaQuests;
import com.onehumanawa.cfhcore.content.slate.quests.client.view.QuestIcons;
import com.onehumanawa.cfhcore.content.slate.quests.model.Chapter;
import com.onehumanawa.cfhcore.content.slate.quests.model.Ids;
import com.onehumanawa.cfhcore.content.slate.quests.model.Quest;
import com.onehumanawa.cfhcore.content.slate.quests.model.QuestBook;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class QuestsClient {
   public static final KeyMapping BOOK_KEY = new KeyMapping("key.slate_quests.book", Type.KEYSYM, 74, "key.categories.slate");
   private static boolean initialised;
   @Nullable
   private static QuestsClient.Target pending;

   public static synchronized void init() {
      if (!initialised) {
         initialised = true;
         QuestsConfig.file();
         SlateKeys.register(BOOK_KEY);
         CoreActions.SCREEN_FACTORIES.put("slate_quests:book", p -> closed(true) ? p : MenuSlots.create("slate_quests:book", p));
         SlateEvents.CLIENT_TICK_END.register(QuestsClient::tick);
         SlateEvents.CLIENT_JOINED_SERVER.register(QuestIcons::clear);
         SlateEvents.CLIENT_LEFT_SERVER.register((Runnable)() -> {
            QuestActions.reset();
            QuestIcons.clear();
            QuestsState.disconnected();
         });
         QuestsUi.init();
         VanillaQuests.init();
         OverhaulQuests.init();
         DevTools.init();
         QuestEditor.init();
         QuestsHud.init();
         QuestsState.ensurePreview();
         harnessScreens();
         SlateQuests.LOGGER.info("[Slate Quests] client ready");
      }
   }

   private static void harnessScreens() {
      QuestBook book = QuestsState.book();
      if (book != null && QuestsState.preview()) {
         for (Chapter c : book.chapters.values()) {
            CoreActions.SCREEN_FACTORIES.put("slate_quests:book/" + c.id, p -> {
               target(c.id, null);
               return MenuSlots.create("slate_quests:book", p);
            });

            for (Quest q : c.quests) {
               String key = Ids.key(c, q);
               CoreActions.SCREEN_FACTORIES.put("slate_quests:quest/" + key, p -> {
                  target(c.id, key);
                  return MenuSlots.create("slate_quests:book", p);
               });
            }
         }
      }
   }

   private static void tick() {
      while (BOOK_KEY.consumeClick()) {
         if (Minecraft.getInstance().screen == null) {
            open(null, null);
         }
      }
   }

   public static void open(@Nullable String chapter, @Nullable String quest) {
      if (!closed(true)) {
         pending = new QuestsClient.Target(chapter != null ? chapter : (quest != null ? Ids.chapterOf(quest) : null), quest);
         MenuSlots.open("slate_quests:book", Minecraft.getInstance().screen);
      }
   }

   public static boolean closed(boolean say) {
      QuestBook book = QuestsState.book();
      if (book != null && book.closed && !QuestsState.canEdit()) {
         if (say) {
            SlateToasts.show(Component.translatable("slate_quests.closed"), Component.translatable("slate_quests.closed.body"), Icon.LOCK);
         }

         return true;
      } else {
         return false;
      }
   }

   @Nullable
   public static QuestsClient.Target takeTarget() {
      QuestsClient.Target t = pending;
      pending = null;
      return t;
   }

   public static void target(@Nullable String chapter, @Nullable String quest) {
      pending = new QuestsClient.Target(chapter, quest);
   }

   public static List<HubEntry> hubEntries() {
      return List.of(new HubEntry(Component.translatable("slate_quests.hub.book"), Icon.QUEST, () -> open(null, null)));
   }

   public static List<ActionType> actions() {
      return List.of(
         new ActionType(
            "slate_quests:open",
            Component.translatable("slate_quests.action.open"),
            List.of(Arg.text("chapter", Component.translatable("slate_quests.action.arg.chapter"), "")),
            a -> {
               String c = a.getOrDefault("chapter", "");
               open(c.isBlank() ? null : c, null);
            }
         )
      );
   }

   private QuestsClient() {
   }

   public static record Target(@Nullable String chapter, @Nullable String quest) {
   }
}
