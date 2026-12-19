package com.onehumanawa.cfhcore.content.slate.core.client.setup;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.client.preview.ScreenPreview;
import com.onehumanawa.cfhcore.content.slate.core.client.settings.LayoutStyleRows;
import com.onehumanawa.cfhcore.content.slate.core.config.CoreConfig;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Fonts;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icons;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.layout.ui.Rect;
import com.onehumanawa.cfhcore.content.slate.core.screen.Reskin;
import com.onehumanawa.cfhcore.content.slate.core.screen.SlateScreen;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.Layout;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlots;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.Style;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateButton;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateCard;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateLabel;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateScrollPanel;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateToggle;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateWidget;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class SlateSetupScreen extends SlateScreen {
   private static final int CARD_PAD = 10;
   private static final int GAP = 8;
   private static final int BOTTOM_H = 34;
   private static final int PANEL_PAD = 2;
   private static final int END_PAD = 2;
   private static final int TITLE_ROW = 16;
   private static final int MIN_FRAME = 70;
   private static final int FRAME_MARGIN = 6;
   private static final int WINDOW_W = 16;
   private static final int WINDOW_H = 9;
   @Nullable
   private final Runnable onDone;
   private int titleY;
   private Rect bottom = new Rect(0, 0, 0, 0);
   private final ScreenPreview menusPreview = new ScreenPreview(() -> MenuSlots.preview("minecraft:title", TitleScreen::new));

   public SlateSetupScreen(@Nullable Screen parent, @Nullable Runnable onDone) {
      super(Component.translatable("slate.setup.title"), parent);
      this.onDone = onDone;
      this.showHeader = false;
      this.showBack = false;
      this.panoramaBackground = true;
   }

   public SlateSetupScreen(@Nullable Screen parent) {
      this(parent, null);
   }

   public static boolean wanted() {
      return !Slate.config().setupDone;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   protected void build() {
      boolean compact = this.height < 260;
      this.titleY = compact ? 6 : 14;
      int top = this.titleY + (compact ? 26 : 34);
      int contentW = Math.min(this.width - 24, 680);
      int x0 = (this.width - contentW) / 2;
      Rect body = new Rect(x0, top, contentW, this.height - top - 34);
      this.bottom = new Rect(x0, this.height - 34, contentW, 34);
      SlateScrollPanel panel = this.add(new SlateScrollPanel(body.x(), body.y(), body.w(), body.h()).padding(2));
      int inner = panel.innerWidth();
      boolean wide = inner >= 470 && !compact;
      int cardsW = wide ? Math.round((float)inner * 0.52F) : inner;
      int previewW = wide ? inner - cardsW - 8 : inner;
      SlateSetupScreen.Row layout = this.layoutCard(panel, 0, cardsW);
      SlateSetupScreen.Row style = this.styleCard(panel, layout.bottom() + 8, cardsW);
      if (wide) {
         int containersTop = style.bottom() + 8;
         SlateSetupScreen.Row containers = this.containersCard(panel, containersTop, cardsW, body.h() - 2 - 2 - containersTop);
         int px = cardsW + 8;
         panel.add(
            new SlateSetupScreen.PreviewWidget(
               previewW, style.bottom() - layout.y(), SlateSetupScreen.PreviewWidget.Kind.MENUS, layout.caption(), layout.head()
            ),
            px,
            layout.y()
         );
         panel.add(
            new SlateSetupScreen.PreviewWidget(
               previewW, containers.height(), SlateSetupScreen.PreviewWidget.Kind.CONTAINER, containers.caption(), containers.head()
            ),
            px,
            containers.y()
         );
         panel.setContentHeight(containers.bottom() + 2);
      } else {
         int y = style.bottom() + 8;
         int menusH = 14 + frameHeight(previewW, 16, 9, Integer.MAX_VALUE);
         panel.add(new SlateSetupScreen.PreviewWidget(previewW, menusH, SlateSetupScreen.PreviewWidget.Kind.MENUS, 0, 14), 0, y);
         y += menusH + 8;
         SlateSetupScreen.Row containers = this.containersCard(panel, y, cardsW, 0);
         y = containers.bottom() + 8;
         int containerH = 14 + frameHeight(previewW, 176, 166, 166);
         panel.add(new SlateSetupScreen.PreviewWidget(previewW, containerH, SlateSetupScreen.PreviewWidget.Kind.CONTAINER, 0, 14), 0, y);
         panel.setContentHeight(y + containerH + 2);
      }

      int bw = 110;
      this.add(
         new SlateButton(this.bottom.right() - 110, this.bottom.y() + 7, 110, Component.translatable("slate.setup.confirm"), this::confirm)
            .variant(SlateButton.Variant.PRIMARY)
            .icon(Icon.CHECK)
      );
   }

   private SlateSetupScreen.Row layoutCard(SlateScrollPanel panel, int y, int w) {
      Layout current = Slate.config().layout();
      Component note = !MenuSlots.uiModuleLoaded()
         ? Component.translatable("slate.setup.needs_ui")
         : (!LayoutStyleRows.overhaulExists() ? Component.translatable("slate.setup.no_overhaul_yet") : null);
      return this.optionCard(
         panel,
         y,
         w,
         Icon.LAYERS,
         Component.translatable("slate.setup.row.layout"),
         LayoutStyleRows.layoutSegmented(0, 0, w - 20 - 22, l -> this.changed()),
         LayoutStyleRows.layoutDescription(current),
         note,
         0
      );
   }

   private SlateSetupScreen.Row styleCard(SlateScrollPanel panel, int y, int w) {
      Style current = Slate.config().style();
      return this.optionCard(
         panel,
         y,
         w,
         Icon.PALETTE,
         Component.translatable("slate.setup.row.style"),
         LayoutStyleRows.styleSegmented(0, 0, w - 20 - 22, s -> this.changed()),
         LayoutStyleRows.styleDescription(current),
         null,
         0
      );
   }

   private SlateSetupScreen.Row containersCard(SlateScrollPanel panel, int y, int w, int room) {
      SlateToggle toggle = new SlateToggle(0, 0, w - 20 - 22, Fonts.heading(LayoutStyleRows.containersLabel()), Slate.config().reskinContainers, v -> {
         LayoutStyleRows.applyContainers(v);
         this.changed();
      });
      return this.optionCard(
         panel,
         y,
         w,
         Icon.BLOCK,
         null,
         toggle,
         Component.translatable("slate.setup.containers.desc"),
         null,
         Math.min(10 + toggle.getHeight() + 70, Math.max(0, room))
      );
   }

   private SlateSetupScreen.Row optionCard(
      SlateScrollPanel panel,
      int y,
      int w,
      Icon icon,
      @Nullable Component title,
      AbstractWidget control,
      Component description,
      @Nullable Component note,
      int minHeight
   ) {
      SlateCard card = new SlateCard(0, 0, w, 10).flat();
      int inner = w - 20;
      int textX = 32;
      card.add(new SlateSetupScreen.IconGlyph(icon), 10, 12);
      int cy = 10;
      int head;
      int caption;
      if (title != null) {
         card.add(new SlateLabel(0, 0, inner - 22, Fonts.heading(title)).style(SlateLabel.Style.TITLE), 32, cy);
         head = cy + 16;
         caption = cy;
         cy += 16;
      } else {
         head = cy + control.getHeight();
         caption = cy + Math.max(0, (control.getHeight() - 9) / 2);
      }

      card.add(control, 32, cy);
      cy += control.getHeight() + 6;
      SlateLabel desc = new SlateLabel(0, 0, inner - 22, description).style(SlateLabel.Style.MUTED).wrap(true);
      card.add(desc, 32, cy);
      cy += desc.getHeight();
      if (note != null) {
         cy += 4;
         SlateLabel n = new SlateLabel(0, 0, inner - 22, note).style(SlateLabel.Style.CAPTION).wrap(true);
         card.add(n, 32, cy);
         cy += n.getHeight();
      }

      card.setHeight(Math.max(cy + 10, minHeight));
      panel.add(card, 0, y);
      return new SlateSetupScreen.Row(y, card.getHeight(), head, caption);
   }

   private static int frameHeight(int width, int aw, int ah, int max) {
      long wanted = Math.round((double)((width - 6) * ah) / (double)aw) + 6L;
      return (int)Math.max(70L, Math.min((long)max, wanted));
   }

   private static Rect fit(Rect box, int aw, int ah) {
      float s = Math.min((float)box.w() / (float)aw, (float)box.h() / (float)ah);
      int w = Math.max(1, Math.round((float)aw * s));
      int h = Math.max(1, Math.round((float)ah * s));
      return new Rect(box.x() + (box.w() - w) / 2, box.y() + (box.h() - h) / 2, w, h);
   }

   private void changed() {
      Reskin.invalidate();
      this.menusPreview.invalidate();
      this.rebuildWidgets();
   }

   private void confirm() {
      Slate.configFile().update(c -> c.setupDone = true);
      Theme.reload();
      Reskin.invalidate();
      if (this.onDone != null) {
         this.onDone.run();
      } else {
         this.minecraft.setScreen(this.parent);
      }
   }

   @Override
   public void back() {
      this.confirm();
   }

   public void tick() {
      super.tick();
      this.menusPreview.tick();
   }

   public void removed() {
      super.removed();
      this.menusPreview.close();
   }

   @Override
   protected void renderContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      Theme t = Theme.current();
      Palette p = t.palette();
      boolean van = t.isVanilla();
      int x0 = this.bottom.x();
      Component title = Fonts.heading(Component.translatable("slate.setup.title"));
      g.drawString(this.font, title, x0, this.titleY, van ? -1 : p.text(), van);
      if (!van) {
         SlateDraw.accentCap(g, x0, this.titleY + 11, Math.min(48, this.font.width(title)), 1.0F);
      }

      int subY = this.titleY + (this.height < 260 ? 12 : 16);
      g.drawString(
         this.font, SlateDraw.truncate(Component.translatable("slate.setup.subtitle"), this.bottom.w()), x0, subY, van ? -4144960 : p.textMuted(), van
      );
      Component hint = Component.translatable("slate.setup.hint");
      int hintW = this.bottom.w() - 120;
      if (hintW > 60) {
         g.drawString(this.font, SlateDraw.truncate(hint, hintW), x0, SlateDraw.textY(this.bottom.y(), 34), van ? -6250336 : p.textDim(), van);
      }
   }

   private static final class IconGlyph extends SlateWidget {
      private final Icon icon;

      IconGlyph(Icon icon) {
         super(0, 0, 16, 16, Component.empty());
         this.icon = icon;
         this.active = false;
      }

      public boolean mouseClicked(double mx, double my, int button) {
         return false;
      }

      public ComponentPath nextFocusPath(FocusNavigationEvent e) {
         return null;
      }

      @Override
      protected void renderDark(GuiGraphics g, int mx, int my, float pt) {
         Icons.draw(g, this.icon, this.getX(), this.getY() + this.enterOffset(), 16, Colors.scaleAlpha(Theme.current().accentInk(), this.effectiveAlpha()));
      }

      @Override
      protected void renderVanilla(GuiGraphics g, int mx, int my, float pt) {
         Icons.draw(g, this.icon, this.getX(), this.getY() + this.enterOffset(), 16, Colors.scaleAlpha(-1, this.effectiveAlpha()));
      }
   }

   private final class PreviewWidget extends SlateWidget {
      static final int CAPTION_H = 14;
      private final SlateSetupScreen.PreviewWidget.Kind kind;
      private final int captionY;
      private final int frameTop;

      PreviewWidget(final int w, final int h, final SlateSetupScreen.PreviewWidget.Kind kind, final int captionY, final int frameTop) {
         super(
            0,
            0,
            w,
            h,
            Component.translatable(kind == SlateSetupScreen.PreviewWidget.Kind.MENUS ? "slate.setup.preview.menus" : "slate.setup.preview.containers")
         );
         this.kind = kind;
         this.captionY = captionY;
         this.frameTop = frameTop;
         this.active = false;
      }

      public boolean mouseClicked(double mx, double my, int button) {
         return false;
      }

      public ComponentPath nextFocusPath(FocusNavigationEvent e) {
         return null;
      }

      @Override
      protected void renderDark(GuiGraphics g, int mx, int my, float pt) {
         this.draw(g, pt);
      }

      @Override
      protected void renderVanilla(GuiGraphics g, int mx, int my, float pt) {
         this.draw(g, pt);
      }

      private void draw(GuiGraphics g, float partialTick) {
         float a = this.effectiveAlpha();
         if (!(a <= 0.004F)) {
            int x = this.getX();
            int y = this.getY() + this.enterOffset();
            int w = this.getWidth();
            int h = this.getHeight();
            CoreConfig cfg = Slate.config();
            Component caption = this.kind == SlateSetupScreen.PreviewWidget.Kind.MENUS
               ? Component.translatable(
                  "slate.setup.preview.menus.caption",
                  new Object[]{
                     LayoutStyleRows.layoutName(MenuSlots.effective("minecraft:title")), LayoutStyleRows.styleName(MenuSlots.style("minecraft:title"))
                  }
               )
               : Component.translatable("slate.setup.preview.containers." + (cfg.reskinContainers ? "custom" : "vanilla"));
            SlateDraw.sectionRule(g, caption, x, y + this.captionY, w, a);
            Rect frame = new Rect(x, y + this.frameTop, w, h - this.frameTop);
            SlateDraw.floatingPanel(g, frame.x(), frame.y(), frame.w(), frame.h(), a);
            Rect in = frame.inset(3);
            if (this.kind == SlateSetupScreen.PreviewWidget.Kind.MENUS) {
               Rect window = SlateSetupScreen.fit(in, 16, 9);
               if (!SlateSetupScreen.this.menusPreview.render(g, window.x(), window.y(), window.w(), window.h(), a, partialTick)) {
                  SetupPreview.menus(g, window, cfg.hasCustomLayout(), cfg.customStyle(), a);
               }
            } else {
               SetupPreview.container(g, in, cfg.reskinContainers, a);
            }
         }
      }

      static enum Kind {
         MENUS,
         CONTAINER;
      }
   }

   private static record Row(int y, int height, int head, int caption) {
      int bottom() {
         return this.y + this.height;
      }
   }
}
