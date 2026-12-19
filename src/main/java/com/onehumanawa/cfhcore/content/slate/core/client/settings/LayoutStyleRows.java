package com.onehumanawa.cfhcore.content.slate.core.client.settings;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.module.KnownModules;
import com.onehumanawa.cfhcore.content.slate.core.screen.Reskin;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.Layout;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlot;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlots;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.Style;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateSegmented;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateToggle;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class LayoutStyleRows {
   private LayoutStyleRows() {
   }

   public static Component layoutLabel() {
      return Component.translatable("slate.settings.layout");
   }

   public static Component styleLabel() {
      return Component.translatable("slate.settings.style");
   }

   public static Component containersLabel() {
      return Component.translatable("slate.setup.containers");
   }

   public static Component layoutName(Layout l) {
      return Component.translatable("slate.layout." + l.key());
   }

   public static Component styleName(Style s) {
      return Component.translatable("slate.style." + s.key());
   }

   public static Component layoutDescription(Layout l) {
      return Component.translatable("slate.layout." + l.key() + ".desc");
   }

   public static Component styleDescription(Style s) {
      return Component.translatable("slate.style." + s.key() + ".desc");
   }

   public static boolean overhaulExists() {
      if (!MenuSlots.uiModuleLoaded()) {
         return false;
      } else {
         for (MenuSlot s : MenuSlots.all()) {
            if (MenuSlots.available(s.id()).contains(Layout.OVERHAUL)) {
               return true;
            }
         }

         return false;
      }
   }

   @Nullable
   public static Component layoutBlocker(Layout l) {
      if (l == Layout.VANILLA) {
         return null;
      } else if (!MenuSlots.uiModuleLoaded()) {
         return Component.translatable("slate.layout.needs_ui");
      } else {
         return l == Layout.OVERHAUL && !overhaulExists() ? Component.translatable("slate.layout.not_yet") : null;
      }
   }

   public static SlateSegmented<Layout> layoutSegmented(int x, int y, int width, @Nullable Consumer<Layout> onChange) {
      SlateSegmented<Layout> s = new SlateSegmented<>(x, y, width, List.of(Layout.values()), Slate.config().layout(), LayoutStyleRows::layoutName, l -> {
         applyLayout(l);
         if (onChange != null) {
            onChange.accept(l);
         }
      });
      s.disable(l -> layoutBlocker(l) != null);
      s.optionTip(l -> {
         Component b = layoutBlocker(l);
         return b != null ? b : layoutDescription(l);
      });
      return s;
   }

   public static SlateSegmented<Style> styleSegmented(int x, int y, int width, @Nullable Consumer<Style> onChange) {
      SlateSegmented<Style> s = new SlateSegmented<>(x, y, width, List.of(Style.values()), Slate.config().style(), LayoutStyleRows::styleName, st -> {
         applyStyle(st);
         if (onChange != null) {
            onChange.accept(st);
         }
      });
      s.optionTip(LayoutStyleRows::styleDescription);
      return s;
   }

   public static SlateToggle containersToggle(int x, int y, int width, @Nullable Consumer<Boolean> onChange) {
      return new SlateToggle(x, y, width, containersLabel(), Slate.config().reskinContainers, v -> {
         applyContainers(v);
         if (onChange != null) {
            onChange.accept(v);
         }
      });
   }

   public static void applyLayout(Layout l) {
      MenuSlots.setGlobalLayout(l);
      Reskin.invalidate();
   }

   public static void applyStyle(Style s) {
      MenuSlots.setGlobalStyle(s);
      Reskin.invalidate();
   }

   public static void applyContainers(boolean on) {
      Slate.configFile().update(c -> c.reskinContainers = on);
      Theme.reload();
      Reskin.invalidate();
   }

   public static Component ownerName(MenuSlot slot) {
      return KnownModules.name(slot.owner());
   }
}
