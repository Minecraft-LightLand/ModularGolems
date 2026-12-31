package dev.xkmc.modulargolems.content.entity.targeting;

import dev.xkmc.modulargolems.content.capability.GolemTargetingMode;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.Tags;

public record TargetingStatus(LivingEntity target, TargetingReason reason, int oldCount, double distSqr, double ownerDistSqr, double yDiff) {

	private static final double PRIORITY_DISTANCE_WEIGHT = 10.0;
	private static final double OWNER_DISTANCE_WEIGHT = 20.0;
	private static final double HEALTH_PRIORITY_WEIGHT = 10.0;
	private static final double BOSS_PRIORITY_WEIGHT = 400.0;

	public double eval(AbstractGolemEntity<?, ?> self) {
		double score = switch (reason()) {
			case FORCED -> 1000;
			case LAST_HURT -> 180.5;
			case HURT -> 180.2;
			case MALICE -> 180;
			case PREY -> 150;
			case PREVIOUS -> 120;
		};
		if (reason() == TargetingReason.FORCED) {
			return score;
		}
		var mode = self.getTargetingMode();
		double distance = Math.sqrt(distSqr());
		if (mode == GolemTargetingMode.SELF || mode == GolemTargetingMode.OWNER) {
			score -= distance * PRIORITY_DISTANCE_WEIGHT;
			if (mode == GolemTargetingMode.OWNER && ownerDistSqr() >= 0) {
				score -= Math.sqrt(ownerDistSqr()) * OWNER_DISTANCE_WEIGHT;
			}
		} else {
			score -= Mth.clamp(distance / 2, 0, 10);
		}
		score += switch (mode) {
			case HIGHEST_HEALTH -> target().getHealth() * HEALTH_PRIORITY_WEIGHT;
			case LOWEST_HEALTH -> -target().getHealth() * HEALTH_PRIORITY_WEIGHT;
			case BOSS -> isBoss(target()) ? BOSS_PRIORITY_WEIGHT : -BOSS_PRIORITY_WEIGHT;
			case NON_BOSS -> isBoss(target()) ? -BOSS_PRIORITY_WEIGHT : BOSS_PRIORITY_WEIGHT;
			default -> 0;
		};
		score -= oldCount() * 10;
		score -= Mth.clamp(yDiff() / 3, 0, 5);
		return score;
	}

	private static boolean isBoss(LivingEntity target) {
		return target.getType().is(Tags.EntityTypes.BOSSES);
	}
}
