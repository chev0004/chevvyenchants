package com.chevvy;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;

final class ChevvyCreativeItems {
	private ChevvyCreativeItems() {}

	static void register() {
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.INGREDIENTS).register(entries -> {
			var reg = entries.getContext().lookup().getOrThrow(RegistryKeys.ENCHANTMENT);
			List<ItemStack> books = new ArrayList<>();
			reg.getOptional(ChevvyEnchantKeys.EXCAVATION).ifPresent(e -> {
				ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
				book.addEnchantment(e, 1);
				books.add(book);
			});
			reg.getOptional(ChevvyEnchantKeys.GRAVEDIGGER).ifPresent(e -> {
				ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
				book.addEnchantment(e, 1);
				books.add(book);
			});
			if (!books.isEmpty()) {
				entries.addAfter(Items.ENCHANTED_BOOK, books);
			}
		});
	}
}
