package com.onehumanawa.cfhcore.content.slate.core.widget;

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
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public class SlateDropdown<T> extends SlateWidget {
   private final List<T> options;
   private final Function<T, Component> labeler;
   private T value;
   private final Consumer<T> onChange;
   private Component label = Component.empty();
   private boolean open;

   public SlateDropdown(int x, int y, int width, List<T> options, T value, Function<T, Component> labeler, Consumer<T> onChange) {
      super(x, y, width, 20, Component.empty());
      this.options = new ArrayList<>(options);
      this.labeler = labeler;
      this.value = value;
      this.onChange = onChange;
   }

   public SlateDropdown<T> label(Component label) {
      this.label = label;
      return this;
   }

   public T value() {
      return this.value;
   }

   public SlateDropdown<T> setValue(T v) {
      this.value = v;
      return this;
   }

   public void setOptions(List<T> opts) {
      this.options.clear();
      this.options.addAll(opts);
   }

   public List<T> options() {
      return this.options;
   }

   private Component display() {
      Component v = (Component)(this.value == null ? Component.literal("-") : this.labeler.apply(this.value));
      return (Component)(this.label.getString().isEmpty() ? v : Component.empty().append(this.label).append(": ").append(v));
   }

   private void choose(T opt, boolean sound) {
      if (opt == null ? this.value != null : !opt.equals(this.value)) {
         this.value = opt;
         if (sound) {
            SlateSounds.tick();
         }

         if (this.onChange != null) {
            this.onChange.accept(opt);
         }
      }
   }

   @Override
   public void onClick(double mouseX, double mouseY) {
      super.onClick(mouseX, mouseY);
      this.openMenu();
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (!this.active || !this.visible) {
         return false;
      } else if (keyCode != 257 && keyCode != 32 && keyCode != 335 && keyCode != 264) {
         int i = this.options.indexOf(this.value);
         if (keyCode == 263 && !this.options.isEmpty()) {
            this.choose(this.options.get(Math.max(0, i - 1)), true);
            return true;
         } else if (keyCode == 262 && !this.options.isEmpty()) {
            this.choose(this.options.get(Math.min(this.options.size() - 1, i + 1)), true);
            return true;
         } else {
            return false;
         }
      } else {
         this.openMenu();
         return true;
      }
   }

   private void openMenu() {
      if (!this.open) {
         List<MenuPopup.Item> items = new ArrayList<>();
         int current = -1;

         for (int i = 0; i < this.options.size(); i++) {
            T opt = this.options.get(i);
            boolean cur = opt != null && opt.equals(this.value);
            if (cur) {
               current = i;
            }

            items.add(MenuPopup.Item.checked(this.labeler.apply(opt), cur, () -> this.choose(opt, false)));
         }

         MenuPopup menu = new MenuPopup(this.getX(), this.getY() + this.getHeight() + 1, items, this.getWidth()) {
            @Override
            public void onClose() {
               SlateDropdown.this.open = false;
            }
         };
         if (current >= 0) {
            menu.highlight(current);
         }

         this.open = true;
         Popups.open(menu);
      }
   }

   @Override
   protected void renderDark(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      Theme t = Theme.current();
      Palette p = t.palette();
      float a = this.effectiveAlpha();
      if (!(a <= 0.004F)) {
         int x = this.getX();
         int y = this.getY() + this.enterOffset();
         int w = this.getWidth();
         int h = this.getHeight();
         float lift = Math.max(this.hover(), this.open ? 1.0F : 0.0F);
         int fill = Colors.lerp(p.surface(), p.surfaceHover(), lift);
         int border = Colors.lerp(Colors.lerp(p.border(), p.borderStrong(), lift), p.accent(), Math.max(this.focus(), this.open ? 1.0F : 0.0F));
         if (!this.active) {
            fill = Colors.withAlpha(p.surface(), 128);
            border = Colors.withAlpha(p.border(), 128);
         }

         fill = t.field(fill);
         border = t.fieldEdge(border);
         SlateDraw.pixelRound(g, x, y, w, h, Colors.scaleAlpha(fill, a), t.radius());
         SlateDraw.outline(g, x, y, w, h, Colors.scaleAlpha(border, a), t.radius());
         int fg = Colors.scaleAlpha(this.active ? p.text() : p.textDim(), a);
         FormattedCharSequence shown = SlateDraw.truncate(this.display(), w - 24);
         int tx = Theme.setIn() ? x + w - 18 - SlateDraw.width(shown) : x + 6;
         g.drawString(SlateDraw.font(), shown, tx, SlateDraw.textY(y, h), fg, false);
         Icons.draw(
            g, this.open ? Icon.CHEVRON_UP : Icon.CHEVRON_DOWN, x + w - 14, y + (h - 8) / 2, 8, Colors.scaleAlpha(this.active ? p.textMuted() : p.textDim(), a)
         );
      }
   }

   @Override
   protected void renderVanilla(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      float a = this.effectiveAlpha();
      if (!(a <= 0.004F)) {
         int x = this.getX();
         int y = this.getY() + this.enterOffset();
         int w = this.getWidth();
         int h = this.getHeight();
         SlateDraw.vanillaButton(g, x, y, w, h, this.active ? Math.max(this.hover(), Math.max(this.focus(), this.open ? 1.0F : 0.0F)) : 0.0F, this.active, a);
         int fg = Colors.scaleAlpha(this.active ? -1 : -6250336, a);
         g.drawString(SlateDraw.font(), SlateDraw.truncate(this.display(), w - 24), x + 6, SlateDraw.textY(y, h), fg, true);
         Icons.draw(g, this.open ? Icon.CHEVRON_UP : Icon.CHEVRON_DOWN, x + w - 14, y + (h - 8) / 2, 8, fg);
      }
   }

   @Override
   protected void updateWidgetNarration(NarrationElementOutput out) {
      out.add(NarratedElementType.TITLE, Component.translatable("gui.narrate.button", new Object[]{this.display()}));
      if (this.active) {
         out.add(NarratedElementType.USAGE, Component.translatable(this.isFocused() ? "narration.button.usage.focused" : "narration.button.usage.hovered"));
      }
   }
}
