package com.onehumanawa.cfhcore.content.slate.core.stage;

import com.onehumanawa.cfhcore.content.slate.core.Slate;
import com.onehumanawa.cfhcore.content.slate.core.platform.SlatePlatform;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.level.FoliageColor;
import net.minecraft.world.level.GrassColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class StageFaults {
   private static final boolean ASKED = Boolean.getBoolean("slate.stage.faults");
   private static Boolean on;
   private static boolean installed;
   private static final Set<String> FIRED = ConcurrentHashMap.newKeySet();

   private StageFaults() {
   }

   public static boolean on() {
      Boolean o = on;
      if (o == null) {
         o = ASKED && SlatePlatform.get().isDevelopmentEnvironment();
         if (ASKED && !o) {
            Slate.LOGGER.warn("[Slate] -Dslate.stage.faults is only honoured in a development environment; ignored");
         }

         on = o;
      }

      return o;
   }

   public static void install() {
      if (!installed && ASKED && on()) {
         installed = true;
         BlockColors colors = Minecraft.getInstance().getBlockColors();
         colors.register((state, level, pos, tint) -> {
            noPlayer("the colour of grass");
            return level != null && pos != null ? BiomeColors.getAverageGrassColor(level, pos) : GrassColor.getDefaultColor();
         }, new Block[]{Blocks.GRASS_BLOCK, Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN});
         colors.register((state, level, pos, tint) -> {
            noPlayer("the colour of leaves");
            return level != null && pos != null ? BiomeColors.getAverageFoliageColor(level, pos) : FoliageColor.getDefaultColor();
         }, new Block[]{Blocks.OAK_LEAVES, Blocks.JUNGLE_LEAVES, Blocks.ACACIA_LEAVES, Blocks.DARK_OAK_LEAVES, Blocks.MANGROVE_LEAVES, Blocks.VINE});
         colors.register((state, level, pos, tint) -> {
            noPlayer("the colour of birch leaves");
            return FoliageColor.getBirchColor();
         }, new Block[]{Blocks.BIRCH_LEAVES});
         colors.register((state, level, pos, tint) -> {
            noPlayer("the colour of spruce leaves");
            return FoliageColor.getEvergreenColor();
         }, new Block[]{Blocks.SPRUCE_LEAVES});
         Slate.LOGGER
            .warn(
               "[Slate] stage faults are on (-Dslate.stage.faults): a fluid's layer and the colours of grass and leaves throw without a player, and the light double chests and beds ask of a scene's world throws, as other mods' hooks make them throw in a pack"
            );
      }
   }

   public static void noPlayer(String what) {
      if (Minecraft.getInstance().player == null) {
         fired(what);
         throw new NullPointerException(
            "Slate's fault for " + what + " (-Dslate.stage.faults): Cannot invoke \"LocalPlayer.level()\" because \"Minecraft.getInstance().player\" is null"
         );
      }
   }

   public static void noWorldOfItsOwn(String what) {
      fired(what);
      throw new NullPointerException(
         "Slate's fault for "
            + what
            + " (-Dslate.stage.faults): Cannot invoke \"ColoredLightEngine.sampleLightColorInt(BlockPos)\" because the return value of \"LevelAttachments.getColoredLightEngine()\" is null"
      );
   }

   private static void fired(String what) {
      StackTraceElement[] stack = new Throwable().getStackTrace();
      String caller = "?";

      for (int i = 1; i < stack.length; i++) {
         String c = stack[i].getClassName();
         if (!c.startsWith(StageFaults.class.getName())
            && !c.startsWith("net.minecraft.")
            && !c.startsWith("com.mojang.")
            && !c.startsWith("it.unimi.")
            && !c.startsWith("java.")) {
            caller = c + "." + stack[i].getMethodName();
            break;
         }
      }

      if (FIRED.add(what + "|" + caller)) {
         Slate.LOGGER.info("[Slate] stage fault: {} thrown, asked by {}", what, caller);
      }
   }
}
