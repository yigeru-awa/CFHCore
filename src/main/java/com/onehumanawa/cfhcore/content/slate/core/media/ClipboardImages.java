package com.onehumanawa.cfhcore.content.slate.core.media;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.function.Consumer;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

public final class ClipboardImages {
   private static final int MAX_DIM = 3072;
   private static final float[] JPEG_QUALITIES = new float[]{0.92F, 0.85F, 0.78F, 0.7F};

   public static boolean hasImage() {
      try {
         return Toolkit.getDefaultToolkit().getSystemClipboard().isDataFlavorAvailable(DataFlavor.imageFlavor);
      } catch (Throwable var1) {
         return false;
      }
   }

   @Nullable
   public static byte[] readImage(int maxBytes) {
      try {
         return Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.imageFlavor) instanceof Image awt
            ? encodeWithin(toBuffered(awt), maxBytes)
            : null;
      } catch (Throwable var3) {
         Slate.LOGGER.debug("[Slate] clipboard image read failed: {}", var3.toString());
         return null;
      }
   }

   public static boolean tryPaste(int maxBytes, Consumer<byte[]> onImage, @Nullable Runnable onFail) {
      if (!hasImage()) {
         return false;
      } else {
         Thread worker = new Thread(() -> {
            byte[] bytes = readImage(maxBytes);
            Minecraft.getInstance().execute(() -> {
               if (bytes != null) {
                  onImage.accept(bytes);
               } else if (onFail != null) {
                  onFail.run();
               }
            });
         }, "slate-paste");
         worker.setDaemon(true);
         worker.start();
         return true;
      }
   }

   @Nullable
   public static byte[] shrinkToFit(byte[] raw, int maxBytes) {
      try {
         if (raw.length > maxBytes || !isImage(raw) && !isGif(raw)) {
            if (isGif(raw)) {
               return null;
            } else {
               BufferedImage img = ImageIO.read(new ByteArrayInputStream(raw));
               return img == null ? null : encodeWithin(img, maxBytes);
            }
         } else {
            return raw;
         }
      } catch (Exception var3) {
         return null;
      }
   }

   public static boolean isImage(byte[] b) {
      if (b != null && b.length >= 4) {
         boolean png = (b[0] & 255) == 137 && b[1] == 80 && b[2] == 78 && b[3] == 71;
         boolean jpg = (b[0] & 255) == 255 && (b[1] & 255) == 216;
         return png || jpg;
      } else {
         return false;
      }
   }

   public static boolean isGif(byte[] b) {
      return b != null && b.length > 3 && b[0] == 71 && b[1] == 73 && b[2] == 70;
   }

   public static String extensionFor(byte[] b) {
      if (isGif(b)) {
         return "gif";
      } else if (b != null && b.length >= 4 && (b[0] & 255) == 137) {
         return "png";
      } else {
         return isImage(b) ? "jpg" : "bin";
      }
   }

   @Nullable
   public static byte[] encodeWithin(BufferedImage source, int maxBytes) throws IOException {
      boolean hasAlpha = source.getColorModel().hasAlpha();
      float factor = Math.min(1.0F, Math.min(3072.0F / (float)source.getWidth(), 3072.0F / (float)source.getHeight()));

      for (int attempt = 0; attempt < 8; attempt++) {
         BufferedImage img = factor >= 1.0F ? source : scaled(source, factor);
         byte[] best;
         if (hasAlpha) {
            best = encodePng(img);
         } else {
            best = null;

            for (float q : JPEG_QUALITIES) {
               best = encodeJpeg(img, q);
               if (best.length <= maxBytes) {
                  break;
               }
            }
         }

         if (best != null && best.length <= maxBytes) {
            return best;
         }

         if (img.getWidth() <= 96 || img.getHeight() <= 96) {
            return null;
         }

         double overshoot = best == null ? 2.0 : (double)best.length / (double)maxBytes;
         factor *= (float)(Math.sqrt(1.0 / overshoot) * 0.95);
      }

      return null;
   }

   private static byte[] encodeJpeg(BufferedImage img, float quality) throws IOException {
      BufferedImage rgb;
      if (img.getType() == 1) {
         rgb = img;
      } else {
         rgb = new BufferedImage(img.getWidth(), img.getHeight(), 1);
         Graphics2D g = rgb.createGraphics();
         g.drawImage(img, 0, 0, null);
         g.dispose();
      }

      ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
      ImageWriteParam param = writer.getDefaultWriteParam();
      param.setCompressionMode(2);
      param.setCompressionQuality(quality);
      ByteArrayOutputStream out = new ByteArrayOutputStream(262144);

      try (ImageOutputStream ios = ImageIO.createImageOutputStream(out)) {
         writer.setOutput(ios);
         writer.write(null, new IIOImage(rgb, null, null), param);
      } finally {
         writer.dispose();
      }

      return out.toByteArray();
   }

   private static BufferedImage toBuffered(Image awt) {
      if (awt instanceof BufferedImage) {
         return (BufferedImage)awt;
      } else {
         BufferedImage out = new BufferedImage(awt.getWidth(null), awt.getHeight(null), 2);
         Graphics2D g = out.createGraphics();
         g.drawImage(awt, 0, 0, null);
         g.dispose();
         return out;
      }
   }

   private static BufferedImage scaled(BufferedImage in, float factor) {
      int w = Math.max(1, Math.round((float)in.getWidth() * factor));
      int h = Math.max(1, Math.round((float)in.getHeight() * factor));
      BufferedImage out = new BufferedImage(w, h, 2);
      Graphics2D g = out.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.drawImage(in, 0, 0, w, h, null);
      g.dispose();
      return out;
   }

   private static byte[] encodePng(BufferedImage img) throws IOException {
      ByteArrayOutputStream out = new ByteArrayOutputStream(262144);
      ImageIO.write(img, "png", out);
      return out.toByteArray();
   }

   public static void copy(Path file, Consumer<Boolean> onResult) {
      Thread worker = new Thread(() -> {
         boolean ok = false;

         try {
            if (!GraphicsEnvironment.isHeadless()) {
               BufferedImage read = ImageIO.read(file.toFile());
               if (read != null) {
                  BufferedImage rgb = new BufferedImage(read.getWidth(), read.getHeight(), 1);
                  Graphics2D g2 = rgb.createGraphics();
                  g2.drawImage(read, 0, 0, null);
                  g2.dispose();
                  Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new ClipboardImages.ImageTransferable(rgb), null);
                  ok = true;
               }
            }
         } catch (Throwable var6) {
            Slate.LOGGER.warn("[Slate] clipboard image copy failed: {}", var6.toString());
         }

         boolean result = ok;
         Minecraft.getInstance().execute(() -> onResult.accept(result));
      }, "slate-clipboard-copy");
      worker.setDaemon(true);
      worker.start();
   }

   private ClipboardImages() {
   }

   private static record ImageTransferable(BufferedImage image) implements Transferable {
      @Override
      public DataFlavor[] getTransferDataFlavors() {
         return new DataFlavor[]{DataFlavor.imageFlavor};
      }

      @Override
      public boolean isDataFlavorSupported(DataFlavor flavor) {
         return DataFlavor.imageFlavor.equals(flavor);
      }

      @Override
      public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
         if (!this.isDataFlavorSupported(flavor)) {
            throw new UnsupportedFlavorException(flavor);
         } else {
            return this.image;
         }
      }
   }
}
