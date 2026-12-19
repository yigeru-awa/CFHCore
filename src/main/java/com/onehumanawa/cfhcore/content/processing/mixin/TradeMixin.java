package com.onehumanawa.cfhcore.content.processing.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffers;

import com.onehumanawa.cfhcore.content.processing.RetiredItems;

@Mixin(AbstractVillager.class)
abstract class TradeMixin {
	/** At AbstractVillager.getOffers RETURN, filter generated and restored offers before sending them to players. */
	@Inject(method = "getOffers", at = @At("RETURN"))
	private void cfhcore$offers(CallbackInfoReturnable<MerchantOffers> result) {
		var offers = result.getReturnValue();
		offers.removeIf(offer -> RetiredItems.blocked(offer.getResult()) || RetiredItems.blocked(offer.getBaseCostA())
			|| RetiredItems.blocked(offer.getCostB()));
		offers.forEach(offer -> RetiredItems.stripMagic(offer.getResult()));
	}
}
