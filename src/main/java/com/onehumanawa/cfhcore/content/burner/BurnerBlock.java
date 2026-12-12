package com.onehumanawa.cfhcore.content.burner;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.onehumanawa.cfhcore.CFHAllBlockEntityTypes;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.block.IBE;

/** A forge with a through shaft and the same heat property read by Create basins and fans. */
public class BurnerBlock extends HorizontalAxisKineticBlock implements IBE<BurnerBlockEntity> {
	public static final EnumProperty<HeatLevel> HEAT_LEVEL = BlazeBurnerBlock.HEAT_LEVEL;
	private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 14, 15);

	public BurnerBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(HEAT_LEVEL, HeatLevel.SMOULDERING));
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
		lines.add(Component.translatable("cfhcore.burner.fuel").withStyle(ChatFormatting.GRAY));
		lines.add(Component.translatable("cfhcore.burner.cake").withStyle(ChatFormatting.GOLD));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(HEAT_LEVEL);
		super.createBlockStateDefinition(builder);
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
		super.onPlace(state, level, pos, old, moving);
		if (!level.isClientSide && level.getBlockEntity(pos.above()) instanceof BasinBlockEntity basin) {
			basin.notifyChangeOfContents();
		}
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
			Player player, InteractionHand hand, BlockHitResult hit) {
		return onBlockEntityUseItemOn(level, pos, be -> be.tryInsertFuel(player, hand, stack));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
			Player player, BlockHitResult hit) {
		if (!player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS;
		}
		return onBlockEntityUse(level, pos, burner -> {
			ItemStack container = burner.takeContainer(level.isClientSide);
			if (container.isEmpty()) {
				return InteractionResult.PASS;
			}
			if (!level.isClientSide && !player.getInventory().add(container)) {
				player.drop(container, false);
			}
			return InteractionResult.sidedSuccess(level.isClientSide);
		});
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
		if (!level.isClientSide && !moving && !next.is(this)) {
			withBlockEntityDo(level, pos, burner -> Block.popResource(level, pos, burner.takeContainer(false)));
		}
		super.onRemove(state, level, pos, next, moving);
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		HeatLevel heat = state.getValue(HEAT_LEVEL);
		if (!heat.isAtLeast(HeatLevel.FADING)) {
			return;
		}
		double x = pos.getX() + 0.5;
		double z = pos.getZ() + 0.5;
		if (random.nextInt(10) == 0) {
			level.playLocalSound(x, pos.getY() + 0.5, z, SoundEvents.CAMPFIRE_CRACKLE,
				SoundSource.BLOCKS, 0.5F, 0.6F + random.nextFloat() * 0.7F, false);
		}
		boolean covered = !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
		if (!covered && random.nextBoolean()) {
			level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 0.95, z, 0, 0.04, 0);
		}
		double angle = random.nextDouble() * Math.PI * 2;
		double radius = covered ? 0.55 : 0.24;
		var flame = heat == HeatLevel.SEETHING ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME;
		level.addParticle(flame, x + Math.cos(angle) * radius, pos.getY() + 0.87,
			z + Math.sin(angle) * radius, 0, covered ? 0.01 : 0.04, 0);
	}

	@Override
	public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
		if (state.getValue(HEAT_LEVEL).isAtLeast(HeatLevel.FADING) && entity instanceof LivingEntity) {
			entity.hurt(level.damageSources().campfire(), 1.0F);
		}
		super.entityInside(state, level, pos, entity);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return Math.max(0, state.getValue(HEAT_LEVEL).ordinal() - 1);
	}

	@Override
	public Class<BurnerBlockEntity> getBlockEntityClass() {
		return BurnerBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends BurnerBlockEntity> getBlockEntityType() {
		return CFHAllBlockEntityTypes.BURNER.get();
	}
}
