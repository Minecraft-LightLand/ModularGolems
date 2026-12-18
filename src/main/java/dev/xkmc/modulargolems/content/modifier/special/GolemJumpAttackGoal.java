package dev.xkmc.modulargolems.content.modifier.special;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.GolemFlags;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * 大跳（{@link EarthquakeHelper.Modifier}）的独立 Goal。
 * <p>
 * 以前大跳不是 Goal：入口藏在 {@code GolemMeleeGoal.doRealAttack} 的 {@code jump.tryJumpAttack}，
 * 只要 melee goal 被让位（近战 HOLD 武器如绞肉锯、instant goal 等），melee goal 不 tick，
 * 大跳就永远放不出来。抽成独立 Goal 后，它跟其它技能 Goal 一样由 goalSelector 按优先级调度，
 * 不再被 melee goal 的让位连累。
 */
public class GolemJumpAttackGoal extends Goal implements ICooldownSkill {

	private static final int JUMP_MAX_TIME = 60;
	private static final float IMPACT_SPEED = 0.05f, THRESHOLD = 0.01f;

	private final AbstractGolemEntity<?, ?> golem;

	private AbstractGolemEntity<?, ?> mover;
	private EarthquakeHelper.Instance ins = null;
	private double wasFalling;
	private int startJumpingTime = 0;
	private boolean busyPrev;

	private BackstepHelper step;
	private boolean stepAirborne;

	public GolemJumpAttackGoal(AbstractGolemEntity<?, ?> golem) {
		this.golem = mover = golem;
		this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (ins != null) return false;
		if (golem.meleeGoal == null) return false;
		LivingEntity target = golem.getTarget();
		if (target == null || !target.isAlive()) return false;
		return EarthquakeHelper.canJumpNow(golem, target);
	}

	@Override
	public boolean canContinueToUse() {
		return ins != null || step != null;
	}

	/**
	 * 大跳的冷却存在 {@link EarthquakeHelper.Modifier} 的 persistentData 时间戳里，
	 * 所以 {@link #getRemainingCooldown} 走 Modifier 那一路；这里只负责回答「现在是什么阶段」。
	 */
	@Override
	public int getRemainingCooldown(AbstractGolemEntity<?, ?> golem) {
		return 0;
	}

	/**
	 * 大跳<b>全程都是「准备中」</b>：后撤步、起跳、滞空都还没结算震地伤害，
	 * 只有落地那一 tick 打出震地后才算施放完毕（随后由 {@code ins.addCD()} 进冷却）。
	 * <p>
	 * 因此 {@link #isCasting} 恒为 false —— 大跳没有「已进入施放、仍在输出」的中间态，
	 * 落地结算是一瞬间的事。
	 */
	@Override
	public boolean isPreparing(AbstractGolemEntity<?, ?> golem) {
		return ins != null || step != null;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void stop() {
		// 被更高优先级 Goal 抢占等中断：作废这次大跳（不结算），并释放技能锁
		if (ins != null) {
			ins = null;
			golem.setLeapActive(false);
		}
		if (busyPrev) {
			EarthquakeHelper.setBusy(golem, false);
			busyPrev = false;
		}
		if (step != null) {
			step.cancel();
			step = null;
		}
		stepAirborne = false;
	}

	@Override
	public void tick() {
		tickJumpState();
		LivingEntity target = golem.getTarget();
		if (target == null) return;
		if (step != null) {
			tickBackstep();
			return;
		}
		double distSqr = golem.getPerceivedTargetDistanceSquareForMeleeAttack(target);
		// 目标贴近时先用后撤步跳开，而不是原地起跳。触发距离照冲锋技能：BackstepHelper.canUseMelee。
		if (ins == null && startBackstep(target)) return;
		tryJumpAttack(target, distSqr);
	}

	/** 后撤步的每 tick 推进。返回 true 表示还在后撤步中。 */
	private boolean tickBackstep() {
		if (!stepAirborne) {
			// 起跳那一帧实体还没真正离地，先等它离地再开始判落地
			if (step.isAirborne()) stepAirborne = true;
			return true;
		}
		if (step.tick()) {
			step = null;
			stepAirborne = false;
			return false;
		}
		return true;
	}

	/** 目标贴近时的后撤步。距离与触发判定都照冲锋技能（{@code BaseChargeGoal.chargeBackstep} / {@code canUseMelee}）。 */
	private boolean startBackstep(LivingEntity target) {
		if (step != null) return false;
		BackstepHelper b = new BackstepHelper(golem, BackstepHelper.DEFAULT_DISTANCE, BackstepHelper.DEFAULT_HEIGHT);
		if (!b.canUseMelee(target)) return false;
		step = b;
		stepAirborne = false;
		b.start();
		return true;
	}

	/** 每 tick 的状态推进（原 {@code JumpAttackHelper#tick}）：技能锁、下落加速、wasFalling。 */
	private void tickJumpState() {
		mover = golem.getVehicle() instanceof AbstractGolemEntity<?, ?> dog ? dog : golem;
		if (ins != null && ins.owner() != golem && ins.owner() != mover) ins = null;
		// 滞空期间持有共用技能锁，一落地就释放，避免另一个离地技能叠上来
		if (ins != null) EarthquakeHelper.setBusy(golem, true);
		else if (busyPrev) EarthquakeHelper.setBusy(golem, false);
		busyPrev = ins != null;
		// 下落加速：起跳后 3 tick 起只要在空气里且正在下坠就持续加重力，
		// 否则斜向目标的大跳会飘很久才落地，技能节奏被拖慢
		if (ins != null && !mover.isInFluidType() && !mover.onGround()
				&& mover.getDeltaMovement().y < -0.05 && golem.tickCount - startJumpingTime > 3) {
			mover.setDeltaMovement(mover.getDeltaMovement().add(0, -0.45, 0));
		}
		wasFalling = ins != null && !mover.isInFluidType() && !mover.onGround() ?
				Math.min(wasFalling, mover.getDeltaMovement().y) : 0;
	}

	private boolean tryJumpAttack(LivingEntity target, double distSqr) {
		// 玩家正在操控时，大跳只能由玩家按键触发，AI 不许自己起跳。
		// ① 自己是玩家骑着的坐骑；② 自己是"玩家骑着的坐骑"身上的傀儡乘客（其 AI 会把大跳作用到坐骑身上）。
		if (golem.hasPlayerPassenger()) return false;
		if (golem.getVehicle() instanceof AbstractGolemEntity<?, ?> mv && mv.hasPlayerPassenger()) return false;
		if (!golem.hasFlag(GolemFlags.EARTH_QUAKE) && !mover.hasFlag(GolemFlags.EARTH_QUAKE)) return false;
		boolean wet = mover.isInFluidType();
		boolean valid = !wet && mover.onGround();
		boolean hit = wasFalling < -IMPACT_SPEED && (wet || mover.getDeltaMovement().y > IMPACT_SPEED) ||
				mover.getBoundingBox().intersects(target.getBoundingBox());
		boolean stop = !valid && !hit && (golem.tickCount - startJumpingTime > JUMP_MAX_TIME ||
				wasFalling < -THRESHOLD && (wet || mover.getDeltaMovement().y > -THRESHOLD));
		if (ins != null && stop) {
			ins = null;
			golem.setLeapActive(false);
		}
		// 只在真正落地时结算。用 hit 会让上升途中擦到目标碰撞箱就提前触发，
		// 结果是技能在半空炸开、傀儡却还在往上飞
		if (ins != null && valid) {
			golem.meleeGoal.resetAttackCooldown();
			ins.modifier().performEarthQuake(ins.owner(), ins.lv());
			ins.modifier().onEarthQuakeLanded(ins.owner(), ins.lv());
			// 震地真正打出去了，此时才进入冷却。
			ins.addCD();
			mover.level().broadcastEntityEvent(mover, (byte) 83);
			ins = null;
			golem.setLeapActive(false);
			return true;
		}
		if (ins == null && valid) {
			double d0 = golem.meleeGoal.getAttackReachSqr(target);
			ins = EarthquakeHelper.findInstance(golem, target, distSqr - d0);
			if (ins != null) {
				if (!mover.level().isClientSide) mover.playSound(SoundEvents.GOAT_LONG_JUMP, 1.0F, 1.0F);
				ins.performJump(mover);
				// 冷却改到落地结算震地之后再加：起跳不算释放成功，落地打出震地才算。
				// 若滞空途中被取消（stop 分支 ins = null），就不会进冷却。
				mover.hasImpulse = true;
				startJumpingTime = golem.tickCount;
				EarthquakeHelper.setBusy(golem, true);
				// 大跳技能窗口：从起手到落地，滞空特效只在这段时间显示
				golem.setLeapActive(true);
				return true;
			}
		}
		return false;
	}

}