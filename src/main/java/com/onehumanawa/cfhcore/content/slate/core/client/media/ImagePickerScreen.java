package com.onehumanawa.cfhcore.content.slate.core.client.media;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icons;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.layout.ui.Rect;
import com.onehumanawa.cfhcore.content.slate.core.media.FilePicker;
import com.onehumanawa.cfhcore.content.slate.core.screen.SlateScreen;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateButton;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateList;
import com.onehumanawa.cfhcore.content.slate.core.widget.SlateSpinner;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class ImagePickerScreen extends SlateScreen {
   private static final ResourceLocation PREVIEW_TEX = Slate.id("picker_preview");
   private static final String[] PLACES = new String[]{"Pictures", "Downloads", "Desktop", "Screenshots"};
   private static Path lastDir;
   private final Consumer<Path> onPick;
   private Path dir;
   private List<Path> entries = List.of();
   @Nullable
   private Path selected;
   private SlateList<Path> list;
   private SlateButton sendButton;
   private Rect previewRect = new Rect(0, 0, 0, 0);
   private volatile int previewW;
   private volatile int previewH;
   private volatile long previewBytes;
   private volatile boolean previewReady;
   private volatile boolean previewLoading;
   private int previewGeneration;

   public ImagePickerScreen(@Nullable Screen parent, Consumer<Path> onPick) {
      super(Component.translatable("slate.picker.title"), parent);
      this.onPick = onPick;
   }

   @Override
   protected void build() {
      if (this.dir == null) {
         this.dir = lastDir != null && Files.isDirectory(lastDir) ? lastDir : firstExisting();
      }

      Rect c = this.contentRect();
      int x = c.x();

      for (String name : PLACES) {
         Path target = FilePicker.place(name);
         SlateButton b = this.add(
            new SlateButton(x, c.y(), 62, 16, Component.translatable("slate.picker.place." + name.toLowerCase(Locale.ROOT)), () -> this.navigate(target))
               .variant(SlateButton.Variant.GHOST)
               .icon(name.equals("Screenshots") ? Icon.CAMERA : Icon.FOLDER)
         );
         b.active = target != null && Files.isDirectory(target);
         x += 64;
      }

      if (FilePicker.available()) {
         this.add(new SlateButton(x + 4, c.y(), 76, 16, Component.translatable("slate.picker.browse"), () -> FilePicker.pickImage(p -> {
               if (Files.isRegularFile(p)) {
                  this.pick(p);
               }
            })).variant(SlateButton.Variant.GHOST).icon(Icon.EXTERNAL));
      }

      int listTop = c.y() + 32;
      int listW = Math.max(120, c.w() / 2 - 6);
      this.list = this.add(new SlateList<>(c.x(), listTop, listW, c.bottom() - listTop - 26, 12, new ImagePickerScreen.RowRenderer()));
      this.list.gap(1).emptyText(Component.translatable("slate.picker.empty"));
      this.list.onSelect(p -> {
         if (p != null && !this.isUp(p) && !Files.isDirectory(p)) {
            this.select(p);
         }
      });
      this.list.onActivate(p -> {
         if (p != null) {
            if (this.isUp(p)) {
               this.navigate(this.dir.getParent());
            } else if (Files.isDirectory(p)) {
               this.navigate(p);
            } else {
               this.pick(p);
            }
         }
      });
      this.previewRect = new Rect(c.x() + listW + 8, listTop, c.w() - listW - 8, c.bottom() - listTop - 26);
      this.sendButton = this.add(new SlateButton(c.right() - 90, c.bottom() - 20, 90, 20, Component.translatable("slate.picker.send"), () -> {
         if (this.selected != null) {
            this.pick(this.selected);
         }
      }).variant(SlateButton.Variant.PRIMARY).icon(Icon.SEND));
      this.sendButton.active = this.selected != null;
      this.refresh();
   }

   private static Path firstExisting() {
      for (String name : PLACES) {
         Path p = FilePicker.place(name);
         if (p != null && Files.isDirectory(p)) {
            return p;
         }
      }

      return Path.of(System.getProperty("user.home"));
   }

   private boolean isUp(Path p) {
      return !this.entries.isEmpty() && p == this.entries.get(0) && this.dir.getParent() != null && p.equals(this.dir.getParent());
   }

   private void navigate(@Nullable Path target) {
      if (target != null && Files.isDirectory(target)) {
         this.dir = target;
         lastDir = target;
         this.selected = null;
         this.previewReady = false;
         if (this.sendButton != null) {
            this.sendButton.active = false;
         }

         this.refresh();
      }
   }

   private void refresh() {
      List<Path> dirs = new ArrayList<>();
      List<Path> files = new ArrayList<>();

      try (DirectoryStream<Path> stream = Files.newDirectoryStream(this.dir)) {
         for (Path p : stream) {
            String n = p.getFileName() == null ? "" : p.getFileName().toString();
            if (!n.startsWith(".")) {
               if (Files.isDirectory(p)) {
                  dirs.add(p);
               } else if (n.toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g|gif|webp)")) {
                  files.add(p);
               }
            }
         }
      } catch (SecurityException | IOException var9) {
         Slate.LOGGER.debug("[Slate] cannot list {}: {}", this.dir, var9.toString());
      }

      dirs.sort(Comparator.comparing(px -> px.getFileName().toString().toLowerCase(Locale.ROOT)));
      files.sort(Comparator.comparing(px -> px.getFileName().toString().toLowerCase(Locale.ROOT)));
      List<Path> all = new ArrayList<>(dirs.size() + files.size() + 1);
      if (this.dir.getParent() != null) {
         all.add(this.dir.getParent());
      }

      all.addAll(dirs);
      all.addAll(files);
      this.entries = all;
      if (this.list != null) {
         this.list.items(all);
      }
   }

   private void select(Path p) {
      this.selected = p;
      this.previewReady = false;
      this.previewLoading = true;
      this.sendButton.active = true;
      int generation = ++this.previewGeneration;
      Thread t = new Thread(() -> {
         try {
            byte[] data = Files.readAllBytes(p);
            NativeImage img = NativeImage.read(new ByteArrayInputStream(data));
            Minecraft.getInstance().execute(() -> {
               if (generation != this.previewGeneration) {
                  img.close();
               } else {
                  Minecraft.getInstance().getTextureManager().release(PREVIEW_TEX);
                  DynamicTexture tex = new DynamicTexture(img);
                  tex.setFilter(true, false);
                  Minecraft.getInstance().getTextureManager().register(PREVIEW_TEX, tex);
                  this.previewW = img.getWidth();
                  this.previewH = img.getHeight();
                  this.previewBytes = (long)data.length;
                  this.previewReady = true;
                  this.previewLoading = false;
               }
            });
         } catch (Exception var5) {
            Slate.LOGGER.debug("[Slate] preview failed for {}: {}", p, var5.toString());
            this.previewLoading = false;
         }
      }, "slate-preview");
      t.setDaemon(true);
      t.start();
   }

   private void pick(Path p) {
      this.back();
      if (this.onPick != null) {
         this.onPick.accept(p);
      }
   }

   @Override
   protected void renderContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      Theme t = Theme.current();
      Palette p = t.palette();
      Rect c = this.contentRect();
      String path = this.dir.toString();

      while (this.font.width(path) > c.w() - 4 && path.length() > 8) {
         path = "..." + path.substring(4);
      }

      g.drawString(this.font, path, c.x(), c.y() + 20, p.textMuted(), t.isVanilla());
      Rect pr = this.previewRect;
      if (t.isVanilla()) {
         g.fill(pr.x(), pr.y(), pr.right(), pr.bottom(), Integer.MIN_VALUE);
         SlateDraw.outline(g, pr.x(), pr.y(), pr.w(), pr.h(), -16777216, 0);
      } else {
         SlateDraw.panel(g, pr.x(), pr.y(), pr.w(), pr.h(), t.panel(p.bg2()), p.border());
      }

      if (this.selected != null && this.previewReady && this.previewW > 0) {
         int[] s = MediaDraw.fit(this.previewW, this.previewH, pr.w() - 8, pr.h() - 20, false);
         RenderSystem.enableBlend();
         g.blit(
            PREVIEW_TEX,
            pr.x() + (pr.w() - s[0]) / 2,
            pr.y() + 4 + (pr.h() - 20 - s[1]) / 2,
            s[0],
            s[1],
            0.0F,
            0.0F,
            this.previewW,
            this.previewH,
            this.previewW,
            this.previewH
         );
         RenderSystem.disableBlend();
         String info = "%dx%d  %d KB".formatted(this.previewW, this.previewH, this.previewBytes / 1024L);
         g.drawString(this.font, info, pr.x() + 4, pr.bottom() - 12, p.textMuted(), t.isVanilla());
         String name = this.selected.getFileName() == null ? "" : this.selected.getFileName().toString();
         g.drawString(
            this.font,
            SlateDraw.truncate(Component.literal(name), pr.w() - this.font.width(info) - 12),
            pr.x() + 8 + this.font.width(info),
            pr.bottom() - 12,
            p.textDim(),
            t.isVanilla()
         );
      } else if (this.selected != null && this.previewLoading) {
         SlateSpinner.draw(g, pr.centerX() - 6, pr.centerY() - 6, 12, t.isVanilla() ? -1 : p.accentInk());
      } else {
         SlateDraw.textCentered(
            g, Component.translatable(this.selected == null ? "slate.picker.hint" : "slate.media.failed"), pr.centerX(), pr.centerY() - 4, p.textDim()
         );
      }
   }

   public void removed() {
      Minecraft.getInstance().getTextureManager().release(PREVIEW_TEX);
      super.removed();
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   private final class RowRenderer implements SlateList.RowRenderer<Path> {
      public void render(GuiGraphics g, Path item, int index, int x, int y, int w, int h, boolean hovered, boolean selectedRow, int mouseX, int mouseY) {
         Theme t = Theme.current();
         Palette p = t.palette();
         boolean up = ImagePickerScreen.this.isUp(item);
         boolean isDir = up || Files.isDirectory(item);
         Icon icon = up ? Icon.ARROW_UP : (isDir ? Icon.FOLDER : Icon.IMAGE);
         int fg = isDir ? (t.isVanilla() ? -8064 : p.warning()) : (!hovered && !selectedRow ? p.textMuted() : p.text());
         Icons.draw(g, icon, x + 3, y + 2, 8, Colors.withAlpha(fg, 208));
         String label = up ? ".." : (item.getFileName() == null ? item.toString() : item.getFileName().toString());
         g.drawString(ImagePickerScreen.this.font, SlateDraw.truncate(Component.literal(label), w - 18), x + 14, y + 2, fg, t.isVanilla());
      }
   }
}
