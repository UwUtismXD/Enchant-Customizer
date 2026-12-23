package com.uwutismxd.enchantcustomizer.mixin.infuser;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.uwutismxd.enchantcustomizer.CustomizableEnchantment;
import com.uwutismxd.enchantcustomizer.InfuserTable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.enchantment.Enchantment;

/** Changes which enchantments an infuser starts from. It still filters them by what fits the item afterwards. */
@Pseudo
@Mixin(targets = "fuzs.enchantinginfuser.common.util.ModEnchantmentHelper", remap = false)
public abstract class ModEnchantmentHelperMixin {
	@ModifyExpressionValue(
			method = "getEnchantmentsForItem",
			at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;flatMap(Ljava/util/function/Function;)Ljava/util/stream/Stream;"),
			require = 0
	)
	private static Stream<Holder<Enchantment>> enchantcustomizer$chooseEnchantments(
			Stream<Holder<Enchantment>> original,
			@Local(argsOnly = true) RegistryAccess registries,
			@Local(argsOnly = true) TagKey<Enchantment> tag
	) {
		InfuserTable table = InfuserTable.byTag(tag);

		if (table == null) {
			return original;
		}

		Set<Holder<Enchantment>> defaults = original.collect(Collectors.toSet());
		return registries.lookupOrThrow(Registries.ENCHANTMENT).listElements()
				.filter(enchantment -> {
					Boolean shown = CustomizableEnchantment.of(enchantment).enchantcustomizer$shownIn(table);
					return shown != null ? shown : defaults.contains(enchantment);
				})
				.map(enchantment -> enchantment);
	}
}
