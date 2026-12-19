package com.onehumanawa.cfhcore.compat.emi;

import com.onehumanawa.cfhcore.foundation.integration.ConditionalMixinPlugin;

/** EMI may include its JEMI classes even when the JEI API is absent. Keep both tag hooks out of that case. */
public final class EmiMixinPlugin extends ConditionalMixinPlugin {
	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		return findMod("emi") != null && (!mixinClassName.contains(".mixin.jemi.") || findMod("jei") != null);
	}
}
