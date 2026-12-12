package com.onehumanawa.cfhcore.content.burner;

import java.util.List;
import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import com.onehumanawa.cfhcore.CFHCore;

import com.simibubi.create.AllItems;
import com.simibubi.create.Create;
import com.simibubi.create.api.registry.CreateDataMaps;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.createmod.catnip.lang.LangBuilder;

/** The through shaft remains kinetic. Heat is independent of speed and consumes one tick per game tick. */
public class BurnerBlockEntity extends KineticBlockEntity {
	// Older packs used tags before Create introduced per-fuel burn times.
	private static final TagKey<Item> SPECIAL = ItemTags.create(Create.asResource("blaze_burner_fuel/special"));
	private static final TagKey<Item> REGULAR = ItemTags.create(Create.asResource("blaze_burner_fuel/regular"));
	private final BurnerHeat heat = new BurnerHeat();
	private final FuelInventory inventory = new FuelInventory();
	private boolean creative;
	private boolean legacyQueue;

	public BurnerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void tick() {
		super.tick();
		if (creative || isVirtual()) {
			return;
		}
		HeatLevel before = heat.level();
		heat.tick();
		if (level.isClientSide) {
			return;
		}
		if (legacyQueue && heat.remaining() == 0) {
			// Old saves may contain an entire stack. Containers were already returned at insertion.
			ItemStack queued = inventory.getStackInSlot(0);
			if (!queued.isEmpty() && feed(queued, false, false)) {
				inventory.extractItem(0, 1, false);
			} else {
				legacyQueue = false;
			}
		}
		if (before != heat.level() || getBlockState().getValue(BurnerBlock.HEAT_LEVEL) != heat.level()) {
			setHeat(heat.level());
		}
	}

	@Override
	public void lazyTick() {
		super.lazyTick();
		if (!level.isClientSide && heat.remaining() > 0) {
			setChanged();
		}
	}

	public ItemInteractionResult tryInsertFuel(Player player, InteractionHand hand, ItemStack stack) {
		if (AllItems.CREATIVE_BLAZE_CAKE.isIn(stack)) {
			HeatLevel next = getBlockState().getValue(BurnerBlock.HEAT_LEVEL).nextActiveLevel();
			if (next == HeatLevel.FADING) {
				next = next.nextActiveLevel();
			}
			if (!level.isClientSide) {
				creative = true;
				heat.restore(0, false);
				setHeat(next);
			}
			ignite(next);
		} else {
			if (!feed(stack, !(player instanceof FakePlayer), false)) {
				return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
			}
			if (!level.isClientSide && !player.getAbilities().instabuild) {
				ItemStack container = remainder(stack);
				stack.shrink(1);
				if (!container.isEmpty()) {
					if (stack.isEmpty()) {
						player.setItemInHand(hand, container);
					} else if (!player.getInventory().add(container)) {
						player.drop(container, false);
					}
				}
			}
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	static ItemStack remainder(ItemStack stack) {
		return stack.hasCraftingRemainingItem() ? stack.copyWithCount(1).getCraftingRemainingItem() : ItemStack.EMPTY;
	}

	/** Consult Create's data maps first, so pack-defined fuels and cakes have the same priority as in Create. */
	boolean feed(ItemStack stack, boolean manual, boolean simulate) {
		if (creative || stack.isEmpty() || level == null) {
			return false;
		}
		var holder = stack.getItemHolder();
		var special = holder.getData(CreateDataMaps.SUPERHEATED_BLAZE_BURNER_FUELS);
		var normal = holder.getData(CreateDataMaps.REGULAR_BLAZE_BURNER_FUELS);
		boolean hot = special != null;
		int ticks;
		if (special != null) {
			ticks = special.burnTime();
		} else if (normal != null) {
			ticks = normal.burnTime();
		} else if (stack.is(SPECIAL)) {
			hot = true;
			ticks = 3200;
		} else {
			ticks = stack.getBurnTime(null);
			if (ticks <= 0 && stack.is(REGULAR)) {
				ticks = 1600;
			}
		}
		if (!heat.feed(ticks, hot, manual, simulate || level.isClientSide)) {
			return false;
		}
		if (!simulate) {
			if (!level.isClientSide) {
				setHeat(heat.level());
			}
			ignite(hot ? HeatLevel.SEETHING : HeatLevel.KINDLED);
		}
		return true;
	}

	private void setHeat(HeatLevel next) {
		BlockState state = getBlockState();
		if (state.getValue(BurnerBlock.HEAT_LEVEL) != next) {
			level.setBlockAndUpdate(worldPosition, state.setValue(BurnerBlock.HEAT_LEVEL, next));
		}
		notifyUpdate();
	}

	private void ignite(HeatLevel next) {
		if (!level.isClientSide) {
			level.playSound(null, worldPosition, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS,
				0.22F, 0.75F - level.random.nextFloat() * 0.25F);
			return;
		}
		var flame = next == HeatLevel.SEETHING ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME;
		for (int i = 0; i < 12; i++) {
			double x = level.random.nextDouble() - 0.5;
			double z = level.random.nextDouble() - 0.5;
			level.addParticle(flame, worldPosition.getX() + 0.5 + x, worldPosition.getY() + 0.8,
				worldPosition.getZ() + 0.5 + z, x * 0.08, 0.03, z * 0.08);
		}
	}

	public IItemHandler getFuelInventory() {
		return inventory;
	}

	/** Old fuel queues may already have paid out their container at insertion. */
	ItemStack takeContainer(boolean simulate) {
		return legacyQueue ? ItemStack.EMPTY : inventory.extractItem(0, Integer.MAX_VALUE, simulate);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
		HeatLevel current = getBlockState().getValue(BurnerBlock.HEAT_LEVEL);
		ChatFormatting color = switch (current) {
			case SEETHING -> ChatFormatting.AQUA;
			case KINDLED -> ChatFormatting.GOLD;
			case FADING -> ChatFormatting.RED;
			default -> ChatFormatting.DARK_GRAY;
		};
		String key = current == HeatLevel.NONE ? "smouldering" : current.getSerializedName();
		new LangBuilder(CFHCore.MOD_ID)
			.translate("gui.goggles.burner.state").style(ChatFormatting.GRAY).text(" ")
			.translate("gui.goggles.burner.state." + key).style(color).forGoggles(tooltip);
		if (creative) {
			new LangBuilder(CFHCore.MOD_ID).translate("gui.goggles.burner.creative")
				.style(ChatFormatting.LIGHT_PURPLE).forGoggles(tooltip, 1);
		} else if (heat.remaining() > 0) {
			new LangBuilder(CFHCore.MOD_ID).translate("gui.goggles.burner.remaining")
				.style(ChatFormatting.GRAY).text(String.format(Locale.ROOT, " %.1fs", heat.remaining() / 20.0F))
				.style(color).forGoggles(tooltip, 1);
		}
		super.addToGoggleTooltip(tooltip, sneaking);
		return true;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putBoolean("isCreative", creative);
		tag.putInt("fuelLevel", heat.level() == HeatLevel.SEETHING ? 2 : heat.remaining() > 0 ? 1 : 0);
		tag.putInt("burnTimeRemaining", heat.remaining());
		tag.putBoolean("FuelRemainder", !legacyQueue);
		tag.put("Fuel", inventory.serializeNBT(registries));
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		creative = tag.getBoolean("isCreative");
		heat.restore(creative ? 0 : tag.getInt("burnTimeRemaining"), tag.getInt("fuelLevel") == 2);
		inventory.deserializeNBT(registries, tag.getCompound("Fuel"));
		legacyQueue = !tag.getBoolean("FuelRemainder") && !inventory.getStackInSlot(0).isEmpty();
	}

	/** One feed per transfer. Only containers and previously queued stacks are available for extraction. */
	private final class FuelInventory extends ItemStackHandler {
		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return slot == 0 && feed(stack, false, true);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			validateSlotIndex(slot);
			if (!getStackInSlot(slot).isEmpty() || !feed(stack, false, simulate)) {
				return stack;
			}
			if (!simulate && !level.isClientSide) {
				legacyQueue = false;
				ItemStack container = remainder(stack);
				if (!container.isEmpty()) {
					setStackInSlot(slot, container);
				}
			}
			return stack.copyWithCount(stack.getCount() - 1);
		}

		@Override
		protected void onContentsChanged(int slot) {
			if (getStackInSlot(slot).isEmpty()) {
				legacyQueue = false;
			}
			setChanged();
			sendData();
		}
	}
}
