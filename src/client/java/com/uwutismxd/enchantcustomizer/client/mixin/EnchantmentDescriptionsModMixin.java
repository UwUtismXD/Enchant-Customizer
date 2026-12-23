package com.uwutismxd.enchantcustomizer.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.uwutismxd.enchantcustomizer.client.DescriptionScroller;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Stops Enchantment Descriptions listing everything at once while the hold-a-key mode is on. */
@Pseudo
@Mixin(targets = "net.darkhax.enchdesc.common.impl.EnchantmentDescriptionsMod", remap = false)
public abstract class EnchantmentDescriptionsModMixin {
	@ModifyReturnValue(method = "canDisplayDescription", at = @At("RETURN"), require = 0)
	private static boolean enchantcustomizer$onlyShowSelected(boolean original) {
		return original && !DescriptionScroller.isEnabled();
	}
}
