package io.github.psyclownyt.bounties;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class VillageBoards {
    static void placeNearby(ServerLevel level, ChunkPos chunk, BountyData data) {
        for (StructureStart village : villagesInChunk(level, chunk)) {
            long key = village.getChunkPos().toLong();
            BlockPos existing = data.villageBoards.get(key);
            if (existing != null && (!level.hasChunkAt(existing)
                    || level.getBlockState(existing).is(WildWestBounties.BOARD.get()))) {
                continue;
            }

            BlockPos square = village.getPieces().getFirst().getBoundingBox().getCenter();
            if (!level.hasChunkAt(square)) {
                continue;
            }
            BlockPos anchor = findBell(level, square);
            for (BlockPos candidate : BlockPos.withinManhattan(anchor, 12, 0, 12)) {
                BlockPos site = surface(level, candidate);
                if (site == null || Math.abs(site.getY() - anchor.getY()) > 5
                        || !village.getBoundingBox().isInside(site)) {
                    continue;
                }

                Direction facing = facingPath(level, site, anchor);
                if (level.setBlock(site, WildWestBounties.BOARD.get().defaultBlockState()
                        .setValue(BountyBoardBlock.FACING, facing), Block.UPDATE_ALL)) {
                    data.villageBoards.put(key, site.immutable());
                    data.setDirty();
                    break;
                }
            }
        }
    }

    static boolean isVillage(ServerLevel level, BlockPos pos) {
        return level.dimension() == net.minecraft.world.level.Level.OVERWORLD
                && (level.isVillage(pos) || villagesInChunk(level, new ChunkPos(pos)).stream()
                .anyMatch(start -> start.getBoundingBox().isInside(pos)));
    }

    static boolean isWithinStructure(ServerLevel level, BlockPos pos) {
        return villagesInChunk(level, new ChunkPos(pos)).stream().anyMatch(start -> start.getBoundingBox().isInside(pos));
    }

    private static List<StructureStart> villagesInChunk(ServerLevel level, ChunkPos chunk) {
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Set<Structure> villages = new HashSet<>();
        registry.getTag(StructureTags.VILLAGE).stream()
                .flatMap(HolderSet.Named::stream).map(Holder::value).forEach(villages::add);
        return level.structureManager().startsForStructure(chunk, villages::contains);
    }

    private static BlockPos findBell(ServerLevel level, BlockPos square) {
        for (BlockPos pos : BlockPos.withinManhattan(square, 12, 5, 12)) {
            if (level.hasChunkAt(pos) && level.getBlockState(pos).is(Blocks.BELL)) {
                return pos.immutable();
            }
        }
        return square;
    }

    private static BlockPos surface(ServerLevel level, BlockPos column) {
        if (!level.hasChunkAt(column)) {
            return null;
        }
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        var ground = level.getBlockState(pos.below());
        if ((ground.is(Blocks.DIRT_PATH) || ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.SAND)
                || ground.is(Blocks.PODZOL) || ground.is(Blocks.SNOW_BLOCK) || ground.is(Blocks.COARSE_DIRT)
                || ground.is(Blocks.DIRT) || ground.is(Blocks.COBBLESTONE) || ground.is(Blocks.SANDSTONE))
                && level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above())) {
            return pos;
        }
        return null;
    }

    private static Direction facingPath(ServerLevel level, BlockPos site, BlockPos anchor) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos adjacent = site.relative(direction);
            if (level.hasChunkAt(adjacent) && level.getBlockState(adjacent.below()).is(Blocks.DIRT_PATH)) {
                return direction;
            }
        }
        int dx = anchor.getX() - site.getX();
        int dz = anchor.getZ() - site.getZ();
        return Math.abs(dx) > Math.abs(dz)
                ? (dx > 0 ? Direction.EAST : Direction.WEST)
                : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
    }
}
