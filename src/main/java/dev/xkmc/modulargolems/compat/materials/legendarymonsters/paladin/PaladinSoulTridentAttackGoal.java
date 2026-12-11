package dev.xkmc.modulargolems.compat.materials.legendarymonsters.paladin;

import dev.xkmc.modulargolems.compat.materials.legendarymonsters.LMProxy;
import dev.xkmc.modulargolems.compat.materials.legendarymonsters.armor.LMArmorHelper;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;
import dev.xkmc.modulargolems.content.modifier.special.BaseChargedRangedGoal;
import net.minecraft.world.entity.LivingEntity;

/**
 * 堕魂掷戟（Boss state38）：t28 投掷灵魂三叉戟，投掷完成后即结束（纯远程技能）。
 * Boss 原版后续的 t54 / t69 两次 90° 斩与 t69~83 灵魂柱冲击波均未复刻——
 * 前者按需求裁掉，后者已独立成「灵魂爆破」技能。
 */
public class PaladinSoulTridentAttackGoal extends BaseChargedRangedGoal {

	private static final int THROW_TICK = 28, TOTAL_TICKS = 34;

	private float castYaw;
	private double centerX, centerZ;

	public PaladinSoulTridentAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(PaladinSoulTridentModifier.COOLDOWN, PaladinSoulTridentModifier.MIN_RANGE,
				PaladinSoulTridentModifier.MAX_RANGE, golem, lv);
	}

	@Override
	public boolean canUse() {
		return LMArmorHelper.paladinFinalForm(golem) && super.canUse();
	}

	@Override
	protected int castLength() {
		return TOTAL_TICKS;
	}

	@Override
	protected void onCastStart(LivingEntity target) {
		// 锁定起手朝向与中心：后续冲击波固定在释放点，不再跟随傀儡
		castYaw = (float) Math.toDegrees(Math.atan2(-(target.getX() - golem.getX()), target.getZ() - golem.getZ()));
		golem.setYRot(castYaw);
		golem.yBodyRot = castYaw;
		golem.yHeadRot = castYaw;
		// 落点跟实际执行的地面实体（乘客释放时是最底层坐骑）。
		var anchor = anchor();
		centerX = anchor.getX();
		centerZ = anchor.getZ();
	}

	@Override
	protected void tickCast(LivingEntity target) {
		if (castTicks == THROW_TICK) {
			LMProxy.paladinThrowTrident(golem, target, lv);
			// 三叉戟已掷出即算释放成功：t29~t34 只是收招，立刻进冷却。
			commitCastNow();
		}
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
