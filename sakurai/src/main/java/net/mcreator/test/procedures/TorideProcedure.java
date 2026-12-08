package net.mcreator.test.procedures;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(modid = "test")
public class TorideProcedure {

    // Logger
    private static final Logger LOGGER =
        LoggerFactory.getLogger(TorideProcedure.class);

    // Structure placement coordinates
    private static final int X = 100;
    private static final int Y = 70;
    private static final int Z = 100;

    // Execute when the server has started
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        execute(event.getServer());
    }

    public static void execute(MinecraftServer server) {

        // Get the overworld
        ServerLevel world = server.overworld();

        // Path to the placement flag file
        Path marker = server.getWorldPath(LevelResource.ROOT)
            .resolve("meikyuu_placed.flag");

        // Skip if the structure has already been placed
        if (Files.exists(marker)) {
            return;
        }

        // Load the NBT structure template
        StructureTemplate template = world.getStructureManager()
            .get(Identifier.fromNamespaceAndPath("test", "meikyuu"))
            .orElse(null);

        // Check if the structure exists
        if (template == null) {
            LOGGER.error("meikyuu.nbt not found");
            return;
        }

        // Get the placement position and structure size
        BlockPos pos = new BlockPos(X, Y, Z);
        var size = template.getSize();

        // Load all chunks required for placement
        for (int cx = X >> 4; cx <= ((X + size.getX() - 1) >> 4); cx++) {
            for (int cz = Z >> 4; cz <= ((Z + size.getZ() - 1) >> 4); cz++) {
                world.getChunk(cx, cz);
            }
        }

        // Place the structure in the world
        boolean placed = template.placeInWorld(
            world,
            pos,
            pos,
            new StructurePlaceSettings(),
            world.getRandom(),
            3
        );

        // Check the placement result
        if (!placed) {
            LOGGER.error("Structure placement failed");
            return;
        }

        // Save the world and create the placement flag
        try {
            if (server.saveEverything(true, true, true)) {
                Files.writeString(marker, "placed");
                LOGGER.info("Structure placed successfully");
            } else {
                LOGGER.error("World save failed");
            }
        } catch (IOException e) {
            LOGGER.error("Failed to save placement flag", e);
        }
    }
}