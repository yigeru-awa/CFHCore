package com.onehumanawa.cfhcore.content.slate.core.mixin;

import com.onehumanawa.cfhcore.content.slate.core.gfx.Anim;
import com.onehumanawa.cfhcore.content.slate.core.gfx.Ease;
import com.onehumanawa.cfhcore.content.slate.core.screen.reskin.ReskinState;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({AbstractWidget.class})
public abstract class AbstractWidgetMixin implements ReskinState {
   @Unique
   private Anim slate$hover;
   @Unique
   private Anim slate$press;

   @Override
   public Anim slate$hoverAnim() {
      if (this.slate$hover == null) {
         this.slate$hover = new Anim(0.0F, 140, Ease.OUT_CUBIC);
      }

      return this.slate$hover;
   }

   @Override
   public Anim slate$pressAnim() {
      if (this.slate$press == null) {
         this.slate$press = new Anim(0.0F, 90, Ease.OUT_CUBIC);
      }

      return this.slate$press;
   }
}
