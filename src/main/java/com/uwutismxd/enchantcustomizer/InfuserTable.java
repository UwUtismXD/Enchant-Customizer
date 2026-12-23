package com.uwutismxd.enchantcustomizer;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.enchantment.Enchantment;

/** The two tables from the Enchanting Infuser mod, and the tag each one normally gets its enchantments from. */
public enum InfuserTable {
	NORMAL("in_enchanting_infuser"),
	ADVANCED("in_advanced_enchanting_infuser");

	public static final String MOD_ID = "enchantinginfuser";

	private final TagKey<Enchantment> tag;

	InfuserTable(String tag) {
		this.tag = TagKey.create(Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath(MOD_ID, tag));
	}

	public TagKey<Enchantment> tag() {
		return this.tag;
	}

	public static @Nullable InfuserTable byTag(TagKey<Enchantment> tag) {
		for (InfuserTable table : values()) {
			if (table.tag.equals(tag)) {
				return table;
			}
		}

		return null;
	}
}
