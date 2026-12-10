package io.github.psyclownyt.bounties;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

enum BountyTier {
    LONE_OUTLAW("lone_outlaw", 1, 12, Items.IRON_SWORD),
    REVOLVER_GANG("revolver_gang", 3, 28, Items.CROSSBOW),
    MOST_WANTED("most_wanted", 5, 54, Items.DIAMOND_AXE);

    final String key;
    final int members;
    final int reward;
    final Item icon;

    BountyTier(String key, int members, int reward, Item icon) {
        this.key = key;
        this.members = members;
        this.reward = reward;
        this.icon = icon;
    }

    static BountyTier read(String key) {
        for (BountyTier tier : values()) {
            if (tier.key.equals(key)) {
                return tier;
            }
        }
        return LONE_OUTLAW;
    }
}
