package com.onehumanawa.cfhcore.client;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.world.item.Item;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import com.onehumanawa.cfhcore.CFHAllContentRegistries;
import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.content.precision.ReferenceDisk;
import com.onehumanawa.cfhcore.content.precision.client.AnalysisScreen;
import com.onehumanawa.cfhcore.content.precision.client.OpticalHeadRenderer;
import com.onehumanawa.cfhcore.content.ultimine.client.UltimineClient;
import com.onehumanawa.cfhcore.foundation.ctm.CTMClient;
import com.onehumanawa.cfhcore.net.AnalysisReportPayload;

import com.simibubi.create.content.kinetics.base.ShaftVisual;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.createmod.catnip.lang.FontHelper;

/** Loaded only on the physical client. */
public final class CFHClient {
	private CFHClient() {}

	public static void register(IEventBus bus) {
		AnalysisReportPayload.receive(AnalysisScreen::open);
		OpticalHeadRenderer.register(bus);
		bus.addListener(CFHClient::setup);
		UltimineClient.register(bus);
		CTMClient.init(bus);
	}

	private static void setup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> {
			// Flywheel owns the shaft. The renderer still draws the telescoping optics and beams.
			SimpleBlockEntityVisualizer.builder(CFHAllContentRegistries.OPTICAL_HEAD.get())
				.factory(ShaftVisual::new)
				.neverSkipVanillaRender()
				.apply();
			ItemProperties.register(CFHAllContentRegistries.REFERENCE_DISK.get(), CFHCore.location("reference_metal"),
				(stack, level, entity, seed) -> ReferenceDisk.metal(stack).ordinal());
			CFHAllContentRegistries.forEachItem(CFHClient::registerTooltip);
		});
	}

	private static void registerTooltip(Item item) {
		TooltipModifier.REGISTRY.register(item, new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
			.andThen(TooltipModifier.mapNull(KineticStats.create(item))));
	}
}
