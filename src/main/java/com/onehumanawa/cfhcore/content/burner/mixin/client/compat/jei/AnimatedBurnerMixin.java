package com.onehumanawa.cfhcore.content.burner.mixin.client.compat.jei;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.math.Axis;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import com.onehumanawa.cfhcore.CFHAllBlocks;
import com.onehumanawa.cfhcore.content.burner.BurnerBlock;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;

@Pseudo
@Mixin(targets = "com.simibubi.create.compat.jei.category.animations.AnimatedBlazeBurner", remap = false)
abstract class AnimatedBurnerMixin {
	@Shadow private HeatLevel heatLevel;

	/** Replace AnimatedBlazeBurner.draw at HEAD. Keep the category's offsets and native AnimatedKinetics projection. */
	@Inject(method = "draw(Lnet/minecraft/client/gui/GuiGraphics;II)V", at = @At("HEAD"), cancellable = true)
	private void cfhcore$drawBurner(GuiGraphics graphics, int x, int y, CallbackInfo ci) {
		var pose = graphics.pose();
		pose.pushPose();
		try {
			pose.translate(x, y, 200);
			pose.mulPose(Axis.XP.rotationDegrees(-15.5F));
			pose.mulPose(Axis.YP.rotationDegrees(22.5F));
			var burner = CFHAllBlocks.BURNER.getDefaultState()
				.setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X)
				.setValue(BurnerBlock.HEAT_LEVEL, heatLevel == null ? HeatLevel.KINDLED : heatLevel);
			var shaft = AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
			AnimatedKinetics.defaultBlockElement(burner).atLocal(0, 1.65, 0).scale(23).render(graphics);
			AnimatedKinetics.defaultBlockElement(shaft).atLocal(0, 1.65, 0)
				.rotateBlock(AnimatedKinetics.getCurrentAngle(), 0, 0).scale(23).render(graphics);
		} finally {
			pose.popPose();
		}
		ci.cancel();
	}
}
