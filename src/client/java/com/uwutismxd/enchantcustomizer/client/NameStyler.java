package com.uwutismxd.enchantcustomizer.client;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.enchantment.Enchantment;

/** Puts the player's colour and formatting on an enchantment's name. */
public final class NameStyler {
	private static final char LEGACY_CODE = '\u00a7';

	private NameStyler() {
	}

	public static Component apply(Holder<Enchantment> enchantment, Component name) {
		Style custom = enchantment.unwrapKey().map(key -> LookSettings.current().styles().get(key.identifier())).orElse(null);

		if (custom == null) {
			return name;
		}

		MutableComponent result = withoutOwnStyle(name, custom);
		return result.setStyle(custom.applyTo(result.getStyle()));
	}

	/** Some names have colours on their inner parts, which would win over the one we put on the whole name. */
	private static MutableComponent withoutOwnStyle(Component part, Style custom) {
		MutableComponent result = MutableComponent.create(part.getContents());

		if (custom.getColor() != null) {
			String text = result.getString();

			if (text.indexOf(LEGACY_CODE) >= 0) {
				result = Component.literal(ChatFormatting.stripFormatting(text));
			}
		}

		Style style = part.getStyle();

		if (custom.getColor() != null) {
			style = style.withColor((TextColor) null);
		}

		if (custom.isBold()) {
			style = style.withBold(null);
		}

		if (custom.isItalic()) {
			style = style.withItalic(null);
		}

		if (custom.isUnderlined()) {
			style = style.withUnderlined(null);
		}

		if (custom.isStrikethrough()) {
			style = style.withStrikethrough(null);
		}

		if (custom.isObfuscated()) {
			style = style.withObfuscated(null);
		}

		result.setStyle(style);

		for (Component sibling : part.getSiblings()) {
			result.append(withoutOwnStyle(sibling, custom));
		}

		return result;
	}
}
