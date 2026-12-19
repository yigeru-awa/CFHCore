package com.onehumanawa.cfhcore.content.slate.core.net.blob;

import com.onehumanawa.cfhcore.content.slate.core.net.SlateNetwork;
import java.security.SecureRandom;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class BlobSender {
   private static final BlobSender.Link SERVER_LINK = new BlobSender.Link() {
      @Override
      public boolean ready() {
         return Minecraft.getInstance().getConnection() != null && SlateNetwork.get().serverHasChannel(BlobPayloads.Start.TYPE);
      }

      @Override
      public void send(CustomPacketPayload payload) {
         SlateNetwork.get().sendToServer(payload);
      }
   };
   private static final int CHUNKS_PER_TICK = 3;
   private static final SecureRandom RANDOM = new SecureRandom();
   private static final Deque<BlobSender.Pending> QUEUE = new ArrayDeque<>();
   private static volatile BlobSender.Link link = SERVER_LINK;
   private static Consumer<String> onComplete = id -> {
   };
   private static final Map<String, Consumer<String>> COMPLETIONS = new HashMap<>();

   public static void setLink(BlobSender.Link l) {
      link = l == null ? SERVER_LINK : l;
   }

   public static BlobSender.Link serverLink() {
      return SERVER_LINK;
   }

   public static boolean ready() {
      return link.ready();
   }

   public static String newId() {
      return "%08x".formatted(RANDOM.nextInt());
   }

   public static String send(String kind, byte[] bytes, int durationMs, String target, String meta, Consumer<String> whenSent) {
      String id = newId();
      QUEUE.add(
         new BlobSender.Pending(new BlobPayloads.Start(id, kind, bytes.length, durationMs, "", target == null ? "" : target, meta == null ? "" : meta), null)
      );
      int at = 0;

      for (int index = 0; at < bytes.length; index++) {
         int n = Math.min(24000, bytes.length - at);
         byte[] slice = new byte[n];
         System.arraycopy(bytes, at, slice, 0, n);
         QUEUE.add(new BlobSender.Pending(new BlobPayloads.Chunk(id, index, slice), null));
         at += n;
      }

      QUEUE.add(new BlobSender.Pending(new BlobPayloads.End(id), id));
      if (whenSent != null) {
         COMPLETIONS.put(id, whenSent);
      }

      return id;
   }

   public static int queued() {
      return QUEUE.size();
   }

   public static void tick() {
      if (!QUEUE.isEmpty()) {
         if (!link.ready()) {
            QUEUE.clear();
            COMPLETIONS.clear();
         } else {
            for (int i = 0; i < 3 && !QUEUE.isEmpty(); i++) {
               BlobSender.Pending p = QUEUE.poll();
               link.send(p.payload());
               if (p.completeId() != null) {
                  Consumer<String> c = COMPLETIONS.remove(p.completeId());
                  if (c != null) {
                     c.accept(p.completeId());
                  }

                  onComplete.accept(p.completeId());
               }
            }
         }
      }
   }

   private BlobSender() {
   }

   public interface Link {
      boolean ready();

      void send(CustomPacketPayload var1);
   }

   private static record Pending(CustomPacketPayload payload, String completeId) {
   }
}
