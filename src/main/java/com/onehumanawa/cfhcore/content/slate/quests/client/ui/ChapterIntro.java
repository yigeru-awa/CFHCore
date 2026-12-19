package com.onehumanawa.cfhcore.content.slate.quests.client.ui;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Anim;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Ease;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Fonts;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.layout.ui.Rect;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.quests.QuestsConfig;
import com.onehumanawa.cfhcore.content.slate.quests.client.text.QuestText;
import com.onehumanawa.cfhcore.content.slate.quests.client.text.RichText;
import com.onehumanawa.cfhcore.content.slate.quests.client.view.CanvasDraw;
import com.onehumanawa.cfhcore.content.slate.quests.client.view.QuestIcons;
import com.onehumanawa.cfhcore.content.slate.quests.client.view.QuestPainter;
import com.onehumanawa.cfhcore.content.slate.quests.model.Chapter;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

final class ChapterIntro {
   private static final int PAD = 8;
   private static final int HEAD = 20;
   private static final int MAX_W = 460;
   private static final int MARGIN = 8;
   @Nullable
   private Chapter chapter;
   @Nullable
   private RichText.Layout layout;
   // CFH: Cache the styled heading and its geometry alongside the description.
   private static final int LINE = 11;
   private List<FormattedCharSequence> title = List.of();
   private List<FormattedCharSequence> subtitle = List.of();
   private int iconWidth;
   private int hintWidth;
   private int subtitleOffset;
   private int headHeight = HEAD;
   private final Anim shown = new Anim(0.0F, 240, Ease.OUT_CUBIC);
   private boolean wanted;
   private int x;
   private int y;
   private int w;
   private int h;
   private int scroll;
   private Rect tree = new Rect(0, 0, 0, 0);
   private RichText.Host host;
   private GuiGraphics frameG;
   private int frameMouseX;
   private int frameMouseY;
   private final Runnable paint = this::paint;

   void host(RichText.Host h) {
      this.host = h;
   }

   void place(Rect treeRect) {
      this.tree = treeRect;
      if (this.chapter != null) {
         this.lay();
      }
   }

   void arrive(Chapter c) {
      List<String> seen = QuestsConfig.get().seenChapters;
      if (!c.description.isEmpty() && !seen.contains(c.id)) {
         seen.add(c.id);
         this.open(c);
      } else {
         this.dismiss();
         this.chapter = c;
         this.layout = null;
      }
   }

   void toggle(@Nullable Chapter c) {
      if (c != null) {
         if (this.wanted && this.chapter == c) {
            this.dismiss();
         } else {
            this.open(c);
         }
      }
   }

   private void open(Chapter c) {
      this.chapter = c;
      this.lay();
      this.wanted = true;
   }

   void dismiss() {
      this.wanted = false;
   }

   boolean isOpen() {
      return this.wanted;
   }

   int cover() {
      return this.wanted && this.layout != null ? this.h + 16 : 0;
   }

   private void lay() {
      Chapter c = this.chapter;
      if (c != null) {
         // CFH: Fit even the reduced canvas next to the editor.
         this.w = Math.max(40, Math.min(MAX_W, this.tree.w() - 2 * MARGIN));
         this.x = this.tree.x() + (this.tree.w() - this.w) / 2;
         this.layout = RichText.of(c.description).layout(this.w - 2 * PAD);
         this.layoutHeading(c);
         this.h = Math.min(Math.max(48, this.tree.h() * 2 / 5), this.headHeight + this.layout.height() + 9);
         this.y = this.tree.bottom() - 8 - this.h;
         this.scroll = 0;
      }
   }

   // CFH: Keep the compact single row when possible, then wrap the subtitle below the title.
   private void layoutHeading(Chapter c) {
      Font font = SlateDraw.font();
      this.iconWidth = this.w >= 80 ? 18 : 0;
      int room = this.w - 2 * PAD - this.iconWidth;
      this.title = font.split(Fonts.heading(QuestText.title(c)), room);
      int titleWidth = this.title.isEmpty() ? 0 : font.width(this.title.getFirst());
      int hint = font.width(Component.translatable("slate_quests.intro.hint"));
      this.hintWidth = hint <= room / 2 && titleWidth + 8 + hint <= room ? hint : 0;
      this.subtitle = c.subtitle.isBlank() ? List.of() : font.split(QuestText.text(c.subtitle), room);
      int available = room - titleWidth - 8 - (this.hintWidth > 0 ? this.hintWidth + 10 : 0);
      boolean inline = this.title.size() == 1 && this.subtitle.size() == 1
         && font.width(this.subtitle.getFirst()) <= available;
      this.subtitleOffset = inline ? titleWidth + 8 : 0;
      int rows = Math.max(1, this.title.size()) + (inline ? 0 : this.subtitle.size());
      this.headHeight = HEAD + (rows - 1) * LINE;
   }

   // CFH: Let a tall heading scroll with its text instead of covering the body.
   private int fixedHead() {
      return this.headHeight + 24 <= this.h ? this.headHeight : 0;
   }

   private int maxScroll() {
      return this.layout == null ? 0 : Math.max(0, this.headHeight + this.layout.height() + 9 - this.h);
   }

   // CFH: Link hit testing follows the opening animation as well as the scroll offset.
   private int displayY() {
      return this.y + Math.round((1.0F - Mth.clamp(this.shown.get(), 0.0F, 1.0F)) * 10.0F);
   }

   boolean contains(double mx, double my) {
      int top = this.displayY();
      return this.wanted && mx >= this.x && mx < this.x + this.w && my >= top && my < top + this.h;
   }

   boolean mouseClicked(double mx, double my, int button) {
      // CFH: Use the same clipping boundary and text origin as the rendered links.
      double localY = my - this.displayY();
      if (!this.wanted) {
         return false;
      } else if (!this.contains(mx, my)) {
         this.dismiss();
         return false;
      } else if (button == 0
         && this.layout != null
         && this.host != null
         && localY >= this.fixedHead() + 2 && localY < this.h - 2
         && this.layout.click(mx - this.x - PAD, localY - this.headHeight - 4 + this.scroll, this.host)) {
         return true;
      } else {
         this.dismiss();
         return true;
      }
   }

   boolean mouseScrolled(double mx, double my, double amount) {
      if (!this.contains(mx, my)) {
         return false;
      } else {
         this.scroll = Mth.clamp(this.scroll - (int)Math.round(amount * 12.0), 0, this.maxScroll());
         return true;
      }
   }

   void render(GuiGraphics g, int mouseX, int mouseY, boolean hold) {
      this.shown.set(this.wanted && !hold ? 1.0F : 0.0F);
      if (!(this.shown.get() <= 0.02F) && this.chapter != null && this.layout != null) {
         this.frameG = g;
         this.frameMouseX = mouseX;
         this.frameMouseY = mouseY;
         CanvasDraw.layer(g);
         CanvasDraw.batch(g, this.paint);
         this.frameG = null;
      }
   }

   private void paint() {
      GuiGraphics g = this.frameG;
      Chapter c = this.chapter;
      RichText.Layout text = this.layout;
      if (c != null && text != null) {
         Theme t = Theme.current();
         Palette p = t.palette();
         boolean van = t.isVanilla();
         Font font = SlateDraw.font();
         float o = Mth.clamp(this.shown.get(), 0.0F, 1.0F);
         float a = Math.min(1.0F, o * 1.3F);
         int yy = this.displayY();
         int accent = van ? -1 : QuestPainter.accentOf(c);
         g.enableScissor(this.tree.x(), this.tree.y(), this.tree.right(), this.tree.bottom());
         if (van) {
            g.fill(this.x - 1, yy - 1, this.x + this.w + 1, yy + this.h + 1, Colors.scaleAlpha(-16777216, a));
            g.fill(this.x, yy, this.x + this.w, yy + this.h, Colors.scaleAlpha(-267382768, a));
            SlateDraw.outline(g, this.x, yy, this.w, this.h, Colors.scaleAlpha(-7631989, a), 0);
         } else {
            SlateDraw.popupPlate(g, this.x, yy, this.w, this.h, p.surface(), Colors.mix(p.borderStrong(), accent, 0.4F), 0.6F, a);
            g.fill(this.x + 3, yy, this.x + this.w - 3, yy + 2, Colors.scaleAlpha(accent, a));
         }

         // CFH: Use the same lines and offsets for rendering, clipping and scrolling.
         int fixed = this.fixedHead();
         int headY = fixed == 0 ? yy - this.scroll : yy;
         int left = this.x + PAD + this.iconWidth;
         int right = this.x + this.w - PAD;
         g.enableScissor(this.x + 1, yy + 2, this.x + this.w - 1, yy + this.h - 2);
         if (a > 0.6F && this.iconWidth > 0) {
            QuestIcons.of(c.icon).draw(g, (float)(this.x + PAD + 7), (float)(headY + 11), 14.0F, accent);
         }

         int lineY = headY + 7;
         if (this.hintWidth > 0) {
            g.drawString(font, Component.translatable("slate_quests.intro.hint"), right - this.hintWidth, lineY,
               Colors.scaleAlpha(van ? -8355712 : p.textDim(), a), van);
         }

         for (FormattedCharSequence line : this.title) {
            g.drawString(font, line, left, lineY, Colors.scaleAlpha(van ? -1 : p.text(), a), van);
            lineY += LINE;
         }

         lineY = headY + 7 + (this.subtitleOffset > 0 ? 0 : Math.max(1, this.title.size()) * LINE);
         for (FormattedCharSequence line : this.subtitle) {
            g.drawString(font, line, left + this.subtitleOffset, lineY,
               Colors.scaleAlpha(van ? -6250336 : p.textMuted(), a), van);
            lineY += LINE;
         }

         int ty = headY + this.headHeight;
         g.fill(this.x + PAD, ty, right, ty + 1, Colors.scaleAlpha(van ? -11513776 : p.border(), a));
         g.disableScissor();
         g.enableScissor(this.x + 1, yy + fixed + 2, this.x + this.w - 1, yy + this.h - 2);
         int mouseY = g.containsPointInScissor(this.frameMouseX, this.frameMouseY) ? this.frameMouseY : -9999;
         text.draw(g, this.x + PAD, yy + this.headHeight + 4 - this.scroll, this.frameMouseX, mouseY, a);
         g.disableScissor();
         int more = this.maxScroll();
         if (more > 0) {
            int track = this.h - fixed - 6;
            int bar = Math.max(8, track * (this.h - fixed) / (this.h - fixed + more));
            int by = yy + fixed + 3 + Math.round((float)(track - bar) * ((float)this.scroll / (float)more));
            g.fill(this.x + this.w - 4, by, this.x + this.w - 3, by + bar, Colors.scaleAlpha(van ? -6250336 : p.textDim(), a));
         }

         g.disableScissor();
      }
   }
}
