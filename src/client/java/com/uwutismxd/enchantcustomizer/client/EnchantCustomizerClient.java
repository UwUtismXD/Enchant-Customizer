package com.uwutismxd.enchantcustomizer.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.uwutismxd.enchantcustomizer.EnchantCustomizer;
import com.uwutismxd.enchantcustomizer.Overrides;
import com.uwutismxd.enchantcustomizer.SavePayload;
import com.uwutismxd.enchantcustomizer.SyncPayload;
import com.uwutismxd.enchantcustomizer.client.mixin.CreativeModeTabsAccessor;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.permissions.Permissions;

public class EnchantCustomizerClient implements ClientModInitializer {
	private static final KeyMapping OPEN_KEY = new KeyMapping(
			"key." + EnchantCustomizer.MOD_ID + ".open", InputConstants.KEY_K, KeyMapping.Category.MISC);

	/** The settings of the server we're on. */
	private static Overrides current = Overrides.EMPTY;

	@Override
	public void onInitializeClient() {
		LookSettings.load();
		KeyMappingHelper.registerKeyMapping(OPEN_KEY);
		DescriptionScroller.register();

		ClientPlayNetworking.registerGlobalReceiver(SyncPayload.TYPE, (payload, context) -> {
			current = payload.overrides();
			current.applyTo(context.player().registryAccess());
			// Makes the creative menu rebuild its enchanted books with the new max levels.
			CreativeModeTabsAccessor.enchantcustomizer$setCachedParameters(null);
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> current = Overrides.EMPTY));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (OPEN_KEY.consumeClick()) {
				open(client);
			}
		});
	}

	private static void open(Minecraft client) {
		if (client.player == null || client.screen != null) {
			return;
		}

		client.setScreen(new EnchantScreen(client.player.registryAccess(), rulesAccess(client)));
	}

	private static RulesAccess rulesAccess(Minecraft client) {
		if (!ClientPlayNetworking.canSend(SavePayload.TYPE)) {
			return RulesAccess.NOT_ON_SERVER;
		}

		return client.hasSingleplayerServer() || client.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)
				? RulesAccess.ALLOWED : RulesAccess.NOT_OPERATOR;
	}

	/** Whether this player can change max levels and conflicts here. Colours and descriptions are always theirs to change. */
	enum RulesAccess {
		ALLOWED, NOT_OPERATOR, NOT_ON_SERVER
	}

	static Overrides current() {
		return current;
	}

	static void save(Overrides overrides) {
		ClientPlayNetworking.send(new SavePayload(overrides));
	}
}
