package io.arona74.surveyorfactions;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import folk.sisby.surveyor.landmark.Landmark;
import folk.sisby.surveyor.landmark.WorldLandmarks;
import folk.sisby.surveyor.landmark.component.LandmarkComponentTypes;
import folk.sisby.surveyor.util.RegionPos;
import io.icker.factions.api.events.ClaimEvents;
import io.icker.factions.api.events.FactionEvents;
import io.icker.factions.api.persistents.Claim;
import io.icker.factions.api.persistents.Faction;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class FactionsCompat {
    private static MinecraftServer server;

    public static void init() {
        // Store server reference for later use
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            // Initial sync of all claims when server starts
            for (ServerWorld world : s.getWorlds()) {
                updateClaimLandmarksForWorld(world);
            }
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(s -> server = null);

        // Listen to claim events
        ClaimEvents.ADD.register(claim -> {
            if (server != null) {
                ServerWorld world = getWorldForLevel(claim.level);
                if (world != null) {
                    updateClaimLandmarksForWorld(world);
                }
            }
        });

        ClaimEvents.REMOVE.register((x, z, level, faction) -> {
            if (server != null) {
                ServerWorld world = getWorldForLevel(level);
                if (world != null) {
                    updateClaimLandmarksForWorld(world);
                }
            }
        });

        // Listen to faction events that might affect display
        FactionEvents.MODIFY.register(faction -> {
            if (server != null) {
                // Update all worlds since faction color/name might have changed
                for (ServerWorld world : server.getWorlds()) {
                    updateClaimLandmarksForWorld(world);
                }
            }
        });

        FactionEvents.DISBAND.register(faction -> {
            if (server != null) {
                for (ServerWorld world : server.getWorlds()) {
                    updateClaimLandmarksForWorld(world);
                }
            }
        });

        FactionEvents.REMOVE_ALL_CLAIMS.register(faction -> {
            if (server != null) {
                for (ServerWorld world : server.getWorlds()) {
                    updateClaimLandmarksForWorld(world);
                }
            }
        });
    }

    private static ServerWorld getWorldForLevel(String level) {
        if (server == null) return null;
        Identifier dimId = Identifier.tryParse(level);
        if (dimId == null) return null;
        return server.getWorld(RegistryKey.of(RegistryKeys.WORLD, dimId));
    }

    public static void updateClaimLandmarksForWorld(World world) {
        // Only run on server side - Factions data is server-only
        if (world.isClient()) {
            return;
        }

        WorldLandmarks landmarks = WorldLandmarks.of(world);
        if (landmarks == null) return;

        String worldLevel = world.getRegistryKey().getValue().toString();

        // Remove all existing faction landmarks
        Table<UUID, Identifier, Landmark> changed = landmarks.removeAllForBatch(
            HashBasedTable.create(),
            l -> l.id().toString().startsWith("factions:claim/")
        );

        // Group claims by faction for this dimension
        Map<UUID, List<ChunkPos>> factionClaims = new HashMap<>();
        for (Faction faction : Faction.all()) {
            List<ChunkPos> chunks = new ArrayList<>();
            for (Claim claim : faction.getClaims()) {
                if (claim.level.equals(worldLevel)) {
                    chunks.add(new ChunkPos(claim.x, claim.z));
                }
            }
            if (!chunks.isEmpty()) {
                factionClaims.put(faction.getID(), chunks);
                SurveyorFactions.LOGGER.debug("[SurveyorFactions] Faction '{}' has {} claims in {}: {}",
                    faction.getName(), chunks.size(), worldLevel, chunks);
            }
        }

        // Create landmarks for each faction with claims in this world
        for (Map.Entry<UUID, List<ChunkPos>> entry : factionClaims.entrySet()) {
            Faction faction = Faction.get(entry.getKey());
            if (faction == null) continue;

            List<ChunkPos> chunks = entry.getValue();
            String factionName = faction.getName();
            int color = formattingToColor(faction.getColor());

            Landmark landmark = Landmark.create(
                WorldLandmarks.GLOBAL,
                Identifier.of("factions", "claim/" + faction.getID().toString()),
                builder -> builder
                    .add(LandmarkComponentTypes.NAME, Text.literal(factionName + "'s Territory"))
                    .add(LandmarkComponentTypes.COLOR, color)
                    .add(LandmarkComponentTypes.CHUNKS, RegionPos.chunksToRegions(chunks))
            );

            landmarks.putForBatch(changed, landmark);
        }

        // Apply all changes
        landmarks.handleChanged(changed, world.isClient(), null);
        SurveyorFactions.LOGGER.debug("[SurveyorFactions] Updated landmarks for {} factions in {}",
            factionClaims.size(), worldLevel);
    }

    /**
     * Convert Minecraft Formatting color to RGB integer.
     */
    private static int formattingToColor(Formatting formatting) {
        if (formatting == null || formatting.getColorValue() == null) {
            return 0xFFFFFF; // Default to white
        }
        return formatting.getColorValue();
    }
}
