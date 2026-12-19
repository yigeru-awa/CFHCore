package com.onehumanawa.cfhcore.foundation.optimization.mixin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.simibubi.create.foundation.recipe.trie.IntArrayTrie", remap = false)
abstract class MachineRecipeTrieMixin {
	private static final String SEARCH = "dfs(Lcom/simibubi/create/foundation/recipe/trie/IntArrayTrie$TrieNode;"
		+ "Lit/unimi/dsi/fastutil/ints/IntSet;Ljava/util/List;)V";

	/** Redirect List.addAll in dfs to avoid an array copy for empty and single-candidate leaves. */
	@Redirect(method = SEARCH, at = @At(value = "INVOKE", target = "Ljava/util/List;addAll(Ljava/util/Collection;)Z"))
	private static <V> boolean cfhcore$appendRecipeCandidates(List<V> output, Collection<? extends V> values) {
		if (output.getClass() == ArrayList.class && values.getClass() == ArrayList.class) {
			int size = values.size();
			if (size == 0) {
				return false;
			}
			if (size == 1) {
				return output.add(((List<? extends V>) values).getFirst());
			}
		}
		return output.addAll(values);
	}

	/** Redirect ObjectSet.iterator in dfs when the node supports a reusable entry. */
	@Redirect(method = SEARCH, at = @At(value = "INVOKE",
			target = "Lit/unimi/dsi/fastutil/objects/ObjectSet;iterator()Lit/unimi/dsi/fastutil/objects/ObjectIterator;"))
	private static ObjectIterator<?> cfhcore$reuseTrieEntry(ObjectSet<?> entries) {
		// Each recursive call has its own iterator and a node consumes its entry before the call.
		return entries.size() > 1 && entries instanceof Int2ObjectMap.FastEntrySet<?> fast
				? fast.fastIterator() : entries.iterator();
	}
}
