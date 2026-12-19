package com.onehumanawa.cfhcore.content.slate.core.widget;

import com.mojang.authlib.GameProfile;
import com.onehumanawa.cfhcore.content.slate.core.client.PlayerSkins;
import com.onehumanawa.cfhcore.content.slate.core.gfx.SlateDraw;
import com.onehumanawa.cfhcore.content.slate.core.theme.Colors;
import com.onehumanawa.cfhcore.content.slate.core.theme.Theme;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class SlateAvatar extends SlateWidget {
   private final Supplier<PlayerSkin> skin;
   private SlateAvatar.Status status = SlateAvatar.Status.NONE;
   private Runnable onClick;

   public SlateAvatar(int x, int y, int size, GameProfile profile) {
      super(x, y, size, size, Component.literal(profile.getName() == null ? "" : profile.getName()));
      this.skin = Minecraft.getInstance().getSkinManager().lookupInsecure(profile);
      this.active = false;
   }

   public SlateAvatar(int x, int y, int size, UUID uuid, String name) {
      this(x, y, size, new GameProfile(uuid, name != null && !name.isEmpty() ? name : "?"));
   }

   public SlateAvatar status(SlateAvatar.Status s) {
      this.status = s;
      return this;
   }

   public SlateAvatar.Status status() {
      return this.status;
   }

   public SlateAvatar onClick(Runnable r) {
      this.onClick = r;
      this.active = r != null;
      return this;
   }

   @Override
   public void onClick(double mouseX, double mouseY) {
      super.onClick(mouseX, mouseY);
      if (this.onClick != null) {
         this.onClick.run();
      }
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      if (!this.active || this.onClick == null || keyCode != 257 && keyCode != 32 && keyCode != 335) {
         return false;
      } else {
         this.flashPress();
         this.onClick.run();
         return true;
      }
   }

   public ComponentPath nextFocusPath(FocusNavigationEvent event) {
      return this.onClick == null ? null : super.nextFocusPath(event);
   }

   @Override
   protected void renderDark(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      float a = this.effectiveAlpha();
      if (!(a <= 0.004F)) {
         int x = this.getX();
         int y = this.getY() + this.enterOffset();
         int s = this.getWidth();
         draw(g, this.skin.get(), x, y, s, this.status, a);
         if (this.onClick != null) {
            float lift = Math.max(this.hover(), this.focus());
            if (lift > 0.01F) {
               SlateDraw.outline(g, x - 1, y - 1, s + 2, s + 2, Colors.scaleAlpha(Theme.current().accent(), lift * a), 1);
            }
         }
      }
   }

   @Override
   protected void renderVanilla(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
      this.renderDark(g, mouseX, mouseY, partialTick);
   }

   public static ResourceLocation skinFor(UUID uuid, @Nullable String name) {
      try {
         return PlayerSkins.of(uuid).texture();
      } catch (Exception var3) {
         return DefaultPlayerSkin.get(uuid).texture();
      }
   }

   public static void draw(GuiGraphics g, PlayerSkin skin, int x, int y, int size, SlateAvatar.Status status, float alpha) {
      draw(g, skin == null ? DefaultPlayerSkin.getDefaultTexture() : skin.texture(), x, y, size, status, alpha);
   }

   public static void draw(GuiGraphics g, ResourceLocation skinTexture, int x, int y, int size, SlateAvatar.Status status, float alpha) {
      SlateDraw.playerHead(g, skinTexture, x, y, size, alpha);
      if (status != SlateAvatar.Status.NONE) {
         int d = Math.max(3, size / 4);
         int c = statusColor(status);
         int dx = x + size - d;
         int dy = y + size - d;
         g.fill(dx - 1, dy - 1, dx + d + 1, dy + d + 1, Colors.scaleAlpha(Theme.current().bg(), alpha));
         g.fill(dx, dy, dx + d, dy + d, Colors.scaleAlpha(c, alpha));
      }
   }

   public static int statusColor(SlateAvatar.Status status) {
      return switch (status) {
         case ONLINE -> Theme.current().palette().success();
         case AWAY -> Theme.current().palette().warning();
         default -> Theme.current().palette().textDim();
         case BUSY -> Theme.current().palette().danger();
      };
   }

   public static enum Status {
      NONE,
      ONLINE,
      AWAY,
      OFFLINE,
      BUSY;
   }
}
