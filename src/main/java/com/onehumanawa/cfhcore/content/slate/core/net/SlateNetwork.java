package com.onehumanawa.cfhcore.content.slate.core.net;

import com.onehumanawa.cfhcore.content.slate.core.platform.Services;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;

public interface SlateNetwork {
   static SlateNetwork get() {
      return Services.load(SlateNetwork.class);
   }

   <T extends CustomPacketPayload> void register(Type<T> var1, StreamCodec<? super RegistryFriendlyByteBuf, T> var2, Flow var3, PayloadHandler<T> var4);

   void sendToServer(CustomPacketPayload var1);

   void sendToPlayer(ServerPlayer var1, CustomPacketPayload var2);

   boolean canSendToPlayer(ServerPlayer var1, Type<?> var2);

   boolean serverHasChannel(Type<?> var1);
}
