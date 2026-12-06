package com.onehumanawa.cfhcore.content.interfaceui.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.fml.ModList;

import com.onehumanawa.cfhcore.content.interfaceui.client.DSPStyle;
import com.onehumanawa.cfhcore.content.interfaceui.client.OrbitalGeometry;

@Pseudo
@Mixin(targets = "com.simibubi.create.compat.jei.category.MixingCategory", remap = false)
abstract class CreateMixingPreviewMixin {
	@Unique private static Boolean cfhcore$legacyWriterMissing;

	/** In MixingCategory#draw, avoid entering the broken burner renderer (it has already pushed a pose when it fails). */
	@WrapOperation(method = "draw", require = 0, at = @At(value = "INVOKE", target =
		"Lcom/simibubi/create/compat/jei/category/animations/AnimatedBlazeBurner;draw(Lnet/minecraft/client/gui/GuiGraphics;II)V"))
	private void cfhcore$burner(@Coerce Object burner, GuiGraphics graphics, int x, int y, Operation<Void> original) {
		if (!cfhcore$useFlatPreview()) {
			original.call(burner, graphics, x, y);
			return;
		}
		OrbitalGeometry g = new OrbitalGeometry(graphics, 0);
		g.rect(x - 8, y + 2, 16, 9, DSPStyle.INSET);
		g.frame(x - 8, y + 2, 16, 9, DSPStyle.LINE);
		for (int i = -1; i <= 1; i++) {
			g.line(x + i * 4 - 1, y + 8, x + i * 4 + 1, y + 4, 1F, DSPStyle.BAR);
		}
		g.finish();
	}

	/** In the following mixer draw, skip the same partial-model path only for the affected renderer pairing. */
	@WrapOperation(method = "draw", require = 0, at = @At(value = "INVOKE", target =
		"Lcom/simibubi/create/compat/jei/category/animations/AnimatedMixer;draw(Lnet/minecraft/client/gui/GuiGraphics;II)V"))
	private void cfhcore$mixer(@Coerce Object mixer, GuiGraphics graphics, int x, int y, Operation<Void> original) {
		if (!cfhcore$useFlatPreview()) {
			original.call(mixer, graphics, x, y);
			return;
		}
		OrbitalGeometry g = new OrbitalGeometry(graphics, 0);
		g.rect(x - 7, y - 8, 14, 6, DSPStyle.CONTROL);
		g.frame(x - 7, y - 8, 14, 6, DSPStyle.LINE);
		g.rect(x - .65F, y - 2, 1.3F, 11, DSPStyle.SIGNAL_SOFT);
		g.line(x - 4, y + 6, x + 4, y + 9, 1.1F, DSPStyle.SIGNAL);
		g.line(x - 11, y + 10, x - 7, y + 16, 1.2F, DSPStyle.LINE);
		g.line(x + 11, y + 10, x + 7, y + 16, 1.2F, DSPStyle.LINE);
		g.rect(x - 7, y + 16, 14, 1.2F, DSPStyle.LINE);
		g.finish();
	}

	@Unique
	private static boolean cfhcore$useFlatPreview() {
		if (cfhcore$legacyWriterMissing == null) {
			boolean missing = false;
			if (ModList.get().isLoaded("createbetterfps") && ModList.get().isLoaded("sodium")) {
				try {
					Class<?> writer = Class.forName("net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter", false,
						CreateMixingPreviewMixin.class.getClassLoader());
					missing = writer.getMethod("push", MemoryStack.class, long.class, int.class, VertexFormat.class)
						.getReturnType() != void.class;
				} catch (ReflectiveOperationException | LinkageError unavailable) {
					missing = true;
				}
			}
			cfhcore$legacyWriterMissing = missing;
		}
		return cfhcore$legacyWriterMissing;
	}
}
