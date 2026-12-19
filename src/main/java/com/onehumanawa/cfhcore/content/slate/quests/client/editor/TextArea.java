package com.onehumanawa.cfhcore.content.slate.quests.client.editor;

import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.quests.mixin.client.MultiLineEditBoxAccessor;
import com.onehumanawa.cfhcore.content.slate.quests.mixin.client.MultilineTextFieldAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.MultilineTextField;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

final class TextArea extends MultiLineEditBox {
   private String committed = "";
   @Nullable
   private Consumer<String> onCommit;
   @Nullable
   private Consumer<String> onTyping;

   TextArea(int width, int height, Component hint, Component narration) {
      super(SlateDraw.font(), 0, 0, width, height, hint, narration);
      this.setValueListener(text -> {
         if (this.onTyping != null) {
            this.onTyping.accept(text);
         }
      });
   }

   static int heightFor(int lines) {
      return 8 + lines * 9;
   }

   static int heightIn(int room) {
      return heightFor(Math.max(2, (room - 8) / 9));
   }

   static String join(List<String> lines) {
      return String.join("\n", lines);
   }

   static List<String> split(String text) {
      List<String> out = new ArrayList<>(List.of(text.replace("\r", "").split("\n", -1)));

      while (!out.isEmpty() && out.get(out.size() - 1).isBlank()) {
         out.remove(out.size() - 1);
      }

      return out;
   }

   void set(String text) {
      this.committed = text;
      this.setValue(text);
      this.setScrollAmount(0.0);
   }

   // CFH: Reflow only the display lines, keeping the Markdown, selection and visible caret intact.
   void resize(int width, int height) {
      if (width == this.getWidth() && height == this.getHeight()) {
         return;
      }

      MultilineTextField field = ((MultiLineEditBoxAccessor)(Object)this).cfhcore$textField();
      double caretY = field.getLineAtCursor() * 9.0 - this.scrollAmount();
      boolean visible = caretY >= 0 && caretY + 9 <= this.getHeight() - this.totalInnerPadding();
      double fraction = this.scrollAmount() / Math.max(1, this.getMaxScrollAmount());
      if (width != this.getWidth()) {
         MultilineTextFieldAccessor reflow = (MultilineTextFieldAccessor)field;
         reflow.cfhcore$setWidth(width - this.totalInnerPadding());
         reflow.cfhcore$reflowDisplayLines();
      }

      this.setSize(width, height);
      double lastRow = height - this.totalInnerPadding() - 9;
      this.setScrollAmount(visible
         ? field.getLineAtCursor() * 9.0 - Math.min(caretY, lastRow)
         : Math.round(fraction * this.getMaxScrollAmount() / 9.0) * 9.0);
   }

   TextArea onCommit(Consumer<String> c) {
      this.onCommit = c;
      return this;
   }

   TextArea typing(Consumer<String> c) {
      this.onTyping = c;
      return this;
   }

   boolean dirty() {
      return !this.getValue().equals(this.committed);
   }

   void commit() {
      if (this.dirty()) {
         this.committed = this.getValue();
         if (this.onCommit != null) {
            this.onCommit.accept(this.committed);
         }
      }
   }

   void revert() {
      if (this.dirty()) {
         this.setValue(this.committed);
      }
   }

   void type(String words) {
      boolean had = this.isFocused();
      if (!had) {
         super.setFocused(true);
      }

      for (int i = 0; i < words.length(); i++) {
         char c = words.charAt(i);
         if (c == '\n') {
            this.keyPressed(257, 0, 0);
         } else {
            this.charTyped(c, 0);
         }
      }

      if (!had) {
         super.setFocused(false);
      }
   }

   public void setFocused(boolean focused) {
      boolean was = this.isFocused();
      super.setFocused(focused);
      if (was && !focused) {
         this.commit();
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      if (!this.scrollbarVisible()) {
         return false;
      } else if (scrollY > 0.0 && this.scrollAmount() <= 0.0) {
         return false;
      } else {
         return scrollY < 0.0 && this.scrollAmount() >= (double)this.getMaxScrollAmount() ? false : super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
      }
   }

   protected void renderContents(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      g.enableScissor(
         this.getX() + 1, this.getY() + this.innerPadding(), this.getX() + this.getWidth() - 1, this.getY() + this.getHeight() - this.innerPadding()
      );
      super.renderContents(g, mouseX, mouseY, partialTick);
      g.disableScissor();
   }

   static int barRoom() {
      return Theme.current().isVanilla() ? 9 : 0;
   }

   protected void renderDecorations(GuiGraphics g) {
      Theme t = Theme.current();
      if (t.isVanilla()) {
         super.renderDecorations(g);
      } else if (this.scrollbarVisible()) {
         int h = this.getHeight() - 4;
         int content = this.getInnerHeight() + 8;
         int barH = Math.max(10, Math.min(h, h * h / Math.max(1, content)));
         int barY = this.getY() + 2 + (int)((double)(h - barH) * (this.scrollAmount() / (double)Math.max(1, this.getMaxScrollAmount())));
         SlateDraw.pixelRound(g, this.getX() + this.getWidth() - 4, barY, 2, barH, t.palette().borderStrong(), 1);
      }
   }

   protected void renderBackground(GuiGraphics g) {
      Theme t = Theme.current();
      if (t.isVanilla()) {
         super.renderBackground(g);
      } else {
         Palette p = t.palette();
         SlateDraw.pixelRound(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), p.bg2(), t.radius());
         SlateDraw.outline(
            g,
            this.getX(),
            this.getY(),
            this.getWidth(),
            this.getHeight(),
            this.isFocused() ? p.accent() : (this.isHovered() ? p.borderStrong() : p.border()),
            t.radius()
         );
      }
   }
}
