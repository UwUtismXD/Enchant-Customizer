package com.uwutismxd.enchantcustomizer;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EnchantCustomizer implements ModInitializer {
	public static final String MOD_ID = "enchant-customizer";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private static final int MAX_PACKET_BYTES = 4 * 1024 * 1024;

	private static final ConfigFile<Overrides> CONFIG = new ConfigFile<>(MOD_ID + ".json", Overrides.CODEC, Overrides.EMPTY);

	/** What the running server is using. Only touched on the server thread. */
	private static Overrides serverOverrides = Overrides.EMPTY;

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.clientboundPlay().registerLarge(SyncPayload.TYPE, SyncPayload.CODEC, MAX_PACKET_BYTES);
		PayloadTypeRegistry.serverboundPlay().registerLarge(SavePayload.TYPE, SavePayload.CODEC, MAX_PACKET_BYTES);

		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			serverOverrides = CONFIG.load();
			serverOverrides.applyTo(server.registryAccess());
		});

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.getPlayer()));

		ServerPlayNetworking.registerGlobalReceiver(SavePayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();

			if (!canEdit(context.server(), player)) {
				LOGGER.warn("{} tried to change enchantments without permission", player.getPlainTextName());
				sync(player);
				return;
			}

			serverOverrides = payload.overrides();
			serverOverrides.applyTo(context.server().registryAccess());
			CONFIG.save(serverOverrides);
			PlayerLookup.all(context.server()).forEach(EnchantCustomizer::sync);
			LOGGER.info("{} updated the enchantment settings", player.getPlainTextName());
		});
	}

	/** Operators, plus whoever owns the singleplayer/LAN world (even with cheats off). */
	private static boolean canEdit(MinecraftServer server, ServerPlayer player) {
		return server.isSingleplayerOwner(player.nameAndId())
				|| player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}

	private static void sync(ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, SyncPayload.TYPE)) {
			ServerPlayNetworking.send(player, new SyncPayload(serverOverrides));
		}
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
