package com.onehumanawa.cfhcore.foundation.optimization.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.possible_triangle.sliceanddice.recipe.CuttingProcessingRecipe;
import java.util.ArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.possible_triangle.sliceanddice.block.slicer.SlicerBlockEntity", remap = false)
abstract class SlicerRecipeMixin {
    @Shadow private ItemStack _heldItem;

    // Sequenced assembly and Create's reload-aware lookup have already run. Avoid the Kotlin
    // List<RecipeHolder> -> ArrayList<CuttingProcessingRecipe> copy before the first-match loop.
    @Inject(method = "recipeFor(Lnet/minecraft/world/item/ItemStack;)Lcom/possible_triangle/sliceanddice/recipe/CuttingProcessingRecipe;",
            at = @At(value = "NEW", target = "(I)Ljava/util/ArrayList;"), cancellable = true, require = 1, allow = 1)
    private void cfhcore$firstCuttingRecipe(ItemStack input, CallbackInfoReturnable<CuttingProcessingRecipe> cir,
            @Local(index = 4) Iterable<?> candidates) {
        if (candidates.getClass() != ArrayList.class) {
            return;
        }
        for (Object candidate : candidates) {
            // RecipeFinder's original predicate has already restricted the list to cutting recipes.
            CuttingProcessingRecipe recipe = (CuttingProcessingRecipe) ((RecipeHolder<?>) candidate).value();
            if (recipe.getIngredients().get(0).test(input)
                    && recipe.getParams().getTool().test(_heldItem)) {
                cir.setReturnValue(recipe);
                return;
            }
        }
        cir.setReturnValue(null);
    }
}
