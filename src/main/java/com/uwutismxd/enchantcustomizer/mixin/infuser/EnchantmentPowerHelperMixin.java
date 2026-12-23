package com.uwutismxd.enchantcustomizer.mixin.infuser;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import org.apache.commons.lang3.math.Fraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The infuser compares each enchantment to the weakest and strongest ones on offer. When those are the same, e.g. only
 * Mending is left for an item, it divides by zero. Treat it like any other max level enchantment: full power needed.
 */
@Pseudo
@Mixin(targets = "fuzs.enchantinginfuser.common.util.EnchantmentPowerHelper", remap = false)
public abstract class EnchantmentPowerHelperMixin {
	@WrapOperation(
			method = "getRelativePowerForLevel",
			at = @At(value = "INVOKE", target = "Lorg/apache/commons/lang3/math/Fraction;getFraction(II)Lorg/apache/commons/lang3/math/Fraction;"),
			require = 0
	)
	private static Fraction enchantcustomizer$avoidDividingByZero(
			int numerator, int denominator, Operation<Fraction> original, @Local(argsOnly = true) int enchantmentLevel
	) {
		if (denominator == 0) {
			return enchantmentLevel > 0 ? Fraction.ONE : Fraction.ZERO;
		}

		return original.call(numerator, denominator);
	}
}
