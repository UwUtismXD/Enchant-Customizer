package com.uwutismxd.enchantcustomizer.client;

import java.util.ArrayList;
import java.util.List;

import com.uwutismxd.enchantcustomizer.client.mixin.ClientLanguageAccessor;
import org.jspecify.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.Enchantment;

/** Finds descriptions using the translation keys that the Enchantment Descriptions mod and most enchantment mods share. */
public final class Descriptions {
	private static final List<String> SUFFIXES = List.of("desc", "description", "info");

	private Descriptions() {
	}

	static String key(Identifier enchantment) {
		return "enchantment." + enchantment.getNamespace() + "." + enchantment.getPath() + ".desc";
	}

	/** The text to show, with the player's edits. */
	public static @Nullable String get(Holder<Enchantment> enchantment, int level) {
		String custom = enchantment.unwrapKey().map(key -> LookSettings.current().descriptions().get(key.identifier())).orElse(null);
		return custom != null ? custom : getDefault(enchantment, level);
	}

	/** The text from whichever mod provides it, ignoring the player's edits. */
	static @Nullable String getDefault(Holder<Enchantment> enchantment, int level) {
		if (!(Language.getInstance() instanceof ClientLanguageAccessor language)) {
			return null;
		}

		for (String key : keys(enchantment, level)) {
			String text = language.enchantcustomizer$storage().get(key);

			if (text != null) {
				return text;
			}
		}

		return null;
	}

	private static List<String> keys(Holder<Enchantment> enchantment, int level) {
		List<String> bases = new ArrayList<>();
		enchantment.unwrapKey().ifPresent(key ->
				bases.add("enchantment." + key.identifier().getNamespace() + "." + key.identifier().getPath() + "."));

		if (enchantment.value().description().getContents() instanceof TranslatableContents name) {
			bases.add(name.getKey() + ".");
		}

		List<String> keys = new ArrayList<>();

		for (String base : bases) {
			for (String suffix : SUFFIXES) {
				keys.add(base + suffix);
				keys.add(base + suffix + "." + level);
			}
		}

		return keys;
	}
}
