package com.onehumanawa.cfhcore.content.slate.core.widget;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;

public class SlateSearchField extends SlateTextField {
   public SlateSearchField(int x, int y, int width, Consumer<String> onChange) {
      super(x, y, width, 20, Component.translatable("slate.search"));
      this.icon(Icon.SEARCH);
      this.clearButton(true);
      this.placeholder(Component.translatable("slate.search.placeholder"));
      this.onChange(onChange);
      this.onEscape(() -> {
         if (!this.getValue().isEmpty()) {
            this.setValue("");
         } else {
            this.setFocused(false);
         }
      });
   }
}
