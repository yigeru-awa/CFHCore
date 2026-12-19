package com.onehumanawa.cfhcore.foundation.optimization.mixin;

import java.util.HashMap;
import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import net.minecraft.world.level.LevelAccessor;

import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.TorquePropagator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

@Mixin(value = TorquePropagator.class, remap = false)
abstract class TorquePropagatorMixin {
	@Shadow
	static Map<LevelAccessor, Map<Long, KineticNetwork>> networks;

	/**
	 * @author CFHCore
	 * @reason Look up an existing network once, preserving Create's initialization order.
	 */
	@Overwrite
	public KineticNetwork getOrCreateNetworkFor(KineticBlockEntity blockEntity) {
		Long id = blockEntity.network;
		Map<Long, KineticNetwork> byId = networks.computeIfAbsent(blockEntity.getLevel(), level -> new HashMap<>());
		if (id == null) {
			return null;
		}
		KineticNetwork network = byId.get(id);
		if (network != null || byId.containsKey(id)) {
			return network;
		}
		network = new KineticNetwork();
		network.id = blockEntity.network;
		byId.put(id, network);
		return network;
	}
}
