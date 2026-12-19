package com.onehumanawa.cfhcore.content.slate.core.widget;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Anim;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Ease;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icons;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.core.widget.popup.MenuPopup;
import com.onehumanawa.cfhcore.content.slate.core.widget.popup.Popups;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

public class SlateTabStrip extends SlateWidget {
   public static final int HEIGHT = 22;
   public static final int PILL_HEIGHT = 16;
   private static final int ARROW_W = 14;
   private static final int MORE_W = 16;
   private static final int PILL_GAP = 4;
   private final List<SlateTabStrip.Tab> tabs = new ArrayList<>();
   private final List<Anim> tabHover = new ArrayList<>();
   private int index;
   @Nullable
   private final IntConsumer onChange;
   private SlateTabStrip.Style style = SlateTabStrip.Style.UNDERLINE;
   private final Anim slide = new Anim(0.0F, 220, Ease.OUT_CUBIC);
   private final Anim scroll = new Anim(0.0F, 220, Ease.OUT_CUBIC);
   private final Anim leftHover = new Anim(0.0F, 120, Ease.OUT_CUBIC);
   private final Anim rightHover = new Anim(0.0F, 120, Ease.OUT_CUBIC);
   private final Anim moreHover = new Anim(0.0F, 120, Ease.OUT_CUBIC);
   private static final int FADE_W = 14;
   private static final int PLATE_PAD = 2;

   public SlateTabStrip(int x, int y, int width, List<SlateTabStrip.Tab> tabs, int selected, @Nullable IntConsumer onChange) {
      super(x, y, width, 22, Component.empty());
      this.tabs.addAll(tabs);

      for (int i = 0; i < tabs.size(); i++) {
         this.tabHover.add(new Anim(0.0F, 140, Ease.OUT_CUBIC));
      }

      this.index = Math.max(0, Math.min(tabs.size() - 1, selected));
      this.onChange = onChange;
      this.slide.snap((float)this.index);
      this.ensureVisible(this.index, false);
   }

   public SlateTabStrip style(SlateTabStrip.Style s) {
      this.style = s;
      this.height = s == SlateTabStrip.Style.PILLS ? 16 : 22;
      this.ensureVisible(this.index, false);
      return this;
   }

   public SlateTabStrip.Style style() {
      return this.style;
   }

   public int index() {
      return this.index;
   }

   public List<SlateTabStrip.Tab> tabs() {
      return this.tabs;
   }

   public void setBadge(int i, int count) {
      if (i >= 0 && i < this.tabs.size()) {
         SlateTabStrip.Tab t = this.tabs.get(i);
         this.tabs.set(i, new SlateTabStrip.Tab(t.label(), t.icon(), count));
      }
   }

   public void select(int i) {
      if (i >= 0 && i < this.tabs.size() && i != this.index) {
         this.setIndex(i);
         SlateSounds.tick();
         if (this.onChange != null) {
            this.onChange.accept(i);
         }
      }
   }

   public void setIndex(int i) {
      if (i >= 0 && i < this.tabs.size()) {
         this.index = i;
         this.slide.set((float)i);
         this.ensureVisible(i, true);
      }
   }

   public SlateTabStrip animateFrom(int fromIndex, double fromScroll) {
      if (fromIndex >= 0 && fromIndex < this.tabs.size()) {
         this.slide.snap((float)fromIndex);
      }

      this.slide.set((float)this.index);
      this.scroll.snap((float)this.clampScroll(fromScroll));
      this.ensureVisible(this.index, true);
      return this;
   }

   public double scrollOffset() {
      return (double)this.scroll.target();
   }

   public int contentWidth() {
      int w = 0;

      for (int i = 0; i < this.tabs.size(); i++) {
         w += this.tabW(i) + (i > 0 ? this.gap() : 0);
      }

      return w;
   }

   public boolean overflows() {
      return this.contentWidth() > this.getWidth();
   }

   private int gap() {
      return this.style == SlateTabStrip.Style.PILLS ? 4 : 0;
   }

   private static int badgeW(int badge) {
      return badge <= 0 ? 0 : Math.max(10, SlateDraw.width(badge > 99 ? "99+" : Integer.toString(badge)) + 6) + 4;
   }

   private int tabW(int i) {
      SlateTabStrip.Tab t = this.tabs.get(i);
      boolean pills = this.style == SlateTabStrip.Style.PILLS;
      return SlateDraw.width(t.label()) + (pills ? 14 : 18) + (t.icon() != null ? (pills ? 12 : 14) : 0) + badgeW(t.badge());
   }

   private int tabCx(int i) {
      int x = 0;

      for (int k = 0; k < i; k++) {
         x += this.tabW(k) + this.gap();
      }

      return x;
   }

   private int viewX0() {
      return this.getX() + (this.overflows() ? 16 : 0);
   }

   private int viewX1() {
      return this.getX() + this.getWidth() - (this.overflows() ? 34 : 0);
   }

   private int viewW() {
      return Math.max(1, this.viewX1() - this.viewX0());
   }

   private int maxScroll() {
      return Math.max(0, this.contentWidth() - this.viewW());
   }

   private double clampScroll(double s) {
      return Math.max(0.0, Math.min((double)this.maxScroll(), s));
   }

   private int tabX(int i) {
      return this.viewX0() + this.tabCx(i) - Math.round(this.scroll.get());
   }

   private int rightArrowX() {
      return this.viewX1() + 2;
   }

   private int moreX() {
      return this.getX() + this.getWidth() - 16;
   }

   private void ensureVisible(int i, boolean animate) {
      if (i >= 0 && i < this.tabs.size()) {
         int cx = this.tabCx(i);
         int w = this.tabW(i);
         int vw = this.viewW();
         double s = (double)this.scroll.target();
         if ((double)(cx - 8) < s) {
            s = (double)(cx - 8);
         } else if ((double)(cx + w + 8) > s + (double)vw) {
            s = (double)(cx + w + 8 - vw);
         }

         s = this.clampScroll(s);
         if (animate) {
            this.scroll.set((float)s);
         } else {
            this.scroll.snap((float)s);
         }
      }
   }

   private int tabAt(double mx, double my) {
      if (!(my < (double)this.getY()) && !(my >= (double)(this.getY() + this.getHeight())) && !(mx < (double)this.viewX0()) && !(mx >= (double)this.viewX1())) {
         for (int i = 0; i < this.tabs.size(); i++) {
            int tx = this.tabX(i);
            if (mx >= (double)tx && mx < (double)(tx + this.tabW(i))) {
               return i;
            }
         }

         return -1;
      } else {
         return -1;
      }
   }

   private boolean overLeft(double mx) {
      return this.overflows() && mx >= (double)this.getX() && mx < (double)(this.getX() + 14);
   }

   private boolean overRight(double mx) {
      return this.overflows() && mx >= (double)this.rightArrowX() && mx < (double)(this.rightArrowX() + 14);
   }

   private boolean overMore(double mx) {
      return this.overflows() && mx >= (double)this.moreX() && mx < (double)(this.moreX() + 16);
   }

   @Override
   public void onClick(double mouseX, double mouseY) {
      super.onClick(mouseX, mouseY);
      if (this.overLeft(mouseX)) {
         this.scrollPage(-1);
      } else if (this.overRight(mouseX)) {
         this.scrollPage(1);
      } else if (this.overMore(mouseX)) {
         this.openMore();
      } else {
         this.select(this.tabAt(mouseX, mouseY));
      }
   }

   private void scrollPage(int dir) {
      double to = this.clampScroll((double)this.scroll.target() + (double)dir * Math.max(40.0, (double)this.viewW() * 0.6));
      if (to != (double)this.scroll.target()) {
         this.scroll.set((float)to);
         SlateSounds.tick();
      }
   }

   private void openMore() {
      List<MenuPopup.Item> items = new ArrayList<>();

      for (int i = 0; i < this.tabs.size(); i++) {
         int k = i;
         items.add(MenuPopup.Item.checked(this.tabs.get(i).label(), i == this.index, () -> this.select(k)));
      }

      SlateSounds.tick();
      Popups.open(new MenuPopup(Math.max(2, this.getX() + this.getWidth() - 130), this.getY() + this.getHeight() + 1, items, 130));
   }

   @Override
   public void playDownSound(SoundManager handler) {
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      if (this.visible && this.active && this.overflows() && this.isMouseOver(mouseX, mouseY)) {
         double d = scrollX != 0.0 ? scrollX : scrollY;
         this.scroll.set((float)this.clampScroll((double)this.scroll.target() - d * 28.0));
         return true;
      } else {
         return false;
      }
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (this.active && this.visible && !this.tabs.isEmpty()) {
         switch (keyCode) {
            case 262:
               this.select(Math.min(this.tabs.size() - 1, this.index + 1));
               break;
            case 263:
               this.select(Math.max(0, this.index - 1));
               break;
            case 264:
            case 265:
            case 266:
            case 267:
            default:
               return false;
            case 268:
               this.select(0);
               break;
            case 269:
               this.select(this.tabs.size() - 1);
         }

         return true;
      } else {
         return false;
      }
   }

   private int hoveredTab(int mouseX, int mouseY, GuiGraphics g) {
      return this.isHovered() && this.active && g.containsPointInScissor(mouseX, mouseY) ? this.tabAt((double)mouseX, (double)mouseY) : -1;
   }

   private int[] indicator() {
      float s = Math.max(0.0F, Math.min((float)(this.tabs.size() - 1), this.slide.get()));
      int i0 = (int)Math.floor((double)s);
      int i1 = Math.min(this.tabs.size() - 1, i0 + 1);
      float f = s - (float)i0;
      int x = Math.round((float)this.tabX(i0) + (float)(this.tabX(i1) - this.tabX(i0)) * f);
      int w = Math.round((float)this.tabW(i0) + (float)(this.tabW(i1) - this.tabW(i0)) * f);
      return new int[]{x, w};
   }

   private void drawTab(GuiGraphics g, SlateTabStrip.Tab tab, int tx, int tw, int y, int h, int fg, int iconColor, boolean shadow) {
      boolean pills = this.style == SlateTabStrip.Style.PILLS;
      int iconSize = pills ? 8 : 10;
      int iconW = tab.icon() != null ? iconSize + 4 : 0;
      int badgeW = badgeW(tab.badge());
      FormattedCharSequence label = SlateDraw.truncate(tab.label(), Math.max(0, tw - 8 - iconW - badgeW));
      int labelW = SlateDraw.width(label);
      int cx = tx + (tw - (iconW + labelW + badgeW)) / 2;
      if (tab.icon() != null) {
         Icons.draw(g, tab.icon(), cx, y + (h - iconSize) / 2, iconSize, iconColor);
         cx += iconW;
      }

      g.drawString(SlateDraw.font(), label, cx, SlateDraw.textY(y, h), fg, shadow);
      cx += labelW;
      if (tab.badge() > 0) {
         SlateBadge.drawCount(g, tab.badge(), cx + 4, y + (h - 10) / 2);
      }
   }

   @Override
   protected void renderDark(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      float a = this.effectiveAlpha();
      if (!(a <= 0.004F) && !this.tabs.isEmpty()) {
         Theme t = Theme.current();
         Palette p = t.palette();
         int y = this.getY() + this.enterOffset();
         int h = this.getHeight();
         int hov = this.hoveredTab(mouseX, mouseY, g);
         boolean pills = this.style == SlateTabStrip.Style.PILLS;
         int plate = Colors.scaleAlpha(t.chrome(p.bg2()), a);
         if (pills) {
            int trackW = this.overflows() ? this.getWidth() : Math.min(this.getWidth(), this.contentWidth());
            SlateDraw.pixelRound(g, this.getX() - 2, y - 2, trackW + 4, h + 4, plate, t.radius());
         } else {
            SlateDraw.rect(g, this.getX(), y, this.getWidth(), h, plate);
         }

         if (!pills) {
            SlateDraw.hline(g, this.getX(), y + h - 1, this.getWidth(), Colors.scaleAlpha(p.border(), a));
         }

         SlateDraw.scissor(g, this.viewX0(), y - 1, this.viewW(), h + 2);
         if (pills) {
            int[] ind = this.indicator();
            int fill = Colors.lerp(p.surfaceActive(), p.accent(), 0.2F);

            for (int i = 0; i < this.tabs.size(); i++) {
               Anim ha = this.tabHover.get(i);
               ha.set(i == hov && i != this.index);
               float hv = ha.get();
               int tx = this.tabX(i);
               int tw = this.tabW(i);
               if (tx + tw >= this.viewX0() && tx <= this.viewX1() && hv > 0.01F) {
                  SlateDraw.pixelRound(g, tx, y, tw, h, Colors.scaleAlpha(p.surfaceHover(), a * hv), t.radius());
               }
            }

            SlateDraw.pixelRound(g, ind[0], y, ind[1], h, Colors.scaleAlpha(fill, a), t.radius());
            SlateDraw.outline(g, ind[0], y, ind[1], h, Colors.scaleAlpha(Colors.withAlpha(p.accent(), 144), a), t.radius());

            for (int ix = 0; ix < this.tabs.size(); ix++) {
               int tx = this.tabX(ix);
               int tw = this.tabW(ix);
               if (tx + tw >= this.viewX0() && tx <= this.viewX1()) {
                  float hv = this.tabHover.get(ix).get();
                  int fg = !this.active ? p.textDim() : (ix == this.index ? p.text() : Colors.lerp(p.textMuted(), p.text(), hv));
                  this.drawTab(g, this.tabs.get(ix), tx, tw, y, h, Colors.scaleAlpha(fg, a), Colors.scaleAlpha(ix == this.index ? p.accent() : fg, a), false);
               }
            }

            SlateDraw.focusRing(g, this.tabX(this.index), y, this.tabW(this.index), h, this.focus() * a);
         } else {
            for (int ixx = 0; ixx < this.tabs.size(); ixx++) {
               Anim ha = this.tabHover.get(ixx);
               ha.set(ixx == hov && ixx != this.index);
               float hv = ha.get();
               int tx = this.tabX(ixx);
               int tw = this.tabW(ixx);
               if (tx + tw >= this.viewX0() && tx <= this.viewX1()) {
                  if (hv > 0.01F) {
                     SlateDraw.pixelRound(g, tx + 2, y + 2, tw - 4, h - 6, Colors.scaleAlpha(p.surfaceHover(), a * hv), t.radius());
                  }

                  int fg = !this.active ? p.textDim() : (ixx == this.index ? p.text() : Colors.lerp(p.textDim(), p.textMuted(), Math.max(hv, 0.35F)));
                  this.drawTab(
                     g, this.tabs.get(ixx), tx, tw, y, h - 2, Colors.scaleAlpha(fg, a), Colors.scaleAlpha(ixx == this.index ? p.accent() : fg, a), false
                  );
               }
            }

            int[] ind = this.indicator();
            SlateDraw.rect(g, ind[0] + 5, y + h - 2, Math.max(2, ind[1] - 10), 2, Colors.scaleAlpha(this.active ? p.accent() : p.textDim(), a));
            SlateDraw.focusRing(g, this.tabX(this.index) + 1, y + 1, this.tabW(this.index) - 2, h - 4, this.focus() * a);
         }

         SlateDraw.unscissor(g);
         if (this.overflows()) {
            int s = Math.round(this.scroll.get());
            int shade = Colors.scaleAlpha(p.bg2(), a);
            if (s > 0) {
               fadeEdge(g, this.viewX0(), y, h - (pills ? 0 : 1), shade, true);
            }

            if (s < this.maxScroll()) {
               fadeEdge(g, this.viewX1() - 14, y, h - (pills ? 0 : 1), shade, false);
            }

            this.darkButton(g, this.getX(), y, 14, h, Icon.CHEVRON_LEFT, this.leftHover, this.overLeft((double)mouseX) && this.isHovered(), s > 0, a, p, t);
            this.darkButton(
               g,
               this.rightArrowX(),
               y,
               14,
               h,
               Icon.CHEVRON_RIGHT,
               this.rightHover,
               this.overRight((double)mouseX) && this.isHovered(),
               s < this.maxScroll(),
               a,
               p,
               t
            );
            this.darkButton(g, this.moreX(), y, 16, h, Icon.CHEVRON_DOWN, this.moreHover, this.overMore((double)mouseX) && this.isHovered(), true, a, p, t);
         }
      }
   }

   private static void fadeEdge(GuiGraphics g, int x, int y, int h, int color, boolean fromLeft) {
      int alpha = color >>> 24 & 0xFF;

      for (int i = 0; i < 14; i++) {
         float t = 1.0F - ((float)i + 0.5F) / 14.0F;
         int col = Colors.withAlpha(color, Math.round((float)alpha * t * t));
         int cx = fromLeft ? x + i : x + 14 - 1 - i;
         g.fill(cx, y, cx + 1, y + h, col);
      }
   }

   private void darkButton(GuiGraphics g, int x, int y, int w, int h, Icon icon, Anim hoverA, boolean hovered, boolean enabled, float a, Palette p, Theme t) {
      hoverA.set(hovered && enabled);
      float hv = hoverA.get();
      int bh = this.style == SlateTabStrip.Style.PILLS ? h : h - 4;
      int by = this.style == SlateTabStrip.Style.PILLS ? y : y + 1;
      if (hv > 0.01F) {
         SlateDraw.pixelRound(g, x, by, w, bh, Colors.scaleAlpha(p.surfaceHover(), a * hv), t.radius());
      }

      int c = !enabled ? Colors.withAlpha(p.textDim(), 112) : Colors.lerp(p.textMuted(), p.text(), hv);
      Icons.draw(g, icon, x + (w - 8) / 2, by + (bh - 8) / 2, 8, Colors.scaleAlpha(c, a));
   }

   @Override
   protected void renderVanilla(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      float a = this.effectiveAlpha();
      if (!(a <= 0.004F) && !this.tabs.isEmpty()) {
         int y = this.getY() + this.enterOffset();
         int h = this.getHeight();
         int hov = this.hoveredTab(mouseX, mouseY, g);
         boolean pills = this.style == SlateTabStrip.Style.PILLS;
         if (!pills) {
            g.setColor(1.0F, 1.0F, 1.0F, a);
            SlateDraw.vanillaSeparator(g, this.getX(), y + h - 2, this.getWidth(), true, Minecraft.getInstance().level != null);
            g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
         }

         SlateDraw.scissor(g, this.viewX0(), y - 1, this.viewW(), h + 2);

         for (int i = 0; i < this.tabs.size(); i++) {
            Anim ha = this.tabHover.get(i);
            ha.set(i == hov && i != this.index);
            float hv = ha.get();
            int tx = this.tabX(i);
            int tw = this.tabW(i);
            if (tx + tw >= this.viewX0() && tx <= this.viewX1()) {
               boolean sel = i == this.index;
               if (pills) {
                  SlateDraw.vanillaButton(g, tx, y, tw, h, sel ? 1.0F : hv, this.active, a);
                  int fg = !this.active ? -6250336 : (sel ? -96 : Colors.lerp(-2039584, -1, hv));
                  this.drawTab(g, this.tabs.get(i), tx, tw, y, h, Colors.scaleAlpha(fg, a), Colors.scaleAlpha(fg, a), true);
                  if (sel) {
                     int lw = Math.min(SlateDraw.width(this.tabs.get(i).label()), tw - 8);
                     SlateDraw.rect(g, tx + (tw - lw) / 2, y + h - 3, lw, 1, Colors.scaleAlpha(-96, a * 0.8F));
                  }
               } else {
                  float lift = sel ? Math.max(0.6F, this.focus()) : hv * 0.6F;
                  SlateDraw.vanillaTab(g, tx, y, tw, h, sel, lift, a);
                  int fg = Colors.scaleAlpha(!this.active ? -6250336 : (sel ? -1 : Colors.lerp(-4144960, -1, hv)), a);
                  if (sel) {
                     this.drawTab(g, this.tabs.get(i), tx, tw, y, h, fg, fg, true);
                  } else {
                     this.drawTab(g, this.tabs.get(i), tx, tw, y + 6, h - 8, fg, fg, true);
                  }
               }
            }
         }

         if (!pills && this.focus() > 0.5F) {
            int uw = Math.min(SlateDraw.width(this.tabs.get(this.index).label()), this.tabW(this.index) - 4);
            SlateDraw.rect(g, this.tabX(this.index) + (this.tabW(this.index) - uw) / 2, y + h - 4, uw, 1, Colors.scaleAlpha(-1, a));
         }

         SlateDraw.unscissor(g);
         if (this.overflows()) {
            int s = Math.round(this.scroll.get());
            this.vanillaArrow(g, this.getX(), y, 14, h, Icon.CHEVRON_LEFT, this.leftHover, this.overLeft((double)mouseX) && this.isHovered(), s > 0, a);
            this.vanillaArrow(
               g,
               this.rightArrowX(),
               y,
               14,
               h,
               Icon.CHEVRON_RIGHT,
               this.rightHover,
               this.overRight((double)mouseX) && this.isHovered(),
               s < this.maxScroll(),
               a
            );
            this.vanillaArrow(g, this.moreX(), y, 16, h, Icon.CHEVRON_DOWN, this.moreHover, this.overMore((double)mouseX) && this.isHovered(), true, a);
         }
      }
   }

   private void vanillaArrow(GuiGraphics g, int x, int y, int w, int h, Icon icon, Anim hoverA, boolean hovered, boolean enabled, float a) {
      hoverA.set(hovered && enabled);
      int bh = this.style == SlateTabStrip.Style.PILLS ? h : h - 4;
      int by = this.style == SlateTabStrip.Style.PILLS ? y : y + 1;
      SlateDraw.vanillaButton(g, x, by, w, bh, hoverA.get(), enabled, a);
      Icons.draw(g, icon, x + (w - 8) / 2, by + (bh - 8) / 2, 8, Colors.scaleAlpha(enabled ? -1 : -6250336, a));
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput out) {
      if (!this.tabs.isEmpty()) {
         out.add(NarratedElementType.TITLE, Component.translatable("gui.narrate.tab", new Object[]{this.tabs.get(this.index).label()}));
         out.add(NarratedElementType.POSITION, Component.translatable("narrator.position.tab", new Object[]{this.index + 1, this.tabs.size()}));
         if (this.active) {
            out.add(NarratedElementType.USAGE, Component.translatable(this.isFocused() ? "narration.slider.usage.focused" : "narration.slider.usage.hovered"));
         }
      }
   }

   public static enum Style {
      UNDERLINE,
      PILLS;
   }

   public static record Tab(Component label, @Nullable Icon icon, int badge) {
      public Tab(Component label) {
         this(label, null, 0);
      }

      public Tab(Component label, Icon icon) {
         this(label, icon, 0);
      }
   }
}
