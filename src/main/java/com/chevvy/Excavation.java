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
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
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

	public static void applyEnchantToStack(ItemStack stack, World world) {
		world.getRegistryManager()
			.getOrThrow(RegistryKeys.ENCHANTMENT)
			.getOptional(ChevvyEnchantKeys.EXCAVATION)
			.ifPresent(e -> stack.addEnchantment(e, 1));
		NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> nbt.remove(NBT_KEY));
		stripModLore(stack);
	}

	private static void stripModLore(ItemStack stack) {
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
		applyEnchantToStack(stack, player.getEntityWorld());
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
		World world = player.getEntityWorld();
		world.getRegistryManager()
			.getOrThrow(RegistryKeys.ENCHANTMENT)
			.getOptional(ChevvyEnchantKeys.EXCAVATION)
			.ifPresent(e -> EnchantmentHelper.apply(stack, b -> b.remove(entry -> entry.equals(e))));
		NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> nbt.remove(NBT_KEY));
		stripModLore(stack);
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
		if (!tool.isIn(ItemTags.PICKAXES) || !isOnStack(tool, world)) {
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

	public static boolean isOnStack(ItemStack stack, World world) {
		if (stack.isEmpty()) {
			return false;
		}
		var opt = world.getRegistryManager()
			.getOrThrow(RegistryKeys.ENCHANTMENT)
			.getOptional(ChevvyEnchantKeys.EXCAVATION);
		if (opt.isPresent() && EnchantmentHelper.getEnchantments(stack).getLevel(opt.get()) > 0) {
			return true;
		}
		NbtCompound nbt = stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT).copyNbt();
		return nbt.getInt(NBT_KEY, 0) >= 1;
	}
}
