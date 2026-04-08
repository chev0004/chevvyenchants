package com.chevvy;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class Excavation {
	public static final String NBT_KEY = "chevvyenchants_excavation";
	public static final String LORE_KEY = "chevvyenchants.enchant.excavation";

	private static final ThreadLocal<Boolean> IN_CHAIN = ThreadLocal.withInitial(() -> false);

	private Excavation() {}

	public static void register() {
		PlayerBlockBreakEvents.AFTER.register(Excavation::afterBlockBreak);
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(
				CommandManager.literal("chevvyenchants")
					.requires(Excavation::canUseEnchantCommands)
					.then(
						CommandManager.literal("excavation")
							.then(
								CommandManager.literal("add")
									.executes(Excavation::addExcavation)
							)
							.then(
								CommandManager.literal("clear")
									.executes(Excavation::clearExcavation)
							)
					)
			);
		});
	}

	private static boolean canUseEnchantCommands(ServerCommandSource source) {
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

	private static int addExcavation(CommandContext<ServerCommandSource> context) {
		ServerCommandSource source = context.getSource();
		if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
			source.sendError(Text.translatable("chevvyenchants.command.excavation.players_only"));
			return 0;
		}
		ItemStack stack = player.getMainHandStack();
		if (!stack.isIn(ItemTags.PICKAXES)) {
			source.sendError(Text.translatable("chevvyenchants.command.excavation.need_pickaxe"));
			return 0;
		}
		NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> nbt.putInt(NBT_KEY, 1));
		LoreComponent lore = stack.getOrDefault(DataComponentTypes.LORE, LoreComponent.DEFAULT);
		List<Text> lines = new ArrayList<>();
		for (Text line : lore.lines()) {
			if (line.getContent() instanceof TranslatableTextContent t && LORE_KEY.equals(t.getKey())) {
				continue;
			}
			lines.add(line);
		}
		lines.add(Text.translatable(LORE_KEY).formatted(Formatting.LIGHT_PURPLE));
		stack.set(DataComponentTypes.LORE, new LoreComponent(lines));
		source.sendFeedback(() -> Text.translatable("chevvyenchants.command.excavation.added"), false);
		return 1;
	}

	private static int clearExcavation(CommandContext<ServerCommandSource> context) {
		ServerCommandSource source = context.getSource();
		if (!(source.getEntity() instanceof ServerPlayerEntity player)) {
			source.sendError(Text.translatable("chevvyenchants.command.excavation.players_only"));
			return 0;
		}
		ItemStack stack = player.getMainHandStack();
		if (stack.isEmpty()) {
			source.sendError(Text.translatable("chevvyenchants.command.excavation.need_pickaxe"));
			return 0;
		}
		NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> nbt.remove(NBT_KEY));
		LoreComponent lore = stack.getOrDefault(DataComponentTypes.LORE, LoreComponent.DEFAULT);
		List<Text> lines = new ArrayList<>();
		for (Text line : lore.lines()) {
			if (line.getContent() instanceof TranslatableTextContent t && LORE_KEY.equals(t.getKey())) {
				continue;
			}
			lines.add(line);
		}
		if (lines.isEmpty()) {
			stack.remove(DataComponentTypes.LORE);
		} else {
			stack.set(DataComponentTypes.LORE, new LoreComponent(lines));
		}
		source.sendFeedback(() -> Text.translatable("chevvyenchants.command.excavation.cleared"), false);
		return 1;
	}

	private static void afterBlockBreak(
		World world,
		net.minecraft.entity.player.PlayerEntity player,
		BlockPos pos,
		BlockState state,
		net.minecraft.block.entity.BlockEntity blockEntity
	) {
		if (world.isClient()) {
			return;
		}
		if (IN_CHAIN.get()) {
			return;
		}
		if (!(player instanceof ServerPlayerEntity serverPlayer)) {
			return;
		}
		if (player.isSneaking()) {
			return;
		}
		ItemStack tool = serverPlayer.getMainHandStack();
		if (!tool.isIn(ItemTags.PICKAXES) || !hasExcavation(tool)) {
			return;
		}
		if (!state.isIn(BlockTags.PICKAXE_MINEABLE)) {
			return;
		}
		Vec3d look = player.getRotationVec(1.0f);
		List<BlockPos> extra = offsetsForPlane(pos, look);
		IN_CHAIN.set(true);
		try {
			for (BlockPos target : extra) {
				if (target.equals(pos)) {
					continue;
				}
				BlockState targetState = world.getBlockState(target);
				if (targetState.isAir() || !targetState.isIn(BlockTags.PICKAXE_MINEABLE)) {
					continue;
				}
				serverPlayer.interactionManager.tryBreakBlock(target);
			}
		} finally {
			IN_CHAIN.set(false);
		}
	}

	private static boolean hasExcavation(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		NbtCompound nbt = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT).copyNbt();
		return nbt.getInt(NBT_KEY, 0) >= 1;
	}

	private static List<BlockPos> offsetsForPlane(BlockPos center, Vec3d look) {
		double ax = Math.abs(look.x);
		double ay = Math.abs(look.y);
		double az = Math.abs(look.z);
		List<BlockPos> out = new ArrayList<>(9);
		if (ax >= ay && ax >= az) {
			for (int dy = -1; dy <= 1; dy++) {
				for (int dz = -1; dz <= 1; dz++) {
					out.add(center.add(0, dy, dz));
				}
			}
		} else if (ay >= ax && ay >= az) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					out.add(center.add(dx, 0, dz));
				}
			}
		} else {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					out.add(center.add(dx, dy, 0));
				}
			}
		}
		return out;
	}
}
