package com.jamesyusuke.pccrusher.island;

import com.jamesyusuke.pccrusher.ExampleMod;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.CriterionProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class LandmarkProgress {
    private static final int SIGHT_RANGE = 32;
    private static final ResourceLocation ROOT = ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "landmarks/root");

    private LandmarkProgress() {}

    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer || player.isSpectator() || !player.isAlive()
                || player.getY() < SpawnIsland.SURFACE_Y - SIGHT_RANGE
                || player.getY() > SpawnIsland.SURFACE_Y + Landmark.MAX_HEIGHT + SIGHT_RANGE
                || !SpawnIsland.isEnabled(player.serverLevel())) {
            return;
        }

        if (player.tickCount % 4 == 0) {
            recordIslandVisit(player);
            recordSight(player);
        }
        recordContact(player);
    }

    private static void recordIslandVisit(ServerPlayer player) {
        if (Math.abs(player.getX()) <= 12 && Math.abs(player.getZ()) <= 12
                && player.getY() >= SpawnIsland.SURFACE_Y + 1 && player.getY() <= SpawnIsland.SURFACE_Y + 3) {
            AdvancementHolder advancement = player.server.getAdvancements().get(ROOT);
            if (advancement != null) {
                player.getAdvancements().award(advancement, "visit");
            }
        }
    }

    private static void recordSight(ServerPlayer player) {
        if (player.pick(SIGHT_RANGE, 1.0F, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            ServerLevel level = player.serverLevel();
            BlockPos pos = hit.getBlockPos();
            Landmark landmark = Landmark.at(level, pos, level.getBlockState(pos));
            if (landmark != null) {
                AdvancementHolder advancement = player.server.getAdvancements().get(landmark.advancement());
                if (advancement != null && !player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                    player.getAdvancements().award(advancement, landmark.seenCriterion());
                }
            }
        }
    }

    private static void recordContact(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        AABB box = player.getBoundingBox().inflate(0.001);
        VoxelShape playerShape = Shapes.create(box);
        CollisionContext collision = CollisionContext.of(player);
        // Fences and walls can extend into the space above their own block position.
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY - 0.5, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockState state = level.getBlockState(pos);
            Landmark landmark = Landmark.at(level, pos, state);
            if (landmark == null) {
                continue;
            }

            AdvancementHolder advancement = player.server.getAdvancements().get(landmark.advancement());
            if (advancement == null) {
                continue;
            }

            var progress = player.getAdvancements().getOrStartProgress(advancement);
            CriterionProgress seen = progress.getCriterion(landmark.seenCriterion());
            if (!progress.isDone() && seen != null && seen.isDone()) {
                VoxelShape shape = state.getCollisionShape(level, pos, collision).move(pos.getX(), pos.getY(), pos.getZ());
                if (Shapes.joinIsNotEmpty(playerShape, shape, BooleanOp.AND)) {
                    player.getAdvancements().award(advancement, "contact");
                }
            }
        }
    }
}
