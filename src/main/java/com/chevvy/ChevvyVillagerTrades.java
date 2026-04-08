package com.chevvy;

import java.util.List;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.random.Random;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOffers;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;

final class ChevvyVillagerTrades {
	private static final int MAX_USES = 8;
	private static final int MERCHANT_XP = 15;
	private static final float PRICE_MULTIPLIER = 0.05f;

	private ChevvyVillagerTrades() {}

	static void register() {
		TradeOfferHelper.registerVillagerOffers(VillagerProfession.TOOLSMITH, 4, ChevvyVillagerTrades::addBookTrades);
	}

	private static void addBookTrades(List<TradeOffers.Factory> factories) {
		factories.add(ChevvyVillagerTrades::excavationBookTrade);
		factories.add(ChevvyVillagerTrades::gravediggerBookTrade);
	}

	private static TradeOffer excavationBookTrade(ServerWorld world, Entity entity, Random random) {
		ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
		Excavation.applyEnchantToStack(book, world);
		int price = 20 + random.nextBetween(-2, 2);
		return new TradeOffer(new TradedItem(Items.EMERALD, price), book, MAX_USES, MERCHANT_XP, PRICE_MULTIPLIER);
	}

	private static TradeOffer gravediggerBookTrade(ServerWorld world, Entity entity, Random random) {
		ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
		Gravedigger.applyEnchantToStack(book, world);
		int price = 18 + random.nextBetween(-2, 2);
		return new TradeOffer(new TradedItem(Items.EMERALD, price), book, MAX_USES, MERCHANT_XP, PRICE_MULTIPLIER);
	}
}
