package dev.xkmc.modulargolems.compat.materials.legendarymonsters.obliterator;

import dev.xkmc.modulargolems.compat.materials.legendarymonsters.LMProxy;
import dev.xkmc.modulargolems.compat.materials.legendarymonsters.LMTeleportBackstepHelper;
import dev.xkmc.modulargolems.compat.materials.legendarymonsters.armor.LMArmorHelper;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;
import dev.xkmc.modulargolems.content.modifier.special.BaseChargedRangedGoal;
import net.minecraft.world.entity.LivingEntity;

/**
 * 克隆八向炮：Boss AmbushGoal 的节奏 ——
 * t29 瞬移到目标背后、t33 第一轮 8 个虚影、二阶段 t49 再补一轮。
 */
public class ObliteratorCloneBarrageAttackGoal extends BaseChargedRangedGoal {

	private static final int TOTAL_TICKS = 60;

	private boolean secondDone;

	public ObliteratorCloneBarrageAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(ObliteratorCloneBarrageModifier.COOLDOWN, ObliteratorCloneBarrageModifier.MIN_RANGE,
				ObliteratorCloneBarrageModifier.MAX_RANGE, golem, lv);
	}

	@Override
	protected int castLength() {
		return TOTAL_TICKS;
	}

	@Override
	protected void onCastStart(LivingEntity target) {
		secondDone = false;
	}

	@Override
	protected void tickCast(LivingEntity target) {
		if (castTicks == 29) LMProxy.cloneBarrageStart(golem);
		if (castTicks == 33) {
			LMProxy.spawnCloneBarrage(golem, target, lv, false);
			commitCast();
			// 非二阶段：t33 这一轮就是最后一发 → 立刻进冷却（不等后摇）。
			// 二阶段要等 t49 的第二轮，那时再 commitCastNow。
			if (!LMArmorHelper.obliteratorPhaseTwo(golem)) commitCastNow();
		}
		if (castTicks == 49 && !secondDone && LMArmorHelper.obliteratorPhaseTwo(golem)) {
			LMProxy.spawnCloneBarrage(golem, target, lv, true);
			secondDone = true;
			// 二阶段的第二轮是最后一发 → 立刻进冷却。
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
