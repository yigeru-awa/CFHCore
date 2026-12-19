package com.onehumanawa.cfhcore.content.slate.quests.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.client.gui.components.MultilineTextField;

/** Reflows quest source text without replacing the field or resetting its selection. */
@Mixin(MultilineTextField.class)
public interface MultilineTextFieldAccessor {
	@Mutable
	@Accessor("width")
	void cfhcore$setWidth(int width);

	@Invoker("reflowDisplayLines")
	void cfhcore$reflowDisplayLines();
}
