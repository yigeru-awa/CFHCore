package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalStyle;

@Pseudo
@Mixin(targets = "net.createmod.ponder.foundation.ui.PonderButton", remap = false)
abstract class PonderButtonMixin {
	/** In PonderButton's static initializer, replace the verified ARGB stops without changing its fade or flashing. */
	@ModifyConstant(method = "<clinit>", constant = {@Constant(intValue = 0x60C0C0FF), @Constant(intValue = 0x30C0C0FF),
		@Constant(intValue = 0xF0C0C0FF), @Constant(intValue = 0xA0C0C0FF), @Constant(intValue = 0xDDFFFFFF),
		@Constant(intValue = 0x80909090), @Constant(intValue = 0x20909090)}, require = 0)
	private static int cfhcore$buttonBorder(int original) {
		int color = switch (original) {
			case 0x60C0C0FF -> OrbitalStyle.SIGNAL_SOFT;
			case 0x30C0C0FF, 0x80909090, 0x20909090 -> OrbitalStyle.LINE;
			case 0xF0C0C0FF, 0xA0C0C0FF -> OrbitalStyle.SIGNAL;
			case 0xDDFFFFFF -> OrbitalStyle.AMBER;
			default -> original;
		};
		return (original & 0xFF000000) | (color & 0x00FFFFFF);
	}
}
