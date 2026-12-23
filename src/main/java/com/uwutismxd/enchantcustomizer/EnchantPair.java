package com.uwutismxd.enchantcustomizer;

import java.util.List;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/** Two enchantments in a fixed order, so (a, b) and (b, a) are the same pair. */
public record EnchantPair(Identifier first, Identifier second) {
	public static final Codec<EnchantPair> CODEC = Identifier.CODEC.listOf(2, 2)
			.xmap(ids -> new EnchantPair(ids.get(0), ids.get(1)), pair -> List.of(pair.first, pair.second));
	public static final StreamCodec<ByteBuf, EnchantPair> STREAM_CODEC = StreamCodec.composite(
			Identifier.STREAM_CODEC, EnchantPair::first,
			Identifier.STREAM_CODEC, EnchantPair::second,
			EnchantPair::new);

	public EnchantPair {
		if (first.compareTo(second) > 0) {
			Identifier swap = first;
			first = second;
			second = swap;
		}
	}
}
