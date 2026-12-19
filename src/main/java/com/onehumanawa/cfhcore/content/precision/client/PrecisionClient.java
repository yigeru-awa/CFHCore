package com.onehumanawa.cfhcore.content.precision.client;

import net.minecraft.client.renderer.item.ItemProperties;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import com.onehumanawa.cfhcore.CFHAllContentRegistries;
import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.content.precision.analysis.ReferenceDisk;
import com.onehumanawa.cfhcore.net.AnalysisReportPayload;

import com.simibubi.create.content.kinetics.base.ShaftVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;

/** Load the optical partials before model baking and install item predicates on the render thread. */
public final class PrecisionClient {
	private PrecisionClient() {}

	public static void register(IEventBus bus) {
		AnalysisReportPayload.receive(AnalysisScreen::open);
		OpticalHeadRenderer.register(bus);
		bus.addListener(PrecisionClient::setup);
	}

	private static void setup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> {
			// Flywheel owns the shaft. The renderer still draws the telescoping optics and beams.
			SimpleBlockEntityVisualizer.builder(CFHAllContentRegistries.OPTICAL_HEAD.get())
				.factory(ShaftVisual::new)
				.neverSkipVanillaRender()
				.apply();
			ItemProperties.register(CFHAllContentRegistries.REFERENCE_DISK.get(), CFHCore.location("reference_metal"),
				(stack, level, entity, seed) -> ReferenceDisk.metal(stack).modelIndex());
		});
	}
}
