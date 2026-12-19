package com.onehumanawa.cfhcore.content.slate.core.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({AbstractContainerScreen.class})
public interface ContainerScreenAccessor {
   @Accessor("imageWidth")
   int slate$imageWidth();

   @Accessor("imageHeight")
   int slate$imageHeight();

   @Accessor("leftPos")
   int slate$leftPos();

   @Accessor("topPos")
   int slate$topPos();

   @Accessor("skipNextRelease")
   void slate$skipNextRelease(boolean var1);
}
