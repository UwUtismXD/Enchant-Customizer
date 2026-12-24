package com.uwutismxd.enchantcustomizer.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.uwutismxd.enchantcustomizer.client.NameStyler;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.Enchantment;

/** The Enchanting Infuser's list builds names its own way. Greyed out entries keep the infuser's colours. */
@Pseudo
@Mixin(targets = "fuzs.enchantinginfuser.common.client.gui.screens.inventory.EnchantmentLevelEntry", remap = false)
public abstract class EnchantmentLevelEntryMixin {
	@Shadow
	public abstract boolean isInactive();

	@ModifyReturnValue(method = "getDisplayName", at = @At("RETURN"), require = 0)
	private Component enchantcustomizer$applyStyle(Component original, Holder<Enchantment> enchantment, int maxWidth, int seed) {
		return this.isInactive() ? original : NameStyler.apply(enchantment, original);
	}
}
