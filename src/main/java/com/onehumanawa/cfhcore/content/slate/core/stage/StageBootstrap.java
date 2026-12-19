package com.onehumanawa.cfhcore.content.slate.core.stage;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.client.CoreActions;
import com.onehumanawa.cfhcore.content.slate.core.event.SlateEvents;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.layout.action.ActionType;
import com.onehumanawa.cfhcore.content.slate.core.layout.action.Actions;
import com.onehumanawa.cfhcore.content.slate.core.screen.ScreenIds;
import com.onehumanawa.cfhcore.content.slate.core.stage.platform.StageCommands;
import com.onehumanawa.cfhcore.content.slate.core.stage.scene.SceneCommandHandler;
import com.onehumanawa.cfhcore.content.slate.core.stage.test.StageTestScreen;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateToasts;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public final class StageBootstrap {
   private static boolean initialised;

   public static synchronized void init() {
      if (!initialised) {
         initialised = true;
         ScreenIds.register(StageTestScreen.class, "slate:stage_test", "Stage test");
         CoreActions.SCREEN_FACTORIES.put("slate:stage_test", p -> new StageTestScreen(p, StageTestScreen.Variant.DEFAULT));
         CoreActions.SCREEN_FACTORIES.put("slate:stage_test/open", p -> new StageTestScreen(p, StageTestScreen.Variant.OPEN));
         CoreActions.SCREEN_FACTORIES.put("slate:stage_test/motion0", p -> new StageTestScreen(p, StageTestScreen.Variant.MOTION0));
         SlateEvents.SCREEN_OPENED.register(Stage::onScreenOpened);
         SceneCommandHandler handler = new SceneCommandHandler();
         Actions.register(
            new ActionType(
               "slate:scene_capture",
               Component.translatable("slate.action.scene_capture"),
               List.of(
                  ActionType.Arg.text("template", Component.translatable("slate.action.arg.template"), "title"),
                  ActionType.Arg.text("scene", Component.translatable("slate.action.arg.scene"), "slate_menu:title"),
                  ActionType.Arg.text("origin", Component.translatable("slate.action.arg.origin"), "")
               ),
               a -> {
                  BlockPos origin = null;
                  String o = a.getOrDefault("origin", "").trim();
                  if (!o.isEmpty()) {
                     String[] parts = o.split("[ ,]+");
                     if (parts.length == 3) {
                        try {
                           origin = new BlockPos(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                        } catch (NumberFormatException var6) {
                        }
                     }
                  }

                  Component result = handler.capture(a.getOrDefault("template", ""), a.getOrDefault("scene", ""), origin);
                  SlateToasts.show(Component.translatable("slate.stage.capture.title"), result, Icon.INFO);
                  if (Minecraft.getInstance().player != null) {
                     Minecraft.getInstance().player.displayClientMessage(result, false);
                  }
               }
            )
         );

         try {
            StageCommands.get().register(handler);
         } catch (Exception var2) {
            Slate.LOGGER.warn("[Slate] stage: client command not registered: {}", var2.toString());
         }
      }
   }

   private StageBootstrap() {
   }
}
