package io.github.psyclownyt.bounties;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

final class SheriffTrades {
    static void register(VillagerTradesEvent event) {
        if (event.getType() != WildWestBounties.SHERIFF.get()) {
            return;
        }

        var trades = event.getTrades();
        trades.get(1).add((trader, random) -> new MerchantOffer(new ItemCost(Items.COAL, 14),
                new ItemStack(Items.EMERALD), 16, 2, 0.05F));
        trades.get(1).add((trader, random) -> sell(8, new ItemStack(WildWestBounties.PARDON.get()), 8, 2));

        trades.get(2).add((trader, random) -> sell(7, new ItemStack(Items.IRON_SWORD), 8, 5));
        trades.get(2).add((trader, random) -> sell(2, new ItemStack(Items.ARROW, 16), 16, 5));
        trades.get(3).add((trader, random) -> sell(9, new ItemStack(Items.CROSSBOW), 8, 10));
        trades.get(3).add((trader, random) -> sell(4, new ItemStack(Items.SPECTRAL_ARROW, 12), 12, 10));
        trades.get(4).add((trader, random) -> {
            var enchantments = trader.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            var enchantmentsOnBook = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            enchantmentsOnBook.set(enchantments.getHolderOrThrow(Enchantments.POWER), 3);
            book.set(DataComponents.STORED_ENCHANTMENTS, enchantmentsOnBook.toImmutable());
            return sell(18, book, 6, 15);
        });
        trades.get(5).add((trader, random) -> {
            var enchantments = trader.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.enchant(enchantments.getHolderOrThrow(Enchantments.SHARPNESS), 3);
            return sell(30, sword, 4, 20);
        });

        // Replace one offer per level when Artifice is available. Villagers choose at most two per level.
        replaceWithArtifice(event, 2, 1, "bullet", 16, 3, 16, 5);
        replaceWithArtifice(event, 3, 1, "blackpowder_revolver", 1, 20, 6, 10);
        replaceWithArtifice(event, 4, 1, "steel_core_modifier", 1, 14, 6, 15);
        replaceWithArtifice(event, 5, 1, "six_shooter", 1, 38, 4, 20);
    }

    private static void replaceWithArtifice(VillagerTradesEvent event, int level, int index,
                                           String id, int count, int price, int uses, int xp) {
        Item item = ArtificeCompat.item(id);
        if (item != Items.AIR) {
            var offers = event.getTrades().get(level);
            VillagerTrades.ItemListing offer = (trader, random) -> sell(price, new ItemStack(item, count), uses, xp);
            if (index < offers.size()) {
                offers.set(index, offer);
            } else {
                offers.add(offer);
            }
        }
    }

    private static MerchantOffer sell(int emeralds, ItemStack item, int uses, int xp) {
        return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), item, uses, xp, 0.05F);
    }
}
