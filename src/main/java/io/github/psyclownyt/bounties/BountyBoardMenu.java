package io.github.psyclownyt.bounties;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.Arrays;

final class BountyBoardMenu extends ChestMenu {
    private static final int FIRST_TIER = 11;
    private static final int CLAIM = 13;
    private static final int SUPPLIES = 15;
    private static final int HEAT = 22;

    private final ServerPlayer player;
    private final BlockPos board;
    private final SimpleContainer display;

    BountyBoardMenu(int id, Inventory inventory, ServerPlayer player, BlockPos board) {
        this(id, inventory, player, board, new SimpleContainer(27));
    }

    private BountyBoardMenu(int id, Inventory inventory, ServerPlayer player, BlockPos board, SimpleContainer display) {
        super(MenuType.GENERIC_9x3, id, inventory, display, 3);
        this.player = player;
        this.board = board.immutable();
        this.display = display;
        refresh();
    }

    @Override
    public boolean stillValid(Player viewer) {
        return viewer == player && viewer.level().getBlockState(board).is(WildWestBounties.BOARD.get())
                && board.distToCenterSqr(viewer.getX(), viewer.getY(), viewer.getZ()) <= 64;
    }

    @Override
    public ItemStack quickMoveStack(Player viewer, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player viewer) {
        if (stillValid(viewer) && slot >= 0 && slot < display.getContainerSize() && type == ClickType.PICKUP) {
            BountyData data = BountyData.get(player.serverLevel());
            BountyData.Contract contract = data.contracts.get(player.getUUID());
            BountyTier[] tiers = BountyTier.values();
            int tierIndex = (slot - FIRST_TIER) / 2;
            if (contract == null && slot >= FIRST_TIER && (slot - FIRST_TIER) % 2 == 0 && tierIndex < tiers.length) {
                BountyService.accept(player, board, tiers[tierIndex]);
            } else if (contract != null && slot == CLAIM && contract.complete) {
                BountyService.tryTurnIn(player, board, true);
            } else if (contract != null && slot == SUPPLIES) {
                BountyService.replaceSupplies(player, board);
            }
            refresh();
        }
        // The client uses vanilla chest slots. Undo its optimistic pickup without moving any items.
        broadcastFullState();
    }

    @Override
    public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    private void refresh() {
        BountyData data = BountyData.get(player.serverLevel());
        BountyData.Contract contract = data.contracts.get(player.getUUID());
        if (contract == null) {
            for (BountyTier tier : BountyTier.values()) {
                setDisplay(FIRST_TIER + 2 * tier.ordinal(), icon(tier.icon, BountyService.tierName(tier),
                        Component.translatable("gui.wildwestbounties.members", tier.members),
                        Component.translatable("gui.wildwestbounties.reward", tier.reward),
                        Component.translatable("gui.wildwestbounties.accept")));
            }
        } else {
            setDisplay(FIRST_TIER, ItemStack.EMPTY);
            setDisplay(CLAIM, icon(contract.complete ? Items.EMERALD : WildWestBounties.SLIP.get(),
                    BountyService.tierName(contract.tier),
                    Component.translatable(contract.complete
                            ? "gui.wildwestbounties.claim" : "gui.wildwestbounties.active"),
                    Component.translatable("gui.wildwestbounties.issuer", contract.board.getX(), contract.board.getZ())));
            setDisplay(SUPPLIES, icon(Items.COMPASS, Component.translatable("gui.wildwestbounties.supplies"),
                    Component.translatable("gui.wildwestbounties.supplies.hint")));
        }
        BountyData.Wanted wanted = data.wanted.get(player.getUUID());
        setDisplay(HEAT, icon(Items.BOOK, Component.translatable("gui.wildwestbounties.heat",
                wanted == null ? 0 : wanted.heat), Component.translatable("gui.wildwestbounties.heat.hint")));
    }

    private void setDisplay(int slot, ItemStack stack) {
        if (!ItemStack.matches(display.getItem(slot), stack)) {
            display.setItem(slot, stack);
        }
    }

    private static ItemStack icon(Item item, Component title, Component... lore) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, title.copy().withStyle(ChatFormatting.GOLD));
        stack.set(DataComponents.ITEM_LORE, new ItemLore(Arrays.stream(lore)
                .map(line -> (Component) line.copy().withStyle(ChatFormatting.GRAY)).toList()));
        return stack;
    }
}
