package com.uwutismxd.enchantcustomizer.client.mixin;

import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.resources.language.ClientLanguage;

@Mixin(ClientLanguage.class)
public interface ClientLanguageAccessor {
	@Accessor("storage")
	Map<String, String> enchantcustomizer$storage();
}
