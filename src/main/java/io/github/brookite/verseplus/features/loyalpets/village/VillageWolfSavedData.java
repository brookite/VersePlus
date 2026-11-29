package io.github.brookite.verseplus.features.loyalpets.village;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.brookite.verseplus.VersePlus;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class VillageWolfSavedData extends SavedData {
    private static final Codec<VillageWolfSavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            VillageKey.CODEC.listOf().fieldOf("spawned_villages").forGetter(data -> List.copyOf(data.spawnedVillages))
    ).apply(instance, VillageWolfSavedData::new));

    private static final SavedDataType<VillageWolfSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(VersePlus.MOD_ID, "village_wolves"),
            () -> new VillageWolfSavedData(List.of()),
            CODEC,
            DataFixTypes.SAVED_DATA_MAP_DATA
    );

    private final Set<VillageKey> spawnedVillages;

    private VillageWolfSavedData(List<VillageKey> spawnedVillages) {
        this.spawnedVillages = new HashSet<>(spawnedVillages);
    }

    static VillageWolfSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    boolean hasSpawned(VillageKey village) {
        return spawnedVillages.contains(village);
    }

    void recordSpawn(VillageKey village) {
        if (spawnedVillages.add(village)) {
            setDirty();
        }
    }

    record VillageKey(Identifier structure, ChunkPos startChunk) {
        private static final Codec<VillageKey> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("structure").forGetter(VillageKey::structure),
                ChunkPos.CODEC.fieldOf("start_chunk").forGetter(VillageKey::startChunk)
        ).apply(instance, VillageKey::new));
    }
}
