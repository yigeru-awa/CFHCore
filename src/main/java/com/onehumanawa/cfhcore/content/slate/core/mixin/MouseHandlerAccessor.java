package com.onehumanawa.cfhcore.content.slate.core.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({MouseHandler.class})
public interface MouseHandlerAccessor {
   @Accessor("xpos")
   void slate$setXpos(double var1);

   @Accessor("ypos")
   void slate$setYpos(double var1);

   @Invoker("onPress")
   void slate$onPress(long var1, int var3, int var4, int var5);
}
