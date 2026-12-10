package io.github.psyclownyt.bounties;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

final class PardonItem extends Item {
    PardonItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            BountyData data = BountyData.get(serverPlayer.serverLevel());
            if (data.wanted.remove(player.getUUID()) == null) {
                BountyService.tell(serverPlayer, "no_heat");
                return InteractionResultHolder.fail(stack);
            }
            data.setDirty();
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            BountyService.tell(serverPlayer, "pardoned");
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
