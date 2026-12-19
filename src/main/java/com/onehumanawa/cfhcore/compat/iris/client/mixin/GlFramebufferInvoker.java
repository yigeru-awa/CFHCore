package com.onehumanawa.cfhcore.compat.iris.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

import com.onehumanawa.cfhcore.compat.iris.client.IrisHistory;

/** Use Iris's attachment API so its cache and the GL framebuffer stay in sync. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.gl.framebuffer.GlFramebuffer", remap = false)
public interface GlFramebufferInvoker extends IrisHistory.Framebuffer {
	@Override
	@Invoker("addColorAttachment")
	void cfhcore$attach(int slot, int texture);
}
