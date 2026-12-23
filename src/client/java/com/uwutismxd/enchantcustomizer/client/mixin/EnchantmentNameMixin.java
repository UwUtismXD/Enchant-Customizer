package com.uwutismxd.enchantcustomizer.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.uwutismxd.enchantcustomizer.client.LookSettings;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.enchantment.Enchantment;

@Mixin(Enchantment.class)
public abstract class EnchantmentNameMixin {
	@ModifyReturnValue(method = "getFullname", at = @At("RETURN"))
	private static Component enchantcustomizer$applyStyle(Component original, Holder<Enchantment> enchantment, int level) {
		Style style = enchantment.unwrapKey().map(key -> LookSettings.current().styles().get(key.identifier())).orElse(null);
		return style == null ? original : original.copy().setStyle(style.applyTo(original.getStyle()));
	}
}
