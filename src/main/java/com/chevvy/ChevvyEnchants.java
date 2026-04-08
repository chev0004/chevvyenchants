package com.chevvy;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ChevvyEnchants implements ModInitializer {
	public static final String MOD_ID = "chevvyenchants";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		ChevvyEnchantCommands.register();
		ChevvyCreativeItems.register();
		ChevvyVillagerTrades.register();
		Excavation.register();
		Gravedigger.register();
		LOGGER.info("ChevvyEnchants initialized");
	}
}
