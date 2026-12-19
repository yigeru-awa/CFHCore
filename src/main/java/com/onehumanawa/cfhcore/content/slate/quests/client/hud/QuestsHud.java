package com.onehumanawa.cfhcore.content.slate.quests.client.hud;

import com.onehumanawa.cfhcore.content.slate.core.event.SlateEvents;
import com.onehumanawa.cfhcore.content.slate.core.event.SlateEvents.ScreenRender;
import com.onehumanawa.cfhcore.content.slate.quests.SlateQuests;
import com.onehumanawa.cfhcore.content.slate.quests.client.QuestsState;
import com.onehumanawa.cfhcore.content.slate.quests.client.view.BookStats;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class QuestsHud {
   private static boolean initialised;
   private static boolean quiet;

   public static synchronized void init() {
      if (!initialised) {
         initialised = true;
         BookStats.revision();
         QuestsState.HAPPENED.register(QuestsHud::happened);
         QuestsState.NOTICE.register((Consumer<QuestsState.Note>)note -> {
            if (!quiet) {
               QuestToasts.notice(note);
            }
         });
         QuestsState.PROGRESS_CHANGED.register(QuestTracker::progress);
         SlateEvents.CLIENT_TICK_END.register(QuestsHud::tick);
         SlateEvents.HUD_RENDER.register(QuestsHud::hud);
         SlateEvents.SCREEN_RENDER_POST.register((ScreenRender)(screen, g, mouseX, mouseY, partial) -> ChapterBanner.render(g, screen.width));
         InventoryButton.register();
         SlateEvents.CLIENT_LEFT_SERVER.register((Runnable)() -> {
            ChapterBanner.clear();
            QuestTracker.clear();
            QuestToasts.clear();
         });
      }
   }

   public static void quiet(boolean on) {
      quiet = on;
   }

   private static void happened(QuestsState.Happening h) {
      if (!quiet) {
         try {
            String e = h.kind();
            switch (e) {
               case "quest":
                  QuestToasts.questDone(h);
                  break;
               case "chapter":
                  QuestToasts.chapterDone(h);
                  break;
               case "unlocked":
                  QuestToasts.unlocked(h);
            }
         } catch (Exception var3) {
            SlateQuests.LOGGER.warn("[Slate Quests] could not show what happened ({} {}): {}", new Object[]{h.kind(), h.subject(), var3.toString()});
         }
      }
   }

   private static void tick() {
      try {
         QuestToasts.flush();
      } catch (Exception var1) {
         QuestToasts.clear();
         SlateQuests.LOGGER.warn("[Slate Quests] could not say what was done: {}", var1.toString());
      }
   }

   private static void hud(GuiGraphics g, float partialTick) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.options.hideGui) {
         QuestTracker.render(g);
         if (mc.screen == null) {
            ChapterBanner.render(g, g.guiWidth());
         }
      }
   }

   private QuestsHud() {
   }
}
