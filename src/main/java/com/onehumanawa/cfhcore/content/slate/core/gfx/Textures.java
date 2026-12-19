package com.onehumanawa.cfhcore.content.slate.core.gfx;

import com.mojang.blaze3d.platform.NativeImage;
import com.onehumanawa.cfhcore.content.slate.core.Slate;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

public final class Textures {
   private static final Map<String, Textures.Loaded> CACHE = new ConcurrentHashMap<>();
   private static final Map<String, CompletableFuture<Textures.Loaded>> PENDING = new ConcurrentHashMap<>();
   private static final ExecutorService POOL = Executors.newFixedThreadPool(2, r -> {
      Thread t = new Thread(r, "slate-textures");
      t.setDaemon(true);
      return t;
   });
   private static int counter;

   public static Optional<Textures.Loaded> cached(Path file) {
      return Optional.ofNullable(CACHE.get(file.toAbsolutePath().toString()));
   }

   public static void load(Path file, Consumer<Textures.Loaded> onReady) {
      String key = file.toAbsolutePath().toString();
      Textures.Loaded c = CACHE.get(key);
      if (c != null) {
         onReady.accept(c);
      } else {
         PENDING.computeIfAbsent(key, k -> CompletableFuture.<NativeImage>supplyAsync(() -> {
               try {
                  NativeImage var2x;
                  try (InputStream in = Files.newInputStream(file)) {
                     var2x = NativeImage.read(in);
                  }

                  return var2x;
               } catch (Exception var6) {
                  Slate.LOGGER.warn("[Slate] cannot read image {}: {}", file, var6.toString());
                  return null;
               }
            }, POOL).thenApplyAsync(img -> {
               PENDING.remove(k);
               if (img == null) {
                  return null;
               } else {
                  Textures.Loaded l = register(img, "file");
                  CACHE.put(k, l);
                  return l;
               }
            }, Minecraft.getInstance())).thenAccept(l -> {
            if (l != null) {
               onReady.accept(l);
            }
         });
      }
   }

   public static void loadThumbnail(Path file, int maxSize, Consumer<Textures.Loaded> onReady) {
      String key = file.toAbsolutePath() + "@" + maxSize;
      Textures.Loaded c = CACHE.get(key);
      if (c != null) {
         onReady.accept(c);
      } else {
         PENDING.computeIfAbsent(key, k -> CompletableFuture.<NativeImage>supplyAsync(() -> {
               try {
                  NativeImage var17;
                  try (InputStream in = Files.newInputStream(file)) {
                     NativeImage full = NativeImage.read(in);

                     try {
                        int w = full.getWidth();
                        int h = full.getHeight();
                        float s = Math.min(1.0F, (float)maxSize / (float)Math.max(w, h));
                        int tw = Math.max(1, Math.round((float)w * s));
                        int th = Math.max(1, Math.round((float)h * s));
                        NativeImage small = new NativeImage(tw, th, false);

                        for (int y = 0; y < th; y++) {
                           for (int x = 0; x < tw; x++) {
                              small.setPixelRGBA(x, y, full.getPixelRGBA(Math.min(w - 1, (int)((float)x / s)), Math.min(h - 1, (int)((float)y / s))));
                           }
                        }

                        var17 = small;
                     } catch (Throwable var14) {
                        if (full != null) {
                           try {
                              full.close();
                           } catch (Throwable var13) {
                              var14.addSuppressed(var13);
                           }
                        }

                        throw var14;
                     }

                     if (full != null) {
                        full.close();
                     }
                  }

                  return var17;
               } catch (Exception var16) {
                  Slate.LOGGER.warn("[Slate] cannot thumbnail {}: {}", file, var16.toString());
                  return null;
               }
            }, POOL).thenApplyAsync(img -> {
               PENDING.remove(k);
               if (img == null) {
                  return null;
               } else {
                  Textures.Loaded l = register(img, "thumb");
                  CACHE.put(k, l);
                  return l;
               }
            }, Minecraft.getInstance())).thenAccept(l -> {
            if (l != null) {
               onReady.accept(l);
            }
         });
      }
   }

   public static Optional<Textures.Loaded> fromBytes(byte[] bytes, String cacheKey) {
      if (cacheKey != null) {
         Textures.Loaded c = CACHE.get(cacheKey);
         if (c != null) {
            return Optional.of(c);
         }
      }

      try {
         Optional var5;
         try (InputStream in = new ByteArrayInputStream(bytes)) {
            NativeImage img = NativeImage.read(in);
            Textures.Loaded l = register(img, "bytes");
            if (cacheKey != null) {
               CACHE.put(cacheKey, l);
            }

            var5 = Optional.of(l);
         }

         return var5;
      } catch (Exception var8) {
         return Optional.empty();
      }
   }

   public static Textures.Loaded register(NativeImage img, String prefix) {
      ResourceLocation id = Slate.id("dyn/" + prefix + "/" + counter++);
      Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(img));
      return new Textures.Loaded(id, img.getWidth(), img.getHeight());
   }

   public static void release(Textures.Loaded loaded) {
      if (loaded != null) {
         Minecraft.getInstance().getTextureManager().release(loaded.id());
         CACHE.values().removeIf(l -> l.id().equals(loaded.id()));
      }
   }

   public static void invalidate(Path file) {
      String key = file.toAbsolutePath().toString();
      CACHE.keySet().removeIf(k -> k.equals(key) || k.startsWith(key + "@"));
   }

   private Textures() {
   }

   public static record Loaded(ResourceLocation id, int width, int height) {
   }
}
