package com.uwutismxd.enchantcustomizer.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.Enchantment;

/** The scrolling enchantment lists used on both sides of the menu. */
final class EnchantRows {
	static final int WHITE = 0xFFFFFFFF;
	static final int GRAY = 0xFFA0A0A0;
	static final int CHANGED = 0xFFFFD75E;
	static final int RED = 0xFFFF6B6B;
	static final int GREEN = 0xFF7BE07B;
	private static final int DARK_GRAY = 0xFF707070;
	private static final int HOVER = 0x30FFFFFF;
	private static final int ROW_HEIGHT = 15;

	private EnchantRows() {
	}

	static Identifier id(Holder.Reference<Enchantment> enchantment) {
		return enchantment.key().identifier();
	}

	static String name(Holder.Reference<Enchantment> enchantment) {
		return enchantment.value().description().getString();
	}

	static boolean matches(Holder.Reference<Enchantment> enchantment, String search) {
		String text = search.trim().toLowerCase(Locale.ROOT);
		return name(enchantment).toLowerCase(Locale.ROOT).contains(text) || id(enchantment).toString().contains(text);
	}

	static String fit(Font font, String text, int width) {
		if (font.width(text) <= width) {
			return text;
		}

		return font.plainSubstrByWidth(text, Math.max(0, width - font.width("..."))) + "...";
	}

	/** Shortens the name to fit, then styles it. Bold text is wider, so it's measured with the style on. */
	static Component styledName(Font font, String name, Style style, int width) {
		Component full = Component.literal(name).setStyle(style);

		if (font.width(full) <= width) {
			return full;
		}

		int length = name.length();

		while (length > 0 && font.width(Component.literal(name.substring(0, length) + "...").setStyle(style)) > width) {
			length--;
		}

		return Component.literal(name.substring(0, length) + "...").setStyle(style);
	}

	abstract static class SideList<E extends ObjectSelectionList.Entry<E>> extends ObjectSelectionList<E> {
		SideList(int width, int height, int y) {
			super(Minecraft.getInstance(), width, height, y, ROW_HEIGHT);
		}

		@Override
		public int getRowLeft() {
			return this.getX() + 2;
		}

		@Override
		public int getRowWidth() {
			return this.width - 12;
		}

		@Override
		protected int scrollBarX() {
			return this.getRight() - this.scrollbarWidth();
		}
	}

	abstract static class Row<E extends Row<E>> extends ObjectSelectionList.Entry<E> {
		private final Font font;
		private final String name;
		final Holder.Reference<Enchantment> enchantment;

		Row(Font font, Holder.Reference<Enchantment> enchantment) {
			this.font = font;
			this.enchantment = enchantment;
			this.name = name(enchantment);
		}

		/** Name, then the mod it's from if it isn't vanilla, then a value on the right. */
		void draw(GuiGraphicsExtractor graphics, boolean hovered, String value, int valueColor, int nameColor, Style nameStyle) {
			if (hovered) {
				graphics.fill(this.getX() + 1, this.getY() + 1, this.getX() + this.getWidth() - 1, this.getY() + this.getHeight() - 1, HOVER);
			}

			int x = this.getContentX() + 2;
			int y = this.getY() + 4;
			int valueX = this.getContentRight() - 2 - this.font.width(value);
			Component shownName = styledName(this.font, this.name, nameStyle, valueX - x - 4);
			graphics.text(this.font, shownName, x, y, nameColor);
			graphics.text(this.font, value, valueX, y, valueColor);

			String mod = id(this.enchantment).getNamespace();
			int modX = x + this.font.width(shownName) + 5;

			if (!mod.equals(Identifier.DEFAULT_NAMESPACE) && valueX - modX > 24) {
				graphics.text(this.font, fit(this.font, mod, valueX - modX - 4), modX, y, DARK_GRAY);
			}
		}

		void tooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, List<Component> details) {
			List<Component> lines = new ArrayList<>();
			lines.add(Component.literal(this.name));
			lines.add(Component.literal(id(this.enchantment).toString()).withStyle(ChatFormatting.GRAY));
			details.forEach(line -> lines.add(line.copy().withStyle(ChatFormatting.GRAY)));
			graphics.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
		}
	}
}
