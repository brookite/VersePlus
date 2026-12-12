package io.github.brookite.verseplus.features.loyalpets.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.brookite.verseplus.VersePlus;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class VillageWolfSavedData extends SavedData {
    static final Codec<VillageWolfSavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SpawnedVillage.CODEC.listOf().fieldOf("spawned_villages").forGetter(data -> data.spawnCounts.entrySet().stream()
                    .map(entry -> new SpawnedVillage(entry.getKey(), entry.getValue()))
                    .toList())
    ).apply(instance, VillageWolfSavedData::new));

    private static final SavedDataType<VillageWolfSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(VersePlus.MOD_ID, "village_wolves"),
            () -> new VillageWolfSavedData(List.of()),
            CODEC,
            DataFixTypes.SAVED_DATA_MAP_DATA
    );

    private final Map<VillageKey, Integer> spawnCounts = new HashMap<>();

    private VillageWolfSavedData(List<SpawnedVillage> spawnedVillages) {
        for (SpawnedVillage entry : spawnedVillages) {
            spawnCounts.put(entry.village(), entry.wolfCount());
        }
    }

    static VillageWolfSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    int spawnCount(VillageKey village) {
        return spawnCounts.getOrDefault(village, 0);
    }

    void recordSpawn(VillageKey village) {
        spawnCounts.merge(village, 1, Integer::sum);
        setDirty();
    }

    record VillageKey(Identifier structure, ChunkPos startChunk) {
        private static final MapCodec<VillageKey> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("structure").forGetter(VillageKey::structure),
                ChunkPos.CODEC.fieldOf("start_chunk").forGetter(VillageKey::startChunk)
        ).apply(instance, VillageKey::new));
    }

    private record SpawnedVillage(VillageKey village, int wolfCount) {
        private static final Codec<SpawnedVillage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                VillageKey.CODEC.forGetter(SpawnedVillage::village),
                Codec.INT.optionalFieldOf("wolf_count", 1).forGetter(SpawnedVillage::wolfCount)
        ).apply(instance, SpawnedVillage::new));
    }
}
