package dev.xkmc.modulargolems.compat.materials.cataclysm.modifiers;

import dev.xkmc.modulargolems.compat.materials.cataclysm.armor.CataArmorHelper;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;
import dev.xkmc.modulargolems.content.modifier.special.BaseRangedAttackGoal;
import net.minecraft.world.entity.LivingEntity;

/**
 * 遗魂沙暴：召出一群沙暴，沙暴在场期间技能不可再次施放、也不算冷却结束，
 * 等召唤出来的沙暴全部消失后才真正开始走冷却。
 * <p>
 * 完全复用激光类技能那套机制（见 {@code BaseLaserAttackGoal}）：
 * 沙暴在场期间 {@link #performAttack} 每 tick 返回 {@code false}，基类就不写冷却；
 * 沙暴全部消失后返回 {@code true}，此时才落一次完整冷却。
 * <p>
 * <b>为什么不再用「把 attackTime 顶到未来」</b>：那种做法要靠 Goal 每 tick 运行来维持，
 * 而 Goal 在没有目标时不会启动 —— 重进世界后 {@code waiting} 归零、Goal 又不跑，
 * 冷却就照常开始走，再放一次便是两批沙暴。改用本机制后，冷却的「未完成」由
 * {@code performAttack} 的返回值表达，只在沙暴真正消失那一刻落一次，不存在被反复顶住的锁死。
 */
public class AncientRemnantSandstormAttackGoal extends BaseRangedAttackGoal {

	/** 本次施放召出的沙暴是否还在场（已召出、等它们消失）。 */
	private boolean waiting;

	public AncientRemnantSandstormAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(AncientRemnantSandstormModifier.COOLDOWN, AncientRemnantSandstormModifier.MIN_RANGE, AncientRemnantSandstormModifier.MAX_RANGE, golem, lv);
	}

	/**
	 * 是否处于「已召出沙暴、等它们消失」阶段。
	 * <p>
	 * 除了 {@link #waiting} 标志，还要看场上是否真有沙暴：重进世界后 Goal 会重建、字段归零，
	 * 但场上那批沙暴还在。只看字段会误判「沙暴已消失」，于是冷却照走、再放一次就两批沙暴。
	 */
	private boolean waitingForStorm() {
		if (waiting) return true;
		if (AncientRemnantSandstormGroup.of(golem).hasStorm(golem)) {
			// 场上还有沙暴：重新接管这次施放，继续等它们消失。
			waiting = true;
			return true;
		}
		return false;
	}

	/**
	 * 沙暴还在场时也要让 Goal 能启动。
	 * <p>
	 * 重进世界后 Goal 会重建，而 Goal 只有通过 {@code canUse} 才会 {@code start}；
	 * 傀儡当时可能没有目标（{@code super.canUse()} 为 false），于是 Goal 永远不启动、
	 * {@code performAttack} 也不会跑，冷却就照常开始走 —— 再放一次就是两批沙暴。
	 * 所以场上还有沙暴时强制允许启动，让 {@code performAttack} 重新接上「未完成」状态。
	 */
	@Override
	public boolean canUse() {
		return waitingForStorm() || super.canUse();
	}

	/**
	 * 沙暴一旦召出，即使目标中途丢失，也要等它们全部消失再进冷却。
	 * 否则 {@code waiting} 标志永远清不掉，冷却也就永远不写。
	 */
	@Override
	protected boolean finishEvenIfTargetGone() {
		return waiting;
	}

	@Override
	public boolean canContinueToUse() {
		// 沙暴在场时保持本 Goal 运行，让 performAttack 持续返回 false 把冷却压住。
		return waitingForStorm() || super.canContinueToUse();
	}

	@Override
	public void tick() {
		super.tick();
		// 与 BaseLaserAttackGoal#firingPhase 同一做法：等待期 performAttack 每 tick 返回 false，
		// 基类会把全局短锁 specialAttackCoolDown 设为 20 挡住其它技能；这里清掉它，
		// 其它技能照常释放，本技能靠 performAttack 的返回值继续「未完成」。
		if (waitingForStorm()) {
			golem.specialAttackCoolDown = 0;
		}
	}

	/** 沙暴已在场上（已造成伤害、仍在持续）：收回时按已释放完毕补满冷却。 */
	@Override
	public boolean isCasting(AbstractGolemEntity<?, ?> golem) {
		return waitingForStorm();
	}

	@Override
	protected boolean performAttack(LivingEntity target) {
		var group = AncientRemnantSandstormGroup.of(golem);
		if (!waitingForStorm()) {
			// 起手：召出沙暴。本 tick 不结束，基类不写冷却。
			AncientRemnantChargeModifier.addChargeReduction(golem);
			group.maintain(golem, lv);
			group.assign(golem);
			waiting = true;
			return false;
		}
		if (group.hasStorm(golem)) {
			// 沙暴还在：继续跟随/派发目标，本 tick 不结束，基类不写冷却。
			group.track(golem);
			group.assign(golem);
			return false;
		}
		// 沙暴全部消失：本招结束，基类写入一次完整冷却。
		waiting = false;
		return true;
	}

	/**
	 * 远古金属胸甲：半血以下（或被胸甲钉在最终形态）时冷却减半。
	 */
	@Override
	protected int getWaitTime() {
		return CataArmorHelper.ancientFastSkill(golem) ? AncientRemnantSandstormModifier.COOLDOWN / 2 : AncientRemnantSandstormModifier.COOLDOWN;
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
