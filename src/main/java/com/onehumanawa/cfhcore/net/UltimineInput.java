package com.onehumanawa.cfhcore.net;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import com.onehumanawa.cfhcore.CFHCore;

/** Only the held mode crosses the wire. The server derives all positions from the player's action. */
public record UltimineInput(int mode) implements CustomPacketPayload {
	public static final Type<UltimineInput> TYPE = new Type<>(CFHCore.location("ultimine"));

	@Override
	public Type<UltimineInput> type() {
		return TYPE;
	}
}
