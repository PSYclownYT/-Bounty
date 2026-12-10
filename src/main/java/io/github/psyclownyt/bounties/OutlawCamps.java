package io.github.psyclownyt.bounties;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;

final class OutlawCamps {
    private static final int HALF_WIDTH = 2;
    private static final int[][] SPAWNS = {{0, 0}, {-1, 1}, {1, 1}, {-1, -1}, {1, -1}};

    static BlockPos reserve(ServerLevel level, BountyData data, BlockPos board, BlockPos previous) {
        var source = level.getChunkSource();
        for (int attempt = 0; attempt < 30; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            double distance = 185 + level.random.nextInt(151);
            int x = board.getX() + (int) (Math.cos(angle) * distance);
            int z = board.getZ() + (int) (Math.sin(angle) * distance);
            BlockPos column = new BlockPos(x, level.getSeaLevel(), z);
            if (!level.getWorldBorder().isWithinBounds(column.offset(-20, 0, -20))
                    || !level.getWorldBorder().isWithinBounds(column.offset(20, 0, 20))
                    || (previous != null && horizontalDistanceSquared(previous, column) < 75 * 75)
                    || occupied(data, column)) {
                continue;
            }
            int ground = source.getGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                    level, source.randomState());
            int surface = source.getGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                    level, source.randomState());
            if (ground == surface && ground > level.getMinBuildHeight() + 5 && ground < level.getMaxBuildHeight() - 10) {
                return column.atY(ground);
            }
        }
        return null;
    }

    static void tryDeploy(ServerPlayer player, BountyData data, BountyData.Contract contract) {
        ServerLevel level = player.serverLevel();
        BlockPos target = contract.camp;
        if (!level.hasChunkAt(target.offset(-17, 0, -17)) || !level.hasChunkAt(target.offset(17, 0, 17))) {
            return;
        }
        for (BlockPos column : BlockPos.withinManhattan(target, 14, 0, 14)) {
            BlockPos site = findPlot(level, column);
            if (site != null && spawnCamp(level, player, contract, site)) {
                contract.camp = site;
                contract.deployed = true;
                data.setDirty();
                BountyService.tell(player, "camp_spawned");
                return;
            }
        }
        BlockPos alternate = reserve(level, data, contract.board, target);
        if (alternate != null) {
            contract.camp = alternate;
            data.setDirty();
            BountyService.tell(player, "camp_relocated");
        }
    }

    private static boolean occupied(BountyData data, BlockPos candidate) {
        return data.contracts.values().stream()
                .anyMatch(contract -> horizontalDistanceSquared(contract.camp, candidate) < 55 * 55);
    }

    private static long horizontalDistanceSquared(BlockPos first, BlockPos second) {
        long x = (long) first.getX() - second.getX();
        long z = (long) first.getZ() - second.getZ();
        return x * x + z * z;
    }

    private static BlockPos findPlot(ServerLevel level, BlockPos column) {
        if (!level.hasChunkAt(column.offset(-HALF_WIDTH, 0, -HALF_WIDTH))
                || !level.hasChunkAt(column.offset(HALF_WIDTH, 0, HALF_WIDTH))) {
            return null;
        }
        int center = height(level, column);
        int top = center;
        int bottom = center;
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = -HALF_WIDTH; z <= HALF_WIDTH; z++) {
                BlockPos floor = column.offset(x, 0, z).atY(height(level, column.offset(x, 0, z)));
                var ground = level.getBlockState(floor.below());
                if (!ground.getFluidState().isEmpty() || !(ground.is(BlockTags.DIRT) || ground.is(BlockTags.SAND)
                        || ground.is(BlockTags.TERRACOTTA) || ground.is(Blocks.STONE)
                        || ground.is(Blocks.SNOW_BLOCK) || ground.is(Blocks.GRAVEL))) {
                    return null;
                }
                top = Math.max(top, floor.getY());
                bottom = Math.min(bottom, floor.getY());
                if (top - bottom > 2) {
                    return null;
                }
                for (int dy = 0; dy <= 6; dy++) {
                    var state = level.getBlockState(floor.above(dy));
                    if (!state.isAir() && !state.is(Blocks.SHORT_GRASS) && !state.is(Blocks.FERN)
                            && !state.is(Blocks.SNOW) && !state.is(Blocks.TALL_GRASS)) {
                        return null;
                    }
                }
            }
        }
        BlockPos site = column.atY(top + 1);
        return level.isOutsideBuildHeight(site.above(3)) || VillageBoards.isWithinStructure(level, site) ? null : site;
    }

    private static int height(ServerLevel level, BlockPos column) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
    }

    private static boolean spawnCamp(ServerLevel level, ServerPlayer player, BountyData.Contract contract, BlockPos site) {
        List<Outlaw> spawned = new ArrayList<>();
        for (int i = 0; i < contract.tier.members; i++) {
            Outlaw outlaw = WildWestBounties.OUTLAW.get().create(level);
            if (outlaw == null) {
                spawned.forEach(Outlaw::discard);
                return false;
            }
            int[] offset = SPAWNS[i];
            outlaw.moveTo(site.getX() + offset[0] + 0.5, site.getY(), site.getZ() + offset[1] + 0.5,
                    level.random.nextFloat() * 360.0F, 0);
            outlaw.equipFor(contract.tier, i, player.getUUID(), contract.id, site);
            if (!level.addFreshEntity(outlaw)) {
                spawned.forEach(Outlaw::discard);
                return false;
            }
            spawned.add(outlaw);
        }

        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = -HALF_WIDTH; z <= HALF_WIDTH; z++) {
                BlockPos pos = site.offset(x, 0, z);
                level.setBlock(pos.below(), Blocks.SPRUCE_PLANKS.defaultBlockState(), Block.UPDATE_ALL);
                for (int dy = 0; dy < 3; dy++) {
                    if (!level.isEmptyBlock(pos.above(dy))) {
                        level.setBlock(pos.above(dy), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
        }
        for (int x : new int[]{-2, 2}) {
            level.setBlock(site.offset(x, 0, -2), Blocks.SPRUCE_FENCE.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(site.offset(x, 1, -2), Blocks.SPRUCE_FENCE.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int x = -2; x <= 2; x++) {
            level.setBlock(site.offset(x, 2, -2), Blocks.RED_WOOL.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(site.offset(x, 2, -1), Blocks.BROWN_WOOL.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(site.offset(0, 0, 2), Blocks.SOUL_CAMPFIRE.defaultBlockState(), Block.UPDATE_ALL);
        return true;
    }
}
