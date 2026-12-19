package com.onehumanawa.cfhcore.content.slate.core.screen.reskin;

import com.mojang.blaze3d.platform.NativeImage;
import com.onehumanawa.cfhcore.content.slate.core.stage.StageResources;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

public final class IconCell {
   private static final Map<String, IconCell.Middle> MIDDLES = new HashMap<>();
   private static int generation = -1;

   public static void blitCentered(GuiGraphics g, ResourceLocation texture, float centerX, float centerY, int u, int v, int width, int height) {
      IconCell.Middle m = middle(texture, u, v, width, height);
      float scale = (float)Minecraft.getInstance().getWindow().getGuiScale();
      float x = (float)Math.round((centerX - m.x()) * scale) / scale;
      float y = (float)Math.round((centerY - m.y()) * scale) / scale;
      g.pose().pushPose();
      g.pose().translate(x, y, 0.0F);
      g.blit(texture, 0, 0, u, v, width, height);
      g.pose().popPose();
   }

   private static IconCell.Middle middle(ResourceLocation texture, int u, int v, int width, int height) {
      StageResources.ensureRegistered();
      if (generation != StageResources.generation()) {
         MIDDLES.clear();
         generation = StageResources.generation();
      }

      return MIDDLES.computeIfAbsent(texture + "/" + u + "/" + v + "/" + width + "/" + height, k -> find(texture, u, v, width, height));
   }

   private static IconCell.Middle find(ResourceLocation texture, int u, int v, int width, int height) {
      IconCell.Middle cell = new IconCell.Middle((float)width / 2.0F, (float)height / 2.0F);

      try {
         Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(texture);
         if (resource.isEmpty()) {
            return cell;
         } else {
            IconCell.Middle var17;
            try (InputStream in = resource.get().open()) {
               NativeImage image = NativeImage.read(in);

               label118: {
                  IconCell.Middle var11;
                  try {
                     if (u < 0 || v < 0 || u + width > image.getWidth() || v + height > image.getHeight()) {
                        var17 = cell;
                        break label118;
                     }

                     int[] light = bounds(image, u, v, width, height, true);
                     int[] box = light != null ? light : bounds(image, u, v, width, height, false);
                     var11 = box == null ? cell : new IconCell.Middle((float)(box[0] + box[2] + 1) / 2.0F, (float)(box[1] + box[3] + 1) / 2.0F);
                  } catch (Throwable var14) {
                     if (image != null) {
                        try {
                           image.close();
                        } catch (Throwable var13) {
                           var14.addSuppressed(var13);
                        }
                     }

                     throw var14;
                  }

                  if (image != null) {
                     image.close();
                  }

                  return var11;
               }

               if (image != null) {
                  image.close();
               }
            }

            return var17;
         }
      } catch (Exception var16) {
         return cell;
      }
   }

   private static int[] bounds(NativeImage image, int u, int v, int width, int height, boolean lightOnly) {
      int minX = width;
      int minY = height;
      int maxX = -1;
      int maxY = -1;

      for (int y = 0; y < height; y++) {
         for (int x = 0; x < width; x++) {
            int abgr = image.getPixelRGBA(u + x, v + y);
            if (abgr >>> 24 > 40 && (!lightOnly || Math.max(abgr & 0xFF, Math.max(abgr >> 8 & 0xFF, abgr >> 16 & 0xFF)) >= 128)) {
               minX = Math.min(minX, x);
               maxX = Math.max(maxX, x);
               minY = Math.min(minY, y);
               maxY = Math.max(maxY, y);
            }
         }
      }

      return maxX < 0 ? null : new int[]{minX, minY, maxX, maxY};
   }

   private IconCell() {
   }

   private static record Middle(float x, float y) {
   }
}
