package com.onehumanawa.cfhcore.content.slate.core.widget;

import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.network.chat.Component;

public class SlateBadge extends SlateWidget {
   private int color;
   private static final int PILL_H = 11;

   public SlateBadge(int x, int y, Component text, int color) {
      super(x, y, SlateDraw.width(text) + 8, 10, text);
      this.color = color;
      this.active = false;
   }

   public SlateBadge color(int argb) {
      this.color = argb;
      return this;
   }

   public SlateBadge text(Component t) {
      this.setMessage(t);
      this.setWidth(SlateDraw.width(t) + 8);
      return this;
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      return false;
   }

   public ComponentPath nextFocusPath(FocusNavigationEvent event) {
      return null;
   }

   @Override
   protected void renderDark(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      draw(g, this.getMessage(), this.getX(), this.getY(), Colors.scaleAlpha(this.color, this.effectiveAlpha()));
   }

   @Override
   protected void renderVanilla(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      draw(g, this.getMessage(), this.getX(), this.getY(), Colors.scaleAlpha(this.color, this.effectiveAlpha()));
   }

   public static int draw(GuiGraphics g, Component text, int x, int y, int color) {
      int w = SlateDraw.width(text) + 8;
      int fill = Theme.current().isVanilla() ? Colors.withAlpha(color, 192) : Colors.withAlpha(color, 64);
      SlateDraw.pixelRound(g, x, y - 1, w, 11, fill, 2);
      if (!Theme.current().isVanilla()) {
         SlateDraw.outline(g, x, y - 1, w, 11, Colors.withAlpha(color, 144), 2);
      }

      int fg = Theme.current().isVanilla() ? Colors.readableOn(color) : Colors.brighten(color, 0.35F);
      g.drawString(SlateDraw.font(), text, x + 4, y + 1, Colors.withAlpha(fg, Colors.alpha(color)), false);
      return w;
   }

   public static int drawCount(GuiGraphics g, int count, int x, int y) {
      String s = count > 99 ? "99+" : Integer.toString(count);
      int w = Math.max(11, SlateDraw.width(s) + 6);
      int c = Theme.current().accent();
      SlateDraw.pixelRound(g, x, y - 1, w, 11, c, 3);
      g.drawString(SlateDraw.font(), s, x + (w - SlateDraw.width(s) + 1) / 2, y + 1, Theme.current().palette().accentText(), false);
      return w;
   }
}
