package com.jamesyusuke.pccrusher.island;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

final class SpawnIslandFeature extends Feature<NoneFeatureConfiguration> {
    private static final int RADIUS_X = 288;
    private static final int RADIUS_Z = 228;

    SpawnIslandFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        ChunkPos chunk = new ChunkPos(context.origin());
        if (chunk.getMinBlockX() > RADIUS_X + 16 || chunk.getMaxBlockX() < -RADIUS_X - 16
                || chunk.getMinBlockZ() > RADIUS_Z + 16 || chunk.getMaxBlockZ() < -RADIUS_Z - 16
                || !SpawnIsland.isEnabled(level.getLevel())) {
            return false;
        }

        boolean placed = false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                double dx = (double) x / RADIUS_X;
                double dz = (double) z / RADIUS_Z;
                double edge = 1 - dx * dx - dz * dz + 0.025 * Mth.sin(x * 0.07F) * Mth.sin(z * 0.06F);
                if (edge <= 0) {
                    continue;
                }

                level.setBlock(pos.set(x, SpawnIsland.SURFACE_Y, z), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                int depth = 2 + Mth.floor(36 * Math.sqrt(edge));
                for (int down = 1; down <= depth; down++) {
                    Block block = down <= 3 ? Blocks.DIRT : Blocks.STONE;
                    level.setBlock(pos.set(x, SpawnIsland.SURFACE_Y - down, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                placed = true;
            }
        }

        for (Landmark landmark : Landmark.ALL) {
            landmark.placeInChunk(level, chunk);
        }
        return placed;
    }
}
