package com.jamesyusuke.pccrusher.island;

import com.jamesyusuke.pccrusher.ExampleMod;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SpawnIsland {
    static final int SURFACE_Y = 367;
    private static final String SAVE_ID = ExampleMod.MODID + "_spawn_island";
    private static final Set<ServerLevel> ISLAND_WORLDS = Collections.synchronizedSet(
            Collections.newSetFromMap(new WeakHashMap<>()));
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, ExampleMod.MODID);

    static {
        FEATURES.register("spawn_island", SpawnIslandFeature::new);
    }

    private SpawnIsland() {}

    public static void register(IEventBus modBus) {
        FEATURES.register(modBus);
        NeoForge.EVENT_BUS.addListener(SpawnIsland::onLevelLoad);
        NeoForge.EVENT_BUS.addListener(SpawnIsland::createSpawn);
        NeoForge.EVENT_BUS.addListener(LandmarkProgress::onPlayerTick);
    }

    static boolean isEnabled(ServerLevel level) {
        return ISLAND_WORLDS.contains(level);
    }

    private static void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD
                && level.getDataStorage().get(IslandData.FACTORY, SAVE_ID) != null) {
            ISLAND_WORLDS.add(level);
        }
    }

    private static void createSpawn(LevelEvent.CreateSpawnPosition event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD
                && level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator
                && level.getMaxBuildHeight() > SURFACE_Y + Landmark.MAX_HEIGHT + 1) {
            level.getDataStorage().computeIfAbsent(IslandData.FACTORY, SAVE_ID).setDirty();
            ISLAND_WORLDS.add(level);
            event.getSettings().setSpawn(new BlockPos(0, SURFACE_Y + 1, 0), 180.0F);
            event.setCanceled(true);
        }
    }

    private static final class IslandData extends SavedData {
        private static final Factory<IslandData> FACTORY = new Factory<>(IslandData::new, (tag, registries) -> new IslandData());

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            return tag;
        }
    }
}
