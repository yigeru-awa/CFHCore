package com.onehumanawa.cfhcore.content.slate.core.neoforge;

import com.mojang.blaze3d.platform.InputConstants.Key;
import com.onehumanawa.cfhcore.content.slate.core.client.CoreSettingsScreen;
import com.onehumanawa.cfhcore.content.slate.core.client.KeyBinds;
import com.onehumanawa.cfhcore.content.slate.core.client.SlateClient;
import com.onehumanawa.cfhcore.content.slate.core.client.render.SlateRenderEvents;
import com.onehumanawa.cfhcore.content.slate.core.event.SlateEvents;
import com.onehumanawa.cfhcore.content.slate.core.event.SlateKeys;
import com.onehumanawa.cfhcore.content.slate.core.screen.ContainerMotion;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingIn;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.common.NeoForge;

final class SlateNeoForgeClient {
   static void init(IEventBus modBus, ModContainer container) {
      NeoForgeStartup.init(modBus);
      SlateClient.init();
      modBus.addListener(RegisterKeyMappingsEvent.class, e -> SlateKeys.install(e::register));
      KeyBinds.install(new KeyBinds.Modifiers() {
         @Override
         public String of(KeyMapping mapping) {
            return this.name(mapping.getKeyModifier());
         }

         @Override
         public String defaultOf(KeyMapping mapping) {
            return this.name(mapping.getDefaultKeyModifier());
         }

         @Override
         public void bind(KeyMapping mapping, Key key, String modifier) {
            KeyModifier wanted = switch (modifier) {
               case "shift" -> KeyModifier.SHIFT;
               case "ctrl" -> KeyModifier.CONTROL;
               case "alt" -> KeyModifier.ALT;
               default -> KeyModifier.NONE;
            };
            mapping.setKeyModifierAndCode(wanted, key);
         }

         private String name(KeyModifier modifier) {
            return switch (modifier) {
               case SHIFT -> "shift";
               case CONTROL -> "ctrl";
               case ALT -> "alt";
               default -> "";
            };
         }
      });
      container.registerExtensionPoint(IConfigScreenFactory.class, (IConfigScreenFactory)(mod, parent) -> new CoreSettingsScreen(parent));
      NeoForge.EVENT_BUS.addListener(Post.class, e -> SlateEvents.CLIENT_TICK_END.invoke(Runnable::run));
      NeoForge.EVENT_BUS
         .addListener(
            net.neoforged.neoforge.client.event.RenderGuiEvent.Post.class,
            e -> SlateClient.onHudRendered(e.getGuiGraphics(), e.getPartialTick().getGameTimeDeltaPartialTick(false))
         );
      NeoForge.EVENT_BUS.addListener(LoggingIn.class, e -> SlateEvents.CLIENT_JOINED_SERVER.invoke(Runnable::run));
      NeoForge.EVENT_BUS.addListener(LoggingOut.class, e -> SlateEvents.CLIENT_LEFT_SERVER.invoke(Runnable::run));
      NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.InputEvent.Key.class, e -> {
         if (e.getAction() == 1 && Minecraft.getInstance().screen == null) {
            SlateEvents.KEY_PRESSED.invokeUntilConsumed(l -> l.onKey(e.getKey(), e.getScanCode(), e.getModifiers()));
         }
      });
      NeoForge.EVENT_BUS
         .addListener(
            EventPriority.HIGHEST,
            false,
            net.neoforged.neoforge.client.event.ScreenEvent.Render.Post.class,
            e -> ContainerMotion.begin(e.getScreen(), e.getGuiGraphics())
         );
      NeoForge.EVENT_BUS
         .addListener(
            EventPriority.LOWEST,
            true,
            net.neoforged.neoforge.client.event.ScreenEvent.Render.Post.class,
            e -> ContainerMotion.end(e.getScreen(), e.getGuiGraphics())
         );
      NeoForge.EVENT_BUS
         .addListener(
            RenderLevelStageEvent.class,
            e -> {
               if (e.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS && SlateRenderEvents.hasAfterTranslucentListeners()) {
                  SlateRenderEvents.fireAfterTranslucent(
                     new SlateRenderEvents.WorldRenderContext(
                        e.getPoseStack(), e.getModelViewMatrix(), e.getProjectionMatrix(), e.getCamera(), e.getPartialTick().getGameTimeDeltaPartialTick(false)
                     )
                  );
               }
            }
         );
   }

   private SlateNeoForgeClient() {
   }
}
