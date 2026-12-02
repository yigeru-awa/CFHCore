package com.onehumanawa.cfhcore.foundation.optimization.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.onehumanawa.cfhcore.foundation.optimization.algorithm.AcousticRayAngles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Replaces only the fixed direction calculations, not ray traversal or audio effects. */
@Pseudo
@Mixin(targets = "com.sonicether.soundphysics.SoundPhysics", remap = false)
abstract class SoundPhysicsRayMixin {
    private static final String EVALUATE = "evaluateEnvironment(IDDDLnet/minecraft/sounds/SoundSource;Lnet/minecraft/resources/ResourceLocation;F)Lnet/minecraft/world/phys/Vec3;";

    // Verified against SPR 1.5.2 bytecode: 34 = ray count, 41 = ray loop index.
    @Redirect(method = EVALUATE, at = @At(value = "INVOKE", target = "Ljava/lang/Math;asin(D)D"), require = 1, allow = 1)
    private static double cfhcore$latitude(double input, @Local(index = 34) int count, @Local(index = 41) int ray) {
        return AcousticRayAngles.supports(count, ray) ? AcousticRayAngles.asinLatitude(count, ray) : Math.asin(input);
    }

    @Redirect(method = EVALUATE, at = @At(value = "INVOKE", target = "Ljava/lang/Math;cos(D)D", ordinal = 0), require = 1, allow = 1)
    private static double cfhcore$cosLatitudeX(double input, @Local(index = 34) int count, @Local(index = 41) int ray) {
        return AcousticRayAngles.supports(count, ray) ? AcousticRayAngles.cosLatitude(count, ray) : Math.cos(input);
    }

    @Redirect(method = EVALUATE, at = @At(value = "INVOKE", target = "Ljava/lang/Math;cos(D)D", ordinal = 2), require = 1, allow = 1)
    private static double cfhcore$cosLatitudeY(double input, @Local(index = 34) int count, @Local(index = 41) int ray) {
        return AcousticRayAngles.supports(count, ray) ? AcousticRayAngles.cosLatitude(count, ray) : Math.cos(input);
    }

    @Redirect(method = EVALUATE, at = @At(value = "INVOKE", target = "Ljava/lang/Math;cos(D)D", ordinal = 1), require = 1, allow = 1)
    private static double cfhcore$cosLongitude(double input, @Local(index = 34) int count, @Local(index = 41) int ray) {
        return AcousticRayAngles.supports(count, ray) ? AcousticRayAngles.cosLongitude(ray) : Math.cos(input);
    }

    @Redirect(method = EVALUATE, at = @At(value = "INVOKE", target = "Ljava/lang/Math;sin(D)D", ordinal = 0), require = 1, allow = 1)
    private static double cfhcore$sinLongitude(double input, @Local(index = 34) int count, @Local(index = 41) int ray) {
        return AcousticRayAngles.supports(count, ray) ? AcousticRayAngles.sinLongitude(ray) : Math.sin(input);
    }

    @Redirect(method = EVALUATE, at = @At(value = "INVOKE", target = "Ljava/lang/Math;sin(D)D", ordinal = 1), require = 1, allow = 1)
    private static double cfhcore$sinLatitude(double input, @Local(index = 34) int count, @Local(index = 41) int ray) {
        return AcousticRayAngles.supports(count, ray) ? AcousticRayAngles.sinLatitude(count, ray) : Math.sin(input);
    }
}
