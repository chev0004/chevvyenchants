package com.chevvy;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class ChevvyEnchantKeys {
	public static final RegistryKey<Enchantment> EXCAVATION = RegistryKey.of(
		RegistryKeys.ENCHANTMENT,
		Identifier.of(ChevvyEnchants.MOD_ID, "excavation")
	);
	public static final RegistryKey<Enchantment> GRAVEDIGGER = RegistryKey.of(
		RegistryKeys.ENCHANTMENT,
		Identifier.of(ChevvyEnchants.MOD_ID, "gravedigger")
	);

	private ChevvyEnchantKeys() {}
}
