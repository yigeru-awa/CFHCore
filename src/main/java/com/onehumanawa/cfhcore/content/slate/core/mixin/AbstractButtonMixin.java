package com.onehumanawa.cfhcore.content.slate.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.screen.Reskin;
import com.onehumanawa.cfhcore.content.slate.core.screen.reskin.ReskinDraw;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({AbstractButton.class})
public abstract class AbstractButtonMixin extends AbstractWidget {
   @Unique
   private boolean slate$pushed;

   protected AbstractButtonMixin(int x, int y, int width, int height, Component message) {
      super(x, y, width, height, message);
   }

   @WrapOperation(
      method = {"renderWidget"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"
      )},
      require = 0
   )
   private void slate$face(GuiGraphics g, ResourceLocation sprite, int x, int y, int w, int h, Operation<Void> original) {
      if (!Reskin.active()) {
         original.call(new Object[]{g, sprite, x, y, w, h});
      } else {
         float hover = ReskinDraw.hover(this);
         float press = ReskinDraw.press(this);
         int dy = Math.round(press);
         if (dy != 0 && !this.slate$pushed) {
            g.pose().pushPose();
            g.pose().translate(0.0F, (float)dy, 0.0F);
            this.slate$pushed = true;
         }

         if (!Theme.current().isVanilla()) {
            ReskinDraw.button(g, this, x, y, w, h, hover, press);
         } else if (this.active && (SlateDraw.BUTTON.equals(sprite) || SlateDraw.BUTTON_HIGHLIGHTED.equals(sprite))) {
            SlateDraw.vanillaFace(g, SlateDraw.BUTTON, SlateDraw.BUTTON_HIGHLIGHTED, null, x, y, w, h, hover, true, this.alpha);
         } else {
            original.call(new Object[]{g, sprite, x, y, w, h});
         }
      }
   }

   @Inject(
      method = {"renderWidget"},
      at = {@At("TAIL")},
      require = 0
   )
   private void slate$tail(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
      if (this.slate$pushed) {
         this.slate$pushed = false;
         g.pose().popPose();
      }
   }

   @ModifyArg(
      method = {"renderWidget"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/components/AbstractButton;renderString(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;I)V"
      ),
      index = 2,
      require = 0
   )
   private int slate$textColor(int color) {
      if (!Reskin.dark()) {
         return color;
      } else {
         int rgb = color & 16777215;
         int a = color & 0xFF000000;
         if (rgb == 16777215) {
            return a | Theme.current().palette().text() & 16777215;
         } else {
            return rgb == 10526880 ? a | Theme.current().palette().textDim() & 16777215 : color;
         }
      }
   }
}
