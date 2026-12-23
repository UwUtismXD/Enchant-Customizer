package com.uwutismxd.enchantcustomizer.mixin;

import java.util.Map;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.uwutismxd.enchantcustomizer.CustomizableEnchantment;
import com.uwutismxd.enchantcustomizer.InfuserTable;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.Enchantment;

@Mixin(Enchantment.class)
public abstract class EnchantmentMixin implements CustomizableEnchantment {
	@Unique
	private volatile int enchantcustomizer$maxLevel;
	@Unique
	private volatile Map<Identifier, Boolean> enchantcustomizer$conflicts;
	@Unique
	private volatile Map<InfuserTable, Boolean> enchantcustomizer$infusers;

	@Override
	public void enchantcustomizer$setOverrides(int maxLevel, Map<Identifier, Boolean> conflicts, Map<InfuserTable, Boolean> infusers) {
		this.enchantcustomizer$maxLevel = maxLevel;
		this.enchantcustomizer$conflicts = conflicts;
		this.enchantcustomizer$infusers = infusers;
	}

	@Override
	public @Nullable Boolean enchantcustomizer$shownIn(InfuserTable table) {
		Map<InfuserTable, Boolean> infusers = this.enchantcustomizer$infusers;
		return infusers == null ? null : infusers.get(table);
	}

	@Override
	public Map<Identifier, Boolean> enchantcustomizer$conflicts() {
		Map<Identifier, Boolean> conflicts = this.enchantcustomizer$conflicts;
		return conflicts == null ? Map.of() : conflicts;
	}

	@ModifyReturnValue(method = "getMaxLevel", at = @At("RETURN"))
	private int enchantcustomizer$overrideMaxLevel(int original) {
		int override = this.enchantcustomizer$maxLevel;
		return override > 0 ? override : original;
	}

	@ModifyReturnValue(method = "areCompatible", at = @At("RETURN"))
	private static boolean enchantcustomizer$overrideConflict(boolean original, Holder<Enchantment> enchantment, Holder<Enchantment> other) {
		Map<Identifier, Boolean> conflicts = CustomizableEnchantment.of(enchantment).enchantcustomizer$conflicts();

		if (conflicts.isEmpty() || enchantment.equals(other)) {
			return original;
		}

		Boolean conflict = other.unwrapKey().map(key -> conflicts.get(key.identifier())).orElse(null);
		return conflict == null ? original : !conflict;
	}
}
