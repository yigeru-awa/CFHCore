package com.onehumanawa.cfhcore.content.slate.core.client;

import com.onehumanawa.cfhcore.content.slate.core.layout.LayoutIdProvider;
import com.onehumanawa.cfhcore.content.slate.core.screen.ScreenIds;
import com.onehumanawa.cfhcore.content.slate.core.screen.SlateScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public final class CustomScreen extends SlateScreen implements LayoutIdProvider {
   private final String id;

   public CustomScreen(String id, @Nullable Screen parent) {
      super(Component.literal(id), parent);
      this.id = id;
      this.showHeader = false;
   }

   public String id() {
      return this.id;
   }

   @Override
   protected void build() {
   }

   @Override
   public String layoutId() {
      return "custom:" + this.id;
   }

   static {
      ScreenIds.register(CustomScreen.class, "slate:custom", "Custom screen");
   }
}
