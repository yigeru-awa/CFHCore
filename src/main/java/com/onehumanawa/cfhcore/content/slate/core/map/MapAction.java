package com.onehumanawa.cfhcore.content.slate.core.map;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public record MapAction(String id, Component label, @Nullable Icon icon, Runnable run, boolean danger, boolean enabled, @Nullable Component tip) {
   public static MapAction of(String id, Component label, @Nullable Icon icon, Runnable run) {
      return new MapAction(id, label, icon, run, false, true, null);
   }

   public static MapAction danger(String id, Component label, @Nullable Icon icon, Runnable run) {
      return new MapAction(id, label, icon, run, true, true, null);
   }

   public MapAction disabled(Component why) {
      return new MapAction(this.id, this.label, this.icon, this.run, this.danger, false, why);
   }
}
