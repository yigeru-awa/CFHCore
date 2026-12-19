package com.onehumanawa.cfhcore.content.slate.core.client.settings;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Fonts;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.module.Modules;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.Layout;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlot;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlots;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.Style;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateCard;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateIconButton;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateSegmented;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class MenuSlotRow extends SlateCard {
   public static final int LINE = 22;
   public static final int GAP = 6;
   private static final int NARROW = 330;
   private static final int PAD = 6;
   private final MenuSlot slot;
   @Nullable
   private final SlateSegmented<Layout> layout;
   private final SlateSegmented<Style> style;
   private final SlateIconButton reset;
   @Nullable
   private final Runnable onChange;
   private final int captionWidth;
   private final String captionKey;

   public MenuSlotRow(int width, MenuSlot slot, @Nullable Runnable onChange) {
      super(0, 0, width, 44);
      this.flat();
      this.slot = slot;
      this.onChange = onChange;
      boolean styleOnly = MenuSlots.styleOnly(slot.id());
      boolean stacked = width < 330;
      int inner = width - 12;
      int layoutW = stacked ? inner : Math.min(240, (inner - 6) * 3 / 5);
      int styleW = stacked ? Math.min(inner, 160) : Math.min(160, inner - 6 - layoutW);
      if (styleOnly) {
         this.layout = null;
      } else {
         this.layout = new SlateSegmented<>(0, 0, layoutW, List.of(Layout.values()), this.shownLayout(), LayoutStyleRows::layoutName, l -> {
            MenuSlots.setLayoutOverride(slot.id(), l);
            this.changed();
         });
         this.layout.disable(l -> !MenuSlots.available(slot.id()).contains(l));
         this.layout.optionTip(this::layoutTip);
      }

      this.style = new SlateSegmented<>(0, 0, styleW, List.of(Style.values()), MenuSlots.style(slot.id()), LayoutStyleRows::styleName, s -> {
         MenuSlots.setStyleOverride(slot.id(), s);
         this.changed();
      });
      this.style.optionTip(styleOnly ? s -> {
         String own = "slate.slot.style_only." + s.key() + "." + slot.id().replace(':', '.');
         return Component.translatable(I18n.exists(own) ? own : "slate.slot.style_only." + s.key());
      } : LayoutStyleRows::styleDescription);
      this.reset = new SlateIconButton(0, 0, 16, Icon.REFRESH, Component.translatable("slate.slot.follow_global"), () -> {
         MenuSlots.clearOverrides(slot.id());
         this.changed();
      });
      this.add(this.reset, width - 16 - 6, 3);
      if (this.layout != null) {
         this.add(this.layout, 6, 23);
      }

      this.captionWidth = styleOnly && !stacked ? layoutW : 0;
      String ownCaption = "slate.slot.style_only.caption." + slot.id().replace(':', '.');
      this.captionKey = I18n.exists(ownCaption) ? ownCaption : "slate.slot.style_only";
      if (stacked && !styleOnly) {
         this.add(this.style, 6, 51);
         this.setHeight(78);
      } else {
         this.add(this.style, stacked ? 6 : 6 + layoutW + 6, 23);
         this.setHeight(50);
      }

      this.sync();
   }

   public MenuSlot slot() {
      return this.slot;
   }

   private Layout shownLayout() {
      return MenuSlots.holder(this.slot.id()) != null ? Layout.VANILLA : MenuSlots.requested(this.slot.id());
   }

   public void sync() {
      if (this.layout != null) {
         this.layout.setValue(this.shownLayout());
      }

      this.style.setValue(MenuSlots.style(this.slot.id()));
      this.reset.visible = MenuSlots.hasOverride(this.slot.id());
   }

   private void changed() {
      this.sync();
      if (this.onChange != null) {
         this.onChange.run();
      }
   }

   private Component layoutTip(Layout l) {
      String holder = MenuSlots.holder(this.slot.id());
      if (holder != null && l == Layout.VANILLA) {
         return Component.translatable("slate.slot.held.tip", new Object[]{holder});
      } else {
         Set<Layout> avail = MenuSlots.available(this.slot.id());
         if (avail.contains(l)) {
            return LayoutStyleRows.layoutDescription(l);
         } else if (l == Layout.VANILLA && !MenuSlots.windowAlone(this.slot.id())) {
            return Component.translatable("slate.slot.no_vanilla");
         } else if (!MenuSlots.uiModuleLoaded()) {
            return Component.translatable("slate.layout.needs_ui");
         } else {
            return !Modules.isLoaded(this.slot.owner())
               ? Component.translatable("slate.slot.needs_module", new Object[]{LayoutStyleRows.ownerName(this.slot)})
               : Component.translatable("slate.layout.not_yet");
         }
      }
   }

   @Override
   protected void renderContent(GuiGraphics g, int x, int y, int w, int h, int mouseX, int mouseY, float partialTick) {
      Theme t = Theme.current();
      Palette p = t.palette();
      boolean van = t.isVanilla();
      float a = this.alpha * this.enterProgress();
      int ty = SlateDraw.textY(y, 22);
      Component name = Fonts.heading(this.slot.name());
      g.drawString(SlateDraw.font(), SlateDraw.truncate(name, w - 24 - 12), x + 6, ty, Colors.scaleAlpha(van ? -1 : p.text(), a), van);
      Component note = null;
      int noteColor = van ? -4144960 : p.textMuted();
      Layout requested = MenuSlots.requested(this.slot.id());
      Layout effective = MenuSlots.effective(this.slot.id());
      if (this.layout == null) {
         if (MenuSlots.hasOverride(this.slot.id())) {
            note = Component.translatable("slate.slot.custom");
            noteColor = p.accent();
         }

         if (this.captionWidth > 0) {
            g.drawString(
               SlateDraw.font(),
               SlateDraw.truncate(Component.translatable(this.captionKey), this.captionWidth),
               x + 6,
               SlateDraw.textY(y + 22 + 1, 20),
               Colors.scaleAlpha(van ? -6250336 : p.textDim(), a),
               van
            );
         }
      } else if (!Modules.isLoaded(this.slot.owner()) && MenuSlots.available(this.slot.id()).size() <= 1 && !MenuSlots.windowAlone(this.slot.id())) {
         note = Component.translatable("slate.slot.needs_module", new Object[]{LayoutStyleRows.ownerName(this.slot)});
         noteColor = van ? -7631989 : p.textDim();
      } else if (MenuSlots.holder(this.slot.id()) != null) {
         note = Component.translatable("slate.slot.held", new Object[]{MenuSlots.holder(this.slot.id())});
         noteColor = p.warning();
      } else if (requested != effective) {
         note = Component.translatable("slate.slot.shows", new Object[]{LayoutStyleRows.layoutName(effective)});
         noteColor = p.warning();
      } else if (MenuSlots.hasOverride(this.slot.id())) {
         note = Component.translatable("slate.slot.custom");
         noteColor = p.accent();
      }

      if (note != null) {
         int nx = x + 6 + SlateDraw.width(name) + 8;
         int maxW = w - 24 - 6 - (nx - x);
         if (maxW > 30) {
            g.drawString(SlateDraw.font(), SlateDraw.truncate(note, maxW), nx, ty, Colors.scaleAlpha(noteColor, a), van);
         }
      }

      SlateDraw.hline(g, x + 6, y + h - 1, w - 12, Colors.scaleAlpha(van ? 822083583 : Colors.withAlpha(p.border(), 144), a));
   }
}
