package com.uwutismxd.enchantcustomizer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client -> server: the settings someone just saved in the GUI. */
public record SavePayload(Overrides overrides) implements CustomPacketPayload {
	public static final Type<SavePayload> TYPE = new Type<>(EnchantCustomizer.id("save"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SavePayload> CODEC =
			StreamCodec.composite(Overrides.STREAM_CODEC, SavePayload::overrides, SavePayload::new);

	@Override
	public Type<SavePayload> type() {
		return TYPE;
	}
}
