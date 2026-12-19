package com.onehumanawa.cfhcore.content.precision;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.onehumanawa.cfhcore.CFHAllContentRegistries;
import com.onehumanawa.cfhcore.content.precision.OpticalRecipe.Operation;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/** The belt owns the batch throughout exposure. A stalled shaft never releases unfinished work. */
public final class OpticalHeadEntity extends KineticBlockEntity {
	private int work;

	public OpticalHeadEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		behaviours.add(new BeltProcessingBehaviour(this).whenItemEnters(this::begin).whileItemHeld(this::expose));
	}

	@Override
	public float calculateStressApplied() {
		lastStressApplied = isComparator() ? 8 : 4;
		return lastStressApplied;
	}

	private boolean isComparator() {
		return getBlockState().is(CFHAllContentRegistries.DIFFERENTIAL_ANALYZER.get());
	}

	private Optional<RecipeHolder<OpticalRecipe>> recipe(ItemStack stack) {
		if (level == null) {
			return Optional.empty();
		}
		var operation = isComparator() ? Operation.ANALYSIS : Operation.EXPOSURE;
		return level.getRecipeManager().getRecipeFor(operation.type, new SingleRecipeInput(stack), level);
	}

	private ProcessingResult begin(TransportedItemStack batch, TransportedItemStackHandlerBehaviour belt) {
		work = 0;
		return recipe(batch.stack).isPresent() ? ProcessingResult.HOLD : ProcessingResult.PASS;
	}

	private ProcessingResult expose(TransportedItemStack batch, TransportedItemStackHandlerBehaviour belt) {
		var recipe = recipe(batch.stack);
		if (recipe.isEmpty()) {
			return ProcessingResult.PASS;
		}
		if (!(level instanceof ServerLevel server) || Math.abs(getSpeed()) < OpticalRecipe.MIN_RPM) {
			return ProcessingResult.HOLD;
		}
		work += (int) Math.abs(getSpeed());
		if (work < 640 + 32 * batch.stack.getCount()) {
			return ProcessingResult.HOLD;
		}
		work = 0;
		var processed = batch.copy();
		processed.stack = recipe.get().value().output();
		processed.stack.setCount(batch.stack.getCount());
		processed.locked = false;
		belt.handleProcessingOnItem(batch, TransportedResult.convertTo(processed));
		server.sendParticles(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.5, worldPosition.getY() - 0.45,
			worldPosition.getZ() + 0.5, 5, 0.18, 0.14, 0.18, 0.02);
		return ProcessingResult.HOLD;
	}
}
