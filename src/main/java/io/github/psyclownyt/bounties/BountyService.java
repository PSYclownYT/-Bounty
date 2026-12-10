package io.github.psyclownyt.bounties;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.UUID;

final class BountyService {
    static void accept(ServerPlayer player, BlockPos board, BountyTier tier) {
        ServerLevel level = player.serverLevel();
        BountyData data = BountyData.get(level);
        if (data.contracts.containsKey(player.getUUID())) {
            tell(player, "already_active");
            return;
        }
        if (level.dimension() != Level.OVERWORLD || level.getDifficulty() == Difficulty.PEACEFUL) {
            tell(player, "unavailable");
            return;
        }
        if (!VillageBoards.isVillage(level, board)) {
            tell(player, "village_only");
            return;
        }
        BlockPos camp = OutlawCamps.reserve(level, data, board, null);
        if (camp == null) {
            tell(player, "no_camp");
            return;
        }
        BountyData.Contract contract = new BountyData.Contract(UUID.randomUUID(), board.immutable(), tier, camp);
        data.contracts.put(player.getUUID(), contract);
        data.setDirty();
        give(player, BountyItems.slip(contract));
        give(player, BountyItems.compass(contract));
        tell(player, "accepted", tierName(tier));
    }

    static void tick(ServerPlayer player, BountyData data) {
        BountyData.Contract contract = data.contracts.get(player.getUUID());
        if (contract == null || player.isSpectator()) {
            return;
        }
        ItemStack slip = BountyItems.find(player, WildWestBounties.SLIP.get(), contract.id);
        if (slip.isEmpty()) {
            return;
        }
        BountyItems.updateSlip(slip, contract);
        ItemStack compass = BountyItems.find(player, Items.COMPASS, contract.id);
        if (!compass.isEmpty()) {
            BountyItems.pointCompass(compass, contract);
        }
        ServerLevel level = player.serverLevel();
        if (!contract.complete && !contract.deployed && level.getDifficulty() != Difficulty.PEACEFUL
                && contract.camp.distToCenterSqr(player.getX(), contract.camp.getY() + 0.5, player.getZ()) <= 55 * 55) {
            OutlawCamps.tryDeploy(player, data, contract);
        }
    }

    static boolean tryTurnIn(ServerPlayer player, BlockPos board, boolean showError) {
        ServerLevel level = player.serverLevel();
        BountyData data = BountyData.get(level);
        BountyData.Contract contract = data.contracts.get(player.getUUID());
        if (contract == null || !contract.complete) {
            if (showError) {
                tell(player, "incomplete");
            }
            return false;
        }
        if (!isIssuingBoard(level, contract, board)) {
            tell(player, "return_to_board", contract.board.getX(), contract.board.getZ());
            return false;
        }
        if (BountyItems.find(player, WildWestBounties.SLIP.get(), contract.id).isEmpty()) {
            tell(player, "need_slip");
            return false;
        }
        data.contracts.remove(player.getUUID());
        data.setDirty();
        BountyItems.removeContractItems(player, contract.id);
        give(player, new ItemStack(Items.EMERALD, contract.tier.reward));
        tell(player, "reward", contract.tier.reward);
        return true;
    }

    static void replaceSupplies(ServerPlayer player, BlockPos board) {
        BountyData.Contract contract = BountyData.get(player.serverLevel()).contracts.get(player.getUUID());
        if (contract == null) {
            return;
        }
        if (!isIssuingBoard(player.serverLevel(), contract, board)) {
            tell(player, "return_to_board", contract.board.getX(), contract.board.getZ());
            return;
        }
        if (BountyItems.find(player, WildWestBounties.SLIP.get(), contract.id).isEmpty()) {
            give(player, BountyItems.slip(contract));
        }
        if (BountyItems.find(player, Items.COMPASS, contract.id).isEmpty()) {
            give(player, BountyItems.compass(contract));
        }
        tell(player, "supplies");
    }

    static void leaderDefeated(Outlaw outlaw) {
        if (outlaw.owner() == null || !outlaw.isLeader()) {
            return;
        }
        ServerLevel level = (ServerLevel) outlaw.level();
        BountyData data = BountyData.get(level);
        BountyData.Contract contract = data.contracts.get(outlaw.owner());
        if (contract != null && contract.id.equals(outlaw.contractId()) && !contract.complete) {
            contract.complete = true;
            data.setDirty();
            ServerPlayer owner = level.getServer().getPlayerList().getPlayer(outlaw.owner());
            if (owner != null) {
                tell(owner, "defeated", contract.board.getX(), contract.board.getZ());
            }
        }
    }

    private static boolean isIssuingBoard(ServerLevel level, BountyData.Contract contract, BlockPos board) {
        return level.dimension() == Level.OVERWORLD
                && (contract.board.equals(board)
                || (board.closerThan(contract.board, 64) && VillageBoards.isVillage(level, board)));
    }

    static Component tierName(BountyTier tier) {
        return Component.translatable("gui.wildwestbounties.tier." + tier.key);
    }

    static void tell(ServerPlayer player, String message, Object... args) {
        player.sendSystemMessage(Component.translatable("message.wildwestbounties." + message, args)
                .withStyle(ChatFormatting.GOLD));
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack) && !stack.isEmpty()) {
            var dropped = player.drop(stack, false);
            if (dropped != null) {
                dropped.setTarget(player.getUUID());
                dropped.setNoPickUpDelay();
            }
        }
    }
}
