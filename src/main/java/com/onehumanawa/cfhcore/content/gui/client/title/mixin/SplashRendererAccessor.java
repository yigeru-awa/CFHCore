package com.onehumanawa.cfhcore.content.gui.client.title.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.gui.components.SplashRenderer;

@Mixin(SplashRenderer.class)
public interface SplashRendererAccessor {
	@Accessor("splash")
	String cfhcore$getSplash();
}
