package com.uwutismxd.enchantcustomizer.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.uwutismxd.enchantcustomizer.client.LookSettings;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.resources.language.ClientLanguage;

/** Swaps in edited descriptions wherever the game or another mod looks them up. */
@Mixin(ClientLanguage.class)
public abstract class ClientLanguageMixin {
	@ModifyReturnValue(method = "getOrDefault", at = @At("RETURN"))
	private String enchantcustomizer$useCustomDescription(String original, String key, String defaultValue) {
		return LookSettings.translations().getOrDefault(key, original);
	}

	@ModifyReturnValue(method = "has", at = @At("RETURN"))
	private boolean enchantcustomizer$hasCustomDescription(boolean original, String key) {
		return original || LookSettings.translations().containsKey(key);
	}
}
