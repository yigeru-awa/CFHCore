package com.onehumanawa.cfhcore.content.precision;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.onehumanawa.cfhcore.CFHAllContentRegistries;

import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;

/** Through-shaft head mounted two blocks above a depot or belt. */
public final class OpticalHeadBlock extends HorizontalKineticBlock implements IBE<OpticalHeadEntity> {
	private static final VoxelShape BODY = Shapes.or(box(0, 3, 1, 16, 15, 15), box(1, 15, 2, 15, 16, 14),
		box(2, 2, 2, 14, 3, 14), box(6, 6, 0, 10, 10, 16));
	private static final VoxelShape SIDE = Shapes.or(box(1, 3, 0, 15, 15, 16), box(2, 15, 1, 14, 16, 15),
		box(2, 2, 2, 14, 3, 14), box(0, 6, 6, 16, 10, 10));
	private static final VoxelShape LENS = box(4, 0, 4, 12, 2, 12);
	private static final VoxelShape[] EXPOSURE = {Shapes.or(BODY, LENS), Shapes.or(SIDE, LENS)};
	private static final VoxelShape[] ANALYZER = {
		Shapes.or(BODY, box(2, 0, 5, 7, 2, 11), box(9, 0, 5, 14, 2, 11)),
		Shapes.or(SIDE, box(5, 0, 2, 11, 2, 7), box(5, 0, 9, 11, 2, 14))
	};

	public OpticalHeadBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
		var shapes = this == CFHAllContentRegistries.EXPOSURE_HEAD.get() ? EXPOSURE : ANALYZER;
		return shapes[getRotationAxis(state) == Direction.Axis.Z ? 0 : 1];
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
		lines.add(Component.translatable(getDescriptionId() + ".process"));
		lines.add(Component.translatable("cfhcore.precision.mount"));
	}

	@Override
	public Direction.Axis getRotationAxis(BlockState state) {
		return state.getValue(HORIZONTAL_FACING).getAxis();
	}

	@Override
	public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
		return face.getAxis() == getRotationAxis(state);
	}

	@Override
	public Class<OpticalHeadEntity> getBlockEntityClass() {
		return OpticalHeadEntity.class;
	}

	@Override
	public BlockEntityType<? extends OpticalHeadEntity> getBlockEntityType() {
		return CFHAllContentRegistries.OPTICAL_HEAD.get();
	}
}
