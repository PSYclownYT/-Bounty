package io.github.psyclownyt.bounties;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class BountyData extends SavedData {
    private static final Factory<BountyData> FACTORY = new Factory<>(BountyData::new, BountyData::load, null);

    final Map<Long, BlockPos> villageBoards = new HashMap<>();
    final Map<UUID, Contract> contracts = new HashMap<>();
    final Map<UUID, Wanted> wanted = new HashMap<>();

    static BountyData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, WildWestBounties.ID);
    }

    static final class Contract {
        final UUID id;
        final BlockPos board;
        final BountyTier tier;
        BlockPos camp;
        boolean deployed;
        boolean complete;

        Contract(UUID id, BlockPos board, BountyTier tier, BlockPos camp) {
            this.id = id;
            this.board = board;
            this.tier = tier;
            this.camp = camp;
        }
    }

    static final class Wanted {
        int heat;
        long nextHunt;
        long nextAssault;
    }

    private static BountyData load(CompoundTag root, HolderLookup.Provider registries) {
        BountyData data = new BountyData();
        for (Tag entry : root.getList("Boards", Tag.TAG_COMPOUND)) {
            CompoundTag board = (CompoundTag) entry;
            data.villageBoards.put(board.getLong("Village"), BlockPos.of(board.getLong("Board")));
        }
        for (Tag entry : root.getList("Contracts", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) entry;
            if (!saved.hasUUID("Player") || !saved.hasUUID("Id")) {
                continue;
            }
            Contract contract = new Contract(saved.getUUID("Id"), BlockPos.of(saved.getLong("Board")),
                    BountyTier.read(saved.getString("Tier")), BlockPos.of(saved.getLong("Camp")));
            contract.deployed = saved.getBoolean("Deployed");
            contract.complete = saved.getBoolean("Complete");
            data.contracts.put(saved.getUUID("Player"), contract);
        }
        for (Tag entry : root.getList("Wanted", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) entry;
            if (saved.hasUUID("Player") && saved.getInt("Heat") > 0) {
                Wanted record = new Wanted();
                record.heat = saved.getInt("Heat");
                record.nextHunt = saved.getLong("NextHunt");
                record.nextAssault = saved.getLong("NextAssault");
                data.wanted.put(saved.getUUID("Player"), record);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag root, HolderLookup.Provider registries) {
        ListTag boards = new ListTag();
        villageBoards.forEach((village, pos) -> {
            CompoundTag board = new CompoundTag();
            board.putLong("Village", village);
            board.putLong("Board", pos.asLong());
            boards.add(board);
        });
        root.put("Boards", boards);
        ListTag jobs = new ListTag();
        contracts.forEach((player, contract) -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("Player", player);
            saved.putUUID("Id", contract.id);
            saved.putLong("Board", contract.board.asLong());
            saved.putLong("Camp", contract.camp.asLong());
            saved.putString("Tier", contract.tier.key);
            saved.putBoolean("Deployed", contract.deployed);
            saved.putBoolean("Complete", contract.complete);
            jobs.add(saved);
        });
        root.put("Contracts", jobs);
        ListTag warrants = new ListTag();
        wanted.forEach((player, record) -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("Player", player);
            saved.putInt("Heat", record.heat);
            saved.putLong("NextHunt", record.nextHunt);
            saved.putLong("NextAssault", record.nextAssault);
            warrants.add(saved);
        });
        root.put("Wanted", warrants);
        return root;
    }
}
