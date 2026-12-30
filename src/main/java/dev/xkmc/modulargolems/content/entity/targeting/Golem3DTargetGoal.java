package dev.xkmc.modulargolems.content.entity.targeting;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeMod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;

public class Golem3DTargetGoal extends NearestAttackableTargetGoal<LivingEntity> {

	private final AbstractGolemEntity<?, ?> self;

	public Golem3DTargetGoal(AbstractGolemEntity<?, ?> self, int interval) {
		super(self, LivingEntity.class, interval, false, false, self::predicateTarget);
		this.self = self;
	}

	public @Nullable LivingEntity getTarget() {
		return target;
	}

	public void findTarget() {
		var forced = self.forcedTarget;
		if (forced != null && forced.level() == self.level() && forced.isAlive() && self.canAttack(forced)) {
			target = forced;
			return;
		}
		if (self.getControllingPassenger() instanceof AbstractGolemEntity<?, ?> rider) {
			target = rider.getTarget();
			return;
		}
		var entities = self.level().getEntitiesOfClass(this.targetType, this.getTargetSearchArea(this.getFollowDistance()));
		var list = new ArrayList<TargetingStatus>();
		var cen = self.getEyePosition();
		var box = self.getBoundingBox();
		var owner = self.getOwner();
		for (var e : entities) {
			if (!targetConditions.test(self, e)) continue;
			var reason = TargetManager.predicateTarget(self, e);
			if (reason == null) continue;
			var ebox = e.getBoundingBox();
			double yDiff = Math.max(ebox.minY - box.maxY, box.minY - ebox.maxY);
			double ownerDist = owner == null ? -1 : e.distanceToSqr(owner);
			list.add(new TargetingStatus(e, reason, TargetManager.get(self).getPrevCount(self, e), e.distanceToSqr(cen), ownerDist, yDiff));
		}
		target = TargetManager.findBestTarget(self, list);
	}

	/** 是否有可攻击目标已经进入傀儡的实体触及范围。 */
	public boolean hasTargetInReach() {
		double reach = self.getAttributeValue(ForgeMod.ENTITY_REACH.get());
		var box = self.getBoundingBox().inflate(reach + 1);
		for (var e : self.level().getEntitiesOfClass(this.targetType, box)) {
			if (!targetConditions.test(self, e)) continue;
			if (self.getPerceivedTargetDistanceSquareForMeleeAttack(e) <= self.getMeleeAttackRangeSqr(e)) {
				return true;
			}
		}
		return false;
	}

	@Override
	protected AABB getTargetSearchArea(double r) {
		return this.mob.getBoundingBox().inflate(r, r, r);
	}

}
