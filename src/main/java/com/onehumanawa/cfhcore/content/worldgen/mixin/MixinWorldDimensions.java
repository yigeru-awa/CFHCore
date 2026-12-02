package com.onehumanawa.cfhcore.content.worldgen.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WorldDimensions.class)
abstract class MixinWorldDimensions {
    @ModifyExpressionValue(
        method = "bake(Lnet/minecraft/core/Registry;)Lnet/minecraft/world/level/levelgen/WorldDimensions$Complete;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/WorldDimensions;keysInOrder(Ljava/util/stream/Stream;)Ljava/util/stream/Stream;"),
        require = 1
    )
    private Stream<ResourceKey<LevelStem>> cfhcore$filterDimensionKeys(Stream<ResourceKey<LevelStem>> keys) {
        // Filter the final order: this includes both datapack entries and the selected preset or saved world.
        return keys.filter(key -> !LevelStem.NETHER.equals(key) && !LevelStem.END.equals(key));
    }

    @ModifyExpressionValue(
        method = "bake(Lnet/minecraft/core/Registry;)Lnet/minecraft/world/level/levelgen/WorldDimensions$Complete;",
        at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/levelgen/WorldDimensions;VANILLA_DIMENSION_COUNT:I", opcode = Opcodes.GETSTATIC),
        require = 1
    )
    private int cfhcore$vanillaDimensionsAfterFilter(int original) {
        // The registry count expects one built-in stem now. The original per-entry stability checks still run.
        return original - 2;
    }
}
