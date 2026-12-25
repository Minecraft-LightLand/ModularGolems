package dev.xkmc.modulargolems.compat.materials.goety.multi;

import dev.xkmc.modulargolems.content.modifier.special.BurstRangedGoal;

import com.Polarice3.Goety.common.entities.projectiles.HellCloud;
import dev.xkmc.modulargolems.compat.materials.goety.modifier.IApostleGoal;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.world.entity.LivingEntity;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;

public class HellCloudAttackGoal extends BurstRangedGoal implements IApostleGoal {

	public HellCloudAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(HellCloudModifier.COOLDOWN, HellCloudModifier.MIN_RANGE, HellCloudModifier.MAX_RANGE, golem, lv);
		useMultiTargetSemantics();
	}

	@Override
	protected int getBurstCount() {
		return lv + 2;
	}

	@Override
	protected double searchRange() {
		return HellCloudModifier.MAX_RANGE;
	}

	@Override
	protected int getBurstDelay() {
		return 10;
	}

	@Override
	protected void fire(LivingEntity target, float lateral) {
		HellCloud hellCloud = new HellCloud(golem.level(), golem, target);
		hellCloud.setRadius(3.5f + lv * 0.5f);
		hellCloud.setLifeSpan(100 + 20 * lv);
		hellCloud.setExtraDamage(3 + lv);
		golem.level().addFreshEntity(hellCloud);
	}

	@Override
	protected BackstepHelper backstep() {
		return new BackstepHelper(golem, BackstepHelper.DEFAULT_DISTANCE, BackstepHelper.DEFAULT_HEIGHT);
	}


	@Override
	protected double getLeapRange() {
		return BackstepHelper.DEFAULT_LEAP_RANGE;
	}
}
