package com.onehumanawa.cfhcore.content.slate.core.module;

import com.onehumanawa.cfhcore.content.slate.core.screen.slot.Layout;
import com.onehumanawa.cfhcore.content.slate.core.screen.slot.MenuSlots;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateWidget;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class Features {
   public static boolean present(String moduleId) {
      return Modules.isLoaded(moduleId);
   }

   public static Features.State state(String moduleId, Layout layout) {
      if (present(moduleId)) {
         return Features.State.AVAILABLE;
      } else {
         return layout == Layout.OVERHAUL ? Features.State.LOCKED : Features.State.HIDDEN;
      }
   }

   public static Features.State state(String moduleId, String slotId) {
      return state(moduleId, MenuSlots.effective(slotId));
   }

   @Nullable
   public static <T extends SlateWidget> T gate(String moduleId, Layout layout, Supplier<T> factory) {
      return (T)(switch (state(moduleId, layout)) {
         case AVAILABLE -> (SlateWidget)factory.get();
         case LOCKED -> {
            T w = (T)factory.get();
            w.locked(moduleId);
            yield w;
         }
         case HIDDEN -> null;
      });
   }

   @Nullable
   public static <T extends SlateWidget> T gate(String moduleId, String slotId, Supplier<T> factory) {
      return gate(moduleId, MenuSlots.effective(slotId), factory);
   }

   public static Component lockedTooltip(String moduleId) {
      return Component.translatable("slate.feature.locked", new Object[]{KnownModules.name(moduleId)});
   }

   private Features() {
   }

   public static enum State {
      AVAILABLE,
      LOCKED,
      HIDDEN;

      public boolean shown() {
         return this != HIDDEN;
      }
   }
}
