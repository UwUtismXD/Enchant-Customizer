package com.uwutismxd.enchantcustomizer;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Every change made to the enchantments. Anything not listed keeps its normal behaviour.
 *
 * @param maxLevels       enchantment -> new max level
 * @param conflicts       pair -> true if they must conflict, false if they must be allowed together
 * @param infuser         enchantment -> whether the Enchanting Infuser offers it
 * @param advancedInfuser enchantment -> whether the Advanced Enchanting Infuser offers it
 */
public record Overrides(
		Map<Identifier, Integer> maxLevels,
		Map<EnchantPair, Boolean> conflicts,
		Map<Identifier, Boolean> infuser,
		Map<Identifier, Boolean> advancedInfuser
) {
	/** Items can't store anything above this. */
	public static final int LEVEL_LIMIT = Enchantment.MAX_LEVEL;
	public static final Overrides EMPTY = new Overrides(Map.of(), Map.of(), Map.of(), Map.of());

	private static final Codec<Map<Identifier, Boolean>> SHOWN_CODEC = Codec.unboundedMap(Identifier.CODEC, Codec.BOOL);
	private static final StreamCodec<ByteBuf, Map<Identifier, Boolean>> SHOWN_STREAM_CODEC =
			ByteBufCodecs.map(HashMap::new, Identifier.STREAM_CODEC, ByteBufCodecs.BOOL);

	public static final Codec<Overrides> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.unboundedMap(Identifier.CODEC, Codec.INT).optionalFieldOf("max_levels", Map.of()).forGetter(Overrides::maxLevels),
			EnchantPair.CODEC.listOf().optionalFieldOf("conflicting", List.of()).forGetter(o -> o.pairs(true)),
			EnchantPair.CODEC.listOf().optionalFieldOf("compatible", List.of()).forGetter(o -> o.pairs(false)),
			SHOWN_CODEC.optionalFieldOf("shown_in_infuser", Map.of()).forGetter(Overrides::infuser),
			SHOWN_CODEC.optionalFieldOf("shown_in_advanced_infuser", Map.of()).forGetter(Overrides::advancedInfuser)
	).apply(i, Overrides::fromLists));

	public static final StreamCodec<ByteBuf, Overrides> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.map(HashMap::new, Identifier.STREAM_CODEC, ByteBufCodecs.VAR_INT), Overrides::maxLevels,
			ByteBufCodecs.map(HashMap::new, EnchantPair.STREAM_CODEC, ByteBufCodecs.BOOL), Overrides::conflicts,
			SHOWN_STREAM_CODEC, Overrides::infuser,
			SHOWN_STREAM_CODEC, Overrides::advancedInfuser,
			Overrides::new);

	public Overrides {
		// Sorted so the config file stays readable; clamped so a bad file or packet can't cause trouble.
		Map<Identifier, Integer> levels = new TreeMap<>();
		maxLevels.forEach((id, level) -> levels.put(id, Mth.clamp(level, 1, LEVEL_LIMIT)));
		maxLevels = Collections.unmodifiableMap(levels);
		conflicts = Map.copyOf(conflicts);
		infuser = Collections.unmodifiableMap(new TreeMap<>(infuser));
		advancedInfuser = Collections.unmodifiableMap(new TreeMap<>(advancedInfuser));
	}

	public Map<Identifier, Boolean> shownIn(InfuserTable table) {
		return table == InfuserTable.NORMAL ? infuser : advancedInfuser;
	}

	private static Overrides fromLists(
			Map<Identifier, Integer> maxLevels, List<EnchantPair> conflicting, List<EnchantPair> compatible,
			Map<Identifier, Boolean> infuser, Map<Identifier, Boolean> advancedInfuser
	) {
		Map<EnchantPair, Boolean> conflicts = new HashMap<>();
		conflicting.forEach(pair -> conflicts.put(pair, true));
		compatible.forEach(pair -> conflicts.put(pair, false));
		return new Overrides(maxLevels, conflicts, infuser, advancedInfuser);
	}

	private List<EnchantPair> pairs(boolean conflicting) {
		return conflicts.entrySet().stream()
				.filter(entry -> entry.getValue() == conflicting)
				.map(Map.Entry::getKey)
				.sorted((a, b) -> a.first().equals(b.first()) ? a.second().compareTo(b.second()) : a.first().compareTo(b.first()))
				.toList();
	}

	/** Pushes these overrides onto every enchantment in the registry: vanilla, modded or from a datapack. */
	public void applyTo(HolderLookup.Provider registries) {
		Map<Identifier, Map<Identifier, Boolean>> byEnchantment = new HashMap<>();
		conflicts.forEach((pair, conflict) -> {
			byEnchantment.computeIfAbsent(pair.first(), id -> new HashMap<>()).put(pair.second(), conflict);
			byEnchantment.computeIfAbsent(pair.second(), id -> new HashMap<>()).put(pair.first(), conflict);
		});

		registries.lookupOrThrow(Registries.ENCHANTMENT).listElements().forEach(holder -> {
			Identifier id = holder.key().identifier();
			Map<InfuserTable, Boolean> infusers = new EnumMap<>(InfuserTable.class);

			for (InfuserTable table : InfuserTable.values()) {
				Boolean shown = shownIn(table).get(id);

				if (shown != null) {
					infusers.put(table, shown);
				}
			}

			CustomizableEnchantment.of(holder).enchantcustomizer$setOverrides(
					maxLevels.getOrDefault(id, 0),
					Map.copyOf(byEnchantment.getOrDefault(id, Map.of())),
					Map.copyOf(infusers));
		});
	}
}
