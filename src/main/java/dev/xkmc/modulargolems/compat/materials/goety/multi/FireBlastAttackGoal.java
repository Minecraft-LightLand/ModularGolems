package dev.xkmc.modulargolems.compat.materials.goety.multi;

import dev.xkmc.modulargolems.content.modifier.special.BurstRangedGoal;

import com.Polarice3.Goety.common.entities.util.FireBlastTrap;
import dev.xkmc.modulargolems.compat.materials.goety.modifier.IApostleGoal;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.world.entity.LivingEntity;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;

public class FireBlastAttackGoal extends BurstRangedGoal implements IApostleGoal {

	public FireBlastAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(FireBlastModifier.COOLDOWN, FireBlastModifier.MIN_RANGE, FireBlastModifier.MAX_RANGE, golem, lv);
		useMultiTargetSemantics();
	}

	@Override
	protected double searchRange() {
		return FireBlastModifier.MAX_RANGE;
	}

	@Override
	protected int getBurstCount() {
		return lv;
	}

	@Override
	protected int getBurstDelay() {
		return 10;
	}

	@Override
	protected void fire(LivingEntity target, float lateral) {
		var level = golem.level();
		FireBlastTrap e = new FireBlastTrap(level, target.getX(), target.getY() + (double) 0.25F, target.getZ());
		e.setOwner(golem);
		e.setAreaOfEffect(lv + 3);
		level.addFreshEntity(e);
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
