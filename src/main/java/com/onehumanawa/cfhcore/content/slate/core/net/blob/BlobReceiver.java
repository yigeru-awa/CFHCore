package com.onehumanawa.cfhcore.content.slate.core.net.blob;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class BlobReceiver {
   private static final Map<String, BlobReceiver.Pending> PENDING = new HashMap<>();
   private static final List<Consumer<BlobPayloads.Start>> START_LISTENERS = new ArrayList<>();
   private static final List<Consumer<BlobReceiver.Received>> DONE_LISTENERS = new ArrayList<>();
   private static final List<BlobReceiver.ProgressListener> PROGRESS_LISTENERS = new ArrayList<>();
   public static volatile int maxIncomingBytes = 8388608;

   public static void onStart(Consumer<BlobPayloads.Start> l) {
      START_LISTENERS.add(l);
   }

   public static void onComplete(Consumer<BlobReceiver.Received> l) {
      DONE_LISTENERS.add(l);
   }

   public static void onProgress(BlobReceiver.ProgressListener l) {
      PROGRESS_LISTENERS.add(l);
   }

   public static boolean isPending(String id) {
      return PENDING.containsKey(id);
   }

   public static void handleStart(BlobPayloads.Start start) {
      if (BlobPayloads.validId(start.id()) && start.totalBytes() > 0 && start.totalBytes() <= maxIncomingBytes) {
         PENDING.put(start.id(), new BlobReceiver.Pending(start));

         for (Consumer<BlobPayloads.Start> l : START_LISTENERS) {
            try {
               l.accept(start);
            } catch (Exception var4) {
               Slate.LOGGER.error("[Slate] blob start listener threw", var4);
            }
         }
      }
   }

   public static void handleChunk(BlobPayloads.Chunk chunk) {
      BlobReceiver.Pending p = PENDING.get(chunk.id());
      if (p != null) {
         if (chunk.index() == p.nextIndex && p.filled + chunk.data().length <= p.buffer.length) {
            System.arraycopy(chunk.data(), 0, p.buffer, p.filled, chunk.data().length);
            p.filled = p.filled + chunk.data().length;
            p.nextIndex++;
            p.lastMs = System.currentTimeMillis();

            for (BlobReceiver.ProgressListener l : PROGRESS_LISTENERS) {
               l.progress(chunk.id(), p.filled, p.buffer.length);
            }
         } else {
            PENDING.remove(chunk.id());
         }
      }
   }

   public static void handleEnd(BlobPayloads.End end) {
      BlobReceiver.Pending p = PENDING.remove(end.id());
      if (p != null && p.filled == p.buffer.length) {
         BlobReceiver.Received r = new BlobReceiver.Received(p.start, p.buffer);

         for (Consumer<BlobReceiver.Received> l : DONE_LISTENERS) {
            try {
               l.accept(r);
            } catch (Exception var6) {
               Slate.LOGGER.error("[Slate] blob listener threw", var6);
            }
         }
      }
   }

   public static void tick() {
      if (!PENDING.isEmpty()) {
         long now = System.currentTimeMillis();
         PENDING.values().removeIf(p -> now - p.lastMs > 30000L);
      }
   }

   public static void clear() {
      PENDING.clear();
   }

   private BlobReceiver() {
   }

   private static final class Pending {
      final BlobPayloads.Start start;
      final byte[] buffer;
      int filled;
      int nextIndex;
      long lastMs = System.currentTimeMillis();

      Pending(BlobPayloads.Start start) {
         this.start = start;
         this.buffer = new byte[start.totalBytes()];
      }
   }

   @FunctionalInterface
   public interface ProgressListener {
      void progress(String var1, int var2, int var3);
   }

   public static record Received(BlobPayloads.Start start, byte[] bytes) {
      public String id() {
         return this.start.id();
      }

      public String kind() {
         return this.start.kind();
      }
   }
}
