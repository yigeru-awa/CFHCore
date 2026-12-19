package com.onehumanawa.cfhcore.content.slate.core.widget;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Anim;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Ease;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Fonts;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icons;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class SlateSectionHeader extends SlateWidget {
   public static final int HEIGHT = 20;
   private boolean collapsed;
   private final int count;
   @Nullable
   private final Runnable onToggle;
   private final Anim chevron = new Anim(0.0F, 160, Ease.OUT_CUBIC);
   private final int depth;

   public SlateSectionHeader(int x, int y, int width, Component title, int count, boolean collapsed, @Nullable Runnable onToggle, int depth) {
      super(x, y, width, 20, title);
      this.count = count;
      this.collapsed = collapsed;
      this.onToggle = onToggle;
      this.depth = depth;
      this.chevron.snap(collapsed ? 1.0F : 0.0F);
      if (onToggle == null) {
         this.active = false;
      }
   }

   public SlateSectionHeader(int x, int y, int width, Component title, int count, boolean collapsed, @Nullable Runnable onToggle) {
      this(x, y, width, title, count, collapsed, onToggle, 0);
   }

   public boolean collapsed() {
      return this.collapsed;
   }

   private void toggle() {
      if (this.onToggle != null) {
         this.collapsed = !this.collapsed;
         this.chevron.set(this.collapsed ? 1.0F : 0.0F);
         SlateSounds.tick();
         this.onToggle.run();
      }
   }

   @Override
   public void onClick(double mouseX, double mouseY) {
      super.onClick(mouseX, mouseY);
      this.toggle();
   }

   @Override
   public void playDownSound(SoundManager handler) {
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (!this.active || !this.visible || keyCode != 257 && keyCode != 32 && keyCode != 335) {
         return false;
      } else {
         this.toggle();
         return true;
      }
   }

   @Override
   protected void renderDark(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      Theme t = Theme.current();
      Palette p = t.palette();
      float a = this.effectiveAlpha();
      int x = this.getX() + this.depth * 8;
      int y = this.getY() + this.enterOffset();
      int w = this.getWidth() - this.depth * 8;
      if (this.hover() > 0.01F) {
         SlateDraw.pixelRound(g, x, y, w, 20, Colors.scaleAlpha(Colors.withAlpha(p.surfaceHover(), 144), a * this.hover()), t.radius());
      }

      int tx = x + 4;
      if (this.onToggle != null) {
         Icon ic = this.chevron.get() > 0.5F ? Icon.CHEVRON_RIGHT : Icon.CHEVRON_DOWN;
         Icons.draw(g, ic, tx, y + 5, 10, Colors.scaleAlpha(p.textMuted(), a));
         tx += 14;
      }

      Component title = Fonts.heading(this.getMessage());
      g.drawString(SlateDraw.font(), title, tx, y + 5 + 1, Colors.scaleAlpha(p.text(), a), false);
      tx += SlateDraw.width(title) + 6;
      if (this.count > 0) {
         String c = Integer.toString(this.count);
         g.drawString(SlateDraw.font(), c, tx, y + 5 + 1, Colors.scaleAlpha(p.textDim(), a), false);
         tx += SlateDraw.width(c) + 8;
      }

      SlateDraw.hline(g, tx, y + 10, Math.max(0, x + w - 4 - tx), Colors.scaleAlpha(p.border(), a));
      SlateDraw.focusRing(g, x, y, w, 20, this.focus() * a);
   }

   @Override
   protected void renderVanilla(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      float a = this.effectiveAlpha();
      int x = this.getX() + this.depth * 8;
      int y = this.getY() + this.enterOffset();
      int w = this.getWidth() - this.depth * 8;
      int tx = x + 4;
      int fg = Colors.scaleAlpha(!(this.hover() > 0.5F) && !(this.focus() > 0.5F) ? -1 : -96, a);
      if (this.onToggle != null) {
         Icons.draw(g, this.chevron.get() > 0.5F ? Icon.CHEVRON_RIGHT : Icon.CHEVRON_DOWN, tx, y + 5, 10, fg);
         tx += 14;
      }

      Component title = Fonts.heading(this.getMessage());
      g.drawString(SlateDraw.font(), title, tx, y + 5 + 1, fg, true);
      tx += SlateDraw.width(title) + 6;
      if (this.count > 0) {
         String c = Integer.toString(this.count);
         g.drawString(SlateDraw.font(), c, tx, y + 5 + 1, Colors.scaleAlpha(-6250336, a), true);
         tx += SlateDraw.width(c) + 8;
      }

      SlateDraw.hline(g, tx, y + 10, Math.max(0, x + w - 4 - tx), Colors.scaleAlpha(-9474193, a));
      if (this.focus() > 0.5F) {
         SlateDraw.outline(g, x, y, w, 20, Colors.scaleAlpha(-1, a), 0);
      }
   }
}
