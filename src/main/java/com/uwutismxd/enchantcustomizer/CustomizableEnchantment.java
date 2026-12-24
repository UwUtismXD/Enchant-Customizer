package com.uwutismxd.enchantcustomizer;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.Enchantment;

/** Added to every {@link Enchantment} by EnchantmentMixin. */
public interface CustomizableEnchantment {
	/**
	 * @param maxLevel  new max level, or 0 to keep the default
	 * @param conflicts other enchantment -> whether it conflicts with this one; missing means default
	 * @param infusers  infuser -> whether it offers this enchantment; missing means default
	 */
	void enchantcustomizer$setOverrides(int maxLevel, Map<Identifier, Boolean> conflicts, Map<InfuserTable, Boolean> infusers);

	/** @return the max level someone picked, or 0 if it's the default */
	int enchantcustomizer$maxLevelOverride();

	Map<Identifier, Boolean> enchantcustomizer$conflicts();

	/** @return whether the infuser offers this enchantment, or null for the default */
	@Nullable Boolean enchantcustomizer$shownIn(InfuserTable table);

	static CustomizableEnchantment of(Holder<Enchantment> enchantment) {
		return (CustomizableEnchantment) (Object) enchantment.value();
	}
}
