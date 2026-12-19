package com.onehumanawa.cfhcore.content.slate.core.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({Camera.class})
public interface CameraAccessor {
   @Accessor("initialized")
   void slate$setInitialized(boolean var1);

   @Accessor("level")
   void slate$setLevel(BlockGetter var1);

   @Accessor("entity")
   void slate$setEntity(Entity var1);

   @Accessor("partialTickTime")
   void slate$setPartialTickTime(float var1);

   @Invoker("setRotation")
   void slate$setRotation(float var1, float var2);

   @Invoker("setPosition")
   void slate$setPosition(Vec3 var1);
}
