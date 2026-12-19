package com.onehumanawa.cfhcore.content.slate.core.neoforge;

import com.onehumanawa.cfhcore.content.slate.core.net.Flow;
import com.onehumanawa.cfhcore.content.slate.core.net.NetContext;
import com.onehumanawa.cfhcore.content.slate.core.net.PayloadHandler;
import com.onehumanawa.cfhcore.content.slate.core.net.SlateNetwork;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class NeoForgeNetwork implements SlateNetwork {
   private static final List<NeoForgeNetwork.Pending<?>> PENDING = new ArrayList<>();
   private static boolean flushed;

   static void flush(RegisterPayloadHandlersEvent event) {
      PayloadRegistrar r = event.registrar("1").optional();
      synchronized (PENDING) {
         for (NeoForgeNetwork.Pending<?> p : PENDING) {
            p.register(r);
         }

         PENDING.clear();
         flushed = true;
      }
   }

   @Override
   public <T extends CustomPacketPayload> void register(
      Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Flow flow, PayloadHandler<T> handler
   ) {
      if (!"slate".equals(type.id().getNamespace())) {
         throw new IllegalArgumentException("Slate payload ids must use the 'slate' namespace: " + type.id());
      } else {
         synchronized (PENDING) {
            if (flushed) {
               throw new IllegalStateException("Payload " + type.id() + " registered after network registration closed; register in SlateModule.init()");
            } else {
               PENDING.add(new NeoForgeNetwork.Pending<>(type, codec, flow, handler));
            }
         }
      }
   }

   @Override
   public void sendToServer(CustomPacketPayload payload) {
      if (Minecraft.getInstance().getConnection() != null && this.serverHasChannel(payload.type())) {
         PacketDistributor.sendToServer(payload, new CustomPacketPayload[0]);
      }
   }

   @Override
   public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
      if (this.canSendToPlayer(player, payload.type())) {
         PacketDistributor.sendToPlayer(player, payload, new CustomPacketPayload[0]);
      }
   }

   @Override
   public boolean canSendToPlayer(ServerPlayer player, Type<?> type) {
      return player.connection != null && NetworkRegistry.hasChannel(player.connection, type.id());
   }

   @Override
   public boolean serverHasChannel(Type<?> type) {
      ClientPacketListener conn = Minecraft.getInstance().getConnection();
      return conn != null && NetworkRegistry.hasChannel(conn, type.id());
   }

   private static record Pending<T extends CustomPacketPayload>(
      Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, Flow flow, PayloadHandler<T> handler
   ) {
      void register(PayloadRegistrar r) {
         switch (this.flow) {
            case C2S:
               r.playToServer(this.type, this.codec, (p, ctx) -> this.handler.handle((T)p, NetContext.server((ServerPlayer)ctx.player())));
               break;
            case S2C:
               r.playToClient(this.type, this.codec, (p, ctx) -> this.handler.handle((T)p, NetContext.client()));
               break;
            case BOTH:
               r.playBidirectional(this.type, this.codec, (p, ctx) -> {
                  if (ctx.flow().isServerbound()) {
                     this.handler.handle((T)p, NetContext.server((ServerPlayer)ctx.player()));
                  } else {
                     this.handler.handle((T)p, NetContext.client());
                  }
               });
         }
      }
   }
}
