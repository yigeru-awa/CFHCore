package com.onehumanawa.cfhcore.compat.emi.client;

import com.onehumanawa.cfhcore.content.processing.RetiredItems;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;

@EmiEntrypoint
public final class ProcessingPlugin implements EmiPlugin {
	@Override
	public void register(EmiRegistry registry) {
		registry.removeEmiStacks(stack -> RetiredItems.blocked(stack.getId())
			|| RetiredItems.blocked(stack.getItemStack()));
	}
}
