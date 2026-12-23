package com.uwutismxd.enchantcustomizer.client;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.enchantment.Enchantment;

/** Colour, formatting and description. Only changes what this player sees. */
final class LookTab implements Tab {
	private static final int MAX_DESCRIPTION_LENGTH = 1000;
	private static final int OUTLINE = 0xFF000000;

	private enum Format {
		BOLD("B", ChatFormatting.BOLD, Style::isBold, style -> style.withBold(true), style -> style.withBold(null)),
		ITALIC("I", ChatFormatting.ITALIC, Style::isItalic, style -> style.withItalic(true), style -> style.withItalic(null)),
		UNDERLINED("U", ChatFormatting.UNDERLINE, Style::isUnderlined, style -> style.withUnderlined(true), style -> style.withUnderlined(null)),
		STRIKETHROUGH("S", ChatFormatting.STRIKETHROUGH, Style::isStrikethrough, style -> style.withStrikethrough(true), style -> style.withStrikethrough(null)),
		OBFUSCATED("?", ChatFormatting.OBFUSCATED, Style::isObfuscated, style -> style.withObfuscated(true), style -> style.withObfuscated(null));

		final String letter;
		final ChatFormatting formatting;
		final Function<Style, Boolean> isOn;
		final UnaryOperator<Style> turnOn;
		final UnaryOperator<Style> turnOff;

		Format(String letter, ChatFormatting formatting, Function<Style, Boolean> isOn, UnaryOperator<Style> turnOn, UnaryOperator<Style> turnOff) {
			this.letter = letter;
			this.formatting = formatting;
			this.isOn = isOn;
			this.turnOn = turnOn;
			this.turnOff = turnOff;
		}
	}

	private final EnchantScreen screen;
	private final LookDraft draft;
	private final Map<Format, Button> formatButtons = new EnumMap<>(Format.class);
	private final List<Swatch> swatches = new ArrayList<>();

	private boolean colorValid = true;
	/** Stops filling in the boxes from counting as an edit. */
	private boolean refreshing;

	private int x;
	private int y;
	private int width;
	private EditBox colorBox;
	private MultiLineEditBox descriptionBox;
	private Button holdButton;

	LookTab(EnchantScreen screen) {
		this.screen = screen;
		this.draft = screen.look;
	}

	@Override
	public void init(int x, int y, int width, int bottom) {
		this.x = x;
		this.y = y;
		this.width = width;
		this.swatches.clear();

		this.colorBox = this.screen.add(new EditBox(this.screen.getFont(), x + width - 82, y + 2, 62, 16, Component.translatable("enchant-customizer.color")));
		this.colorBox.setHint(Component.translatable("enchant-customizer.color.default").withStyle(EditBox.SEARCH_HINT_STYLE));
		this.colorBox.setResponder(this::colorTyped);

		int index = 0;

		for (ChatFormatting color : ChatFormatting.values()) {
			if (color.isColor()) {
				int left = x + index * width / 16;
				int right = x + (index + 1) * width / 16;
				this.swatches.add(this.screen.add(new Swatch(left, y + 22, right - left - 1, color)));
				index++;
			}
		}

		index = 0;

		for (Format format : Format.values()) {
			int left = x + index * (width + 2) / Format.values().length;
			int right = x + (index + 1) * (width + 2) / Format.values().length - 2;
			Component name = Component.translatable("enchant-customizer.format." + format.name().toLowerCase(Locale.ROOT));
			this.formatButtons.put(format, this.screen.add(Button.builder(Component.literal(format.letter), button -> this.toggle(format))
					.bounds(left, y + 36, right - left, 16)
					.tooltip(Tooltip.create(name))
					.createNarration(message -> name.copy())
					.build()));
			index++;
		}

		int descriptionY = y + 68;
		this.descriptionBox = this.screen.add(MultiLineEditBox.builder()
				.setX(x).setY(descriptionY)
				.setPlaceholder(Component.translatable("enchant-customizer.description.placeholder"))
				.setShowDecorations(false)
				.build(this.screen.getFont(), width, bottom - 20 - descriptionY, Component.translatable("enchant-customizer.description")));
		this.descriptionBox.setCharacterLimit(MAX_DESCRIPTION_LENGTH);
		this.descriptionBox.setValueListener(text -> {
			if (!this.refreshing && this.screen.selected != null) {
				this.draft.setDescription(this.screen.selected, text);
				this.screen.updateState();
			}
		});

		this.holdButton = this.screen.add(Button.builder(Component.empty(), button -> {
			this.draft.setHoldToDescribe(!this.draft.holdToDescribe());
			this.screen.updateState();
		}).bounds(x, bottom - 16, width, 16).tooltip(Tooltip.create(Component.translatable("enchant-customizer.hold.tooltip",
				DescriptionScroller.KEY.getTranslatedKeyMessage()))).build());
	}

	private void toggle(Format format) {
		Style style = this.draft.style(this.screen.selected);
		this.draft.setStyle(this.screen.selected, (format.isOn.apply(style) ? format.turnOff : format.turnOn).apply(style));
		this.screen.updateState();
	}

	/** Accepts #ff8800, ff8800 or a name like gold. Empty means the normal colour. */
	private void colorTyped(String text) {
		if (this.refreshing || this.screen.selected == null) {
			return;
		}

		String value = text.trim().toLowerCase(Locale.ROOT);
		TextColor color = value.isEmpty() ? null : TextColor.parseColor(value.matches("[0-9a-f]{6}") ? "#" + value : value).result().orElse(null);
		this.setColorValid(value.isEmpty() || color != null);

		if (this.colorValid) {
			this.draft.setStyle(this.screen.selected, this.draft.style(this.screen.selected).withColor(color));
		}

		this.screen.updateState();
	}

	private void setColorValid(boolean valid) {
		this.colorValid = valid;
		this.colorBox.setTextColor(valid ? EnchantRows.WHITE : EnchantRows.RED);
		this.colorBox.setTooltip(Tooltip.create(Component.translatable("enchant-customizer.color.tooltip")));
	}

	@Override
	public void refresh() {
		Holder.Reference<Enchantment> selected = this.screen.selected;
		this.refreshing = true;
		TextColor color = selected == null ? null : this.draft.style(selected).getColor();
		this.colorBox.setValue(color == null ? "" : color.serialize());
		this.setColorValid(true);
		this.descriptionBox.setValue(selected == null ? "" : this.draft.description(selected));
		this.refreshing = false;
	}

	@Override
	public void updateState() {
		Holder.Reference<Enchantment> selected = this.screen.selected;
		this.colorBox.setEditable(selected != null);
		this.descriptionBox.active = selected != null;
		this.swatches.forEach(swatch -> swatch.active = selected != null);
		this.formatButtons.forEach((format, button) -> {
			boolean on = selected != null && format.isOn.apply(this.draft.style(selected));
			button.active = selected != null;
			button.setMessage(Component.literal(format.letter).withStyle(format.formatting)
					.withColor(on ? EnchantRows.GREEN : EnchantRows.WHITE));
		});
		this.holdButton.setMessage(Component.translatable("enchant-customizer.hold",
				DescriptionScroller.KEY.getTranslatedKeyMessage(), CommonComponents.optionStatus(this.draft.holdToDescribe())));
	}

	@Override
	public void draw(GuiGraphicsExtractor graphics) {
		TextColor color = this.draft.style(this.screen.selected).getColor();
		graphics.text(this.screen.getFont(), Component.translatable("enchant-customizer.color"), this.x, this.y + 6, color != null ? EnchantRows.CHANGED : EnchantRows.WHITE);
		int swatchX = this.x + this.width - 16;
		graphics.fill(swatchX, this.y + 2, swatchX + 16, this.y + 18, OUTLINE);
		graphics.fill(swatchX + 1, this.y + 3, swatchX + 15, this.y + 17, color != null ? 0xFF000000 | color.getValue() : 0xFFAAAAAA);
		graphics.text(this.screen.getFont(), Component.translatable("enchant-customizer.description"), this.x, this.y + 57,
				this.draft.isDescriptionChanged(this.screen.selected) ? EnchantRows.CHANGED : EnchantRows.WHITE);
	}

	@Override
	public boolean canReset() {
		return this.draft.isChanged(this.screen.selected);
	}

	@Override
	public void reset() {
		this.draft.reset(this.screen.selected);
	}

	@Override
	public boolean canResetAll() {
		return this.draft.hasAny();
	}

	@Override
	public void resetAll() {
		this.draft.resetAll();
	}

	@Override
	public boolean isValid() {
		return this.colorValid;
	}

	/** One of Minecraft's 16 colours. */
	private class Swatch extends AbstractWidget {
		private final ChatFormatting color;

		Swatch(int x, int y, int width, ChatFormatting color) {
			super(x, y, width, 10, Component.literal(color.getName().replace('_', ' ')));
			this.color = color;
			this.setTooltip(Tooltip.create(this.getMessage()));
		}

		@Override
		public void onClick(MouseButtonEvent event, boolean doubleClick) {
			LookTab.this.colorBox.setValue(this.color.getName());
		}

		@Override
		protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
			graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(), this.isHoveredOrFocused() ? EnchantRows.WHITE : OUTLINE);
			graphics.fill(this.getX() + 1, this.getY() + 1, this.getRight() - 1, this.getBottom() - 1, 0xFF000000 | this.color.getColor());
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}
}
