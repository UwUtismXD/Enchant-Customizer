package com.uwutismxd.enchantcustomizer.client;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.uwutismxd.enchantcustomizer.ConfigFile;
import com.uwutismxd.enchantcustomizer.EnchantCustomizer;
import org.jspecify.annotations.Nullable;

import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * How enchantments look to this player. Never sent to the server, so it works on any of them.
 *
 * @param styles         enchantment -> colour and formatting of its name
 * @param descriptions   enchantment -> replacement description
 * @param holdToDescribe whether descriptions are shown one at a time while the key is held
 */
public record LookSettings(Map<Identifier, Style> styles, Map<Identifier, String> descriptions, boolean holdToDescribe) {
	private static final LookSettings DEFAULT = new LookSettings(Map.of(), Map.of(), true);

	private static final Codec<LookSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.unboundedMap(Identifier.CODEC, Style.Serializer.CODEC).optionalFieldOf("styles", Map.of()).forGetter(LookSettings::styles),
			Codec.unboundedMap(Identifier.CODEC, Codec.STRING).optionalFieldOf("descriptions", Map.of()).forGetter(LookSettings::descriptions),
			Codec.BOOL.optionalFieldOf("hold_key_for_descriptions", true).forGetter(LookSettings::holdToDescribe)
	).apply(i, LookSettings::new));

	private static final ConfigFile<LookSettings> FILE = new ConfigFile<>(EnchantCustomizer.MOD_ID + "-client.json", CODEC, DEFAULT);
	private static volatile LookSettings current = DEFAULT;
	private static volatile Map<String, String> translations = Map.of();
	private static final ThreadLocal<Boolean> IGNORE_EDITS = ThreadLocal.withInitial(() -> false);

	public LookSettings {
		styles = Collections.unmodifiableMap(new TreeMap<>(styles));
		descriptions = Collections.unmodifiableMap(new TreeMap<>(descriptions));
	}

	public static LookSettings current() {
		return current;
	}

	/** @return the custom description for a translation key, so anything that shows enchantment descriptions uses ours */
	public static @Nullable String translation(String key) {
		String text = translations.get(key);
		return text == null || IGNORE_EDITS.get() ? null : text;
	}

	/** Runs something that needs the original descriptions, as if nothing had been edited. */
	static <T> T withoutEdits(Supplier<T> action) {
		IGNORE_EDITS.set(true);

		try {
			return action.get();
		} finally {
			IGNORE_EDITS.set(false);
		}
	}

	static void load() {
		use(FILE.load());
	}

	static void save(LookSettings settings) {
		use(settings);
		FILE.save(settings);
	}

	private static void use(LookSettings settings) {
		Map<String, String> keys = new HashMap<>();
		// Normal tooltip lines can't contain line breaks.
		settings.descriptions.forEach((id, text) -> keys.put(Descriptions.key(id), text.replace('\n', ' ')));
		translations = Map.copyOf(keys);
		current = settings;
	}
}
