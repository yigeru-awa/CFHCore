package com.onehumanawa.cfhcore.content.slate.core.net.blob;

import com.onehumanawa.cfhcore.content.slate.core.event.SlateEvents;
import com.onehumanawa.cfhcore.content.slate.core.net.Flow;
import com.onehumanawa.cfhcore.content.slate.core.net.SlateNetwork;
import com.onehumanawa.cfhcore.content.slate.core.platform.SlatePlatform;

public final class BlobChannel {
   private static boolean registered;

   public static synchronized void register() {
      if (!registered) {
         registered = true;
         SlateNetwork net = SlateNetwork.get();
         net.register(BlobPayloads.Start.TYPE, BlobPayloads.Start.CODEC, Flow.BOTH, (p, ctx) -> {
            if (ctx.isClient()) {
               BlobChannel.ClientSide.start(p);
            } else {
               BlobRelay.onStart(p, ctx.sender());
            }
         });
         net.register(BlobPayloads.Chunk.TYPE, BlobPayloads.Chunk.CODEC, Flow.BOTH, (p, ctx) -> {
            if (ctx.isClient()) {
               BlobChannel.ClientSide.chunk(p);
            } else {
               BlobRelay.onChunk(p, ctx.sender());
            }
         });
         net.register(BlobPayloads.End.TYPE, BlobPayloads.End.CODEC, Flow.BOTH, (p, ctx) -> {
            if (ctx.isClient()) {
               BlobChannel.ClientSide.end(p);
            } else {
               BlobRelay.onEnd(p, ctx.sender());
            }
         });
         SlateEvents.PLAYER_LEFT.register(p -> BlobRelay.onDisconnect(p.getUUID()));
         if (SlatePlatform.get().isClient()) {
            BlobChannel.ClientSide.init();
         }
      }
   }

   private BlobChannel() {
   }

   private static final class ClientSide {
      static void init() {
         SlateEvents.CLIENT_TICK_END.register(() -> {
            BlobSender.tick();
            BlobReceiver.tick();
         });
         SlateEvents.CLIENT_LEFT_SERVER.register(BlobReceiver::clear);
      }

      static void start(BlobPayloads.Start p) {
         BlobReceiver.handleStart(p);
      }

      static void chunk(BlobPayloads.Chunk p) {
         BlobReceiver.handleChunk(p);
      }

      static void end(BlobPayloads.End p) {
         BlobReceiver.handleEnd(p);
      }
   }
}
