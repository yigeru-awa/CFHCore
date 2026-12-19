package com.onehumanawa.cfhcore.net;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import com.onehumanawa.cfhcore.CFHCore;
import com.onehumanawa.cfhcore.content.ultimine.Ultimine;

/** Only the held mode crosses the wire. The server derives all positions from a real block break. */
public final class UltimineNetwork {
	public static final CustomPacketPayload.Type<Input> INPUT = new CustomPacketPayload.Type<>(CFHCore.location("ultimine"));

	private UltimineNetwork() {}

	public record Input(int mode) implements CustomPacketPayload {
		@Override
		public Type<Input> type() {
			return INPUT;
		}
	}

	public static void register(IEventBus bus) {
		bus.addListener(UltimineNetwork::payloads);
	}

	private static void payloads(RegisterPayloadHandlersEvent event) {
		event.registrar("1").optional().playToServer(INPUT, StreamCodec.composite(ByteBufCodecs.VAR_INT,
			Input::mode, Input::new), (input, context) -> {
				if (context.player() instanceof ServerPlayer player) {
					Ultimine.input(player, input.mode());
				}
			});
	}
}
