package com.uwutismxd.enchantcustomizer.client.mixin;

import java.util.function.Consumer;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.uwutismxd.enchantcustomizer.client.DescriptionScroller;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

@Mixin(ItemEnchantments.class)
public abstract class ItemEnchantmentsMixin {
	@WrapOperation(method = "addToTooltip", at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
	private void enchantcustomizer$describeSelected(
			Consumer<Component> tooltip, Object line, Operation<Void> original, @Local Holder<Enchantment> enchantment
	) {
		DescriptionScroller.addLine((ItemEnchantments) (Object) this, enchantment, (Component) line, text -> original.call(tooltip, text));
	}
}
