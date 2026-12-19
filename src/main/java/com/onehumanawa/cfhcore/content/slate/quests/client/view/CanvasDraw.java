package com.onehumanawa.cfhcore.content.slate.quests.client.view;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.onehumanawa.cfhcore.content.slate.quests.model.Quest;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.advancements.AdvancementWidgetType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class CanvasDraw {
   public static final int ADVANCEMENT_INK = -13949406;

   public static void batch(GuiGraphics g, Runnable drawing) {
      g.drawManaged(drawing);
   }

   public static void layer(GuiGraphics g) {
      g.flush();
      RenderSystem.clear(256, Minecraft.ON_OSX);
   }

   // CFH: Use the same continuous contour for highlights, progress and node bodies.
   public static void shape(GuiGraphics g, Quest.Shape shape, int r, int color) {
      if (r > 0) NodeMesh.fill(g, shape, r, 2 * r + 1, color);
   }

   public static void shape(GuiGraphics g, Quest.Shape shape, int r, int fill, int border) {
      shape(g, shape, r, border);
      shape(g, shape, r - 1, fill);
   }

   public static void shapeTop(GuiGraphics g, Quest.Shape shape, int r, int rows, int color) {
      if (r > 0 && rows > 0) NodeMesh.fill(g, shape, r, rows, color);
   }

   public static void rim(GuiGraphics g, Quest.Shape shape, int r, float upTo, int color) {
      NodeMesh.stroke(g, shape, r, upTo, 0, 0, 0, color);
   }

   public static void rimDashes(GuiGraphics g, Quest.Shape shape, int r, int period, int on, float phase, int color) {
      NodeMesh.stroke(g, shape, r, 1, period, on, phase, color);
   }

   public static void ring(GuiGraphics g, float cx, float cy, float radius, int color) {
      g.pose().pushPose();
      g.pose().translate(cx - .5F, cy - .5F, 0);
      NodeMesh.stroke(g, Quest.Shape.CIRCLE, radius, 1, 0, 0, 0, color);
      g.pose().popPose();
   }

   public static void line(GuiGraphics g, float x1, float y1, float x2, float y2, float width, int color) {
      // CFH: draw with the shared GUI geometry after the client package move.
      com.onehumanawa.cfhcore.content.gui.client.OrbitalGeometry.widget(g, 0).line(x1, y1, x2, y2, width, color);
   }

   public static float inscribed(Quest.Shape shape) {
      return switch (shape) {
         case DIAMOND -> 0.7F;
         case STAR -> 0.48F;
         case GEAR -> 0.76F;
         case PENTAGON, SHIELD -> 0.78F;
         case HEART -> 0.62F;
         case HEXAGON -> 0.85F;
         case OCTAGON, ROUNDED -> 0.92F;
         default -> 1.0F;
      };
   }

   public static void dashes(GuiGraphics g, float x1, float y1, float x2, float y2, float width, float dash, float gap, float phase, int color) {
      if (color >>> 24 != 0) {
         float dx = x2 - x1;
         float dy = y2 - y1;
         float len = Mth.sqrt(dx * dx + dy * dy);
         if (!(len < 0.5F) && !(dash <= 0.0F)) {
            float step = dash + Math.max(0.0F, gap);
            g.pose().pushPose();
            g.pose().translate(x1, y1, 0.0F);
            g.pose().mulPose(Axis.ZP.rotation((float)Math.atan2((double)dy, (double)dx)));
            g.pose().scale(0.1F, 0.1F, 1.0F);
            int half = Math.max(1, Math.round(width * 5.0F));

            for (float at = (phase % step + step) % step - step; at < len; at += step) {
               float a = Math.max(0.0F, at);
               float b = Math.min(len, at + dash);
               if (b > a) {
                  g.fill(Math.round(a * 10.0F), -half, Math.round(b * 10.0F), half, color);
               }
            }

            g.pose().popPose();
         }
      }
   }

   public static void current(GuiGraphics g, float x1, float y1, float x2, float y2, float width, float tail, float every, float phase, int color) {
      if (color >>> 24 != 0) {
         float dx = x2 - x1;
         float dy = y2 - y1;
         float len = Mth.sqrt(dx * dx + dy * dy);
         if (!(len < 2.0F) && !(every <= 0.0F)) {
            int alpha = color >>> 24;
            g.pose().pushPose();
            g.pose().translate(x1, y1, 0.0F);
            g.pose().mulPose(Axis.ZP.rotation((float)Math.atan2((double)dy, (double)dx)));
            g.pose().scale(0.1F, 0.1F, 1.0F);
            int half = Math.max(1, Math.round(width * 5.0F));
            float piece = tail / 3.0F;

            for (float head = (phase % every + every) % every; head - tail < len; head += every) {
               for (int k = 0; k < 3; k++) {
                  float b = Math.min(len, head - (float)k * piece);
                  float a = Math.max(0.0F, head - (float)(k + 1) * piece);
                  if (!(b <= a)) {
                     int c = Math.round((float)alpha * (1.0F - (float)k * 0.34F)) << 24 | color & 16777215;
                     g.fill(Math.round(a * 10.0F), -half, Math.round(b * 10.0F), half, c);
                  }
               }
            }

            g.pose().popPose();
         }
      }
   }

   public static void arrow(GuiGraphics g, float x, float y, float dx, float dy, float size, float width, int color) {
      if (color >>> 24 != 0) {
         float len = Mth.sqrt(dx * dx + dy * dy);
         if (!(len < 0.001F)) {
            g.pose().pushPose();
            g.pose().translate(x, y, 0.0F);
            g.pose().mulPose(Axis.ZP.rotation((float)Math.atan2((double)dy, (double)dx)));
            g.pose().scale(0.1F, 0.1F, 1.0F);
            int steps = Math.max(2, Math.round(size));

            for (int i = 0; i < steps; i++) {
               int half = Math.round(((float)i + 0.5F) * width * 5.0F * 0.9F);
               g.fill(Math.round((float)(-(i + 1)) * 10.0F), -half, Math.round((float)(-i) * 10.0F), half, color);
            }

            g.pose().popPose();
         }
      }
   }

   public static void elbow(GuiGraphics g, float x1, float y1, float x2, float y2, float width, int color) {
      float mid = (x1 + x2) / 2.0F;
      line(g, x1, y1, mid, y1, width, color);
      line(g, mid, y1, mid, y2, width, color);
      line(g, mid, y2, x2, y2, width, color);
   }

   public static void advancementFrame(GuiGraphics g, Quest.Frame frame, boolean done, float light, float alpha) {
      if (!(alpha <= 0.004F)) {
         AdvancementType type = switch (frame) {
            case GOAL -> AdvancementType.GOAL;
            case CHALLENGE -> AdvancementType.CHALLENGE;
            default -> AdvancementType.TASK;
         };
         ResourceLocation sprite = (done ? AdvancementWidgetType.OBTAINED : AdvancementWidgetType.UNOBTAINED).frameSprite(type);
         g.setColor(light, light, light, alpha);
         RenderSystem.enableBlend();
         g.blitSprite(sprite, -13, -13, 26, 26);
         g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.disableBlend();
      }
   }

   private CanvasDraw() {
   }
}
