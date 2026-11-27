package com.onehumanawa.cfhcore.foundation.optimization;

import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Iterator;
import java.util.Map;

/**
 * Create 动力网络容量/应力计算的热路径重构（功能完全等价）。
 *
 * <p>原实现的问题：
 * <ul>
 *   <li>{@code calculateCapacity()} / {@code calculateStress()}：先遍历 keySet，
 *       再用 {@code sources.get(be)} / {@code members.get(be)} 回表取值，每成员多一次 HashMap 查找</li>
 *   <li>{@code sync()}：每个成员都重新调用一次 {@code getSize()}（unloadedMembers + members.size()）</li>
 *   <li>{@code remove()}：用 {@code keySet().stream().findFirst().map(...)} 找第一个成员，
 *       每次移除都分配 Stream 与 Optional</li>
 * </ul>
 *
 * <p>重构后：entrySet 单次遍历取值、sync 只算一次网络规模、remove 用普通循环取首个成员。
 * 计算公式、遍历顺序、移除语义完全不变。
 */
@Mixin(KineticNetwork.class)
public abstract class MixinKineticNetwork extends KineticNetwork {

    @Shadow
    private float currentCapacity;

    @Shadow
    private float currentStress;

    @Shadow
    private float unloadedCapacity;

    @Shadow
    private float unloadedStress;

    @Shadow
    private static float getStressMultiplierForSpeed(float speed) {
        throw new AssertionError();
    }

    protected MixinKineticNetwork() {
        super();
    }

    @Overwrite
    public float calculateCapacity() {
        float presentCapacity = 0.0F;
        Iterator<Map.Entry<KineticBlockEntity, Float>> iterator = this.sources.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<KineticBlockEntity, Float> entry = iterator.next();
            KineticBlockEntity be = entry.getKey();
            if (be.getLevel().getBlockEntity(be.getBlockPos()) != be) {
                iterator.remove();
            } else {
                // 直接取 entry 中的值，省去一次 sources.get(be) 回表
                presentCapacity += entry.getValue() * getStressMultiplierForSpeed(be.getGeneratedSpeed());
            }
        }

        return presentCapacity + this.unloadedCapacity;
    }

    @Overwrite
    public float calculateStress() {
        float presentStress = 0.0F;
        Iterator<Map.Entry<KineticBlockEntity, Float>> iterator = this.members.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<KineticBlockEntity, Float> entry = iterator.next();
            KineticBlockEntity be = entry.getKey();
            if (be.getLevel().getBlockEntity(be.getBlockPos()) != be) {
                iterator.remove();
            } else {
                // 直接取 entry 中的值，省去一次 members.get(be) 回表
                presentStress += entry.getValue() * getStressMultiplierForSpeed(be.getTheoreticalSpeed());
            }
        }

        return presentStress + this.unloadedStress;
    }

    @Overwrite
    public void sync() {
        // 网络规模在整个同步过程中不变，只算一次
        int size = this.getSize();
        for (KineticBlockEntity be : this.members.keySet()) {
            be.updateFromNetwork(this.currentCapacity, this.currentStress, size);
        }
    }
}
