package com.uwutismxd.enchantcustomizer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;

import net.fabricmc.loader.api.FabricLoader;

/** A JSON file in the config folder, shared by every world on this install. */
public final class ConfigFile<T> {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private final Path path;
	private final Codec<T> codec;
	private final T defaults;

	public ConfigFile(String fileName, Codec<T> codec, T defaults) {
		this.path = FabricLoader.getInstance().getConfigDir().resolve(fileName);
		this.codec = codec;
		this.defaults = defaults;
	}

	public T load() {
		this.moveOldFile();

		if (!Files.exists(this.path)) {
			return this.defaults;
		}

		try {
			JsonElement json = JsonParser.parseString(Files.readString(this.path));
			return this.codec.parse(JsonOps.INSTANCE, json).getOrThrow();
		} catch (IOException | RuntimeException e) {
			EnchantCustomizer.LOGGER.error("Couldn't read {}, using the defaults", this.path, e);
			this.keepBrokenCopy();
			return this.defaults;
		}
	}

	public void save(T value) {
		try {
			JsonElement json = this.codec.encodeStart(JsonOps.INSTANCE, value).getOrThrow();
			Files.createDirectories(this.path.getParent());
			Path temp = this.path.resolveSibling(this.path.getFileName() + ".tmp");
			Files.writeString(temp, GSON.toJson(json));
			Files.move(temp, this.path, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException | RuntimeException e) {
			EnchantCustomizer.LOGGER.error("Couldn't save {}", this.path, e);
		}
	}

	/** The mod was spelled "customiser" before 1.2.1. */
	private void moveOldFile() {
		Path old = this.path.resolveSibling(this.path.getFileName().toString().replace("customizer", "customiser"));

		if (Files.exists(old) && !Files.exists(this.path)) {
			try {
				Files.move(old, this.path);
			} catch (IOException e) {
				EnchantCustomizer.LOGGER.error("Couldn't rename {}", old, e);
			}
		}
	}

	/** So the next save doesn't wipe out a hand-edited file with a typo in it. */
	private void keepBrokenCopy() {
		try {
			Files.copy(this.path, this.path.resolveSibling(this.path.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			EnchantCustomizer.LOGGER.error("Couldn't back up {}", this.path, e);
		}
	}
}
