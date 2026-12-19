package com.onehumanawa.cfhcore.content.precision.optics;

import java.util.List;
import java.util.Optional;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import com.onehumanawa.cfhcore.content.precision.optics.OpticalRecipe.Operation;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;

/** The belt owns the batch throughout exposure. A stalled shaft never releases unfinished work. */
public final class OpticalHeadEntity extends KineticBlockEntity {
	private int work;
	private int activeTarget;
	private long lastProcessingTick;

	public OpticalHeadEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		behaviours.add(new BeltProcessingBehaviour(this).whenItemEnters(this::begin).whileItemHeld(this::expose));
	}

	@Override
	protected AABB createRenderBoundingBox() {
		return super.createRenderBoundingBox().expandTowards(0, -2, 0);
	}

	@Override
	public void tick() {
		super.tick();
		if (activeTarget == 0) {
			return;
		}
		if (level.isClientSide) {
			work = Math.min(activeTarget, work + workRate());
		} else if (level.getGameTime() - lastProcessingTick > 1 || workRate() == 0) {
			// Removed items and stopped belts can silently stop calling whileItemHeld in either tick order.
			setActiveTarget(0);
		}
	}

	@Override
	public boolean addToTooltip(List<Component> tooltip, boolean sneaking) {
		if (super.addToTooltip(tooltip, sneaking)) {
			return true;
		}
		if (getSpeed() == 0 || workRate() > 0) {
			return false;
		}
		status(tooltip, ChatFormatting.GOLD, "slow", (int) Math.abs(getSpeed()), OpticalRecipe.MIN_RPM);
		return true;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
		boolean added = super.addToGoggleTooltip(tooltip, sneaking);
		if (level == null || isOverStressed() || (getSpeed() != 0 && workRate() == 0)) {
			return added;
		}
		var platform = worldPosition.below(2);
		if (activeTarget > 0 && workRate() > 0) {
			// Only the server can confirm completion, even if the client has finished interpolating.
			int percent = Math.min(99, (int) (workProgress(0) * 100));
			status(tooltip, ChatFormatting.AQUA, isAnalyzer() ? "analyzing" : "exposing", percent);
		} else if (BlockEntityBehaviour.get(level, platform, TransportedItemStackHandlerBehaviour.TYPE) == null) {
			status(tooltip, ChatFormatting.GOLD, "platform");
		} else if (BeltProcessingBehaviour.isBlocked(level, platform)) {
			status(tooltip, ChatFormatting.GOLD, "blocked");
		} else if (getSpeed() == 0) {
			status(tooltip, ChatFormatting.GOLD, "stopped", OpticalRecipe.MIN_RPM);
		} else {
			status(tooltip, ChatFormatting.GRAY, isAnalyzer() ? "pair" : "film");
		}
		return true;
	}

	private static void status(List<Component> tooltip, ChatFormatting color, String key, Object... args) {
		CreateLang.builder().add(Component.translatable("cfhcore.precision.head." + key, args))
			.style(color).forGoggles(tooltip);
	}

	private int workRate() {
		int rpm = (int) Math.abs(getSpeed());
		return rpm >= OpticalRecipe.MIN_RPM ? rpm : 0;
	}

	private void setActiveTarget(int target) {
		if (target > 0) {
			lastProcessingTick = level.getGameTime();
		}
		// A replacement stack can start before the missed-callback check sees the old stack leave.
		if (activeTarget != target || (target > 0 && work == 0)) {
			activeTarget = target;
			sendData();
		}
	}

	/** The client interpolates between belt events. Only the server can convert a held stack. */
	public float workProgress(float partialTicks) {
		if (activeTarget == 0) {
			return 0;
		}
		int rate = workRate();
		return rate == 0 ? 0 : Math.min(1, (work + partialTicks * rate) / activeTarget);
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		if (clientPacket && activeTarget > 0) {
			tag.putInt("OpticalWork", work);
			tag.putInt("OpticalTarget", activeTarget);
		}
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		if (clientPacket) {
			work = tag.getInt("OpticalWork");
			activeTarget = tag.getInt("OpticalTarget");
		}
	}

	public boolean isAnalyzer() {
		return getBlockState().getBlock() instanceof OpticalHeadBlock head && head.operation() == Operation.ANALYSIS;
	}

	private Optional<RecipeHolder<OpticalRecipe>> recipe(ItemStack stack) {
		if (level == null || !(getBlockState().getBlock() instanceof OpticalHeadBlock head)) {
			return Optional.empty();
		}
		// A reload can change recipe priority even while the belt is holding an item.
		return level.getRecipeManager().getRecipeFor(head.operation().type, new SingleRecipeInput(stack), level);
	}

	private ProcessingResult begin(TransportedItemStack batch, TransportedItemStackHandlerBehaviour belt) {
		work = 0;
		boolean matches = recipe(batch.stack).isPresent();
		setActiveTarget(matches && workRate() > 0 ? requiredWork(batch) : 0);
		return matches ? ProcessingResult.HOLD : ProcessingResult.PASS;
	}

	private static int requiredWork(TransportedItemStack batch) {
		return 640 + 32 * batch.stack.getCount();
	}

	private ProcessingResult expose(TransportedItemStack batch, TransportedItemStackHandlerBehaviour belt) {
		var recipe = recipe(batch.stack);
		if (recipe.isEmpty()) {
			setActiveTarget(0);
			return ProcessingResult.PASS;
		}
		int rate = workRate();
		if (!(level instanceof ServerLevel server) || rate == 0) {
			setActiveTarget(0);
			return ProcessingResult.HOLD;
		}
		work += rate;
		int target = requiredWork(batch);
		if (work < target) {
			setActiveTarget(target);
			return ProcessingResult.HOLD;
		}
		work = 0;
		setActiveTarget(0);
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
