package io.github.brookite.verseplus.datagen;

import com.google.common.hash.Hashing;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public final class ZombieHorseStableProvider implements DataProvider {
    private static final int WIDTH = 9;
    private static final int HEIGHT = 7;
    private static final int DEPTH = 9;
    private static final BlockPos STREET_CONNECTION = new BlockPos(0, 1, 4);

    private static final Identifier ZOMBIE_HOUSES = Identifier.withDefaultNamespace("village/plains/zombie/houses");
    private static final List<Stable> STABLES = List.of(
            new Stable("minecraft:village/plains/zombie/houses/plains_stable_1", "village/zombie_horse_stable_2", 2),
            new Stable("minecraft:village/plains/houses/plains_stable_2", "village/zombie_horse_stable_3", 3)
    );
    private static final List<BlockPos> HORSE_POSITIONS = List.of(
            new BlockPos(3, 1, 3), new BlockPos(5, 1, 3), new BlockPos(4, 1, 5)
    );

    private final Path dataRoot;
    private final CompletableFuture<HolderLookup.Provider> registries;

    public ZombieHorseStableProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        this.dataRoot = output.getOutputFolder(PackOutput.Target.DATA_PACK);
        this.registries = registries;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        return registries.thenCompose(provider -> {
            for (Stable stable : STABLES) {
                writeTemplate(output, stable);
            }
            var poolKey = ResourceKey.create(Registries.TEMPLATE_POOL, ZOMBIE_HOUSES);
            var pool = provider.lookupOrThrow(Registries.TEMPLATE_POOL).getOrThrow(poolKey).value();
            var json = StructureTemplatePool.DIRECT_CODEC.encodeStart(provider.createSerializationContext(JsonOps.INSTANCE), pool)
                    .getOrThrow().getAsJsonObject();
            for (Stable stable : STABLES) {
                replaceStable(json, stable);
            }
            return DataProvider.saveStable(output, json,
                    dataRoot.resolve("minecraft/worldgen/template_pool/" + ZOMBIE_HOUSES.getPath() + ".json"));
        });
    }

    private static void replaceStable(JsonObject pool, Stable stable) {
        String location = "verseplus:" + stable.path();
        for (var entry : pool.getAsJsonArray("elements")) {
            JsonObject element = entry.getAsJsonObject().getAsJsonObject("element");
            if (element.has("location") && element.get("location").getAsString().equals(stable.vanillaLocation())) {
                element.addProperty("location", location);
                element.addProperty("element_type", "minecraft:single_pool_element");
                // The stable has its own weathered blocks and needs its roof intact.
                JsonObject processors = new JsonObject();
                processors.add("processors", new JsonArray());
                element.add("processors", processors);
                return;
            }
        }
        throw new IllegalStateException("Missing vanilla stable in zombie village pool: " + stable.vanillaLocation());
    }

    @Override
    public String getName() {
        return "Zombie horse stables";
    }

    private void writeTemplate(CachedOutput output, Stable stable) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            NbtIo.writeCompressed(createTemplate(stable.horseCount()), bytes);
            byte[] structure = bytes.toByteArray();
            output.writeIfNeeded(dataRoot.resolve("verseplus/structure/" + stable.path() + ".nbt"), structure,
                    Hashing.sha256().hashBytes(structure));
        } catch (IOException exception) {
            throw new CompletionException(exception);
        }
    }

    private static CompoundTag createTemplate(int horseCount) {
        ListTag palette = new ListTag();
        Map<BlockState, Integer> stateIds = new HashMap<>();
        ListTag blocks = new ListTag();
        createLayout().forEach((position, state) -> {
            int stateId = stateIds.computeIfAbsent(state, blockState -> {
                int index = palette.size();
                palette.add(NbtUtils.writeBlockState(blockState));
                return index;
            });
            CompoundTag block = new CompoundTag();
            block.put("pos", coordinates(position));
            block.putInt("state", stateId);
            if (position.equals(STREET_CONNECTION)) {
                block.put("nbt", streetConnection());
            }
            blocks.add(block);
        });

        ListTag horses = new ListTag();
        HORSE_POSITIONS.subList(0, horseCount).forEach(position -> horses.add(horse(position)));
        CompoundTag template = new CompoundTag();
        template.putInt("DataVersion", SharedConstants.getCurrentVersion().dataVersion().version());
        template.put("size", coordinates(new BlockPos(WIDTH, HEIGHT, DEPTH)));
        template.put("palette", palette);
        template.put("blocks", blocks);
        template.put("entities", horses);
        return template;
    }

    private static Map<BlockPos, BlockState> createLayout() {
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 7, 3, 7)) {
            blocks.put(pos.immutable(), Blocks.AIR.defaultBlockState());
        }
        for (int x = 0; x < WIDTH; x++) {
            int roofY = 4 + (4 - Math.abs(x - 4)) / 2;
            for (int z = 0; z < DEPTH; z++) {
                blocks.put(new BlockPos(x, 0, z), Blocks.COARSE_DIRT.defaultBlockState());
                blocks.put(new BlockPos(x, roofY, z), Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }

        BlockState eastWestFence = Blocks.SPRUCE_FENCE.defaultBlockState()
                .setValue(FenceBlock.EAST, true).setValue(FenceBlock.WEST, true);
        BlockState northSouthFence = Blocks.SPRUCE_FENCE.defaultBlockState()
                .setValue(FenceBlock.NORTH, true).setValue(FenceBlock.SOUTH, true);
        for (int i = 2; i <= 6; i++) {
            blocks.put(new BlockPos(1, 1, i), northSouthFence);
            blocks.put(new BlockPos(7, 1, i), northSouthFence);
            blocks.put(new BlockPos(i, 1, 1), eastWestFence);
            blocks.put(new BlockPos(i, 1, 7), eastWestFence);
        }
        for (BlockPos corner : List.of(new BlockPos(1, 1, 1), new BlockPos(1, 1, 7),
                new BlockPos(7, 1, 1), new BlockPos(7, 1, 7))) {
            blocks.put(corner, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            blocks.put(corner.above(), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
            blocks.put(corner.above(2), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
        }
        BlockState gate = Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.WEST);
        blocks.put(new BlockPos(1, 1, 4), gate);
        blocks.put(new BlockPos(1, 1, 5), gate);
        blocks.put(STREET_CONNECTION, Blocks.JIGSAW.defaultBlockState().setValue(JigsawBlock.ORIENTATION, FrontAndTop.WEST_UP));
        return blocks;
    }

    private static CompoundTag streetConnection() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:jigsaw");
        tag.putString("name", "minecraft:building_entrance");
        tag.putString("target", "minecraft:building_entrance");
        tag.putString("pool", "minecraft:village/plains/zombie/streets");
        tag.putString("joint", "aligned");
        tag.putString("final_state", "minecraft:structure_void");
        return tag;
    }

    private static CompoundTag horse(BlockPos position) {
        ListTag precisePosition = new ListTag();
        precisePosition.add(DoubleTag.valueOf(position.getX() + 0.5));
        precisePosition.add(DoubleTag.valueOf(position.getY()));
        precisePosition.add(DoubleTag.valueOf(position.getZ() + 0.5));
        CompoundTag horse = new CompoundTag();
        horse.putString("id", "minecraft:zombie_horse");
        horse.putBoolean("PersistenceRequired", true);
        CompoundTag entity = new CompoundTag();
        entity.put("pos", precisePosition);
        entity.put("blockPos", coordinates(position));
        entity.put("nbt", horse);
        return entity;
    }

    private static ListTag coordinates(BlockPos position) {
        ListTag list = new ListTag();
        list.add(IntTag.valueOf(position.getX()));
        list.add(IntTag.valueOf(position.getY()));
        list.add(IntTag.valueOf(position.getZ()));
        return list;
    }

    private record Stable(String vanillaLocation, String path, int horseCount) {
    }
}
