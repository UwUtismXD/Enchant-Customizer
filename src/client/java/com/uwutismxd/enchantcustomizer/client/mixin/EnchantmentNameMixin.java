package com.uwutismxd.enchantcustomizer.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.uwutismxd.enchantcustomizer.client.NameStyler;

import org.spongepowered.asm.mixin.Mixin;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Wraps the whole method because some mods (like Unlimited Enchantments) rebuild the name and return early,
 * which would skip anything injected at the end.
 */
@Mixin(value = Enchantment.class, priority = 2000)
public abstract class EnchantmentNameMixin {
	@WrapMethod(method = "getFullname")
	private static Component enchantcustomizer$applyStyle(Holder<Enchantment> enchantment, int level, Operation<Component> original) {
		return NameStyler.apply(enchantment, original.call(enchantment, level));
	}
}
