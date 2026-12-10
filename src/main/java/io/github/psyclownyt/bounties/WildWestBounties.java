package io.github.psyclownyt.bounties;

import com.google.common.collect.ImmutableSet;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

import java.util.Set;

@Mod(WildWestBounties.ID)
public final class WildWestBounties {
    public static final String ID = "wildwestbounties";
    static final Logger LOGGER = LogUtils.getLogger();

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    private static final DeferredRegister<PoiType> POIS = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, ID);
    private static final DeferredRegister<VillagerProfession> PROFESSIONS = DeferredRegister.create(Registries.VILLAGER_PROFESSION, ID);

    static final DeferredBlock<BountyBoardBlock> BOARD = BLOCKS.register("bounty_board",
            () -> new BountyBoardBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BARREL)));
    static final DeferredItem<BlockItem> BOARD_ITEM = ITEMS.registerSimpleBlockItem(BOARD);
    static final DeferredItem<Item> SLIP = ITEMS.registerSimpleItem("bounty_slip", new Item.Properties().stacksTo(1));
    static final DeferredItem<PardonItem> PARDON = ITEMS.registerItem("pardon", PardonItem::new, new Item.Properties().stacksTo(16));

    static final DeferredHolder<EntityType<?>, EntityType<Outlaw>> OUTLAW = ENTITIES.register("outlaw", () -> EntityType.Builder
            .of(Outlaw::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8)
            .build(id("outlaw").toString()));
    static final DeferredHolder<EntityType<?>, EntityType<BountyHunter>> HUNTER = ENTITIES.register("bounty_hunter", () -> EntityType.Builder
            .of(BountyHunter::new, MobCategory.CREATURE).sized(0.6F, 1.95F).clientTrackingRange(8)
            .build(id("bounty_hunter").toString()));

    static final DeferredHolder<PoiType, PoiType> BOARD_POI = POIS.register("bounty_board", () ->
            new PoiType(Set.copyOf(BOARD.get().getStateDefinition().getPossibleStates()), 1, 1));
    static final DeferredHolder<VillagerProfession, VillagerProfession> SHERIFF = PROFESSIONS.register("sheriff", () -> new VillagerProfession(
            ID + ":sheriff", holder -> holder.is(BOARD_POI.getKey()), holder -> holder.is(BOARD_POI.getKey()),
            ImmutableSet.of(), ImmutableSet.of(),
            SoundEvents.VILLAGER_WORK_WEAPONSMITH));

    public WildWestBounties(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        POIS.register(modBus);
        PROFESSIONS.register(modBus);
        modBus.addListener(WildWestBounties::registerAttributes);
        modBus.addListener(BountyItems::addCreativeItems);

        NeoForge.EVENT_BUS.addListener(BountyEvents::playerTick);
        NeoForge.EVENT_BUS.addListener(BountyEvents::chunkSent);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, BountyEvents::onDeath);
        NeoForge.EVENT_BUS.addListener(BountyEvents::onDamage);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, BountyEvents::onBreak);
        NeoForge.EVENT_BUS.addListener(SheriffTrades::register);
    }

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(OUTLAW.get(), Outlaw.attributes().build());
        event.put(HUNTER.get(), BountyHunter.attributes().build());
    }
}
