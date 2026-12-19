package com.onehumanawa.cfhcore.content.slate.quests.client.dev;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.client.CoreActions;
import com.onehumanawa.cfhcore.content.slate.core.event.SlateEvents;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.layout.ui.Rect;
import com.onehumanawa.cfhcore.content.slate.core.platform.SlatePlatform;
import com.onehumanawa.cfhcore.content.slate.core.screen.SidebarScreen;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateIconButton;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateToasts;
import com.onehumanawa.cfhcore.content.slate.quests.SlateQuests;
import com.onehumanawa.cfhcore.content.slate.quests.client.QuestsState;
import com.onehumanawa.cfhcore.content.slate.quests.client.ui.BookExtensions;
import com.onehumanawa.cfhcore.content.slate.quests.client.ui.QuestBookScreen;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

public final class DevTools {
   private static boolean initialised;

   public static synchronized void init() {
      if (!initialised) {
         initialised = true;
         SlateEvents.CLIENT_LEFT_SERVER.register(AdvClient::left);
         BookExtensions.register(new DevTools.InBook());
         CoreActions.SCREEN_FACTORIES.put("slate_quests:adv", AdvTreesScreen::new);
         CoreActions.SCREEN_FACTORIES.put("slate_quests:adv/game", p -> new AdvConvertScreen(p, List.of("minecraft")));
         CoreActions.SCREEN_FACTORIES.put("slate_quests:adv/all", p -> new AdvConvertScreen(p, List.of("*")));
         String tree = System.getProperty("slate.quests.advTree");
         if (tree != null && !tree.isBlank()) {
            CoreActions.SCREEN_FACTORIES.put("slate_quests:adv/tree", p -> new AdvConvertScreen(p, List.of(tree.trim())));
         }


      }
   }

   public static boolean shown() {
      return Slate.config().devMode && QuestsState.canEdit();
   }

   private DevTools() {
   }



   private static final class InBook implements BookExtensions.Extension {
      @Override
      public void header(QuestBookScreen screen, Consumer<AbstractWidget> add) {
         if (DevTools.shown()) {
            SlateIconButton b = new SlateIconButton(
               0, 0, 20, Icon.TROPHY, Component.translatable("slate_quests.adv.open"), () -> Minecraft.getInstance().setScreen(new AdvTreesScreen(screen))
            );
            b.tip(Component.translatable("slate_quests.adv.open.tip"));
            add.accept(b);
         }
      }

      @Override
      public boolean keyPressed(QuestBookScreen screen, int keyCode, int scanCode, int modifiers) {
         boolean ctrl = (modifiers & (Minecraft.ON_OSX ? 8 : 2)) != 0;
         boolean shift = (modifiers & 1) != 0;
         if (keyCode == 90 && ctrl && !shift && DevTools.shown() && AdvClient.undoes(screen.shown())) {
            int chapters = AdvClient.lastSize();
            AdvClient.undo(
               problem -> {
                  if (problem == null) {
                     SlateToasts.show(
                        Component.translatable("slate_quests.adv.undone"),
                        Component.translatable("slate_quests.adv.undone.n", new Object[]{chapters}),
                        Icon.UNDO
                     );
                  } else {
                     SlateToasts.show(Component.translatable("slate_quests.adv.failed"), problem, Icon.WARNING);
                  }
               }
            );
            return true;
         } else {
            return false;
         }
      }
   }
}
