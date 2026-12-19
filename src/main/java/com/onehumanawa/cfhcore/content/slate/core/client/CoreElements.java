package com.onehumanawa.cfhcore.content.slate.core.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.gfx.ImageFiles;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.layout.ElementType;
import com.onehumanawa.cfhcore.content.slate.core.layout.ElementTypes;
import com.onehumanawa.cfhcore.content.slate.core.layout.Placeholders;
import com.onehumanawa.cfhcore.content.slate.core.layout.ScreenLayout;
import com.onehumanawa.cfhcore.content.slate.core.layout.action.ActionType;
import com.onehumanawa.cfhcore.content.slate.core.layout.action.Actions;
import com.onehumanawa.cfhcore.content.slate.core.platform.SlatePlatform;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateAvatar;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateButton;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateIconButton;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateLabel;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateSeparator;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateWidget;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class CoreElements {
   private static Component text(ScreenLayout.Element e, String key, String def) {
      return Component.literal(Placeholders.apply(e.props.getOrDefault(key, def)));
   }

   private static Icon icon(ScreenLayout.Element e, String key, Icon def) {
      try {
         return Icon.valueOf(e.props.getOrDefault(key, def.name()).toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException var4) {
         return def;
      }
   }

   // CFH: Localize editor labels without changing stored element properties.
   static void registerAll() {
      ElementTypes.register(
         new CoreElements.Simple(
            "slate:button",
            "Button",
            Icon.TOGGLE,
            new int[]{100, 20},
            List.of(
               ActionType.Arg.text("label", Component.translatable("slate_editor.field.label"), "Button"),
               ActionType.Arg.choice("variant", Component.translatable("slate_editor.field.style"),
                  "SECONDARY", List.of("PRIMARY", "SECONDARY", "GHOST", "DANGER")),
               ActionType.Arg.text("icon", Component.translatable("slate_editor.field.icon_hint"), ""),
               ActionType.Arg.text("tooltip", Component.translatable("slate_editor.field.tooltip"), "")
            ),
            (screen, e, x, y, w, h, run) -> {
               SlateButton b = new SlateButton(x, y, w, h, text(e, "label", "Button"), run);

               try {
                  b.variant(SlateButton.Variant.valueOf(e.props.getOrDefault("variant", "SECONDARY").toUpperCase(Locale.ROOT)));
               } catch (IllegalArgumentException var10) {
               }

               String ic = e.props.getOrDefault("icon", "");
               if (!ic.isEmpty()) {
                  b.icon(icon(e, "icon", Icon.DOT));
               }

               String tip = e.props.getOrDefault("tooltip", "");
               if (!tip.isEmpty()) {
                  b.tip(text(e, "tooltip", ""));
               }

               return b;
            }
         )
      );
      ElementTypes.register(
         new CoreElements.Simple(
            "slate:icon_button",
            "Icon button",
            Icon.STAR,
            new int[]{20, 20},
            List.of(
               ActionType.Arg.text("icon", Component.translatable("slate_editor.field.icon"), "STAR"),
               ActionType.Arg.text("tooltip", Component.translatable("slate_editor.field.tooltip"), "")
            ),
            (screen, e, x, y, w, h, run) -> new SlateIconButton(x, y, Math.min(w, h), icon(e, "icon", Icon.STAR), text(e, "tooltip", ""), run)
         )
      );
      ElementTypes.register(
         new CoreElements.Simple(
            "slate:label",
            "Text",
            Icon.TEXT,
            new int[]{120, 10},
            List.of(
               ActionType.Arg.multiline("text", Component.translatable("slate_editor.field.text"), "Hello {player}"),
               ActionType.Arg.choice("style", Component.translatable("slate_editor.field.style"),
                  "BODY", List.of("HEADING", "TITLE", "BODY", "MUTED", "CAPTION")),
               ActionType.Arg.choice("align", Component.translatable("slate_editor.field.align"), "LEFT", List.of("LEFT", "CENTER", "RIGHT")),
               ActionType.Arg.text("color", Component.translatable("slate_editor.field.color"), ""),
               ActionType.Arg.bool("wrap", Component.translatable("slate_editor.field.wrap"), false)
            ),
            (screen, e, x, y, w, h, run) -> {
               SlateLabel l = new CoreElements.LiveLabel(x, y, w, e);

               try {
                  l.style(SlateLabel.Style.valueOf(e.props.getOrDefault("style", "BODY").toUpperCase(Locale.ROOT)));
               } catch (IllegalArgumentException var10) {
               }

               try {
                  l.align(SlateLabel.Align.valueOf(e.props.getOrDefault("align", "LEFT").toUpperCase(Locale.ROOT)));
               } catch (IllegalArgumentException var9) {
               }

               int c = Colors.fromHex(e.props.getOrDefault("color", ""), 0);
               if (c != 0) {
                  l.color(c);
               }

               l.wrap(Boolean.parseBoolean(e.props.getOrDefault("wrap", "false")));
               return l;
            }
         ) {
            @Override
            public boolean clickable() {
               return false;
            }
         }
      );
      ElementTypes.register(
         new CoreElements.Simple(
            "slate:image",
            "Image",
            Icon.IMAGE,
            new int[]{64, 64},
            List.of(
               ActionType.Arg.text("source", Component.translatable("slate_editor.field.source"), "config/slate/images/logo.png"),
               ActionType.Arg.choice("fit", Component.translatable("slate_editor.field.fit"), "CONTAIN", List.of("CONTAIN", "COVER", "STRETCH")),
               ActionType.Arg.number("alpha", Component.translatable("slate_editor.field.opacity"), "1")
            ),
            (screen, e, x, y, w, h, run) -> new CoreElements.ImageElement(x, y, w, h, e, run)
         )
      );
      ElementTypes.register(
         new CoreElements.Simple(
            "slate:panel",
            "Panel",
            Icon.PANEL,
            new int[]{120, 80},
            List.of(
               ActionType.Arg.text("fill", Component.translatable("slate_editor.field.fill"), ""),
               ActionType.Arg.text("border", Component.translatable("slate_editor.field.border"), ""),
               ActionType.Arg.number("alpha", Component.translatable("slate_editor.field.opacity"), "1")
            ),
            (screen, e, x, y, w, h, run) -> new CoreElements.PanelElement(x, y, w, h, e)
         ) {
            @Override
            public boolean clickable() {
               return false;
            }
         }
      );
      ElementTypes.register(
         new CoreElements.Simple(
            "slate:separator",
            "Separator",
            Icon.MINUS,
            new int[]{120, 1},
            List.of(
               ActionType.Arg.text("caption", Component.translatable("slate_editor.field.caption"), ""),
               ActionType.Arg.bool("vertical", Component.translatable("slate_editor.field.vertical"), false)
            ),
            (screen, e, x, y, w, h, run) -> {
               String cap = e.props.getOrDefault("caption", "");
               if (Boolean.parseBoolean(e.props.getOrDefault("vertical", "false"))) {
                  return new SlateSeparator(x, y, h, true);
               } else {
                  return cap.isEmpty() ? new SlateSeparator(x, y, w, false) : new SlateSeparator(x, y, w, Component.literal(cap));
               }
            }
         ) {
            @Override
            public boolean clickable() {
               return false;
            }
         }
      );
      ElementTypes.register(
         new CoreElements.Simple(
            "slate:player_head",
            "Player head",
            Icon.USER,
            new int[]{32, 32},
            List.of(ActionType.Arg.text("player", Component.translatable("slate_editor.field.player"), "")),
            (screen, e, x, y, w, h, run) -> {
               String name = e.props.getOrDefault("player", "");
               Minecraft mc = Minecraft.getInstance();
               SlateAvatar a = name.isEmpty()
                  ? new SlateAvatar(x, y, Math.min(w, h), mc.getGameProfile())
                  : new SlateAvatar(x, y, Math.min(w, h), UUIDUtil.createOfflinePlayerUUID(name), name);
               if (!e.actions.isEmpty()) {
                  a.onClick(run);
               }

               return a;
            }
         )
      );
      ElementTypes.register(
         new CoreElements.Simple(
            "slate:link",
            "Link",
            Icon.LINK,
            new int[]{100, 10},
            List.of(
               ActionType.Arg.text("label", Component.translatable("slate_editor.field.label"), "Website"),
               ActionType.Arg.text("url", Component.translatable("slate_editor.field.url"), "https://")
            ),
            (screen, e, x, y, w, h, run) -> {
               SlateButton b = new SlateButton(x, y, w, h, text(e, "label", "Link"), () -> {
                  Actions.run("slate:open_url", Map.of("url", e.props.getOrDefault("url", ""), "confirm", "true"));
                  run.run();
               }).variant(SlateButton.Variant.GHOST).leftAligned();
               b.icon(Icon.EXTERNAL);
               return b;
            }
         )
      );
      ElementTypes.register(
         new CoreElements.Simple(
            "slate:spacer",
            "Spacer",
            Icon.MOVE,
            new int[]{20, 20},
            List.of(),
            (screen, e, x, y, w, h, run) -> new CoreElements.PanelElement(x, y, w, h, e, true)
         ) {
            @Override
            public boolean clickable() {
               return false;
            }
         }
      );
   }

   private CoreElements() {
   }

   @FunctionalInterface
   interface Factory {
      AbstractWidget create(Screen var1, ScreenLayout.Element var2, int var3, int var4, int var5, int var6, Runnable var7);
   }

   static final class ImageElement extends SlateWidget {
      private final ScreenLayout.Element e;
      private final Runnable run;
      @Nullable
      private Path file;
      private ResourceLocation resource;
      private boolean requested;

      ImageElement(int x, int y, int w, int h, ScreenLayout.Element e, Runnable run) {
         super(x, y, w, h, Component.empty());
         this.e = e;
         this.run = run;
         this.active = !e.actions.isEmpty();
         this.silent();
      }

      @Override
      public void onClick(double mouseX, double mouseY) {
         super.onClick(mouseX, mouseY);
         this.run.run();
      }

      private void ensure() {
         if (!this.requested) {
            this.requested = true;
            String src = this.e.props.getOrDefault("source", "");
            if ((!src.contains(":") || src.contains("/") || src.contains("\\")) && !src.matches("^[a-z0-9_.-]+:[a-z0-9_./-]+$")) {
               this.file = SlatePlatform.get().gameDir().resolve(src);
            } else {
               this.resource = ResourceLocation.tryParse(src);
            }
         }
      }

      @Override
      protected void renderDark(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         this.ensure();
         float alpha = 1.0F;

         try {
            alpha = Float.parseFloat(this.e.props.getOrDefault("alpha", "1"));
         } catch (NumberFormatException var18) {
         }

         int x = this.getX();
         int y = this.getY();
         int w = this.getWidth();
         int h = this.getHeight();
         RenderSystem.enableBlend();
         g.setColor(1.0F, 1.0F, 1.0F, alpha * this.effectiveAlpha());
         ImageFiles.Picture picture = this.file == null ? null : ImageFiles.get(this.file);
         ResourceLocation frame = picture == null ? null : picture.frame();
         if (this.resource != null) {
            g.blit(this.resource, x, y, w, h, 0.0F, 0.0F, 256, 256, 256, 256);
         } else if (frame != null) {
            String fit = this.e.props.getOrDefault("fit", "CONTAIN").toUpperCase(Locale.ROOT);
            int dw = w;
            int dh = h;
            int dx = x;
            int dy = y;
            if (!"STRETCH".equals(fit)) {
               float s = "COVER".equals(fit)
                  ? Math.max((float)w / (float)picture.width(), (float)h / (float)picture.height())
                  : Math.min((float)w / (float)picture.width(), (float)h / (float)picture.height());
               dw = Math.round((float)picture.width() * s);
               dh = Math.round((float)picture.height() * s);
               dx = x + (w - dw) / 2;
               dy = y + (h - dh) / 2;
               if ("COVER".equals(fit)) {
                  SlateDraw.scissor(g, x, y, w, h);
               }
            }

            g.blit(frame, dx, dy, dw, dh, 0.0F, 0.0F, 1, 1, 1, 1);
            if ("COVER".equals(fit)) {
               SlateDraw.unscissor(g);
            }
         } else {
            SlateDraw.outline(g, x, y, w, h, Theme.current().border(), 0);
         }

         g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.disableBlend();
      }

      @Override
      protected void renderVanilla(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         this.renderDark(g, mouseX, mouseY, partialTick);
      }
   }

   static final class LiveLabel extends SlateLabel {
      private final ScreenLayout.Element e;
      private String lastText = "";

      LiveLabel(int x, int y, int w, ScreenLayout.Element e) {
         super(x, y, w, Component.literal(Placeholders.apply(e.props.getOrDefault("text", ""))));
         this.e = e;
      }

      @Override
      protected void renderDark(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         this.refresh();
         super.renderDark(g, mouseX, mouseY, partialTick);
      }

      @Override
      protected void renderVanilla(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         this.refresh();
         super.renderVanilla(g, mouseX, mouseY, partialTick);
      }

      private void refresh() {
         String t = Placeholders.apply(this.e.props.getOrDefault("text", ""));
         if (!t.equals(this.lastText)) {
            this.lastText = t;
            this.text(Component.literal(t));
         }
      }
   }

   static final class PanelElement extends SlateWidget {
      private final ScreenLayout.Element e;
      private final boolean invisible;

      PanelElement(int x, int y, int w, int h, ScreenLayout.Element e) {
         this(x, y, w, h, e, false);
      }

      PanelElement(int x, int y, int w, int h, ScreenLayout.Element e, boolean invisible) {
         super(x, y, w, h, Component.empty());
         this.e = e;
         this.invisible = invisible;
         this.active = false;
      }

      public boolean mouseClicked(double mouseX, double mouseY, int button) {
         return false;
      }

      public ComponentPath nextFocusPath(FocusNavigationEvent event) {
         return null;
      }

      @Override
      protected void renderDark(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         if (!this.invisible) {
            float alpha = 1.0F;

            try {
               alpha = Float.parseFloat(this.e.props.getOrDefault("alpha", "1"));
            } catch (NumberFormatException var10) {
            }

            Theme t = Theme.current();
            String own = this.e.props.getOrDefault("fill", "");
            int fill = own.isBlank() ? t.panel(t.surface()) : Colors.fromHex(own, t.surface());
            int border = Colors.fromHex(this.e.props.getOrDefault("border", ""), t.border());
            SlateDraw.panel(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), Colors.scaleAlpha(fill, alpha), Colors.scaleAlpha(border, alpha));
         }
      }

      @Override
      protected void renderVanilla(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         if (!this.invisible) {
            float alpha = 1.0F;

            try {
               alpha = Float.parseFloat(this.e.props.getOrDefault("alpha", "1"));
            } catch (NumberFormatException var7) {
            }

            int fill = Colors.fromHex(this.e.props.getOrDefault("fill", ""), -16777216);
            g.fill(
               this.getX(), this.getY(), this.getX() + this.getWidth(), this.getY() + this.getHeight(), Colors.scaleAlpha(Colors.withAlpha(fill, 144), alpha)
            );
            SlateDraw.outline(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), Colors.scaleAlpha(-7631989, alpha), 0);
         }
      }
   }

   static class Simple implements ElementType {
      private final String id;
      private final String label;
      private final Icon icon;
      private final int[] size;
      private final List<ActionType.Arg> props;
      private final CoreElements.Factory factory;

      Simple(String id, String label, Icon icon, int[] size, List<ActionType.Arg> props, CoreElements.Factory factory) {
         this.id = id;
         this.label = label;
         this.icon = icon;
         this.size = size;
         this.props = props;
         this.factory = factory;
      }

      @Override
      public String id() {
         return this.id;
      }

      @Override
      public Component label() {
         // CFH: Resolve element names in the current language when the editor opens.
         String name = this.id.substring(this.id.indexOf(':') + 1);
         return Component.translatableWithFallback("slate_editor.element." + name, this.label);
      }

      @Override
      public Icon icon() {
         return this.icon;
      }

      @Override
      public int[] defaultSize() {
         return this.size;
      }

      @Override
      public List<ActionType.Arg> props() {
         return this.props;
      }

      @Override
      public AbstractWidget create(Screen screen, ScreenLayout.Element element, int x, int y, int w, int h, Runnable runActions) {
         return this.factory.create(screen, element, x, y, w, h, runActions);
      }
   }
}
