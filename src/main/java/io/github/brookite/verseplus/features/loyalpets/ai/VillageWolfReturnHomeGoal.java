package io.github.brookite.verseplus.features.loyalpets.ai;

import io.github.brookite.verseplus.features.loyalpets.data.LoyalPetAttachments;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.animal.wolf.Wolf;

public final class VillageWolfReturnHomeGoal extends MoveTowardsRestrictionGoal {
    private final Wolf wolf;

    public VillageWolfReturnHomeGoal(Wolf wolf) {
        super(wolf, 1.0);
        this.wolf = wolf;
    }

    @Override
    public boolean canUse() {
        return LoyalPetAttachments.isVillageWolf(wolf) && wolf.hasHome() && super.canUse();
    }
}
