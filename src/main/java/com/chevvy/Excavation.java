package com.chevvy;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.BlockState;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;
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

	private Excavation() {}

	static LiteralArgumentBuilder<ServerCommandSource> commandBranch() {
		return CommandManager.literal("excavation")
			.then(CommandManager.literal("add").executes(Excavation::addExcavation))
			.then(CommandManager.literal("clear").executes(Excavation::clearExcavation));
	}

	public static void register() {
		PlayerBlockBreakEvents.AFTER.register(Excavation::afterBlockBreak);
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
		if (ChevvyMiningPlane.inChainedBreak()) {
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
		List<BlockPos> extra = ChevvyMiningPlane.offsetsForPlane(pos, look);
		ChevvyMiningPlane.setChainedBreak(true);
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
			ChevvyMiningPlane.setChainedBreak(false);
		}
	}

	private static boolean hasExcavation(ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		NbtCompound nbt = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT).copyNbt();
		return nbt.getInt(NBT_KEY, 0) >= 1;
	}
}
