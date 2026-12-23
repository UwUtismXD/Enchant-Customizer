package com.uwutismxd.enchantcustomizer.client;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.Enchantment;

/** Unsaved colours and descriptions. */
final class LookDraft {
	private final LookSettings base = LookSettings.current();
	private final Map<Identifier, Style> styles = new HashMap<>(this.base.styles());
	private final Map<Identifier, String> descriptions = new HashMap<>(this.base.descriptions());
	private boolean holdToDescribe = this.base.holdToDescribe();

	Style style(Holder.Reference<Enchantment> enchantment) {
		return this.styles.getOrDefault(id(enchantment), Style.EMPTY);
	}

	void setStyle(Holder.Reference<Enchantment> enchantment, Style style) {
		if (style.isEmpty()) {
			this.styles.remove(id(enchantment));
		} else {
			this.styles.put(id(enchantment), style);
		}
	}

	String description(Holder.Reference<Enchantment> enchantment) {
		return this.descriptions.getOrDefault(id(enchantment), defaultDescription(enchantment));
	}

	/** Clearing the text brings the default back. */
	void setDescription(Holder.Reference<Enchantment> enchantment, String description) {
		if (description.isBlank() || description.equals(defaultDescription(enchantment))) {
			this.descriptions.remove(id(enchantment));
		} else {
			this.descriptions.put(id(enchantment), description);
		}
	}

	private static String defaultDescription(Holder.Reference<Enchantment> enchantment) {
		String text = Descriptions.getDefault(enchantment, 1);
		return text == null ? "" : text;
	}

	boolean holdToDescribe() {
		return this.holdToDescribe;
	}

	void setHoldToDescribe(boolean holdToDescribe) {
		this.holdToDescribe = holdToDescribe;
	}

	boolean isDescriptionChanged(Holder.Reference<Enchantment> enchantment) {
		return this.descriptions.containsKey(id(enchantment));
	}

	boolean isChanged(Holder.Reference<Enchantment> enchantment) {
		return this.styles.containsKey(id(enchantment)) || this.isDescriptionChanged(enchantment);
	}

	void reset(Holder.Reference<Enchantment> enchantment) {
		this.styles.remove(id(enchantment));
		this.descriptions.remove(id(enchantment));
	}

	void resetAll() {
		this.styles.clear();
		this.descriptions.clear();
	}

	boolean hasAny() {
		return !this.styles.isEmpty() || !this.descriptions.isEmpty();
	}

	boolean isDirty() {
		return !this.toSettings().equals(this.base);
	}

	LookSettings toSettings() {
		return new LookSettings(this.styles, this.descriptions, this.holdToDescribe);
	}

	private static Identifier id(Holder.Reference<Enchantment> enchantment) {
		return enchantment.key().identifier();
	}
}
