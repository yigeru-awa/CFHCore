package com.onehumanawa.cfhcore.content.slate.core.client;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.layout.action.ActionType;
import com.onehumanawa.cfhcore.content.slate.core.layout.action.Actions;
import com.onehumanawa.cfhcore.content.slate.core.platform.SlatePlatform;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateSounds;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateToasts;
import java.net.URI;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerData.Type;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

public final class CoreActions {
   public static final Map<String, Function<Screen, Screen>> SCREEN_FACTORIES = Collections.synchronizedMap(new LinkedHashMap<>());

   public static void openScreen(String id) {
      Minecraft mc = Minecraft.getInstance();
      Function<Screen, Screen> f = SCREEN_FACTORIES.get(id);
      if (f != null) {
         mc.setScreen(f.apply(mc.screen));
      } else if (id.startsWith("custom:")) {
         mc.setScreen(new CustomScreen(id.substring(7), mc.screen));
      } else {
         Slate.LOGGER.warn("[Slate] no screen factory for {}", id);
         // CFH: Keep the screen id literal and translate the warning.
         SlateToasts.show(Component.translatable("slate.action.unknown_screen"), Component.literal(id), Icon.WARNING);
      }
   }

   static void registerAll() {
      Minecraft mc = Minecraft.getInstance();
      Actions.register(
         new ActionType(
            "slate:open_screen",
            Component.translatable("slate.action.open_screen"),
            List.of(ActionType.Arg.screen("screen", Component.translatable("slate.action.arg.screen"))),
            a -> openScreen(a.getOrDefault("screen", "minecraft:title"))
         )
      );
      Actions.register(new ActionType("slate:back", Component.translatable("slate.action.back"), List.of(), a -> {
         if (mc.screen != null) {
            mc.screen.onClose();
         }
      }));
      Actions.register(new ActionType("slate:close", Component.translatable("slate.action.close"), List.of(), a -> mc.setScreen(null)));
      Actions.register(
         new ActionType(
            "slate:open_url",
            Component.translatable("slate.action.open_url"),
            List.of(
               ActionType.Arg.text("url", Component.translatable("slate.action.arg.url"), "https://"),
               ActionType.Arg.bool("confirm", Component.translatable("slate.action.arg.confirm"), true)
            ),
            a -> {
               String url = a.getOrDefault("url", "");
               if (!url.isBlank()) {
                  if (Boolean.parseBoolean(a.getOrDefault("confirm", "true"))) {
                     Screen prev = mc.screen;
                     mc.setScreen(new ConfirmLinkScreen(ok -> {
                        if (ok) {
                           SlatePlatform.get().openUri(URI.create(url));
                        }

                        mc.setScreen(prev);
                     }, url, true));
                  } else {
                     SlatePlatform.get().openUri(URI.create(url));
                  }
               }
            }
         )
      );
      Actions.register(
         new ActionType(
            "slate:run_command",
            Component.translatable("slate.action.run_command"),
            List.of(ActionType.Arg.text("command", Component.translatable("slate.action.arg.command"), "/help")),
            a -> {
               String cmd = a.getOrDefault("command", "").trim();
               if (!cmd.isEmpty() && mc.player != null && mc.getConnection() != null) {
                  if (cmd.startsWith("/")) {
                     cmd = cmd.substring(1);
                  }

                  mc.getConnection().sendCommand(cmd);
               }
            }
         )
      );
      Actions.register(
         new ActionType(
            "slate:say",
            Component.translatable("slate.action.say"),
            List.of(ActionType.Arg.text("message", Component.translatable("slate.action.arg.message"), "")),
            a -> {
               String m = a.getOrDefault("message", "");
               if (!m.isBlank() && mc.getConnection() != null) {
                  mc.getConnection().sendChat(m);
               }
            }
         )
      );
      Actions.register(
         new ActionType(
            "slate:join_server",
            Component.translatable("slate.action.join_server"),
            List.of(
               ActionType.Arg.text("address", Component.translatable("slate.action.arg.address"), "play.example.com"),
               ActionType.Arg.text("name", Component.translatable("slate.action.arg.name"), "Server")
            ),
            a -> joinServer(a.getOrDefault("address", ""), a.getOrDefault("name", "Server"))
         )
      );
      Actions.register(new ActionType("slate:quit", Component.translatable("slate.action.quit"), List.of(), a -> mc.stop()));
      Actions.register(
         new ActionType(
            "slate:open_folder",
            Component.translatable("slate.action.open_folder"),
            List.of(ActionType.Arg.text("path", Component.translatable("slate.action.arg.path"), "screenshots")),
            a -> {
               Path p = SlatePlatform.get().gameDir().resolve(a.getOrDefault("path", "."));
               Util.getPlatform().openPath(p);
            }
         )
      );
      Actions.register(
         new ActionType(
            "slate:copy_text",
            Component.translatable("slate.action.copy_text"),
            List.of(ActionType.Arg.text("text", Component.translatable("slate.action.arg.text"), "")),
            a -> {
               mc.keyboardHandler.setClipboard(a.getOrDefault("text", ""));
               SlateToasts.show(Component.translatable("slate.copied"), null, Icon.COPY);
            }
         )
      );
      Actions.register(
         new ActionType(
            "slate:play_sound",
            Component.translatable("slate.action.play_sound"),
            List.of(
               ActionType.Arg.text("sound", Component.translatable("slate.action.arg.sound"), "minecraft:ui.button.click"),
               ActionType.Arg.number("pitch", Component.translatable("slate.action.arg.pitch"), "1.0")
            ),
            a -> {
               ResourceLocation rl = ResourceLocation.tryParse(a.getOrDefault("sound", ""));
               if (rl != null) {
                  float pitch = 1.0F;

                  try {
                     pitch = Float.parseFloat(a.getOrDefault("pitch", "1"));
                  } catch (NumberFormatException var5) {
                  }

                  mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(rl), pitch));
               }
            }
         )
      );
      Actions.register(new ActionType("slate:toggle_fullscreen", Component.translatable("slate.action.toggle_fullscreen"), List.of(), a -> {
         mc.getWindow().toggleFullScreen();
         mc.options.fullscreen().set(mc.getWindow().isFullscreen());
         mc.options.save();
      }));
      Actions.register(
         new ActionType(
            "slate:set_skin",
            Component.translatable("slate.action.set_skin"),
            List.of(ActionType.Arg.choice("skin", Component.translatable("slate.action.arg.skin"), "TOGGLE", List.of("TOGGLE", "DARK", "VANILLA"))),
            a -> {
               String s = a.getOrDefault("skin", "TOGGLE");
               Slate.configFile().update(c -> c.skin = "TOGGLE".equals(s) ? (c.isVanillaSkin() ? "DARK" : "VANILLA") : s);
               Theme.reload();
               SlateSounds.tick();
            }
         )
      );
      Actions.register(
         new ActionType(
            "slate:toast",
            Component.translatable("slate.action.toast"),
            List.of(
               ActionType.Arg.text("title", Component.translatable("slate.action.arg.title"), "Hello"),
               ActionType.Arg.text("body", Component.translatable("slate.action.arg.body"), "")
            ),
            a -> SlateToasts.show(
                  Component.literal(a.getOrDefault("title", "")), a.getOrDefault("body", "").isEmpty() ? null : Component.literal(a.get("body")), Icon.INFO
               )
         )
      );
      Actions.register(
         new ActionType(
            "slate:if_mod_loaded",
            Component.translatable("slate.action.if_mod_loaded"),
            List.of(
               ActionType.Arg.text("mod", Component.translatable("slate.action.arg.mod"), "slate_menu"),
               ActionType.Arg.text("then", Component.translatable("slate.action.arg.then"), "slate:open_screen"),
               ActionType.Arg.text("then_arg", Component.translatable("slate.action.arg.then_arg"), "screen=slate:hub")
            ),
            a -> {
               if (SlatePlatform.get().isModLoaded(a.getOrDefault("mod", ""))) {
                  Actions.run(a.getOrDefault("then", ""), parseArgs(a.getOrDefault("then_arg", "")));
               }
            }
         )
      );
      Actions.register(
         new ActionType(
            "slate:sequence",
            Component.translatable("slate.action.sequence"),
            List.of(ActionType.Arg.text("actions", Component.translatable("slate.action.arg.sequence"), "slate:close; slate:open_screen screen=slate:hub")),
            a -> {
               for (String step : a.getOrDefault("actions", "").split(";")) {
                  String s = step.trim();
                  if (!s.isEmpty()) {
                     int sp = s.indexOf(32);
                     Actions.run(sp < 0 ? s : s.substring(0, sp), sp < 0 ? Map.of() : parseArgs(s.substring(sp + 1)));
                  }
               }
            }
         )
      );
   }

   public static Map<String, String> parseArgs(String s) {
      Map<String, String> m = new LinkedHashMap<>();

      for (String part : s.trim().split("\\s+")) {
         int eq = part.indexOf(61);
         if (eq > 0) {
            m.put(part.substring(0, eq), part.substring(eq + 1));
         }
      }

      return m;
   }

   public static void joinServer(String address, String name) {
      if (address != null && !address.isBlank()) {
         Minecraft mc = Minecraft.getInstance();
         ServerData data = new ServerData(name != null && !name.isBlank() ? name : address, address, Type.OTHER);
         ConnectScreen.startConnecting((Screen)(mc.screen != null ? mc.screen : new TitleScreen()), mc, ServerAddress.parseString(address), data, false, null);
      }
   }

   private CoreActions() {
   }

   static {
      SCREEN_FACTORIES.put("minecraft:title", p -> new TitleScreen());
      SCREEN_FACTORIES.put("minecraft:select_world", SelectWorldScreen::new);
      SCREEN_FACTORIES.put("minecraft:multiplayer", JoinMultiplayerScreen::new);
      SCREEN_FACTORIES.put("minecraft:options", p -> new OptionsScreen(p, Minecraft.getInstance().options));
      SCREEN_FACTORIES.put("minecraft:inventory", p -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player == null) {
            return p;
         } else if (mc.gameMode != null && mc.gameMode.hasInfiniteItems()) {
            mc.player.connection.sendCommand("gamemode survival");
            return p;
         } else {
            return new InventoryScreen(mc.player);
         }
      });
      SCREEN_FACTORIES.put(
         "minecraft:creative_inventory",
         p -> {
            Minecraft mc = Minecraft.getInstance();
            return (Screen)(mc.player != null && mc.player.connection != null
               ? new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), (Boolean)mc.options.operatorItemsTab().get())
               : p);
         }
      );
      SCREEN_FACTORIES.put("slate:hub", SlateHubScreen::new);
      SCREEN_FACTORIES.put("slate:settings", CoreSettingsScreen::new);
   }
}
