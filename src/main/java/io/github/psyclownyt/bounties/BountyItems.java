package io.github.psyclownyt.bounties;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.LodestoneTracker;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

final class BountyItems {
    private static final String CONTRACT_KEY = "WildWestBounty";

    static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS)) {
            event.accept(WildWestBounties.BOARD_ITEM.get());
        }
        if (event.getTabKey().equals(CreativeModeTabs.INGREDIENTS)) {
            event.accept(WildWestBounties.PARDON.get());
        }
    }

    static ItemStack slip(BountyData.Contract contract) {
        ItemStack result = tagged(WildWestBounties.SLIP.get(), contract.id);
        updateSlip(result, contract);
        return result;
    }

    static void updateSlip(ItemStack stack, BountyData.Contract contract) {
        stack.set(DataComponents.ITEM_LORE, new ItemLore(List.of(
                Component.translatable("gui.wildwestbounties.tier." + contract.tier.key).withStyle(ChatFormatting.GOLD),
                Component.translatable(contract.complete ? "item.wildwestbounties.bounty_slip.complete"
                        : "item.wildwestbounties.bounty_slip.hint").withStyle(ChatFormatting.GRAY))));
    }

    static ItemStack compass(BountyData.Contract contract) {
        ItemStack result = tagged(Items.COMPASS, contract.id);
        pointCompass(result, contract);
        return result;
    }

    static void pointCompass(ItemStack stack, BountyData.Contract contract) {
        BlockPos target = contract.complete ? contract.board : contract.camp;
        stack.set(DataComponents.ITEM_NAME, Component.translatable(contract.complete
                ? "item.wildwestbounties.return_compass" : "item.wildwestbounties.camp_compass"));
        stack.set(DataComponents.LODESTONE_TRACKER,
                new LodestoneTracker(Optional.of(GlobalPos.of(Level.OVERWORLD, target)), false));
    }

    static ItemStack find(ServerPlayer player, Item item, UUID contract) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.is(item) && belongsTo(stack, contract)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    static void removeContractItems(ServerPlayer player, UUID contract) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (belongsTo(inventory.getItem(slot), contract)) {
                inventory.setItem(slot, ItemStack.EMPTY);
            }
        }
    }

    private static ItemStack tagged(Item item, UUID contract) {
        ItemStack result = new ItemStack(item);
        CustomData.update(DataComponents.CUSTOM_DATA, result, tag -> tag.putUUID(CONTRACT_KEY, contract));
        return result;
    }

    private static boolean belongsTo(ItemStack stack, UUID contract) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return false;
        }
        CompoundTag tag = data.copyTag();
        return tag.hasUUID(CONTRACT_KEY) && contract.equals(tag.getUUID(CONTRACT_KEY));
    }
}
