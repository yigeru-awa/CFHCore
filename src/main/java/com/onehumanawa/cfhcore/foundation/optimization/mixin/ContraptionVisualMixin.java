package com.onehumanawa.cfhcore.foundation.optimization.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.onehumanawa.cfhcore.foundation.optimization.algorithm.ContraptionLightSections;
import dev.engine_room.flywheel.api.visual.SectionTrackedVisual.SectionCollector;
import it.unimi.dsi.fastutil.longs.LongSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.contraptions.render.ContraptionVisual", remap = false)
abstract class ContraptionVisualMixin {
    @Shadow protected SectionCollector sectionCollector;

    // Keep Create's AABB, boundary-change test and min/max writes; replace only set construction.
    @Inject(method = "checkAndUpdateLightSections()V", at = @At(value = "NEW", target = "it/unimi/dsi/fastutil/longs/LongArraySet"),
            cancellable = true, require = 1, allow = 1)
    private void cfhcore$collectLightSections(CallbackInfo ci,
            @Local(index = 2) int minX, @Local(index = 3) int minY, @Local(index = 4) int minZ,
            @Local(index = 5) int maxX, @Local(index = 6) int maxY, @Local(index = 7) int maxZ) {
        LongSet sections = ContraptionLightSections.collect(minX, minY, minZ, maxX, maxY, maxZ);
        if (sections != null) {
            sectionCollector.sections(sections);
            ci.cancel();
        }
    }
}
