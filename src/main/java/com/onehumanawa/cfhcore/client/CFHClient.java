package com.onehumanawa.cfhcore.client;

import net.neoforged.bus.api.IEventBus;

import com.onehumanawa.cfhcore.content.ultimine.client.UltimineClient;
import com.onehumanawa.cfhcore.foundation.ctm.CTMClient;

/** Loaded only on the physical client. */
public final class CFHClient {
	private CFHClient() {}

	public static void register(IEventBus bus) {
		UltimineClient.register(bus);
		CTMClient.init(bus);
	}
}
