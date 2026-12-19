package com.onehumanawa.cfhcore.net;

import java.util.function.Consumer;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import com.onehumanawa.cfhcore.CFHCore;

/** Only the server can issue a paid analysis report. */
public record AnalysisNetwork(Component report) implements CustomPacketPayload {
	private static final Type<AnalysisNetwork> TYPE = new Type<>(CFHCore.location("analysis"));
	private static Consumer<Component> receiver;

	@Override
	public Type<AnalysisNetwork> type() {
		return TYPE;
	}

	public static void register(IEventBus bus) {
		bus.addListener(AnalysisNetwork::payloads);
	}

	private static void payloads(RegisterPayloadHandlersEvent event) {
		event.registrar("1").optional().playToClient(TYPE,
			ComponentSerialization.STREAM_CODEC.map(AnalysisNetwork::new, AnalysisNetwork::report),
			(packet, context) -> {
				if (receiver != null) {
					receiver.accept(packet.report);
				}
			});
	}

	public static void receive(Consumer<Component> handler) {
		receiver = handler;
	}

	public static void show(ServerPlayer player, Component report) {
		if (player.connection.hasChannel(TYPE)) {
			PacketDistributor.sendToPlayer(player, new AnalysisNetwork(report));
		} else {
			player.sendSystemMessage(report);
		}
	}
}
