package io.github.brookite.verseplus.features.nightintrusion;

import com.mojang.serialization.Codec;
import io.github.brookite.verseplus.VersePlus;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class NightIntrusion {
    private static final int TICKS_PER_DAY = 24_000;
    private static final AttachmentType<Long> LAST_INTRUSION_DAY = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(VersePlus.MOD_ID, "last_intrusion_day"),
            builder -> builder.persistent(Codec.LONG).copyOnDeath()
    );
    private static NightIntrusionConfig config = NightIntrusionConfig.DEFAULTS;

    private final Set<UUID> interruptedSleepers = new HashSet<>();
    private long lastCheckedDay = Long.MIN_VALUE;

    public static void initialize() {
        config = NightIntrusionConfig.load();
    }

    public boolean allowsNightSkip(ServerLevel level, List<ServerPlayer> players) {
        if (!config.enabled() || config.extraChanceMultiplier() == 0
                || level.getDifficulty() == Difficulty.PEACEFUL
                || !level.getGameRules().get(GameRules.SPAWN_MOBS)
                || !level.getGameRules().get(GameRules.SPAWN_MONSTERS)
                || !config.dimensions().contains(level.dimension().identifier())) {
            return true;
        }

        long overworldDay = Math.floorDiv(level.getOverworldClockTime(), TICKS_PER_DAY);
        long day = level.dimensionType().defaultClock().isPresent()
                ? Math.floorDiv(level.getDefaultClockTime(), TICKS_PER_DAY) : overworldDay;
        if (day == lastCheckedDay) {
            // A low sleep threshold can still be met by the players who stayed in bed.
            return players.stream().noneMatch(player -> interruptedSleepers.contains(player.getUUID())
                    && !player.isSpectator() && !player.isSleepingLongEnough());
        }

        lastCheckedDay = day;
        interruptedSleepers.clear();
        for (ServerPlayer player : players) {
            if (isEligible(player, overworldDay) && IntruderSearch.tryWake(level, player, config, level.getRandom())) {
                interruptedSleepers.add(player.getUUID());
                if (config.cooldownNights() > 0) {
                    player.setAttached(LAST_INTRUSION_DAY, overworldDay);
                }
            }
        }
        return interruptedSleepers.isEmpty();
    }

    private static boolean isEligible(ServerPlayer player, long day) {
        if (!player.isSleepingLongEnough() || player.isSpectator() || (!config.affectCreative() && player.isCreative())) {
            return false;
        }
        Long lastDay = player.getAttached(LAST_INTRUSION_DAY);
        return config.cooldownNights() == 0 || lastDay == null || day < lastDay || day - lastDay > config.cooldownNights();
    }
}
