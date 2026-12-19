package com.onehumanawa.cfhcore.content.slate.teams.mixin.server;

import com.onehumanawa.cfhcore.content.slate.teams.server.protect.LandGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({FlowingFluid.class})
public abstract class FlowingFluidMixin {
   @Inject(
      method = {"canSpreadTo"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void slateTeams$stayOffClaimedLand(
      BlockGetter level,
      BlockPos from,
      BlockState fromState,
      Direction direction,
      BlockPos to,
      BlockState toState,
      FluidState toFluid,
      Fluid fluid,
      CallbackInfoReturnable<Boolean> cir
   ) {
      if (direction.getAxis().isHorizontal() && level instanceof Level l && LandGuard.reachRefused(l, from, to)) {
         cir.setReturnValue(false);
      }
   }
}
