package dev.xkmc.modulargolems.compat.materials.eeeab.realm;

import dev.xkmc.modulargolems.compat.materials.eeeab.EEEABProxy;
import dev.xkmc.modulargolems.compat.materials.eeeab.realm.armor.RealmArmorHelper;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;
import dev.xkmc.modulargolems.content.modifier.special.BurstRangedGoal;
import net.minecraft.world.entity.LivingEntity;

/**
 * 界域戍卫后跳齐射导弹的 Goal，见 {@link AnnihilationMissileModifier}。
 * <p>
 * 与其他 {@code BurstRangedGoal} 技能一致：{@link #getBurstCount()} 就是本轮导弹总数，
 * 每发只生成一枚（{@code EEEABProxy.shootAnnihilatorMissileOne}），
 * 目标由基类逐发分配 —— 附近有多个目标时每发各自锁定一个，
 * 不够时循环重复锁定，与鸣雷槊 / 幻影匕首 / 咒灵箭同一套语义。
 * 左右两条发射架靠 {@code lateral} 区分。
 */
public class AnnihilationMissileAttackGoal extends BurstRangedGoal {

	public AnnihilationMissileAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(AnnihilationMissileModifier.COOLDOWN, AnnihilationMissileModifier.MIN_RANGE,
				AnnihilationMissileModifier.MAX_RANGE, golem, lv);
	}

	@Override
	protected double searchRange() {
		return AnnihilationMissileModifier.MAX_RANGE;
	}

	/** 两侧合计的导弹总数：单侧 4（解放 5）× 装了该技能的手臂数。 */
	@Override
	protected int getBurstCount() {
		return AnnihilationMissileModifier.missileCount(golem, lv);
	}

	/** 整轮齐射一次性打出，与幻影匕首 / 咒灵箭一致。 */
	@Override
	protected int getBurstDelay() {
		return 0;
	}

	@Override
	protected int getWaitTime() {
		return AnnihilationMissileModifier.cooldownFor(lv);
	}

	/**
	 * 本轮齐射的左右交替计数。
	 * <p>
	 * <b>不能用 {@code lateral} 判左右</b>：它是「同一目标第几次被打」的横向槽位
	 * （{@code BurstRangedGoal#buildVolley} 用 {@code seen % 3} 取 {@code {0,-0.5,0.5}}），
	 * 多个目标时每发都是首次、{@code lateral} 恒为 0，表现为全部从同一侧发射。
	 */
	private int shotCounter;

	@Override
	protected void fire(LivingEntity target, float lateral) {
		if (golem.level().isClientSide) return;
		boolean right = (shotCounter++ & 1) == 0;
		// 那侧没装歼灭导弹就换另一侧；两侧都没装则这发作废。
		if (!RealmArmorHelper.missileArm(golem, right)) {
			if (!RealmArmorHelper.missileArm(golem, !right)) return;
			right = !right;
		}
		EEEABProxy.shootAnnihilatorMissileOne(golem, target, right);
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
