package com.onehumanawa.cfhcore.net;

import java.util.function.Consumer;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

import net.neoforged.neoforge.network.PacketDistributor;

import com.onehumanawa.cfhcore.CFHCore;

/** Only the server can issue a paid analysis report. */
public record AnalysisReportPayload(Component report) implements CustomPacketPayload {
	static final Type<AnalysisReportPayload> TYPE = new Type<>(CFHCore.location("analysis"));
	private static Consumer<Component> receiver;

	@Override
	public Type<AnalysisReportPayload> type() {
		return TYPE;
	}

	void display() {
		if (receiver != null) {
			receiver.accept(report);
		}
	}

	public static void receive(Consumer<Component> handler) {
		receiver = handler;
	}

	public static void show(ServerPlayer player, Component report) {
		if (player.connection.hasChannel(TYPE)) {
			PacketDistributor.sendToPlayer(player, new AnalysisReportPayload(report));
		} else {
			player.sendSystemMessage(report);
		}
	}
}
