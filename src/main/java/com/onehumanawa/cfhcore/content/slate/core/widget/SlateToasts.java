package com.onehumanawa.cfhcore.content.slate.core.widget;

import com.mojang.blaze3d.systems.RenderSystem;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Anim;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Clock;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Ease;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icon;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Icons;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.mixin.ToastComponentAccessor;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Palette;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

public final class SlateToasts {
   public static final int WIDTH = 160;
   public static final int PAD = 6;
   public static final int LIFE_MS = 5000;
   public static final int MAX_VISIBLE = 5;
   private static final int GAME_TOAST = 32;
   private static final List<SlateToasts.Toast> TOASTS = new ArrayList<>();

   public static void show(Component title, @Nullable Component body, @Nullable Icon icon) {
      show(title, body, icon, null);
   }

   public static void show(Component title, @Nullable Component body, @Nullable Icon icon, @Nullable Runnable onClick) {
      show(title, body, icon, onClick, 5000);
   }

   public static void show(Component title, @Nullable Component body, @Nullable Icon icon, @Nullable Runnable onClick, int lifeMs) {
      if (Theme.current().toasts()) {
         synchronized (TOASTS) {
            TOASTS.add(new SlateToasts.Toast(title, body, icon, onClick, lifeMs));
            int live = 0;

            for (int i = TOASTS.size() - 1; i >= 0; i--) {
               if (!TOASTS.get(i).closing) {
                  if (++live > 5) {
                     TOASTS.get(i).dismiss();
                  }
               }
            }
         }

         if (RenderSystem.isOnRenderThread()) {
            SlateSounds.chime();
         } else {
            Minecraft.getInstance().execute(SlateSounds::chime);
         }
      }
   }

   private static List<FormattedCharSequence> titleLines(Component title, int width) {
      List<FormattedText> parts = SlateDraw.font().getSplitter().splitLines(title, width, Style.EMPTY);
      List<FormattedCharSequence> out = new ArrayList<>(2);
      if (parts.isEmpty()) {
         return out;
      } else {
         out.add(Language.getInstance().getVisualOrder(parts.get(0)));
         if (parts.size() == 2) {
            out.add(Language.getInstance().getVisualOrder(parts.get(1)));
         } else if (parts.size() > 2) {
            StringBuilder rest = new StringBuilder(parts.get(1).getString());

            for (int i = 2; i < parts.size(); i++) {
               rest.append(' ').append(parts.get(i).getString());
            }

            out.add(SlateDraw.truncate(Component.literal(rest.toString()).withStyle(title.getStyle()), width));
         }

         return out;
      }
   }

   public static void clear() {
      synchronized (TOASTS) {
         TOASTS.clear();
      }
   }

   public static void dismiss(Component title) {
      synchronized (TOASTS) {
         for (SlateToasts.Toast t : TOASTS) {
            if (t.title.equals(title)) {
               t.dismiss();
            }
         }
      }
   }

   public static void render(GuiGraphics g, int mouseX, int mouseY, int screenW) {
      List<SlateToasts.Toast> snapshot;
      synchronized (TOASTS) {
         TOASTS.removeIf(txx -> txx.closing && txx.slide.get() <= 0.01F);
         snapshot = new ArrayList<>(TOASTS);
      }

      if (!snapshot.isEmpty()) {
         Theme th = Theme.current();
         Palette p = th.palette();
         long now = Clock.nowMs();
         int y = 8 + gameToastsReach();
         g.pose().pushPose();
         g.pose().translate(0.0F, 0.0F, 450.0F);

         for (SlateToasts.Toast t : snapshot) {
            int h = t.height();
            if (!t.placed) {
               t.yAnim.snap((float)y);
               t.placed = true;
            } else {
               t.yAnim.set((float)y);
            }

            int ty = Math.round(t.yAnim.get());
            float s = Math.max(0.0F, t.slide.get());
            int x = screenW - 8 - 160 + Math.round((1.0F - s) * 168.0F);
            t.drawnX = x;
            t.drawnY = ty;
            t.drawnH = h;
            boolean hov = mouseX >= x && mouseX < x + 160 && mouseY >= ty && mouseY < ty + h;
            if (hov && !t.closing) {
               t.bornMs = t.bornMs + (long)Math.round(Clock.frameDelta());
            }

            if (!t.closing && now - t.bornMs > (long)t.lifeMs) {
               t.dismiss();
            }

            if (th.isVanilla()) {
               g.fill(x, ty, x + 160, ty + h, -267382768);
               SlateDraw.outline(g, x, ty, 160, h, hov ? -1 : -7631989, 0);
               SlateDraw.rect(g, x + 1, ty + 1, 2, h - 2, hov ? -1 : p.accent());
            } else {
               SlateDraw.popupPlate(g, x, ty, 160, h, hov ? p.surfaceHover() : p.surface(), hov ? p.textDim() : p.borderStrong(), 0.5F, 1.0F);
               SlateDraw.rect(g, x, ty + 3, 2, h - 6, p.accent());
            }

            int tx = x + 6 + 2;
            if (t.icon != null) {
               Icons.draw(g, t.icon, tx, ty + 6 - 2, 12, p.accentInk());
               tx += 16;
            }

            int ly = ty + 6;

            for (FormattedCharSequence line : t.titleLines) {
               g.drawString(SlateDraw.font(), line, tx, ly, p.text(), th.isVanilla());
               ly += 10;
            }

            for (FormattedCharSequence line : t.bodyLines) {
               g.drawString(SlateDraw.font(), line, tx, ly, p.textMuted(), th.isVanilla());
               ly += 10;
            }

            if (!t.closing) {
               float life = 1.0F - (float)(now - t.bornMs) / (float)t.lifeMs;
               SlateDraw.rect(
                  g, x + 4, ty + h - 2, Math.round(152.0F * Math.max(0.0F, life)), 1, Colors.withAlpha(th.isVanilla() ? 10526880 : p.textDim(), 128)
               );
            }

            y += h + 4;
         }

         g.pose().popPose();
      }
   }

   public static int gameToastsReach() {
      try {
         return ((ToastComponentAccessor)Minecraft.getInstance().getToasts()).slate$visible().size() * 32;
      } catch (RuntimeException var1) {
         return 0;
      }
   }

   public static boolean mouseClicked(double mx, double my, int screenW) {
      List<SlateToasts.Toast> snapshot;
      synchronized (TOASTS) {
         snapshot = new ArrayList<>(TOASTS);
      }

      for (SlateToasts.Toast t : snapshot) {
         if (!t.closing && mx >= (double)t.drawnX && mx < (double)(t.drawnX + 160) && my >= (double)t.drawnY && my < (double)(t.drawnY + t.drawnH)) {
            t.dismiss();
            if (t.onClick != null) {
               t.onClick.run();
            }

            return true;
         }
      }

      return false;
   }

   public static boolean anyVisible() {
      synchronized (TOASTS) {
         return !TOASTS.isEmpty();
      }
   }

   private SlateToasts() {
   }

   private static final class Toast {
      final Component title;
      @Nullable
      final Component body;
      @Nullable
      final Icon icon;
      @Nullable
      final Runnable onClick;
      long bornMs = Clock.nowMs();
      final Anim slide = new Anim(0.0F, 260, Ease.OUT_BACK);
      final Anim yAnim = new Anim(0.0F, 200, Ease.OUT_CUBIC);
      final int lifeMs;
      boolean closing;
      boolean placed;
      int drawnX;
      int drawnY;
      int drawnH;
      @Nullable
      List<FormattedCharSequence> titleLines;
      @Nullable
      List<FormattedCharSequence> bodyLines;

      Toast(Component title, @Nullable Component body, @Nullable Icon icon, @Nullable Runnable onClick, int lifeMs) {
         this.title = title;
         this.body = body;
         this.icon = icon;
         this.onClick = onClick;
         this.lifeMs = lifeMs;
         this.slide.snap(0.0F);
         this.slide.set(1.0F);
      }

      int textWidth() {
         return 146 - (this.icon == null ? 0 : 16);
      }

      void layout() {
         if (this.titleLines == null) {
            int tw = this.textWidth();
            this.titleLines = SlateToasts.titleLines(this.title, tw);
            this.bodyLines = this.body == null ? List.of() : SlateDraw.font().split(this.body, tw);
         }
      }

      int height() {
         this.layout();
         return 12 + (this.titleLines.size() + this.bodyLines.size()) * 10;
      }

      void dismiss() {
         if (!this.closing) {
            this.closing = true;
            this.slide.ease(Ease.OUT_CUBIC);
            this.slide.set(0.0F, 200);
         }
      }
   }
}
