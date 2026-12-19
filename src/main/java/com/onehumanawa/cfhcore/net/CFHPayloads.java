package com.onehumanawa.cfhcore.net;

import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import com.onehumanawa.cfhcore.content.ultimine.Ultimine;

/** CFHCore play channels share a protocol version. Each feature also works without its channel. */
public final class CFHPayloads {
	private CFHPayloads() {}

	public static void register(RegisterPayloadHandlersEvent event) {
		var registrar = event.registrar("1").optional();
		registrar.playToClient(AnalysisReportPayload.TYPE,
			ComponentSerialization.STREAM_CODEC.map(AnalysisReportPayload::new, AnalysisReportPayload::report),
			(packet, context) -> packet.display());
		registrar.playToServer(UltimineInput.TYPE, ByteBufCodecs.VAR_INT.map(UltimineInput::new, UltimineInput::mode),
			(input, context) -> {
				if (context.player() instanceof ServerPlayer player) {
					Ultimine.input(player, input.mode());
				}
			});
	}
}
