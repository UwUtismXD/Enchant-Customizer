package com.uwutismxd.enchantcustomizer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> client: the settings currently in use. */
public record SyncPayload(Overrides overrides) implements CustomPacketPayload {
	public static final Type<SyncPayload> TYPE = new Type<>(EnchantCustomizer.id("sync"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SyncPayload> CODEC =
			StreamCodec.composite(Overrides.STREAM_CODEC, SyncPayload::overrides, SyncPayload::new);

	@Override
	public Type<SyncPayload> type() {
		return TYPE;
	}
}
