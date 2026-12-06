package com.mythicarms.world;

import com.mythicarms.MythicArms;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModFeatures {
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, MythicArms.MODID);

    static {
        FEATURES.register("ancient_arena", () -> new ArenaFeature(ArenaFeature.Kind.ANCIENT));
        FEATURES.register("copper_arena", () -> new ArenaFeature(ArenaFeature.Kind.COPPER));
        FEATURES.register("keeper_arena", () -> new ArenaFeature(ArenaFeature.Kind.KEEPER));
    }

    public static void register(IEventBus bus) {
        FEATURES.register(bus);
    }
}
