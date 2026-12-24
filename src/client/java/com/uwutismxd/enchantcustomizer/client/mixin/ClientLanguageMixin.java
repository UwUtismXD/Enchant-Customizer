package com.uwutismxd.enchantcustomizer.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.uwutismxd.enchantcustomizer.client.LookSettings;

import org.spongepowered.asm.mixin.Mixin;

import net.minecraft.client.resources.language.ClientLanguage;

/** Swaps in edited descriptions wherever the game or another mod looks them up. */
@Mixin(value = ClientLanguage.class, priority = 2000)
public abstract class ClientLanguageMixin {
	@WrapMethod(method = "getOrDefault")
	private String enchantcustomizer$useCustomDescription(String key, String defaultValue, Operation<String> original) {
		String custom = LookSettings.translation(key);
		return custom != null ? custom : original.call(key, defaultValue);
	}

	@WrapMethod(method = "has")
	private boolean enchantcustomizer$hasCustomDescription(String key, Operation<Boolean> original) {
		return LookSettings.translation(key) != null || original.call(key);
	}
}
