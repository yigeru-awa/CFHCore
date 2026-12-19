package com.onehumanawa.cfhcore.foundation.optimization;

import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import net.neoforged.fml.loading.LoadingModList;

/** Gate version-sensitive patches using FML's discovery list, without loading their targets. */
public final class OptimizationMixinPlugin implements IMixinConfigPlugin {
	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return switch (targetClassName) {
			case "net.irisshaders.iris.shaderpack.ShaderPack",
					"net.irisshaders.iris.uniforms.custom.CustomUniforms",
					"net.irisshaders.iris.shaderpack.programs.ProgramSet",
					"net.irisshaders.iris.targets.RenderTarget",
					"net.irisshaders.iris.targets.RenderTargets",
					"net.irisshaders.iris.gl.framebuffer.GlFramebuffer",
					"net.irisshaders.iris.samplers.IrisSamplers",
					"net.irisshaders.iris.pipeline.FinalPassRenderer$SwapPass",
					"net.irisshaders.iris.pipeline.FinalPassRenderer" ->
					hasVersion("iris", "1.8.14-beta.1+mc1.21.1");
			case "com.simibubi.create.content.kinetics.TorquePropagator",
					"com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorRoutingTable",
					"com.simibubi.create.content.kinetics.KineticNetwork",
					"com.simibubi.create.content.kinetics.belt.transport.BeltInventory",
					"com.simibubi.create.content.kinetics.belt.transport.BeltFunnelInteractionHandler",
					"com.simibubi.create.content.kinetics.belt.transport.BeltCrusherInteractionHandler",
					"com.simibubi.create.content.trains.graph.TrackGraph",
					"com.simibubi.create.content.fluids.FluidNetwork",
					"com.simibubi.create.content.fluids.FluidPropagator",
					"com.simibubi.create.content.logistics.packagerLink.LogisticsManager",
					"com.simibubi.create.foundation.recipe.trie.IntArrayTrie",
					"com.simibubi.create.content.contraptions.render.ContraptionVisual" ->
					hasVersion("create", "6.0.10", "6.0.10-280");
			case "com.possible_triangle.sliceanddice.block.slicer.SlicerBlockEntity" ->
					hasVersion("sliceanddice", "4.3.4") && hasVersion("create", "6.0.10", "6.0.10-280");
			case "dev.lopyluna.dndecor.content.blocks.container.DyedContainerBE" -> hasVersion("dndecor", "2.2b");
			case "org.stellarvan.stellarcreateoptimization.client.waterwheel.PersistentKineticVboCache" ->
					hasVersion("stellarcreateoptimization", "1.1.1fix");
			case "io.github.forgestove.create_cyber_goggles.content.factoryPanel.BeltThroughput" ->
					hasVersion("create_cyber_goggles", "8.8.5", "8.8.12", "8.11.0");
			case "vectorwing.farmersdelight.common.crafting.CookingPotRecipe" -> hasVersion("farmersdelight", "1.3.4");
			case "com.sonicether.soundphysics.SoundPhysics" ->
					hasVersion("sound_physics_remastered", "1.21.1-1.5.2", "1.21.1-1.5.5");
			default -> false;
		};
	}

	private static boolean hasVersion(String id, String... versions) {
		LoadingModList mods = LoadingModList.get();
		if (mods == null) {
			return false;
		}
		for (var info : mods.getMods()) {
			if (id.equals(info.getModId())) {
				String actual = info.getVersion().toString();
				for (String version : versions) {
					if (version.equals(actual)) {
						return true;
					}
				}
				return false;
			}
		}
		return false;
	}

	@Override public void onLoad(String mixinPackage) {}
	@Override public String getRefMapperConfig() { return null; }
	@Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
	@Override public List<String> getMixins() { return null; }
	@Override public void preApply(String targetClass, ClassNode target, String mixin, IMixinInfo info) {}
	@Override public void postApply(String targetClass, ClassNode target, String mixin, IMixinInfo info) {}
}
