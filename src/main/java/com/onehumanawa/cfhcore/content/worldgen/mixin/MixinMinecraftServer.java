package com.onehumanawa.cfhcore.content.worldgen.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ServerLevelData;

import com.onehumanawa.cfhcore.content.worldgen.CFHRandomState;
import com.onehumanawa.cfhcore.content.worldgen.biome.CFHClimateSampler;

@Mixin(MinecraftServer.class)
class MixinMinecraftServer {

	/** Before setInitialSpawn calls findSpawnPosition, supply a center only for a CFH terrain generator. */
	@Inject(
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/biome/Climate$Sampler;findSpawnPosition()Lnet/minecraft/core/BlockPos;"
		),
		method = "setInitialSpawn"
	)
	private static void findSpawnPosition(ServerLevel serverLevel, ServerLevelData serverLevelData,
			boolean bonusChest, boolean debug, CallbackInfo callback) {
		// CFH: Flat worlds have a preset registry but no continent generator. Use the actual generator's preset.
		var state = serverLevel.getChunkSource().randomState();
		if ((Object) state instanceof CFHRandomState terrain && (Object) state.sampler() instanceof CFHClimateSampler climate) {
			var context = terrain.generatorContext();
			if (context != null) {
				var properties = context.preset.world().properties;
				BlockPos center = properties.spawnType.getSearchCenter(context, properties);
				climate.setSpawnSearchCenter(center);
			}
		}
	}
}
