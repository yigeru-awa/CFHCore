package com.onehumanawa.cfhcore.content.slate.quests.client.vanilla;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Anim;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Clock;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Ease;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateSounds;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateTooltips;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateWidget;
import com.onehumanawa.cfhcore.content.slate.quests.client.view.QuestIcons;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

final class PageParts {
   private static final String[] CHECK = new String[]{"......X", ".....XX", "X...XX.", "XX.XX..", ".XXX...", "..X...."};

   static void text(GuiGraphics g, FormattedCharSequence text, int x, int y, int color, float alpha) {
      if (!(alpha <= 0.004F)) {
         g.drawString(SlateDraw.font(), text, x, y, Colors.scaleAlpha(color, Math.max(0.03F, alpha)), Theme.current().isVanilla());
      }
   }

   static void check(GuiGraphics g, int x, int y, int color, float alpha) {
      int ink = Colors.scaleAlpha(color, alpha);

      for (int row = 0; row < CHECK.length; row++) {
         String s = CHECK[row];
         int from = -1;

         for (int i = 0; i <= s.length(); i++) {
            boolean on = i < s.length() && s.charAt(i) == 'X';
            if (on && from < 0) {
               from = i;
            } else if (!on && from >= 0) {
               g.fill(x + from, y + row, x + i, y + row + 1, ink);
               from = -1;
            }
         }
      }
   }

   private PageParts() {
   }

   static final class Caption extends PageParts.Still {
      @Nullable
      private final Component note;

      Caption(int w, Component title, @Nullable Component note) {
         super(w, 12, title);
         this.note = note;
      }

      @Override
      void draw(GuiGraphics g, int mouseX, int mouseY) {
         float a = this.effectiveAlpha();
         int y = this.getY() + this.enterOffset();
         int noteW = this.note == null ? 0 : SlateDraw.width(this.note) + 6;
         SlateDraw.sectionRule(g, this.getMessage(), this.getX(), y, this.getWidth() - noteW, a);
         if (this.note != null) {
            PageParts.text(g, this.note.getVisualOrderText(), this.getX() + this.getWidth() - SlateDraw.width(this.note), y + 1, PageParts.Ink.MUTED.color(), a);
         }
      }
   }

   static final class Cross extends SlateWidget {
      private final Runnable onPress;

      Cross(Component label, Runnable onPress) {
         super(0, 0, 14, 14, label);
         this.onPress = onPress;
         this.tip(label);
      }

      public void onClick(double mouseX, double mouseY) {
         super.onClick(mouseX, mouseY);
         this.onPress.run();
      }

      public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
         if (this.isFocused() && (keyCode == 257 || keyCode == 32 || keyCode == 335)) {
            SlateSounds.click();
            this.onPress.run();
            return true;
         } else {
            return false;
         }
      }

      protected void renderDark(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         this.draw(g);
      }

      protected void renderVanilla(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         this.draw(g);
      }

      private void draw(GuiGraphics g) {
         WindowArt.cross(g, this.getX(), this.getY() + Math.round(this.press()), Math.max(this.hover(), this.focus()), this.effectiveAlpha());
      }
   }

   static final class Fact extends PageParts.Still {
      private final Supplier<Component> words;
      private final PageParts.Ink ink;
      private final List<FormattedCharSequence> lines = new ArrayList<>();
      private String laidOut = "";
      private final int maxLines;

      Fact(int w, PageParts.Ink ink, Supplier<Component> words) {
         super(w, 10, Component.empty());
         this.words = words;
         this.ink = ink;
         this.lay(words.get(), 3);
         this.maxLines = Math.max(1, this.lines.size());
         this.setHeight(this.lines.size() * 9 + 1);
      }

      private void lay(Component c, int max) {
         this.laidOut = c.getString();
         this.lines.clear();
         Font font = SlateDraw.font();
         List<FormattedCharSequence> all = font.split(c, Math.max(30, this.getWidth()));

         for (int i = 0; i < all.size() && i < max; i++) {
            this.lines.add(all.get(i));
         }

         if (all.size() > max && !this.lines.isEmpty()) {
            this.lines.set(this.lines.size() - 1, SlateDraw.truncate(c, Math.max(30, this.getWidth())));
         }
      }

      @Override
      void draw(GuiGraphics g, int mouseX, int mouseY) {
         float a = this.effectiveAlpha();
         if (!(a <= 0.004F)) {
            Component now = this.words.get();
            if (!this.laidOut.equals(now.getString())) {
               this.lay(now, this.maxLines);
            }

            int y = this.getY() + this.enterOffset();

            for (FormattedCharSequence line : this.lines) {
               PageParts.text(g, line, this.getX(), y, this.ink.color(), a);
               y += 9;
            }
         }
      }
   }

   static enum Ink {
      TEXT,
      MUTED,
      DIM,
      GOOD,
      GOLD,
      SAID,
      SAID_CHALLENGE;

      int color() {
         Theme t = Theme.current();
         Palette p = t.palette();
         if (!t.isVanilla()) {
            return switch (this) {
               case TEXT -> p.text();
               default -> p.textMuted();
               case DIM -> p.textDim();
               case GOOD -> p.success();
               case GOLD -> p.warning();
            };
         } else {
            return switch (this) {
               case TEXT -> -1;
               case MUTED -> -5592406;
               case DIM -> -8355712;
               case GOOD, SAID -> -11141291;
               case GOLD -> -22016;
               case SAID_CHALLENGE -> -5635926;
            };
         }
      }
   }

   static final class RewardRow extends PageParts.Still {
      private final QuestIcons.Drawable icon;
      private final List<FormattedCharSequence> label;
      // CFH: Notes share the available text column and can also wrap.
      private final List<FormattedCharSequence> note;
      private final boolean claimed;
      private final boolean waiting;
      private final int reserve;
      private final int indent;
      private final Supplier<List<Component>> tip;

      RewardRow(
         int w,
         QuestIcons.Drawable icon,
         Component words,
         @Nullable Component note,
         boolean claimed,
         boolean waiting,
         int reserve,
         int indent,
         Supplier<List<Component>> tip
      ) {
         super(w, 22, words);
         this.icon = icon;
         this.claimed = claimed;
         this.waiting = waiting;
         this.reserve = reserve;
         this.indent = indent;
         this.tip = tip;
         // CFH: Reserve space for claim controls, then measure the entire reward.
         int available = Math.max(1, w - indent - 24 - reserve - (claimed ? 12 : 0));
         this.label = SlateDraw.font().split(words, available);
         this.note = note == null ? List.of() : SlateDraw.font().split(note, available);
         this.setHeight(Math.max(22, (this.label.size() + this.note.size()) * 10 + 4));
      }

      @Override
      void draw(GuiGraphics g, int mouseX, int mouseY) {
         Theme t = Theme.current();
         boolean van = t.isVanilla();
         float a = this.effectiveAlpha();
         if (!(a <= 0.004F)) {
            int x = this.getX() + this.indent;
            int y = this.getY() + this.enterOffset();
            int w = this.getWidth() - this.indent - this.reserve;
            WindowArt.slot(g, x, y + 2, a);
            if (a > 0.5F) {
               this.icon.draw(g, (float)(x + 9), (float)(y + 11), 16.0F, Colors.scaleAlpha(van ? -12566464 : t.palette().textMuted(), a));
            }

            if (this.waiting) {
               float breath = t.motion() > 0.0F ? 0.5F + 0.5F * (float)Math.sin((double)Clock.nowMs() / 260.0) : 1.0F;
               SlateDraw.outline(
                  g,
                  x - 1,
                  y + 1,
                  20,
                  20,
                  Colors.scaleAlpha(Colors.withAlpha(PageParts.Ink.GOLD.color(), Math.round(112.0F + 143.0F * breath)), a),
                  van ? 0 : 2
               );
            }

            int lines = this.label.size() + this.note.size();
            int ty = y + (lines == 1 ? 7 : 2);

            for (FormattedCharSequence line : this.label) {
               PageParts.text(g, line, x + 24, ty, (this.claimed ? PageParts.Ink.DIM : PageParts.Ink.TEXT).color(), a);
               ty += 10;
            }

            // CFH: Render every line included in the row height.
            for (FormattedCharSequence line : this.note) {
               PageParts.text(g, line, x + 24, ty, PageParts.Ink.DIM.color(), a);
               ty += 10;
            }

            if (this.claimed) {
               g.pose().pushPose();
               g.pose().translate(0.0F, 0.0F, 200.0F);
               g.fill(x + 1, y + 3, x + 17, y + 19, Colors.scaleAlpha(van ? -1876877023 : Colors.withAlpha(t.palette().bg(), 160), a));
               g.pose().popPose();
               if (van) {
                  WindowArt.sprite(g, WindowArt.CHECKMARK, x + w - 10, y + 7, 9, 8, a);
               } else {
                  PageParts.check(g, x + w - 9, y + 8, PageParts.Ink.GOOD.color(), a);
               }
            }

            if (this.over(g, mouseX, mouseY) && mouseX < this.getX() + this.getWidth() - this.reserve) {
               List<Component> said = this.tip.get();
               if (!said.isEmpty()) {
                  SlateTooltips.request(said, this);
               }
            }
         }
      }
   }

   private abstract static class Still extends SlateWidget {
      Still(int w, int h, Component message) {
         super(0, 0, w, h, message);
         this.silent();
         this.active = false;
      }

      public ComponentPath nextFocusPath(FocusNavigationEvent event) {
         return null;
      }

      public void onClick(double mouseX, double mouseY) {
      }

      protected void updateWidgetNarration(NarrationElementOutput out) {
         out.add(NarratedElementType.TITLE, this.getMessage());
      }

      boolean over(GuiGraphics g, int mouseX, int mouseY) {
         return this.isHovered() && g.containsPointInScissor(mouseX, mouseY);
      }

      protected void renderDark(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         this.draw(g, mouseX, mouseY);
      }

      protected void renderVanilla(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
         this.draw(g, mouseX, mouseY);
      }

      abstract void draw(GuiGraphics var1, int var2, int var3);
   }

   static final class TaskRow extends PageParts.Still {
      private final QuestIcons.Drawable icon;
      private final List<FormattedCharSequence> label;
      // CFH: Long progress counts fit underneath the label on narrow pages.
      private final List<FormattedCharSequence> count;
      private final boolean countBelow;
      private final boolean done;
      private final boolean locked;
      private final boolean bar;
      private final int reserve;
      private final Anim fill = new Anim(0.0F, 480, Ease.OUT_CUBIC);
      private final long movedAtMs;
      private final List<Component> tip;

      TaskRow(
         int w,
         QuestIcons.Drawable icon,
         Component words,
         String count,
         float from,
         float fraction,
         boolean done,
         boolean locked,
         boolean bar,
         int reserve,
         List<Component> tip
      ) {
         super(w, 22, words);
         this.icon = icon;
         this.done = done;
         this.locked = locked;
         this.bar = bar;
         this.reserve = reserve;
         this.tip = tip;
         // CFH: Keep normal counts beside the label, but never sacrifice its last lines.
         int available = Math.max(1, w - 24 - reserve);
         int countW = count.isEmpty() ? 0 : SlateDraw.width(count) + 6;
         this.countBelow = !count.isEmpty() && available - countW < 40;
         this.count = count.isEmpty() ? List.of() : SlateDraw.font().split(Component.literal(count), available);
         this.label = SlateDraw.font().split(words, this.countBelow ? available : available - countW);
         this.fill.snap(from);
         this.fill.set(fraction);
         this.movedAtMs = fraction > from + 0.001F ? Clock.nowMs() : 0L;
         int lines = this.label.size() + (this.countBelow ? this.count.size() : 0);
         this.setHeight(Math.max(22, lines * 10 + (bar ? 10 : 2)));
      }

      @Override
      void draw(GuiGraphics g, int mouseX, int mouseY) {
         Theme t = Theme.current();
         float a = this.effectiveAlpha();
         if (!(a <= 0.004F)) {
            int x = this.getX();
            int y = this.getY() + this.enterOffset();
            int w = this.getWidth() - this.reserve;
            WindowArt.slot(g, x, y + 2, a);
            if (a > 0.5F) {
               this.icon
                  .draw(
                     g,
                     (float)(x + 9),
                     (float)(y + 11),
                     16.0F,
                     Colors.scaleAlpha(t.isVanilla() ? -12566464 : (this.locked ? t.palette().textDim() : t.palette().textMuted()), a)
                  );
            }

            long since = this.movedAtMs == 0L ? 9999L : Clock.nowMs() - this.movedAtMs;
            float flash = since < 700L && t.motion() > 0.0F ? 1.0F - (float)since / 700.0F : 0.0F;
            int ink = Colors.lerp((this.done ? PageParts.Ink.GOOD : (this.locked ? PageParts.Ink.DIM : PageParts.Ink.TEXT)).color(), -1, flash * 0.6F);
            // CFH: Draw stacked counts before positioning the progress bar.
            int top = y + (!this.bar && !this.countBelow && this.label.size() <= 1 ? 7 : 2);
            int ty = top;

            for (FormattedCharSequence line : this.label) {
               PageParts.text(g, line, x + 24, ty, ink, a);
               ty += 10;
            }

            for (FormattedCharSequence line : this.count) {
               int inkCount = (this.done ? PageParts.Ink.GOOD : PageParts.Ink.MUTED).color();
               PageParts.text(g, line, x + w - SlateDraw.font().width(line), this.countBelow ? ty : top, inkCount, a);
               if (this.countBelow) {
                  ty += 10;
               }
            }

            if (this.bar) {
               WindowArt.progress(g, x + 24, ty + 1, w - 24, this.fill.get(), this.done, a);
            }

            if (!this.tip.isEmpty() && this.over(g, mouseX, mouseY) && mouseX < x + w) {
               SlateTooltips.request(this.tip, this);
            }
         }
      }
   }

   static final class Words extends PageParts.Still {
      private final List<FormattedCharSequence> lines;
      private final PageParts.Ink ink;

      // CFH: These rows live in a scroll panel. Preserve all styled lines without truncation.
      Words(int w, Component words, PageParts.Ink ink) {
         this(w, words, ink, SlateDraw.font().split(words, Math.max(1, w)));
      }

      Words(int w, Component words, PageParts.Ink ink, List<FormattedCharSequence> lines) {
         super(w, 9, words);
         this.ink = ink;
         this.lines = lines;
         this.setHeight(Math.max(1, this.lines.size()) * 9);
      }

      @Override
      void draw(GuiGraphics g, int mouseX, int mouseY) {
         float a = this.effectiveAlpha();
         int y = this.getY() + this.enterOffset();

         for (FormattedCharSequence line : this.lines) {
            PageParts.text(g, line, this.getX(), y, this.ink.color(), a);
            y += 9;
         }
      }
   }
}
