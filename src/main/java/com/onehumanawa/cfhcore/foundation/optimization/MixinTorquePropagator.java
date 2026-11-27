package com.onehumanawa.cfhcore.foundation.optimization;

import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.TorquePropagator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import java.util.HashMap;
import java.util.Map;

/**
 * Create 动力网络注册表的热路径重构（功能完全等价）。
 *
 * <p>原实现 {@code getOrCreateNetworkFor} 用 {@code containsKey} + {@code get} 两次哈希查找，
 * 而这个方法在每个动力方块实体的 tick（网络脏标记时）、挂接与移除时都会被调用。
 *
 * <p>重构后：一次 {@code get} 命中即返回，未命中时创建并写入。语义完全一致。
 */
@Mixin(TorquePropagator.class)
public abstract class MixinTorquePropagator extends TorquePropagator {

    /** Create 的包级静态网络表，Mixin 直接影子化该字段以访问。 */
    @Shadow
    static Map<LevelAccessor, Map<Long, KineticNetwork>> networks;

    protected MixinTorquePropagator() {
        super();
    }

    @Overwrite
    public KineticNetwork getOrCreateNetworkFor(KineticBlockEntity be) {
        Long id = be.network;
        Map<Long, KineticNetwork> map = networks.computeIfAbsent(be.getLevel(), $ -> new HashMap<>());
        if (id == null) {
            return null;
        }

        // 单次查找取代 containsKey + get
        KineticNetwork network = map.get(id);
        if (network == null) {
            network = new KineticNetwork();
            network.id = be.network;
            map.put(id, network);
        }

        return network;
    }
}
