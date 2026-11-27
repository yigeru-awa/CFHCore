package com.onehumanawa.cfhcore.foundation.optimization;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.kinetics.belt.transport.BeltMovementHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Create 传送带方块实体的每 tick 热路径重构（功能完全等价）。
 *
 * <p>原实现每 tick 的开销：
 * <ol>
 *   <li>{@code this.level.getBlockState(this.worldPosition)} — 每 tick 一次区块查询</li>
 *   <li>{@code new ArrayList<>()} — 每 tick 一次临时集合分配，乘客全部保留时纯属浪费</li>
 *   <li>{@code toRemove.forEach(this.passengers::remove)} — 第二次遍历 HashMap</li>
 *   <li>{@code this.getBlockState().getValue(BeltBlock.SLOPE)} — 每个乘客一次属性表查找</li>
 *   <li>捕获 lambda 的隐式对象分配</li>
 * </ol>
 *
 * <p>重构后：使用方块实体自身缓存的 BlockState（由 LevelChunk 同步维护）、
 * 迭代器直接移除乘客、SLOPE 读取提到循环外、去掉捕获 lambda。
 * 行为与原实现逐条对应，传送带运输、卸载、掉落逻辑完全不变。
 */
@Mixin(BeltBlockEntity.class)
public abstract class MixinBeltBlockEntity extends BeltBlockEntity {

    protected MixinBeltBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Overwrite
    public void tick() {
        if (this.beltLength == 0) {
            BeltBlock.initBelt(this.level, this.worldPosition);
        }

        super.tick();

        // 用方块实体缓存的 BlockState 取代每 tick 的 world.getBlockState(pos) 区块查询
        if (!AllBlocks.BELT.has(this.getBlockState())) {
            return;
        }

        this.initializeItemHandler();
        if (!this.isController()) {
            return;
        }

        this.invalidateRenderBoundingBox();
        this.getInventory().tick();

        if (this.getSpeed() == 0.0F) {
            return;
        }

        if (this.passengers == null) {
            this.passengers = new HashMap<>();
        }

        // SLOPE 属性每个乘客读一次 -> 提到循环外，每 tick 只读一次
        int leaveThreshold = this.getBlockState().getValue(BeltBlock.SLOPE) != BeltSlope.HORIZONTAL ? 3 : 1;

        // 迭代器直接移除乘客，取代「临时 ArrayList + 二次遍历」
        Iterator<Map.Entry<Entity, BeltMovementHandler.TransportedEntityInfo>> iterator =
                this.passengers.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Entity, BeltMovementHandler.TransportedEntityInfo> entry = iterator.next();
            Entity entity = entry.getKey();
            BeltMovementHandler.TransportedEntityInfo info = entry.getValue();

            boolean canBeTransported = BeltMovementHandler.canBeTransported(entity);
            boolean leftTheBelt = info.getTicksSinceLastCollision() > leaveThreshold;

            if (canBeTransported && !leftTheBelt) {
                info.tick();
                BeltMovementHandler.transportEntity(this, entity, info);
            } else {
                iterator.remove();
            }
        }
    }
}
