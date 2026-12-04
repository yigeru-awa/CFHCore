package com.onehumanawa.cfhcore.foundation.optimization.mixin;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "org.stellarvan.stellarcreateoptimization.client.waterwheel.PersistentKineticVboCache", remap = false)
abstract class StellarKineticVboMixin {
    // All three callers supply a fresh snapshot. Transfer its ownership to the queue rather than
    // copying it again, for both the tinted and untinted command creation sites.
    @Redirect(method = "queueAndReset(Lnet/createmod/catnip/render/SuperByteBuffer;Lorg/stellarvan/stellarcreateoptimization/client/waterwheel/PersistentKineticVboCache$DrawQueue;Lorg/joml/Matrix4f;ILorg/stellarvan/stellarcreateoptimization/client/waterwheel/PersistentKineticVboCache$CacheEntry;)V",
            at = @At(value = "NEW", target = "(Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;"), require = 2, allow = 2)
    private static Matrix4f cfhcore$queueOwnedPose(Matrix4fc pose) {
        return pose instanceof Matrix4f owned ? owned : new Matrix4f(pose);
    }
}
