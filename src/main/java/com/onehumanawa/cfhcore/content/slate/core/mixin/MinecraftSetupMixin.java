package com.onehumanawa.cfhcore.content.slate.core.mixin;

import com.onehumanawa.cfhcore.content.slate.core.client.setup.SlateSetupScreen;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Minecraft.class})
public abstract class MinecraftSetupMixin {
   @Inject(
      method = {"addInitialScreens"},
      at = {@At("HEAD")}
   )
   private void slate$setupScreen(List<Function<Runnable, Screen>> output, CallbackInfo ci) {
      if (SlateSetupScreen.wanted()) {
         output.add(next -> new SlateSetupScreen(null, next));
      }
   }
}
