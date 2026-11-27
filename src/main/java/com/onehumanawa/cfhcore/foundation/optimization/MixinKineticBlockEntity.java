package com.onehumanawa.cfhcore.foundation.optimization;

import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Create 动力网络成员同步的热路径重构（功能完全等价）。
 *
 * <p>原实现 {@code updateFromNetwork} 无条件调用 {@code setChanged()}，
 * 也就是每一次网络容量/应力刷新都会把方块实体所在区块标记为脏。
 * 大型机械工厂里每次网络更新会遍历全部成员，等于每 tick 成百上千次无意义的区块脏标记，
 * 直接导致区块保存（写盘）压力上升，是服务端 mspt 的实际来源之一。
 *
 * <p>重构后：只有当 capacity / stress / networkSize 三者中至少一个真正变化时才标记区块脏。
 * 这三者正是被序列化到 NBT 的内容，数值不变时 NBT 也不变，因此跳过 setChanged 不影响任何存档结果，
 * 过载状态（overStressed）变化时仍然照旧触发 onSpeedChanged + sendData。
 */
@Mixin(KineticBlockEntity.class)
public abstract class MixinKineticBlockEntity extends KineticBlockEntity {

    @Shadow
    private int networkSize;

    protected MixinKineticBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Overwrite
    public void updateFromNetwork(float maxStress, float currentStress, int networkSize) {
        this.networkDirty = false;

        boolean valuesChanged = this.capacity != maxStress
                || this.stress != currentStress
                || this.networkSize != networkSize;

        this.capacity = maxStress;
        this.stress = currentStress;
        this.networkSize = networkSize;

        boolean overStressed = maxStress < currentStress && IRotate.StressImpact.isEnabled();

        // 只有真正变化的数值才需要写盘，数值不变时区块内容也没有变化
        if (valuesChanged) {
            this.setChanged();
        }

        if (overStressed != this.overStressed) {
            float prevSpeed = this.getSpeed();
            this.overStressed = overStressed;
            this.onSpeedChanged(prevSpeed);
            this.sendData();
        }
    }
}
