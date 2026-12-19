package com.onehumanawa.cfhcore.content.slate.core.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.onehumanawa.cfhcore.content.slate.core.event.Event;
import net.minecraft.client.Camera;
import org.joml.Matrix4f;

public final class SlateRenderEvents {
   public static final Event<SlateRenderEvents.WorldRender> AFTER_TRANSLUCENT = new Event<>("after_translucent");
   public static final Event<SlateRenderEvents.WorldRender> AFTER_LEVEL = new Event<>("after_level");

   public static void fireAfterLevel(SlateRenderEvents.WorldRenderContext context) {
      AFTER_LEVEL.invoke(l -> l.render(context));
   }

   public static boolean hasAfterLevelListeners() {
      return !AFTER_LEVEL.listeners().isEmpty();
   }

   public static void fireAfterTranslucent(SlateRenderEvents.WorldRenderContext context) {
      AFTER_TRANSLUCENT.invoke(l -> l.render(context));
   }

   public static boolean hasAfterTranslucentListeners() {
      return !AFTER_TRANSLUCENT.listeners().isEmpty();
   }

   private SlateRenderEvents() {
   }

   @FunctionalInterface
   public interface WorldRender {
      void render(SlateRenderEvents.WorldRenderContext var1);
   }

   public static record WorldRenderContext(PoseStack poseStack, Matrix4f modelView, Matrix4f projection, Camera camera, float partialTick) {
   }
}
