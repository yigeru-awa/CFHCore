package com.onehumanawa.cfhcore.compat.emi.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.client.gui.GuiGraphics;

/** Keep the optional EMI drawing context out of CFHCore's type signatures. */
@Pseudo
@Mixin(targets = "dev.emi.emi.runtime.EmiDrawContext", remap = false)
public interface EmiGuiContextAccessor {
	@Invoker("raw")
	GuiGraphics cfhcore$raw();
}
