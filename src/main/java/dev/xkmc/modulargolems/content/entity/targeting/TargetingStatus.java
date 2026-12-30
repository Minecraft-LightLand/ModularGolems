package dev.xkmc.modulargolems.content.entity.targeting;

import dev.xkmc.modulargolems.content.capability.GolemTargetingMode;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public record TargetingStatus(LivingEntity target, TargetingReason reason, int oldCount, double distSqr, double ownerDistSqr, double yDiff) {

	private static final double PRIORITY_DISTANCE_WEIGHT = 10.0;
	private static final double OWNER_DISTANCE_WEIGHT = 20.0;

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
		if (mode == GolemTargetingMode.DEFAULT) {
			score -= Mth.clamp(distance / 2, 0, 10);
		} else {
			score -= distance * PRIORITY_DISTANCE_WEIGHT;
			if (mode == GolemTargetingMode.OWNER && ownerDistSqr() >= 0) {
				score -= Math.sqrt(ownerDistSqr()) * OWNER_DISTANCE_WEIGHT;
			}
		}
		score -= oldCount() * 10;
		score -= Mth.clamp(yDiff() / 3, 0, 5);
		return score;
	}
}
