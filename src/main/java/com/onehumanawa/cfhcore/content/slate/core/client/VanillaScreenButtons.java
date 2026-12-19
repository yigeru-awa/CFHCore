package com.onehumanawa.cfhcore.content.slate.core.client;

import com.onehumanawa.cfhcore.content.slate.core.event.SlateEvents;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.layout.LayoutApplier;
import com.onehumanawa.cfhcore.content.slate.core.layout.ScreenLayout;
import com.onehumanawa.cfhcore.content.slate.core.layout.WidgetKey;
import com.onehumanawa.cfhcore.content.slate.core.module.Features;
import com.onehumanawa.cfhcore.content.slate.core.screen.Reskin;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlots;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateButton;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateIconButton;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.jetbrains.annotations.Nullable;

public final class VanillaScreenButtons {
   private static final Set<String> FEEDBACK_KEYS = Set.of("menu.feedback", "menu.sendFeedback", "menu.reportBugs");
   private static final Set<String> ACCESSIBILITY_KEYS = Set.of("options.accessibility", "options.accessibility.title");
   private static final Set<String> LANGUAGE_KEYS = Set.of("options.language");
   private static final int ICON = 20;
   private static final int GAP = 4;
   private static final int ROW = 24;

   static void init() {
      SlateEvents.SCREEN_INIT_POST.register(VanillaScreenButtons::onScreenInit);
   }

   private static void onScreenInit(Screen screen) {
      if (screen instanceof LayoutApplier.ScreenAccess access) {
         if (!Reskin.leftToOther(screen)) {
            if (screen.getClass() == TitleScreen.class) {
               title(screen, access);
            } else if (screen instanceof PauseScreen pause && pause.showsPauseMenu()) {
               pause(screen, access);
            }
         }
      }
   }

   private static List<VanillaScreenButtons.Extra> extras(Screen screen) {
      List<VanillaScreenButtons.Extra> out = new ArrayList<>();
      out.add(new VanillaScreenButtons.Extra(Icon.SLATE, Component.translatable("slate.hub.title"), () -> CoreActions.openScreen("slate:hub")));
      if (Features.present("slate_menu")) {
         out.add(
            new VanillaScreenButtons.Extra(
               Icon.CAMERA, Component.translatable("slate.slot.screenshots"), () -> MenuSlots.open("slate_menu:screenshots", screen)
            )
         );
      }

      if (Features.present("slate_multiplayer")) {
         out.add(
            new VanillaScreenButtons.Extra(Icon.FRIENDS, Component.translatable("slate.slot.friends"), () -> MenuSlots.open("slate_multiplayer:hub", screen))
         );
      }

      if (Features.present("slate_profile")) {
         out.add(new VanillaScreenButtons.Extra(Icon.USER, Component.translatable("slate.slot.profile"), () -> MenuSlots.open("slate_profile:profile", screen)));
      }

      ScreenLayout layout = LayoutApplier.current(screen);
      out.removeIf(e -> layout.hides(WidgetKey.first(e.label())));
      return out;
   }

   private static void title(Screen screen, LayoutApplier.ScreenAccess access) {
      AbstractWidget accessibility = find(screen, ACCESSIBILITY_KEYS);
      AbstractWidget language = find(screen, LANGUAGE_KEYS);
      int y = accessibility != null ? accessibility.getY() : (language != null ? language.getY() : screen.height / 4 + 48 + 72 + 12);
      int right = accessibility != null ? accessibility.getX() + accessibility.getWidth() + 4 : screen.width / 2 + 104 + 20 + 4;
      int left = language != null ? language.getX() - 4 : screen.width / 2 - 124 - 4;

      for (VanillaScreenButtons.Extra e : extras(screen)) {
         int x;
         if (right + 20 <= screen.width - 4) {
            x = right;
            right += 24;
         } else {
            if (left - 20 < 4) {
               break;
            }

            left -= 20;
            x = left;
            left -= 4;
         }

         SlateIconButton b = new SlateIconButton(x, y, 20, e.icon(), e.label(), e.action());
         b.variant(SlateButton.Variant.SECONDARY);
         access.slate$add(b);
      }
   }

   private static void pause(Screen screen, LayoutApplier.ScreenAccess access) {
      int minX = Integer.MAX_VALUE;
      int maxRight = Integer.MIN_VALUE;
      int rowY = Integer.MIN_VALUE;
      int gridBottom = Integer.MIN_VALUE;
      int gridLeft = Integer.MAX_VALUE;
      int gridRight = Integer.MIN_VALUE;

      for (GuiEventListener child : screen.children()) {
         if (child instanceof AbstractWidget) {
            AbstractWidget w = (AbstractWidget)child;
            gridBottom = Math.max(gridBottom, w.getY() + w.getHeight());
            gridLeft = Math.min(gridLeft, w.getX());
            gridRight = Math.max(gridRight, w.getX() + w.getWidth());
            if (is(w, FEEDBACK_KEYS)) {
               w.visible = false;
               minX = Math.min(minX, w.getX());
               maxRight = Math.max(maxRight, w.getX() + w.getWidth());
               rowY = Math.max(rowY, w.getY());
            }
         }
      }

      if (gridBottom != Integer.MIN_VALUE) {
         boolean haveRow = rowY != Integer.MIN_VALUE;
         int x0 = haveRow ? minX : gridLeft;
         int w = Math.max(98, haveRow ? maxRight - minX : gridRight - gridLeft);
         int half = (w - 4) / 2;
         List<VanillaScreenButtons.Extra> extras = extras(screen);
         int i = 0;

         for (int y = haveRow ? rowY : gridBottom + 4; i < extras.size() && y + 20 <= screen.height - 4; y = Math.max(y + 24, gridBottom + 4)) {
            boolean pair = i + 1 < extras.size();

            for (int k = 0; k < (pair ? 2 : 1); i++) {
               VanillaScreenButtons.Extra e = extras.get(i);
               int bw = pair ? half : w;
               access.slate$add(new SlateButton(x0 + k * (half + 4), y, bw, e.label(), e.action()).icon(e.icon()));
               k++;
            }
         }
      }
   }

   @Nullable
   private static AbstractWidget find(Screen screen, Set<String> keys) {
      for (GuiEventListener child : screen.children()) {
         if (child instanceof AbstractWidget w && is(w, keys)) {
            return w;
         }
      }

      return null;
   }

   private static boolean is(AbstractWidget w, Set<String> keys) {
      Component msg = w.getMessage();
      return msg != null && msg.getContents() instanceof TranslatableContents tc && keys.contains(tc.getKey());
   }

   private VanillaScreenButtons() {
   }

   private static record Extra(Icon icon, Component label, Runnable action) {
   }
}
