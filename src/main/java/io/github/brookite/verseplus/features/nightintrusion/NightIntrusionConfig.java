package io.github.brookite.verseplus.features.nightintrusion;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.brookite.verseplus.VersePlus;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

record NightIntrusionConfig(
        boolean enabled,
        Mode mode,
        int attemptsPerPlayer,
        int horizontalRadius,
        int verticalRadius,
        float pathRange,
        double reachTolerance,
        double extraChanceMultiplier,
        int cooldownNights,
        boolean setTargetOnPlayer,
        boolean announce,
        List<Identifier> dimensions,
        boolean affectCreative
) {
    static final int MIN_APPROACH_DISTANCE = 4;
    private static final Codec<NightIntrusionConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("enabled", true).forGetter(NightIntrusionConfig::enabled),
            Mode.CODEC.optionalFieldOf("mode", Mode.TAGGED).forGetter(NightIntrusionConfig::mode),
            Codec.intRange(1, 64).optionalFieldOf("attemptsPerPlayer", 20).forGetter(NightIntrusionConfig::attemptsPerPlayer),
            Codec.intRange(MIN_APPROACH_DISTANCE + 1, 64).optionalFieldOf("horizontalRadius", 32)
                    .forGetter(NightIntrusionConfig::horizontalRadius),
            Codec.intRange(1, 64).optionalFieldOf("verticalRadius", 16).forGetter(NightIntrusionConfig::verticalRadius),
            Codec.floatRange(MIN_APPROACH_DISTANCE + 1, 64).optionalFieldOf("pathRange", 32.0F)
                    .forGetter(NightIntrusionConfig::pathRange),
            Codec.doubleRange(0.5, 2).optionalFieldOf("reachTolerance", 1.5).forGetter(NightIntrusionConfig::reachTolerance),
            Codec.doubleRange(0, 1).optionalFieldOf("extraChanceMultiplier", 1.0)
                    .forGetter(NightIntrusionConfig::extraChanceMultiplier),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("cooldownNights", 0).forGetter(NightIntrusionConfig::cooldownNights),
            Codec.BOOL.optionalFieldOf("setTargetOnPlayer", false).forGetter(NightIntrusionConfig::setTargetOnPlayer),
            Codec.BOOL.optionalFieldOf("announce", true).forGetter(NightIntrusionConfig::announce),
            Identifier.CODEC.listOf().optionalFieldOf("dimensions", List.of(Level.OVERWORLD.identifier()))
                    .forGetter(NightIntrusionConfig::dimensions),
            Codec.BOOL.optionalFieldOf("affectCreative", false).forGetter(NightIntrusionConfig::affectCreative)
    ).apply(instance, NightIntrusionConfig::new));
    static final NightIntrusionConfig DEFAULTS = CODEC.parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow();

    static NightIntrusionConfig load() {
        var path = FabricLoader.getInstance().getConfigDir().resolve("verseplus-night-intrusion.json");
        try {
            if (Files.notExists(path)) {
                Files.createDirectories(path.getParent());
                Files.writeString(path, "{}\n");
                return DEFAULTS;
            }
            try (var reader = Files.newBufferedReader(path)) {
                var result = CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader));
                result.error().ifPresent(error ->
                        VersePlus.LOGGER.warn("Invalid night intrusion configuration in {}: {}", path, error.message()));
                return result.result().orElse(DEFAULTS);
            }
        } catch (IOException | JsonParseException error) {
            VersePlus.LOGGER.warn("Could not read night intrusion configuration at {}", path, error);
            return DEFAULTS;
        }
    }

    enum Mode implements StringRepresentable {
        TAGGED("tagged"),
        BIOME("biome");

        private static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);
        private final String name;

        Mode(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
