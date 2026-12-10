package io.github.psyclownyt.bounties;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class BountyEvents {
    static final int HUNT_THRESHOLD = 12;
    private static final int MAX_HEAT = 100;

    private BountyEvents() {}

    static void playerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()
                || player.tickCount % 20 != 0 || player.level().dimension() != Level.OVERWORLD) {
            return;
        }
        ServerLevel level = player.serverLevel();
        BountyData data = BountyData.get(level);
        if (player.tickCount % 40 == 0) {
            VillageBoards.placeNearby(level, new ChunkPos(player.blockPosition()), data);
        }
        BountyService.tick(player, data);
        if (player.tickCount % 200 == 0) {
            tryHunt(player, data);
        }
    }

    static void chunkSent(ChunkWatchEvent.Sent event) {
        ServerLevel level = event.getLevel();
        if (level.dimension() == Level.OVERWORLD && !event.getChunk().getAllReferences().isEmpty()) {
            VillageBoards.placeNearby(level, event.getPos(), BountyData.get(level));
        }
    }

    static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel)) {
            return;
        }
        if (event.getEntity() instanceof Outlaw outlaw) {
            BountyService.leaderDefeated(outlaw);
        } else if (event.getSource().getEntity() instanceof ServerPlayer player
                && isProtectedResident(event.getEntity())) {
            recordCrime(player, event.getEntity().blockPosition(), 30, false);
        }
    }

    static void onDamage(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getSource().getEntity() instanceof ServerPlayer player
                && isProtectedResident(event.getEntity())) {
            recordCrime(player, event.getEntity().blockPosition(), 12, true);
        }
    }

    static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player
                && (event.getState().is(Blocks.BELL) || event.getState().is(WildWestBounties.BOARD.get()))) {
            recordCrime(player, event.getPos(), 16, false);
        }
    }

    private static boolean isProtectedResident(Entity entity) {
        return entity instanceof Villager || entity instanceof IronGolem golem && !golem.isPlayerCreated();
    }

    private static void recordCrime(ServerPlayer player, BlockPos pos, int amount, boolean assault) {
        ServerLevel level = player.serverLevel();
        if (player.isCreative() || player.isSpectator() || !VillageBoards.isVillage(level, pos)) {
            return;
        }
        BountyData data = BountyData.get(level);
        BountyData.Wanted wanted = data.wanted.computeIfAbsent(player.getUUID(), id -> new BountyData.Wanted());
        if (assault && wanted.nextAssault > level.getGameTime()) {
            return;
        }
        if (assault) {
            wanted.nextAssault = level.getGameTime() + 60;
        }
        wanted.heat = Math.min(MAX_HEAT, wanted.heat + amount);
        data.setDirty();
        BountyService.tell(player, "wanted", wanted.heat);
    }

    private static void tryHunt(ServerPlayer player, BountyData data) {
        ServerLevel level = player.serverLevel();
        BountyData.Wanted wanted = data.wanted.get(player.getUUID());
        if (wanted == null || wanted.heat < HUNT_THRESHOLD || level.getGameTime() < wanted.nextHunt
                || player.isCreative() || !player.isAlive() || level.getDifficulty() == Difficulty.PEACEFUL
                || level.random.nextInt(120) >= wanted.heat) {
            return;
        }
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            int distance = 19 + level.random.nextInt(14);
            BlockPos column = player.blockPosition().offset((int) (Math.cos(angle) * distance), 0,
                    (int) (Math.sin(angle) * distance));
            if (!level.hasChunkAt(column) || !level.getWorldBorder().isWithinBounds(column)) {
                continue;
            }
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (Math.abs(pos.getY() - player.getBlockY()) > 8 || !level.isEmptyBlock(pos)
                    || !level.isEmptyBlock(pos.above()) || !level.getFluidState(pos.below()).isEmpty()) {
                continue;
            }
            BountyHunter hunter = WildWestBounties.HUNTER.get().create(level);
            if (hunter == null) {
                return;
            }
            hunter.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
            if (!level.noCollision(hunter)) {
                continue;
            }
            hunter.pursue(player);
            if (level.addFreshEntity(hunter)) {
                wanted.nextHunt = level.getGameTime() + 20 * 120;
                data.setDirty();
                BountyService.tell(player, "hunter");
                return;
            }
        }
    }
}
