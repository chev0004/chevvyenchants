package com.chevvy;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;

final class ChevvyEnchantCommands {
	private ChevvyEnchantCommands() {}

	static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			LiteralArgumentBuilder<ServerCommandSource> root = CommandManager.literal("chevvyenchants")
				.requires(ChevvyEnchantPermissions::mayUse)
				.then(Excavation.commandBranch())
				.then(Gravedigger.commandBranch());
			dispatcher.register(root);
		});
	}
}
