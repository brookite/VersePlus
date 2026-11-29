package io.github.brookite.verseplus.items;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class ShulkerBulletItem extends Item {
    private static final int TARGET_RANGE = 32;

    public ShulkerBulletItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS_SERVER;
        }

        LivingEntity target = serverLevel.getNearestPlayer(user.getX(), user.getY(), user.getZ(), TARGET_RANGE,
                entity -> entity instanceof Player player && player != user && player.isAlive()
                        && !player.isCreative() && !player.isSpectator() && user.canHarmPlayer(player));
        if (target == null) {
            var mobs = serverLevel.getEntitiesOfClass(Mob.class, user.getBoundingBox().inflate(TARGET_RANGE),
                    mob -> mob.isAlive() && mob.isAttackable() && user.distanceToSqr(mob) < TARGET_RANGE * TARGET_RANGE);
            target = serverLevel.getNearestEntity(mobs, user.getX(), user.getY(), user.getZ());
        }
        if (target == null) {
            return InteractionResult.FAIL;
        }

        ShulkerBullet bullet = new ShulkerBullet(serverLevel, user, target, null);
        if (!serverLevel.addFreshEntity(bullet)) {
            return InteractionResult.FAIL;
        }

        serverLevel.playSound(null, user, SoundEvents.SHULKER_SHOOT, SoundSource.PLAYERS);
        user.awardStat(Stats.ITEM_USED.get(this));
        user.getItemInHand(hand).consume(1, user);
        return InteractionResult.SUCCESS_SERVER;
    }
}
