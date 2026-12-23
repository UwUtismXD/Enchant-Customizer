package com.uwutismxd.enchantcustomizer.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.mojang.blaze3d.platform.InputConstants;
import org.joml.Vector2i;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ScrollWheelHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Util;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** While the key is held, scrolling over an item steps through its enchantments and shows one description at a time. */
public final class DescriptionScroller {
	static final KeyMapping KEY = new KeyMapping(
			"key.enchant-customizer.describe", InputConstants.KEY_LALT, KeyMapping.Category.MISC);
	private static final int WRAP_WIDTH = 200;
	/** Scrolling only counts if a tooltip was drawn this recently. */
	private static final long TOOLTIP_TIMEOUT_MS = 250;

	private static final ScrollWheelHandler WHEEL = new ScrollWheelHandler();
	private static @Nullable ItemEnchantments item;
	private static final List<Holder<Enchantment>> lines = new ArrayList<>();
	private static int selected;
	private static long lastDrawn;

	private DescriptionScroller() {
	}

	static void register() {
		KeyMappingHelper.registerKeyMapping(KEY);
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) ->
				ScreenMouseEvents.allowMouseScroll(screen).register((s, mouseX, mouseY, scrollX, scrollY) -> !scroll(scrollX, scrollY)));
	}

	public static boolean isEnabled() {
		return LookSettings.current().holdToDescribe();
	}

	private static boolean isActive() {
		return isEnabled() && Minecraft.getInstance().isSameThread() && isKeyDown();
	}

	/** Key mappings don't update while a screen is open, so ask the window. */
	private static boolean isKeyDown() {
		InputConstants.Key key = KeyMappingHelper.getBoundKeyOf(KEY);
		var window = Minecraft.getInstance().getWindow();

		if (key.getValue() == InputConstants.UNKNOWN.getValue()) {
			return false;
		}

		return switch (key.getType()) {
			case KEYSYM -> InputConstants.isKeyDown(window, key.getValue());
			case MOUSE -> GLFW.glfwGetMouseButton(window.handle(), key.getValue()) == GLFW.GLFW_PRESS;
			default -> false;
		};
	}

	/** @return true if the scroll was used up, so the screen shouldn't also react to it */
	private static boolean scroll(double scrollX, double scrollY) {
		if (!isActive() || lines.isEmpty() || Util.getMillis() - lastDrawn > TOOLTIP_TIMEOUT_MS) {
			return false;
		}

		Vector2i wheel = WHEEL.onMouseScroll(scrollX, scrollY);
		int amount = wheel.y == 0 ? -wheel.x : wheel.y;

		if (amount != 0) {
			selected = ScrollWheelHandler.getNextScrollWheelSelection(amount, selected, lines.size());
		}

		return true;
	}

	/** Called for each enchantment line of a tooltip, in order. */
	public static void addLine(ItemEnchantments enchantments, Holder<Enchantment> enchantment, Component line, Consumer<Component> output) {
		if (!isActive()) {
			output.accept(line);
			return;
		}

		if (!enchantments.equals(item)) {
			item = enchantments;
			lines.clear();
			selected = 0;
		}

		if (!lines.contains(enchantment)) {
			lines.add(enchantment);
		}

		lastDrawn = Util.getMillis();

		if (lines.indexOf(enchantment) != selected) {
			output.accept(line);
			return;
		}

		output.accept(Component.literal("> ").withStyle(ChatFormatting.GOLD).append(line.copy().withStyle(ChatFormatting.UNDERLINE)));
		String description = Descriptions.get(enchantment, enchantments.getLevel(enchantment));

		if (description == null) {
			output.accept(Component.literal("  ").append(Component.translatable("enchant-customizer.no_description")).withStyle(ChatFormatting.DARK_GRAY));
			return;
		}

		for (FormattedText text : Minecraft.getInstance().font.getSplitter().splitLines(description, WRAP_WIDTH, Style.EMPTY)) {
			output.accept(Component.literal("  " + text.getString()).withStyle(ChatFormatting.WHITE));
		}
	}
}
