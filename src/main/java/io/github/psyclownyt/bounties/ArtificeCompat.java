package io.github.psyclownyt.bounties;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;

import java.lang.reflect.Constructor;

final class ArtificeCompat {
    private static final String MOD_ID = "irons_artifice";
    private static final String ATTACK_GOAL = "io.redspace.irons_artifice.entity.ai.RangedGunAttackGoal";

    static Item item(String name) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(MOD_ID, name));
    }

    static Item weapon(String name, Item fallback) {
        Item item = item(name);
        return item != Items.AIR && GunGoal.CONSTRUCTOR != null ? item : fallback;
    }

    static Goal gunGoal(Mob mob) {
        Constructor<? extends Goal> constructor = GunGoal.CONSTRUCTOR;
        if (constructor != null) {
            try {
                return constructor.newInstance(mob);
            } catch (ReflectiveOperationException | LinkageError failure) {
                WildWestBounties.LOGGER.warn("Could not initialize the Arms 'n Artifice attack goal", failure);
            }
        }
        return null;
    }

    private static final class GunGoal {
        private static final Constructor<? extends Goal> CONSTRUCTOR = findConstructor();

        private static Constructor<? extends Goal> findConstructor() {
            if (!ModList.get().isLoaded(MOD_ID)) {
                return null;
            }
            try {
                return Class.forName(ATTACK_GOAL).asSubclass(Goal.class).getConstructor(Mob.class);
            } catch (ReflectiveOperationException | LinkageError | ClassCastException failure) {
                WildWestBounties.LOGGER.warn("Arms 'n Artifice mob AI is unavailable. Gangs will use crossbows.", failure);
                return null;
            }
        }
    }
}
