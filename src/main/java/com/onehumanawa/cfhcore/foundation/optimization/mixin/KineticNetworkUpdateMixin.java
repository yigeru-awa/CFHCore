package com.onehumanawa.cfhcore.foundation.optimization.mixin;

import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = KineticNetwork.class, remap = false)
abstract class KineticNetworkUpdateMixin {
    @Shadow public Map<KineticBlockEntity, Float> members;
    @Shadow public Map<KineticBlockEntity, Float> sources;
    @Shadow private float unloadedCapacity;
    @Shadow private float unloadedStress;
    @Shadow public abstract float getActualCapacityOf(KineticBlockEntity member);
    @Shadow public abstract float getActualStressOf(KineticBlockEntity member);

    @Inject(method = "calculateStress()F", at = @At("HEAD"), cancellable = true)
    private void cfhcore$sumStress(CallbackInfoReturnable<Float> cir) {
        if (KineticNetwork.class.equals(getClass()) && members.getClass() == HashMap.class) {
            float present = cfhcore$sumEntries(members, false);
            cir.setReturnValue(present + unloadedStress);
        }
    }

    @Inject(method = "calculateCapacity()F", at = @At("HEAD"), cancellable = true)
    private void cfhcore$sumCapacity(CallbackInfoReturnable<Float> cir) {
        if (KineticNetwork.class.equals(getClass()) && sources.getClass() == HashMap.class) {
            float present = cfhcore$sumEntries(sources, true);
            cir.setReturnValue(present + unloadedCapacity);
        }
    }

    @Unique
    private float cfhcore$sumEntries(Map<KineticBlockEntity, Float> entries, boolean capacity) {
        float present = 0.0F;
        // HashMap's key and entry iterators traverse the same nodes in the same order.
        var iterator = entries.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            var member = entry.getKey();
            if (member.getLevel().getBlockEntity(member.getBlockPos()) != member) {
                iterator.remove();
            } else if (entries != (capacity ? sources : members)) {
                present += capacity ? getActualCapacityOf(member) : getActualStressOf(member);
            } else {
                float base = entry.getValue();
                float speed = capacity ? member.getGeneratedSpeed() : member.getTheoreticalSpeed();
                present += base * Math.abs(speed);
            }
        }
        return present;
    }

    @Inject(method = "remove(Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;keySet()Ljava/util/Set;"), cancellable = true)
    private void cfhcore$markNextDirty(KineticBlockEntity removed, CallbackInfo ci) {
        if (members.getClass() == HashMap.class) {
            var iterator = members.keySet().iterator();
            if (iterator.hasNext()) {
                Objects.requireNonNull(iterator.next()).networkDirty = true;
            }
            ci.cancel();
        }
    }
}
