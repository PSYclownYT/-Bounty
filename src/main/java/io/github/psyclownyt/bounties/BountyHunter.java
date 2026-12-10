package io.github.psyclownyt.bounties;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.level.Level;

import java.util.UUID;

final class BountyHunter extends PathfinderMob {
    private UUID quarry;
    private long expires;

    BountyHunter(EntityType<? extends BountyHunter> type, Level level) {
        super(type, level);
        setCanPickUpLoot(false);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 28).add(Attributes.MOVEMENT_SPEED, 0.31)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 48);
    }

    void pursue(ServerPlayer player) {
        quarry = player.getUUID();
        expires = level().getGameTime() + 20 * 90;
        setPersistenceRequired();
        setCustomName(net.minecraft.network.chat.Component.translatable("entity.wildwestbounties.bounty_hunter"));
        setCustomNameVisible(true);
        setTarget(player);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        ServerLevel level = (ServerLevel) level();
        if (quarry == null || level.getGameTime() >= expires || level.getDifficulty() == Difficulty.PEACEFUL) {
            discard();
            return;
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(quarry);
        BountyData.Wanted wanted = BountyData.get(level).wanted.get(quarry);
        if (wanted == null || wanted.heat < BountyEvents.HUNT_THRESHOLD || player == null
                || player.level() != level || player.isCreative() || player.isSpectator() || !player.isAlive()) {
            discard();
            return;
        }
        if (getTarget() != player) {
            setTarget(player);
        }
        super.customServerAiStep();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (quarry != null) {
            tag.putUUID("Quarry", quarry);
            tag.putLong("Expires", expires);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        quarry = tag.hasUUID("Quarry") ? tag.getUUID("Quarry") : null;
        expires = tag.getLong("Expires");
    }
}
