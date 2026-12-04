package com.onehumanawa.cfhcore.foundation.optimization.mixin;

import com.onehumanawa.cfhcore.foundation.optimization.algorithm.IndexedCombinedInventory;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "dev.lopyluna.dndecor.content.blocks.container.DyedContainerBE", remap = false)
abstract class DyedContainerInventoryMixin {
    @Redirect(method = "initCapability()V",
            at = @At(value = "NEW", target = "([Lnet/neoforged/neoforge/items/IItemHandlerModifiable;)Lnet/neoforged/neoforge/items/wrapper/CombinedInvWrapper;"),
            require = 1, allow = 1)
    private CombinedInvWrapper cfhcore$indexedInventory(IItemHandlerModifiable[] handlers) {
        return IndexedCombinedInventory.create(handlers);
    }
}
