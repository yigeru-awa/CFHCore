package com.onehumanawa.cfhcore.client;

import net.minecraft.world.item.Item;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import com.onehumanawa.cfhcore.CFHAllContentRegistries;
import com.onehumanawa.cfhcore.content.precision.client.PrecisionClient;
import com.onehumanawa.cfhcore.content.ultimine.client.UltimineClient;
import com.onehumanawa.cfhcore.foundation.ctm.CTMClient;

import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import net.createmod.catnip.lang.FontHelper;

/** Loaded only on the physical client. */
public final class CFHClient {
	private CFHClient() {}

	public static void register(IEventBus bus) {
		PrecisionClient.register(bus);
		bus.addListener(CFHClient::setup);
		UltimineClient.register(bus);
		CTMClient.init(bus);
	}

	private static void setup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> CFHAllContentRegistries.forEachItem(CFHClient::registerTooltip));
	}

	private static void registerTooltip(Item item) {
		TooltipModifier.REGISTRY.register(item, new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
			.andThen(TooltipModifier.mapNull(KineticStats.create(item))));
	}
}
