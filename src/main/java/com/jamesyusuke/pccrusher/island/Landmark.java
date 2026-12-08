package com.jamesyusuke.pccrusher.island;

import com.google.common.collect.MapMaker;
import com.jamesyusuke.pccrusher.ExampleMod;
import com.jamesyusuke.pccrusher.mixin.StructureTemplateAccessor;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

enum Landmark {
    FORT("toride", "tutorial", -48, -144, 91, 26, 90),
    MAZE("meikyuu", "maze", 32, -16, 61, 82, 109),
    TEMPLE("sinndenn", "temple", -224, -64, 182, 59, 185),
    CAVE_ONE("doukutu_1", "cave", 112, -80, 84, 110, 158),
    CAVE_TWO("doukutu_2", "cave", -16, 112, 102, 85, 54);

    static final List<Landmark> ALL = List.of(values());
    static final int MAX_HEIGHT = 110;
    private static final Map<StructureTemplate, TemplateBlocks> INDEX = new MapMaker().weakKeys().makeMap();

    private final ResourceLocation templateId;
    private final ResourceLocation advancement;
    private final BlockPos origin;
    private final BoundingBox bounds;

    Landmark(String template, String advancement, int x, int z, int width, int height, int depth) {
        this.templateId = ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, template);
        this.advancement = ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "landmarks/" + advancement);
        this.origin = new BlockPos(x, SpawnIsland.SURFACE_Y + 1, z);
        this.bounds = BoundingBox.fromCorners(origin, origin.offset(width - 1, height - 1, depth - 1));
    }

    ResourceLocation advancement() {
        return advancement;
    }

    String seenCriterion() {
        return "seen_" + templateId.getPath();
    }

    static Landmark at(ServerLevel level, BlockPos pos, BlockState currentState) {
        for (Landmark landmark : ALL) {
            if (landmark.bounds.isInside(pos)
                    && landmark.blocks(level).states().get(pos.subtract(landmark.origin).asLong()) == currentState.getBlock()) {
                return landmark;
            }
        }
        return null;
    }

    void placeInChunk(WorldGenLevel level, ChunkPos chunk) {
        if (!bounds.intersects(chunk.getMinBlockX(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), chunk.getMaxBlockZ())) {
            return;
        }

        // The template origins are aligned to chunk boundaries so each block is placed once.
        ChunkPos start = new ChunkPos(origin);
        long localChunk = ChunkPos.asLong(chunk.x - start.x, chunk.z - start.z);
        List<StructureBlockInfo> blocks = blocks(level.getLevel()).chunks().get(localChunk);
        if (blocks == null) {
            return;
        }

        for (StructureBlockInfo entry : blocks) {
            BlockPos pos = origin.offset(entry.pos());
            level.setBlock(pos, entry.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (entry.nbt() != null) {
                BlockEntity entity = level.getBlockEntity(pos);
                if (entity != null) {
                    entity.loadWithComponents(entry.nbt().copy(), level.registryAccess());
                }
            }
        }
    }

    private TemplateBlocks blocks(ServerLevel level) {
        StructureTemplate template = level.getStructureManager().get(templateId)
                .orElseThrow(() -> new IllegalStateException("Missing island structure " + templateId));
        return INDEX.computeIfAbsent(template, Landmark::index);
    }

    private static TemplateBlocks index(StructureTemplate template) {
        List<StructureBlockInfo> blocks = ((StructureTemplateAccessor) template).pcCrusher$getPalettes().getFirst().blocks();
        var chunks = new Long2ObjectOpenHashMap<List<StructureBlockInfo>>();
        var states = new Long2ObjectOpenHashMap<Block>();
        for (StructureBlockInfo block : blocks) {
            if (!block.state().isAir()) {
                long chunk = new ChunkPos(block.pos()).toLong();
                chunks.computeIfAbsent(chunk, ignored -> new ArrayList<>()).add(block);
                states.put(block.pos().asLong(), block.state().getBlock());
            }
        }
        return new TemplateBlocks(chunks, states);
    }

    private record TemplateBlocks(Long2ObjectOpenHashMap<List<StructureBlockInfo>> chunks, Long2ObjectOpenHashMap<Block> states) {}
}
