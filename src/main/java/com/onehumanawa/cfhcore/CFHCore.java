package com.onehumanawa.cfhcore;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.minecraft.resources.ResourceLocation;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

import com.onehumanawa.cfhcore.client.CFHClient;
import com.onehumanawa.cfhcore.content.slate.core.neoforge.SlateNeoForge;
import com.onehumanawa.cfhcore.content.slate.quests.neoforge.SlateQuestsNeoForge;
import com.onehumanawa.cfhcore.content.slate.teams.neoforge.SlateTeamsNeoForge;
import com.onehumanawa.cfhcore.content.ultimine.Ultimine;
import com.onehumanawa.cfhcore.content.worldgen.WorldgenModule;
import com.onehumanawa.cfhcore.net.CFHPayloads;

/** The common entry point owns registration order and the physical client boundary. */
@Mod(CFHCore.MOD_ID)
public final class CFHCore {

	public static final String MOD_ID = "cfhcore";
	public static final Logger LOGGER = LogManager.getLogger("CFHCore");

	public CFHCore(IEventBus modEventBus, ModContainer container) {
		WorldgenModule.register(modEventBus);
		CFHAllContentRegistries.register(modEventBus);
		modEventBus.addListener(CFHPayloads::register);
		new SlateNeoForge(modEventBus, container);
		new SlateTeamsNeoForge(modEventBus, container);
		new SlateQuestsNeoForge(modEventBus, container);
		Ultimine.register(container);
		if (FMLEnvironment.dist == Dist.CLIENT) {
			CFHClient.register(modEventBus);
		}
	}

	public static ResourceLocation location(String name) {
		return name.contains(":") ? ResourceLocation.parse(name) : ResourceLocation.fromNamespaceAndPath(MOD_ID, name);
	}
}
