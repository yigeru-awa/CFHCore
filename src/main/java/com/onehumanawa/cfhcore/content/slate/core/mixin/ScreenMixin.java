package com.onehumanawa.cfhcore.content.slate.core.mixin;

import com.onehumanawa.cfhcore.content.slate.core.client.SlateClient;
import com.onehumanawa.cfhcore.content.slate.core.layout.LayoutApplier;
import com.onehumanawa.cfhcore.content.slate.core.screen.ContainerMotion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Screen.class})
// CFH: Restore Java types and bindings lost in bytecode translation.
public abstract class ScreenMixin implements LayoutApplier.ScreenAccess {
   @Unique
   private boolean slate$inInit;
   @Unique
   private boolean slate$inResize;
   @Unique
   private boolean slate$builtInResize;

   @Shadow
   protected abstract <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T var1);

   @Shadow
   protected abstract void removeWidget(GuiEventListener var1);

   @Shadow
   protected abstract void rebuildWidgets();

   @Override
   public <T extends GuiEventListener & Renderable & NarratableEntry> T slate$add(T widget) {
      return this.addRenderableWidget(widget);
   }

   @Override
   public void slate$remove(GuiEventListener widget) {
      this.removeWidget(widget);
   }

   @Override
   public void slate$rebuild() {
      this.rebuildWidgets();
   }

   @Inject(
      method = {"init(Lnet/minecraft/client/Minecraft;II)V"},
      at = {@At("HEAD")}
   )
   private void slate$initHead(Minecraft mc, int w, int h, CallbackInfo ci) {
      this.slate$inInit = true;
   }

   @Inject(
      method = {"init(Lnet/minecraft/client/Minecraft;II)V"},
      at = {@At("TAIL")}
   )
   private void slate$initTail(Minecraft mc, int w, int h, CallbackInfo ci) {
      this.slate$inInit = false;
      if (this.slate$inResize) {
         this.slate$builtInResize = true;
      }

      SlateClient.onScreenInit((Screen)(Object)this);
   }

   @Inject(
      method = {"rebuildWidgets"},
      at = {@At("TAIL")}
   )
   private void slate$rebuilt(CallbackInfo ci) {
      if (!this.slate$inInit) {
         if (this.slate$inResize) {
            this.slate$builtInResize = true;
         }

         SlateClient.onScreenInit((Screen)(Object)this);
      }
   }

   @Inject(
      method = {"resize"},
      at = {@At("HEAD")},
      require = 0
   )
   private void slate$resizeHead(Minecraft mc, int w, int h, CallbackInfo ci) {
      this.slate$inResize = true;
      this.slate$builtInResize = false;
   }

   @Inject(
      method = {"resize"},
      at = {@At("TAIL")},
      require = 0
   )
   private void slate$resizeTail(Minecraft mc, int w, int h, CallbackInfo ci) {
      this.slate$inResize = false;
      if (!this.slate$builtInResize) {
         SlateClient.onScreenRepositioned((Screen)(Object)this);
      }
   }

   @Inject(
      method = {"renderWithTooltip"},
      at = {@At("HEAD")}
   )
   private void slate$renderStarts(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
      ContainerMotion.begin((Screen)(Object)this, g);
   }

   @Inject(
      method = {"renderWithTooltip"},
      at = {@At("TAIL")}
   )
   private void slate$rendered(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
      ContainerMotion.end((Screen)(Object)this, g);
      SlateClient.onScreenRendered((Screen)(Object)this, g, mouseX, mouseY, partialTick);
   }
}
