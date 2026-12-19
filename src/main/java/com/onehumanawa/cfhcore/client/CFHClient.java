package com.onehumanawa.cfhcore.client;

import net.minecraft.client.renderer.item.ItemProperties;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import com.onehumanawa.cfhcore.CFHAllContentRegistries;
import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.content.precision.ReferenceDisk;
import com.onehumanawa.cfhcore.content.precision.client.AnalysisScreen;
import com.onehumanawa.cfhcore.content.ultimine.client.UltimineClient;
import com.onehumanawa.cfhcore.foundation.ctm.CTMClient;
import com.onehumanawa.cfhcore.net.AnalysisNetwork;

import com.simibubi.create.content.kinetics.base.ShaftRenderer;

/** Loaded only on the physical client. */
public final class CFHClient {
	private CFHClient() {}

	public static void register(IEventBus bus) {
		AnalysisNetwork.receive(AnalysisScreen::open);
		bus.addListener(CFHClient::renderers);
		bus.addListener(CFHClient::diskModels);
		UltimineClient.register(bus);
		CTMClient.init(bus);
	}

	private static void diskModels(FMLClientSetupEvent event) {
		event.enqueueWork(() -> ItemProperties.register(CFHAllContentRegistries.REFERENCE_DISK.get(),
			CFHCore.location("reference_metal"), (stack, level, entity, seed) -> ReferenceDisk.metal(stack).ordinal()));
	}

	private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerBlockEntityRenderer(CFHAllContentRegistries.OPTICAL_HEAD.get(), ShaftRenderer::new);
	}
}
