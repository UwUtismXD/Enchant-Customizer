package com.uwutismxd.enchantcustomizer.mixin;

import java.util.Map;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.uwutismxd.enchantcustomizer.CustomizableEnchantment;
import com.uwutismxd.enchantcustomizer.InfuserTable;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.Enchantment;

/** Wraps whole methods so other mods that return early can't skip the player's settings. */
@Mixin(value = Enchantment.class, priority = 2000)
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
	public int enchantcustomizer$maxLevelOverride() {
		return this.enchantcustomizer$maxLevel;
	}

	@Override
	public Map<Identifier, Boolean> enchantcustomizer$conflicts() {
		Map<Identifier, Boolean> conflicts = this.enchantcustomizer$conflicts;
		return conflicts == null ? Map.of() : conflicts;
	}

	@WrapMethod(method = "getMaxLevel")
	private int enchantcustomizer$overrideMaxLevel(Operation<Integer> original) {
		int override = this.enchantcustomizer$maxLevel;
		return override > 0 ? override : original.call();
	}

	@WrapMethod(method = "areCompatible")
	private static boolean enchantcustomizer$overrideConflict(Holder<Enchantment> enchantment, Holder<Enchantment> other, Operation<Boolean> original) {
		Map<Identifier, Boolean> conflicts = CustomizableEnchantment.of(enchantment).enchantcustomizer$conflicts();

		if (!conflicts.isEmpty() && !enchantment.equals(other)) {
			Boolean conflict = other.unwrapKey().map(key -> conflicts.get(key.identifier())).orElse(null);

			if (conflict != null) {
				return !conflict;
			}
		}

		return original.call(enchantment, other);
	}
}
