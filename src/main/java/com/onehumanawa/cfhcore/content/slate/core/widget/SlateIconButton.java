package com.onehumanawa.cfhcore.content.slate.core.widget;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icons;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public class SlateIconButton extends SlateButton {
   private boolean toggled;
   private boolean showToggle;

   public SlateIconButton(int x, int y, int size, Icon icon, Component label, Runnable onPress) {
      super(x, y, size, size, label, onPress);
      this.icon = icon;
      this.iconSize = size >= 24 ? 16 : (size >= 18 ? 12 : 8);
      this.variant = SlateButton.Variant.GHOST;
      if (label != null && !label.getString().isEmpty()) {
         this.tip(label);
      }
   }

   public SlateIconButton toggled(boolean on) {
      this.toggled = on;
      this.showToggle = true;
      return this;
   }

   public boolean isToggled() {
      return this.toggled;
   }

   public SlateIconButton setIcon(Icon icon) {
      this.icon = icon;
      return this;
   }

   public SlateIconButton variant(SlateButton.Variant v) {
      super.variant(v);
      return this;
   }

   public SlateIconButton iconSize(int size) {
      super.iconSize(size);
      return this;
   }

   public SlateIconButton tip(Component tooltip) {
      super.tip(tooltip);
      return this;
   }

   public SlateIconButton tip(List<Component> lines) {
      super.tip(lines);
      return this;
   }

   @Override
   protected void drawContent(GuiGraphics g, int x, int y, int w, int h, int fg, boolean shadow) {
      if (this.icon != null) {
         Palette p = Theme.current().palette();
         int color = fg;
         if (this.showToggle && this.toggled && this.active) {
            color = Colors.scaleAlpha(p.accent(), this.effectiveAlpha());
         }

         Icons.draw(g, this.icon, x + (w - this.iconSize) / 2, y + (h - this.iconSize) / 2, this.iconSize, color);
         if (this.showToggle && this.toggled) {
            SlateDraw.rect(g, x + w / 2 - 3, y + h - 3, 6, 1, color);
         }
      }
   }
}
