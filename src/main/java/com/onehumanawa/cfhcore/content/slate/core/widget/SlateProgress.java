package com.onehumanawa.cfhcore.content.slate.core.widget;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Anim;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Clock;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Ease;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.network.chat.Component;

public class SlateProgress extends SlateWidget {
   private final Anim value = new Anim(0.0F, 300, Ease.OUT_CUBIC);
   private boolean indeterminate;
   private int color = 0;

   public SlateProgress(int x, int y, int width, int height) {
      super(x, y, width, height, Component.empty());
      this.active = false;
   }

   public SlateProgress set(float v) {
      this.value.set(Math.max(0.0F, Math.min(1.0F, v)));
      return this;
   }

   public SlateProgress snap(float v) {
      this.value.snap(Math.max(0.0F, Math.min(1.0F, v)));
      return this;
   }

   public SlateProgress indeterminate(boolean on) {
      this.indeterminate = on;
      return this;
   }

   public SlateProgress color(int argb) {
      this.color = argb;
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
      this.draw(g, Theme.current().palette().surfaceActive());
   }

   @Override
   protected void renderVanilla(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.draw(g, -16777216);
   }

   private void draw(GuiGraphics g, int track) {
      Palette p = Theme.current().palette();
      float a = this.effectiveAlpha();
      int x = this.getX();
      int y = this.getY();
      int w = this.getWidth();
      int h = this.getHeight();
      int fill = this.color != 0 ? this.color : p.accent();
      SlateDraw.pixelRound(g, x, y, w, h, Colors.scaleAlpha(track, a), 1);
      if (this.indeterminate) {
         float t = (float)(Clock.nowMs() % 1400L) / 1400.0F;
         int segW = Math.max(8, w / 3);
         int sx = x + Math.round((float)(w + segW) * t) - segW;
         SlateDraw.scissor(g, x, y, w, h);
         SlateDraw.pixelRound(g, sx, y, segW, h, Colors.scaleAlpha(fill, a), 1);
         SlateDraw.unscissor(g);
      } else {
         int fw = Math.round((float)w * this.value.get());
         if (fw > 0) {
            SlateDraw.pixelRound(g, x, y, fw, h, Colors.scaleAlpha(fill, a), 1);
         }
      }
   }
}
