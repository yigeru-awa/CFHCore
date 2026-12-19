package com.onehumanawa.cfhcore.content.slate.core.client;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.client.settings.LayoutStyleRows;
import com.onehumanawa.cfhcore.content.slate.core.client.setup.SlateSetupScreen;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Fonts;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icons;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.layout.editor.LayoutEditor;
import com.onehumanawa.cfhcore.content.slate.core.layout.ui.Rect;
import com.onehumanawa.cfhcore.content.slate.core.module.Modules;
import com.onehumanawa.cfhcore.content.slate.core.module.SlateModule;
import com.onehumanawa.cfhcore.content.slate.core.platform.SlatePlatform;
import com.onehumanawa.cfhcore.content.slate.core.screen.SlateScreen;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.Layout;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlots;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateButton;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateCard;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateIconButton;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateLabel;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateScrollPanel;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateSwatches;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateToggle;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateWidget;
import java.util.List;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class SlateHubScreen extends SlateScreen {
   private static final int CARD_PAD = 10;
   private static final int CARD_GAP = 8;
   private static final int ROW_H = 20;

   public SlateHubScreen(@Nullable Screen parent) {
      super(Component.translatable("slate.hub.title"), parent);
      this.maxContentWidth = 440;
   }

   @Override
   protected void build() {
      Rect c = this.contentRect();
      this.addHeaderAction(
         new SlateIconButton(
            0, 0, 20, Icon.SETTINGS, Component.translatable("slate.hub.settings"), () -> this.minecraft.setScreen(new CoreSettingsScreen(this))
         )
      );
      SlateScrollPanel panel = this.add(new SlateScrollPanel(c.x(), c.y(), c.w(), c.h()).padding(4));
      int w = panel.innerWidth();
      int inner = w - 20;
      int y = 0;
      if (MenuSlots.globalLayout() == Layout.VANILLA) {
         SlateCard card = new SlateCard(0, 0, w, 0).flat();
         int cy = 10;
         card.add(new SlateLabel(0, 0, inner, Component.translatable("slate.hub.theme")).style(SlateLabel.Style.TITLE), 10, cy);
         cy += 16;
         boolean twoCols = inner >= 300;
         int colW = twoCols ? (inner - 8) / 2 : inner;
         card.add(new SlateLabel(0, 0, inner, LayoutStyleRows.layoutLabel()).style(SlateLabel.Style.CAPTION), 10, cy);
         cy += 11;
         card.add(LayoutStyleRows.layoutSegmented(0, 0, inner, l -> this.rebuildWidgets()), 10, cy);
         cy += 26;
         card.add(new SlateLabel(0, 0, colW, LayoutStyleRows.styleLabel()).style(SlateLabel.Style.CAPTION), 10, cy);
         cy += 11;
         card.add(LayoutStyleRows.styleSegmented(0, 0, colW, s -> this.rebuildWidgets()), 10, cy);
         SlateToggle containers = LayoutStyleRows.containersToggle(0, 0, colW, v -> {
         });
         containers.tip(Component.translatable("slate.setup.containers.desc"));
         if (twoCols) {
            card.add(containers, 10 + colW + 8, cy + 4);
            cy += 24;
         } else {
            cy += 24;
            card.add(containers, 10, cy);
            cy += 20;
         }

         cy += 4;
         int accent = Colors.fromHex(Slate.config().accent, -7726052);
         SlateSwatches sw = new SlateSwatches(0, 0, inner, Palette.ACCENTS, accent, argb -> {
            Slate.configFile().update(cfg -> cfg.accent = Colors.toHex(argb));
            Theme.reload();
         });
         card.add(sw, 10, cy);
         cy += sw.getHeight() + 8;
         card.add(
            new SlateButton(0, 0, 130, 16, Component.translatable("slate.hub.settings"), () -> this.minecraft.setScreen(new CoreSettingsScreen(this)))
               .icon(Icon.SETTINGS)
               .variant(SlateButton.Variant.GHOST)
               .leftAligned(),
            6,
            cy
         );
         card.add(
            new SlateButton(0, 0, 130, 16, Component.translatable("slate.settings.run_setup"), () -> this.minecraft.setScreen(new SlateSetupScreen(this)))
               .icon(Icon.SPARKLE)
               .variant(SlateButton.Variant.GHOST)
               .leftAligned(),
            144,
            cy
         );
         cy += 26;
         card.setHeight(cy);
         panel.add(card, 0, y);
         y += cy + 8;
      }

      List<SlateModule> modules = Modules.all();
      if (modules.isEmpty()) {
         SlateCard card = new SlateCard(0, 0, w, 0).flat();
         card.add(new SlateLabel(0, 0, inner, Component.translatable("slate.hub.no_modules")).style(SlateLabel.Style.TITLE), 10, 10);
         SlateLabel body = new SlateLabel(0, 0, inner, Component.translatable("slate.hub.no_modules.body")).style(SlateLabel.Style.MUTED).wrap(true);
         card.add(body, 10, 28);
         card.setHeight(28 + body.getHeight() + 10);
         panel.add(card, 0, y);
         y += card.getHeight() + 8;
      }

      for (SlateModule m : modules) {
         List<SlateModule.HubEntry> entries = m.hubEntries();
         String desc = SlatePlatform.get().modInfo(m.id()).map(ix -> ix.description()).orElse("");
         SlateCard card = new SlateCard(0, 0, w, 0).flat();
         int cy = 10;
         card.add(new SlateHubScreen.IconLabel(m.icon()), 10, cy);
         card.add(new SlateLabel(0, 0, inner - 90, m.displayName()).style(SlateLabel.Style.TITLE), 32, cy + 3);
         card.add(
            new SlateLabel(0, 0, 60, Component.literal(version(m.id()))).style(SlateLabel.Style.CAPTION).align(SlateLabel.Align.RIGHT), 10 + inner - 60, cy + 4
         );
         cy += 18;
         if (!desc.isEmpty()) {
            SlateLabel d = new SlateLabel(0, 0, inner, Component.literal(desc)).style(SlateLabel.Style.MUTED).wrap(true);
            card.add(d, 10, cy);
            cy += Math.min(d.getHeight(), 30) + 4;
         }

         if (!entries.isEmpty()) {
            cy += 2;
            int cols = inner >= 300 ? 2 : 1;
            int bw = (inner - (cols - 1) * 8) / cols;

            for (int i = 0; i < entries.size(); i++) {
               SlateModule.HubEntry e = entries.get(i);
               int bx = 10 + i % cols * (bw + 8);
               int by = cy + i / cols * 22;
               card.add(new SlateButton(0, 0, bw, 18, e.label(), e.onClick()).icon(e.icon()).variant(SlateButton.Variant.GHOST).leftAligned(), bx - 4, by);
            }

            cy += (entries.size() + cols - 1) / cols * 22;
         }

         cy += 8;
         card.setHeight(cy);
         panel.add(card, 0, y);
         y += cy + 8;
      }

      SlateCard cardx = new SlateCard(0, 0, w, 0).flat();
      int cyx = 10;
      cardx.add(new SlateLabel(0, 0, inner, Component.translatable("slate.hub.dev")).style(SlateLabel.Style.TITLE), 10, cyx);
      cyx += 16;
      SlateButton edit = new SlateButton(0, 0, 140, 16, Component.translatable("slate.hub.edit_layout"), () -> {
         this.minecraft.setScreen(this.parent);
         if (this.minecraft.screen != null) {
            LayoutEditor.start(this.minecraft.screen);
         }
      }).icon(Icon.EDIT).variant(SlateButton.Variant.GHOST).leftAligned();
      edit.enabled(Slate.config().devMode && this.parent != null);
      edit.tip(Component.translatable("slate.hub.edit_layout.tip"));
      cardx.add(new SlateToggle(0, 0, inner - 150, Component.translatable("slate.settings.dev_mode"), Slate.config().devMode, v -> {
         Slate.configFile().update(cfg -> cfg.devMode = v);
         edit.enabled(v && this.parent != null);
      }), 10, cyx);
      cardx.add(edit, 10 + inner - 140 - 4, cyx + 2);
      cyx += 30;
      cardx.setHeight(cyx);
      panel.add(cardx, 0, y);
      y += cyx;
      panel.setContentHeight(y);
   }

   private static String version(String modId) {
      return SlatePlatform.get().modInfo(modId).map(i -> "v" + i.version()).orElse("");
   }

   @Override
   protected void renderContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      Theme t = Theme.current();
      Component tag = Fonts.heading(Component.literal("Slate " + Slate.version()));
      SlateDraw.textRight(g, tag, this.width - 12 - 28, SlateDraw.textY(0, 32), t.isVanilla() ? -6250336 : t.palette().textDim(), t.isVanilla());
   }

   private static final class IconLabel extends SlateWidget {
      private final Icon icon;

      IconLabel(Icon icon) {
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
}
