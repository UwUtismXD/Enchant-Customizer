package com.uwutismxd.enchantcustomizer.mixin.infuser;

import java.util.Collection;
import java.util.Set;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The infuser divides its prices by the total cost of the vanilla enchantments on offer. If all of those are hidden
 * that's zero and everything costs billions of levels, so use the total of the modded ones instead.
 */
@Pseudo
@Mixin(targets = "fuzs.enchantinginfuser.common.world.inventory.InfuserMenu", remap = false)
public abstract class InfuserMenuMixin {
	@WrapOperation(
			method = "getScaledEnchantmentCosts",
			at = @At(value = "INVOKE", target = "Lfuzs/enchantinginfuser/common/util/EnchantmentCostHelper;getScalingEnchantmentCosts(Ljava/util/Collection;Ljava/util/Collection;)I"),
			require = 0
	)
	private int enchantcustomizer$avoidDividingByZero(Collection<?> enchantments, Collection<String> namespaces, Operation<Integer> original) {
		int costs = original.call(enchantments, namespaces);
		return costs > 0 ? costs : Math.max(1, original.call(enchantments, Set.of()));
	}
}
