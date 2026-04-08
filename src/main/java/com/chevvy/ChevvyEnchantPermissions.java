package com.chevvy;

import com.mojang.authlib.GameProfile;
import java.util.Objects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;

final class ChevvyEnchantPermissions {
	private ChevvyEnchantPermissions() {}

	static boolean mayUse(ServerCommandSource source) {
		if (CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK).test(source)) {
			return true;
		}
		MinecraftServer server = source.getServer();
		if (server == null) {
			return false;
		}
		if (!server.isSingleplayer()) {
			return false;
		}
		if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
			return false;
		}
		GameProfile host = server.getHostProfile();
		return host != null && Objects.equals(player.getGameProfile(), host);
	}
}
