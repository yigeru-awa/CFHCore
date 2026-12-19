package com.onehumanawa.cfhcore.content.slate.core.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.client.quick.QuickActions;
import com.onehumanawa.cfhcore.content.slate.core.client.setup.SlateSetupScreen;
import com.onehumanawa.cfhcore.content.slate.core.compat.maps.MapsCompat;
import com.onehumanawa.cfhcore.content.slate.core.event.SlateEvents;
import com.onehumanawa.cfhcore.content.slate.core.event.SlateKeys;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Clock;
import com.onehumanawa.cfhcore.content.slate.core.layout.LayoutApplier;
import com.onehumanawa.cfhcore.content.slate.core.layout.editor.LayoutEditor;
import com.onehumanawa.cfhcore.content.slate.core.screen.ContainerMotion;
import com.onehumanawa.cfhcore.content.slate.core.screen.Reskin;
import com.onehumanawa.cfhcore.content.slate.core.screen.ScreenIds;
import com.onehumanawa.cfhcore.content.slate.core.screen.Transitions;
import com.onehumanawa.cfhcore.content.slate.core.screen.reskin.BetterInventoryPalette;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.EarlyWindowProps;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlots;
import com.onehumanawa.cfhcore.content.slate.core.stage.StageBootstrap;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateToasts;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateTooltips;
import com.onehumanawa.cfhcore.content.slate.core.widget.popup.Popups;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

public final class SlateClient {
   public static final KeyMapping EDITOR_KEY = new KeyMapping("key.slate.editor", Type.KEYSYM, 296, "key.categories.slate");
   public static final KeyMapping HUB_KEY = new KeyMapping("key.slate.hub", Type.KEYSYM, InputConstants.UNKNOWN.getValue(), "key.categories.slate");
   private static boolean initialised;
   private static boolean propsWritten;
   @Nullable
   private static Screen lastScreen;

   public static synchronized void init() {
      if (!initialised) {
         initialised = true;
         Slate.init();
         // CFH: Data generation initializes themes before a client or screen exists.
         Theme.setActiveStyleResolver(() -> {
            Minecraft client = Minecraft.getInstance();
            return MenuSlots.styleFor(client == null ? null : client.screen);
         });
         Theme.onChange(EarlyWindowProps::write);
         MenuSlots.onChange(EarlyWindowProps::write);
         Theme.reload();
         SlateKeys.register(EDITOR_KEY);
         SlateKeys.register(HUB_KEY);
         CoreActions.registerAll();
         CoreElements.registerAll();
         ScreenIds.register(SlateHubScreen.class, "slate:hub", "Slate hub");
         ScreenIds.register(CoreSettingsScreen.class, "slate:settings", "Slate settings");
         ScreenIds.register(SlateSetupScreen.class, "slate:setup", "Slate setup");
         ScreenIds.register(FeatureTestScreen.class, "slate:feature_test", "Feature gates (harness)");
         CoreActions.SCREEN_FACTORIES.put("slate:feature_test", FeatureTestScreen::new);
         CoreActions.SCREEN_FACTORIES.put("slate:setup", p -> new SlateSetupScreen(p));
         // CFHCore owns both the title and pause menus.
         QuickActions.init();
         DevModeButton.init();
         SlateCursor.init();
         SlateEvents.CLIENT_TICK_END.register(SlateClient::tick);
         SlateEvents.KEY_PRESSED.register((key, scan, mods) -> {
            if (HUB_KEY.matches(key, scan) && !HUB_KEY.isUnbound()) {
               Minecraft.getInstance().setScreen(new SlateHubScreen(null));
               return true;
            } else {
               return false;
            }
         });
         DevHarness.init();
         // CFH: Omit the optional external UI hook.
         // CFH: Omit the optional external UI hook.
         // CFH: Omit the optional external UI hook.
         // CFH: Omit the optional external UI hook.
         BetterInventoryPalette.init();
         // CFH: Omit the optional external UI hook.
         StageBootstrap.init();
         Slate.LOGGER.info("[Slate] client ready ({} skin)", Theme.current().skin());
      }
   }

   private static void tick() {
      if (!propsWritten) {
         propsWritten = true;
         EarlyWindowProps.write();
      }

      StartupTime.tick(Minecraft.getInstance());
      BetterInventoryPalette.tick();

      while (EDITOR_KEY.consumeClick()) {
         if (Minecraft.getInstance().screen == null && Slate.config().devMode) {
            LayoutEditor.toggle();
         }
      }
   }

   public static void beforeScreenShown(@Nullable Screen screen) {
      Theme.activate(screen == null ? null : MenuSlots.styleFor(screen));
   }

   public static void onScreenChanged(@Nullable Screen screen) {
      StartupTime.screenSet(screen);
      Popups.onScreenChanged(screen);
      LayoutEditor.onScreenChanged(screen);
      Transitions.onScreenChanged(lastScreen, screen);
      ContainerMotion.onScreenChanged(lastScreen, screen);
      lastScreen = screen;
      SlateEvents.SCREEN_OPENED.invoke(l -> l.accept(screen));
   }

   public static void onScreenInit(Screen screen) {


      SlateEvents.SCREEN_INIT_POST.invoke(l -> l.accept(screen));
      LayoutApplier.apply(screen);
      LayoutEditor.onScreenInit(screen);
   }

   public static void onScreenRepositioned(Screen screen) {
      LayoutApplier.reposition(screen);
      LayoutEditor.onScreenInit(screen);
   }

   public static void onScreenRendered(Screen screen, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      Clock.onFrame();
      SlateEvents.SCREEN_RENDER_POST.invoke(l -> l.render(screen, g, mouseX, mouseY, partialTick));
      LayoutEditor.render(g, screen, mouseX, mouseY, partialTick);
      Popups.render(g, mouseX, mouseY, partialTick, screen.width, screen.height);
      SlateToasts.render(g, mouseX, mouseY, screen.width);
      SlateTooltips.render(g, mouseX, mouseY, screen.width, screen.height);
      Transitions.render(g, screen, screen.width, screen.height);
      DevHarness.screenFrame();
   }

   public static void onHudRendered(GuiGraphics g, float partialTick) {
      if (Minecraft.getInstance().screen == null) {
         Clock.onFrame();
      }

      SlateEvents.HUD_RENDER.invoke(l -> l.render(g, partialTick));
      if (Minecraft.getInstance().screen == null) {
         SlateToasts.render(g, -1, -1, g.guiWidth());
      }
   }

   private SlateClient() {
   }
}
