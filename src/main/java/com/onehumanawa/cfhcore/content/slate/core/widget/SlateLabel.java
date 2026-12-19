package com.onehumanawa.cfhcore.content.slate.core.widget;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Fonts;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import java.util.List;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public class SlateLabel extends SlateWidget {
   private SlateLabel.Style style = SlateLabel.Style.BODY;
   private SlateLabel.Align align = SlateLabel.Align.LEFT;
   private boolean wrap;
   private int color = 0;
   private boolean shadowOverride;
   private boolean shadow;

   public SlateLabel(int x, int y, int width, Component text) {
      super(x, y, width, SlateLabel.Style.BODY.lineHeight, text);
      this.active = false;
   }

   public SlateLabel(int x, int y, Component text) {
      this(x, y, SlateDraw.width(text) + 2, text);
   }

   public SlateLabel style(SlateLabel.Style s) {
      this.style = s;
      this.autoHeight();
      return this;
   }

   public SlateLabel.Style style() {
      return this.style;
   }

   public SlateLabel align(SlateLabel.Align a) {
      this.align = a;
      return this;
   }

   public SlateLabel wrap(boolean wrap) {
      this.wrap = wrap;
      this.autoHeight();
      return this;
   }

   public SlateLabel color(int argb) {
      this.color = argb;
      return this;
   }

   public SlateLabel shadow(boolean on) {
      this.shadowOverride = true;
      this.shadow = on;
      return this;
   }

   public SlateLabel text(Component text) {
      this.setMessage(text);
      this.autoHeight();
      return this;
   }

   public void setWidth(int width) {
      super.setWidth(width);
      if (this.wrap) {
         this.autoHeight();
      }
   }

   public int lineHeight() {
      return this.style.lineHeight;
   }

   public int lineCount() {
      return this.wrap ? Math.max(1, this.lines().size()) : 1;
   }

   public SlateLabel autoHeight() {
      this.setHeight(this.lineCount() * this.style.lineHeight);
      return this;
   }

   public static int heightFor(Component text, int width, SlateLabel.Style style) {
      Component t = (Component)(style.heading() ? Fonts.heading(text) : text);
      return Math.max(1, SlateDraw.font().split(t, Math.max(1, width)).size()) * style.lineHeight;
   }

   private List<FormattedCharSequence> lines() {
      return SlateDraw.font().split(this.displayText(), Math.max(1, this.getWidth()));
   }

   private Component displayText() {
      return (Component)(this.style.heading() ? Fonts.heading(this.getMessage()) : this.getMessage());
   }

   private int fg() {
      if (this.color != 0) {
         return this.color;
      } else {
         Palette p = Theme.current().palette();

         return switch (this.style) {
            case MUTED -> p.textMuted();
            case CAPTION -> p.textDim();
            default -> p.text();
         };
      }
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      return false;
   }

   public ComponentPath nextFocusPath(FocusNavigationEvent event) {
      return null;
   }

   @Override
   protected void renderDark(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.draw(g, this.shadowOverride ? this.shadow : false);
   }

   @Override
   protected void renderVanilla(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.draw(g, this.shadowOverride ? this.shadow : true);
   }

   private void draw(GuiGraphics g, boolean shadow) {
      float a = this.effectiveAlpha();
      if (!(a <= 0.004F)) {
         int fg = Colors.scaleAlpha(this.fg(), a);
         int lh = this.style.lineHeight;
         int y = this.getY() + this.enterOffset() + Math.max(0, (lh - 9) / 2);
         if (this.wrap) {
            int ly = y;

            for (FormattedCharSequence s : this.lines()) {
               this.drawLine(g, s, ly, fg, shadow);
               ly += lh;
            }
         } else {
            this.drawLine(g, SlateDraw.truncate(this.displayText(), this.getWidth()), y, fg, shadow);
         }
      }
   }

   private void drawLine(GuiGraphics g, FormattedCharSequence s, int y, int fg, boolean shadow) {
      int w = SlateDraw.font().width(s);

      int x = switch (this.align) {
         case CENTER -> this.getX() + (this.getWidth() - w) / 2;
         case RIGHT -> this.getX() + this.getWidth() - w;
         default -> this.getX();
      };
      g.drawString(SlateDraw.font(), s, x, y, fg, shadow);
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput out) {
      out.add(NarratedElementType.TITLE, this.getMessage());
   }

   public static enum Align {
      LEFT,
      CENTER,
      RIGHT;
   }

   public static enum Style {
      HEADING(14),
      TITLE(12),
      BODY(10),
      MUTED(10),
      CAPTION(10);

      public final int lineHeight;

      private Style(final int lineHeight) {
         this.lineHeight = lineHeight;
      }

      public boolean heading() {
         return this == HEADING || this == TITLE;
      }
   }
}
