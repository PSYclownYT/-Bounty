package io.github.psyclownyt.bounties;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.RangedCrossbowAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;

import java.util.UUID;

final class Outlaw extends Monster implements CrossbowAttackMob {
    private UUID owner;
    private UUID contractId;
    private boolean leader;

    Outlaw(EntityType<? extends Outlaw> type, Level level) {
        super(type, level);
        setCanPickUpLoot(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            setDropChance(slot, 0.0F);
        }
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 22)
                .add(Attributes.MOVEMENT_SPEED, 0.29)
                .add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.FOLLOW_RANGE, 28);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        var gun = ArtificeCompat.gunGoal(this);
        if (gun != null) {
            goalSelector.addGoal(2, gun);
        }
        goalSelector.addGoal(3, new RangedCrossbowAttackGoal<>(this, 1.0, 15.0F));
        goalSelector.addGoal(3, new RangedBowAttackGoal<>(this, 1.0, 28, 16.0F));
        goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.12, false) {
            @Override
            public boolean canUse() {
                return !hasRangedWeapon() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !hasRangedWeapon() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.75));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true,
                target -> level().getDifficulty() != Difficulty.PEACEFUL));
    }

    @Override
    protected void customServerAiStep() {
        if (level().getDifficulty() == Difficulty.PEACEFUL) {
            setTarget(null);
        }
        super.customServerAiStep();
    }

    void equipFor(BountyTier tier, int member, UUID player, UUID id, BlockPos camp) {
        owner = player;
        contractId = id;
        leader = member == 0;
        setPersistenceRequired();
        restrictTo(camp, 18);
        if (leader) {
            setCustomName(Component.translatable("entity.wildwestbounties.outlaw.leader", BountyService.tierName(tier)));
            setCustomNameVisible(true);
        }

        Item weapon = switch (tier) {
            case LONE_OUTLAW -> switch (random.nextInt(3)) {
                case 0 -> Items.IRON_SWORD;
                case 1 -> Items.STONE_AXE;
                default -> Items.BOW;
            };
            case REVOLVER_GANG -> switch (member) {
                case 0 -> ArtificeCompat.weapon("blackpowder_revolver", Items.CROSSBOW);
                case 1 -> Items.IRON_AXE;
                default -> Items.BOW;
            };
            case MOST_WANTED -> switch (member) {
                case 0 -> ArtificeCompat.weapon("six_shooter", Items.CROSSBOW);
                case 1 -> ArtificeCompat.weapon("blackpowder_revolver", Items.CROSSBOW);
                case 2 -> Items.IRON_SWORD;
                case 3 -> Items.IRON_AXE;
                default -> Items.BOW;
            };
        };
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon));
        if (tier == BountyTier.MOST_WANTED && member < 3) {
            setItemSlot(EquipmentSlot.CHEST, new ItemStack(leader ? Items.IRON_CHESTPLATE : Items.LEATHER_CHESTPLATE));
        }
        if (leader && tier != BountyTier.LONE_OUTLAW) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(tier == BountyTier.MOST_WANTED ? 36 : 28);
            setHealth(getMaxHealth());
        }
    }

    private boolean hasRangedWeapon() {
        ItemStack weapon = getMainHandItem();
        return weapon.is(Items.BOW) || weapon.is(Items.CROSSBOW)
                || weapon.is(ArtificeCompat.item("blackpowder_revolver"))
                || weapon.is(ArtificeCompat.item("six_shooter"));
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (getMainHandItem().is(Items.CROSSBOW)) {
            performCrossbowAttack(this, 1.6F);
            return;
        }
        ItemStack bow = getItemInHand(InteractionHand.MAIN_HAND);
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this, new ItemStack(Items.ARROW), power, bow);
        double x = target.getX() - getX();
        double y = target.getY(1.0 / 3.0) - arrow.getY();
        double z = target.getZ() - getZ();
        arrow.shoot(x, y + Math.sqrt(x * x + z * z) * 0.2, z, 1.6F, 8.0F);
        level().addFreshEntity(arrow);
        playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 0.9F);
    }

    @Override
    public void setChargingCrossbow(boolean value) {
        // The renderer reads the synchronized use item for the charge pose.
    }

    @Override
    public void onCrossbowAttackPerformed() {
        noActionTime = 0;
    }

    // A custom mob uses the loaded crossbow rather than requiring inventory ammunition.
    @Override
    public boolean canFireProjectileWeapon(ProjectileWeaponItem item) {
        return item instanceof CrossbowItem || item == Items.BOW;
    }

    UUID owner() {
        return owner;
    }

    UUID contractId() {
        return contractId;
    }

    boolean isLeader() {
        return leader;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean playerKill) {
        // Never roll equipment drops, including bonuses from Looting.
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null && contractId != null) {
            tag.putUUID("ContractOwner", owner);
            tag.putUUID("ContractId", contractId);
            tag.putBoolean("BountyLeader", leader);
        }
        if (hasRestriction()) {
            tag.putLong("Camp", getRestrictCenter().asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("ContractOwner") && tag.hasUUID("ContractId")) {
            owner = tag.getUUID("ContractOwner");
            contractId = tag.getUUID("ContractId");
            leader = tag.getBoolean("BountyLeader");
        }
        if (tag.contains("Camp")) {
            restrictTo(BlockPos.of(tag.getLong("Camp")), 18);
        }
    }
}
