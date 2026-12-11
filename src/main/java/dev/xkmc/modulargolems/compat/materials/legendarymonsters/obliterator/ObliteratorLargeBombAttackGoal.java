package dev.xkmc.modulargolems.compat.materials.legendarymonsters.obliterator;

import dev.xkmc.modulargolems.compat.materials.legendarymonsters.LMProxy;
import dev.xkmc.modulargolems.compat.materials.legendarymonsters.LMTeleportBackstepHelper;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;
import dev.xkmc.modulargolems.content.modifier.special.BaseChargedRangedGoal;
import net.minecraft.world.entity.LivingEntity;

/**
 * 湮灭巨弹（Boss state 6 / 55）：照 Boss 的节奏起手 ——
 * t17 蓄力音 DIMENSIONAL_SHOOT_CHARGE、t20/t30 双 SHRINK 环、t37 爆发粒子 + 弹体 + THE_WARPED_ONE_SHOOT。
 * 伤害 10（按傀儡攻击力等比缩放），弹体自带 16 发子弹。
 */
public class ObliteratorLargeBombAttackGoal extends BaseChargedRangedGoal {

	private static final int TOTAL_TICKS = 44;

	public ObliteratorLargeBombAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(ObliteratorLargeBombModifier.cooldownFor(lv), ObliteratorLargeBombModifier.MIN_RANGE,
				ObliteratorLargeBombModifier.MAX_RANGE, golem, lv);
	}

	@Override
	protected int castLength() {
		return TOTAL_TICKS;
	}

	@Override
	protected void tickCast(LivingEntity target) {
		if (castTicks == 11) LMProxy.obliteratorTeleportBehind(golem, -6.0);
		if (castTicks == 17) LMProxy.obliteratorBombCharge(golem);
		if (castTicks == 20 || castTicks == 30) LMProxy.sendRing(golem, 80.0f, 20, true, 0.0);
		if (castTicks == 37) {
			LMProxy.obliteratorBombFire(golem, target, lv);
			// 弹体已射出即算释放成功：立刻进冷却。t38~t44 只是收招动画，没有实质内容。
			commitCastNow();
		}
	}

	@Override
	protected BackstepHelper backstep() {
		return new LMTeleportBackstepHelper(golem);
	}

	@Override
	protected double getLeapRange() {
		return BackstepHelper.DEFAULT_LEAP_RANGE;
	}

}
