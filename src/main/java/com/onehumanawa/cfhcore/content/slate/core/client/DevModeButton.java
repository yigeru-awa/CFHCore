package com.onehumanawa.cfhcore.content.slate.core.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.event.SlateEvents;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.layout.LayoutApplier;
import com.onehumanawa.cfhcore.content.slate.core.layout.editor.LayoutEditor;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateButton;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateIconButton;
import java.util.ArrayList;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

// CFH: Restore Java types and bindings lost in bytecode translation.
public final class DevModeButton {
   private static final int SIZE = 20;
   private static final int MARGIN = 4;

   static void init() {
      SlateEvents.SCREEN_INIT_POST.register(DevModeButton::onScreenInit);
      Theme.onChange(() -> {
         if (RenderSystem.isOnRenderThread()) {
            refresh(Minecraft.getInstance().screen);
         }
      });
   }

   public static DevModeButton.Place place() {
      return DevModeButton.Place.parse(Slate.config().devPencil);
   }

   private static Component tooltip() {
      return SlateClient.EDITOR_KEY.isUnbound()
         ? Component.translatable("slate.dev.edit_screen.no_key")
         : Component.translatable("slate.dev.edit_screen.key", new Object[]{SlateClient.EDITOR_KEY.getTranslatedKeyMessage()});
   }

   private static void onScreenInit(Screen screen) {
      DevModeButton.Place place = place();
      if (place != DevModeButton.Place.HIDDEN && Slate.config().devMode && !LayoutEditor.isEditing() && LayoutEditor.canEdit(screen)) {
         if (screen instanceof LayoutApplier.ScreenAccess access) {
            access.slate$add(new DevModeButton.Pencil(x(screen, place), y(screen, place), () -> LayoutEditor.start(screen)));
         }
      }
   }

   private static int x(Screen screen, DevModeButton.Place place) {
      return place != DevModeButton.Place.BOTTOM_LEFT && place != DevModeButton.Place.TOP_LEFT ? screen.width - 20 - 4 : 4;
   }

   private static int y(Screen screen, DevModeButton.Place place) {
      return place != DevModeButton.Place.TOP_LEFT && place != DevModeButton.Place.TOP_RIGHT ? screen.height - 20 - 4 : 4;
   }

   private static void refresh(@Nullable Screen screen) {
      if (screen != null && screen instanceof LayoutApplier.ScreenAccess access) {
         ArrayList<DevModeButton.Pencil> pencils = new ArrayList<>();

         for (GuiEventListener child : screen.children()) {
            if (child instanceof DevModeButton.Pencil p) {
               pencils.add(p);
            }
         }

         DevModeButton.Place place = place();
         if (place == DevModeButton.Place.HIDDEN || !Slate.config().devMode) {
            for (DevModeButton.Pencil p : pencils) {
               access.slate$remove(p);
            }
         } else if (pencils.isEmpty()) {
            if (!LayoutEditor.isEditing()) {
               onScreenInit(screen);
            }
         } else {
            for (DevModeButton.Pencil p : pencils) {
               p.setPosition(x(screen, place), y(screen, place));
            }
         }
      }
   }

   public static void editorToggled(Screen screen, boolean editing) {
      boolean found = false;

      for (GuiEventListener child : screen.children()) {
         if (child instanceof DevModeButton.Pencil p) {
            p.visible = !editing;
            found = true;
         }
      }

      if (!editing && !found) {
         onScreenInit(screen);
      }
   }

   private DevModeButton() {
   }

   public static final class Pencil extends SlateIconButton {
      Pencil(int x, int y, Runnable onPress) {
         super(x, y, 20, Icon.EDIT, DevModeButton.tooltip(), onPress);
         this.variant(SlateButton.Variant.GHOST);
      }
   }

   public static enum Place {
      BOTTOM_RIGHT,
      BOTTOM_LEFT,
      TOP_RIGHT,
      TOP_LEFT,
      HIDDEN;

      public static DevModeButton.Place parse(@Nullable String value) {
         if (value != null) {
            for (DevModeButton.Place p : values()) {
               if (p.name().equalsIgnoreCase(value.trim())) {
                  return p;
               }
            }
         }

         return BOTTOM_RIGHT;
      }

      public String key() {
         return this.name().toLowerCase(Locale.ROOT);
      }

      public Component title() {
         return Component.translatable("slate.dev_pencil." + this.key());
      }
   }
}
