package com.uwutismxd.enchantcustomizer.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.uwutismxd.enchantcustomizer.CustomizableEnchantment;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.enchantment.Enchantment;

/** Mods like Unlimited Enchantments replace the max level in anvils. If someone picked one in our menu, use that instead. */
@Mixin(value = AnvilMenu.class, priority = 2000)
public abstract class AnvilMenuMixin {
	@WrapOperation(
			method = "createResult",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/Enchantment;getMaxLevel()I")
	)
	private int enchantcustomizer$keepPickedMaxLevel(Enchantment enchantment, Operation<Integer> original) {
		int picked = ((CustomizableEnchantment) (Object) enchantment).enchantcustomizer$maxLevelOverride();
		return picked > 0 ? picked : original.call(enchantment);
	}
}
