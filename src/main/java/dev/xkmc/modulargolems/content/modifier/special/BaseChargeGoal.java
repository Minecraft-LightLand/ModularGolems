package dev.xkmc.modulargolems.content.modifier.special;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Shared base for charge skills. Keeps the cooldown in one place: it reads and writes the same
 * {@code <modifier id>:timestamp} used by {@link ChargeHelper}, so charge cooldowns behave exactly
 * like jump and ranged cooldowns and no longer need a per-skill key.
 */
public abstract class BaseChargeGoal extends Goal implements ICooldownSkill {

	protected final ChargeHelper.Modifier mod;
	protected final int lv;

	/**
	 * 多段冲锋的段间等待剩余 tick。由 {@link #tickDashGap} 每 tick 递减；
	 * 大于 0 时技能应原地停住、不推进也不结算。
	 */
	protected int dashGap;

	/**
	 * 冲锋前用来拉开距离的后撤步。目标太近时先起跳后撤，落地后再真正冲锋。
	 */
	private BackstepHelper backstep;
	/** 后撤步起跳后要先空过一帧：start() 只设速度，实体下一次 tick 才离地，
	 * 否则 Goal 同帧调用 tick() 时会因仍在 onGround 而误判为已落地，导致刚起跳就冲锋。 */
	private boolean backstepAirborne;
	/** 后撤步落地后要冲锋的目标；非空表示下一帧应调用子类的 begin。 */
	protected LivingEntity pendingChargeTarget;

	/**
	 * 进入段间等待。下一段应当在 {@link #isDashGapDone} 返回 true 后开始。
	 */
	protected void startDashGap() {
		this.dashGap = ChargeHelper.DASH_GAP;
	}

	/**
	 * 推进段间等待。返回 true 表示还在等待中，调用方应直接 return（不推进、不结算）。
	 */
	protected boolean tickDashGap() {
		if (this.dashGap <= 0) return false;
		this.dashGap--;
		return true;
	}

	/**
	 * 目标太近时起点后撤步。返回 true 表示已经起跳（这一帧不要 begin，等 {@link #tickBackstep} 落地）。
	 * 触发距离沿用 {@link BackstepHelper#canUse}：非远程模式下按傀儡自身 reach - 0.5 判定。
	 */
	protected boolean startBackstep(AbstractGolemEntity<?, ?> golem, LivingEntity target) {
		if (this.backstep != null) return true;
		BackstepHelper b = chargeBackstep(golem);
		// 各冲锋 Goal 的 start() 会先 setBusy(true) 再调这里，而 BackstepHelper.canUse 第一件事就是检查 busy，
		// 不先解锁会导致后撤步永远不触发。判定完按结果重新占锁：起跳由 b.start() 自己占，没起跳则由调用方继续。
		boolean busy = EarthquakeHelper.isBusy(golem);
		if (busy) EarthquakeHelper.setBusy(golem, false);
		// 冲锋一律按「目标已进入自身近战距离」判定，不用远程 leapRange（否则有远程技能的傀儡会在 16 格外乱撤）
		boolean ok = b.canUseMelee(target);
		if (!ok) {
			if (busy) EarthquakeHelper.setBusy(golem, true);
			return false;
		}
		this.backstep = b;
		this.pendingChargeTarget = target;
		this.backstepAirborne = false;
		b.start();
		return true;
	}

	/**
	 * 每 tick 推进后撤步。返回 true 表示还在空中（调用方应直接 return）。落地那一帧返回 false，
	 * 此时 {@link #pendingChargeTarget} 仍保留，调用方据此开始真正的冲锋。
	 */
	protected boolean tickBackstep() {
		if (this.backstep == null) return false;
		if (!this.backstepAirborne) {
			// 起跳那一帧实体还没真正离地，先等它离地再开始判落地
			if (this.backstep.isAirborne()) this.backstepAirborne = true;
			return true;
		}
		if (this.backstep.tick()) {
			this.backstep = null;
			return false;
		}
		return true;
	}

	/**
	 * 后撤步是否仍在进行。这段窗口里子类的 begin() 还没被调用，冲锋起点 start 仍是 null，
	 * 子类的 canContinueToUse 必须据此放行，否则会解引用 null 崩服。
	 */
	protected boolean isBackstepping() {
		return this.backstep != null || this.pendingChargeTarget != null;
	}

	/**
	 * 单段冲锋的通用“是否继续”判定，供各冲锋 Goal 的 {@code canContinueToUse()} 统一调用：
	 * <ul>
	 *   <li>blocked / 后撤步优先处理（后撤步期间 begin() 尚未执行，start 仍可能为 null）；</li>
	 *   <li>{@code start == null} 时直接结束，避免对 null 起点做距离判定而崩服；</li>
	 *   <li>否则按“跑够距离或超时”结束。</li>
	 * </ul>
	 *
	 * @param maxTicks 该技能的最长冲锋 tick（各技能可能不同）
	 */
	protected final boolean canContinueCharge(AbstractGolemEntity<?, ?> golem, Vec3 start, double total,
			int ticks, int maxTicks, boolean blocked) {
		if (blocked) return false;
		if (isBackstepping()) return true;
		if (start == null) return false;
		return ticks < maxTicks && golem.position().distanceToSqr(start) < total * total;
	}

	/** 在 stop() 里调用，取消未完成的后撤步，避免永久占住 busy 锁。 */
	protected void cancelBackstep() {
		if (this.backstep != null) {
			this.backstep.cancel();
			this.backstep = null;
		}
		this.backstepAirborne = false;
		this.pendingChargeTarget = null;
	}

	/**
	 * 冲锋结束时统一收尾：撤销未完成后撤步、清活动标志、释放 busy 锁，并重寻路。
	 * 冲锋期间路径被 getNavigation().stop() 丢弃，而近战 repath 只在目标移动或 5% 概率时触发，
	 * 不主动 clearDelay 的话傀儡会在冲锋终点原地愣一会儿才恢复追击。
	 * 子类若有额外收尾（如发射火箭拳）可在自己 stop() 里继续调用其它逻辑。
	 */
	protected void finishCharge(AbstractGolemEntity<?, ?> golem, String activeKey) {
		cancelBackstep();
		golem.setTransientFlag(activeKey, false);
		EarthquakeHelper.setBusy(golem, false);
		golem.meleeGoal.clearDelay();
		// 统一收尾：正在施放（已真正冲出去）→ 按已释放完毕写满冷却；
		// 还在后撤步前摇 → 不进冷却。具体写在 onInterrupted 里。
		onInterrupted(golem);
	}

	/**
	 * 冲锋伤害倍率：直接取傀儡的冲锋伤害属性（基础值 1，护甲等以属性修饰符叠加）。
	 * 各冲锋技能算伤害时统一乘这个，不再各自判断护甲。
	 */
	protected float chargeDamageMult(AbstractGolemEntity<?, ?> golem) {
		return ChargeHelper.chargeDamageMult(golem);
	}

	protected BaseChargeGoal(ChargeHelper.Modifier mod, int lv) {
		this.mod = mod;
		this.lv = lv;
	}

	/**
	 * 冲锋前的后撤步实现。默认是跳跃后撤；需要「真瞬移后撤」的傀儡（如灾变末影守卫）
	 * 覆写本方法返回 {@link TeleportBackstepHelper} 即可。
	 */
	protected BackstepHelper chargeBackstep(AbstractGolemEntity<?, ?> golem) {
		return new BackstepHelper(golem, BackstepHelper.DEFAULT_DISTANCE, BackstepHelper.DEFAULT_HEIGHT);
	}

	private String cooldownTag() {
		return mod.self().getID() + ":timestamp";
	}

	/**
	 * 冲锋类技能的通用前置条件：必须站在地面。
	 * <p>
	 * 与大跳共用的 {@code EarthquakeHelper} busy 锁是双重保险：busy 锁只保证两者不同时施放，
	 * 但落地判定与起手的时序偶有窗口，这里再挡一次，避免在空中起冲。
	 * <p>
	 * 水上/空中的变体（如 riptide）不要调这个，改用自己的环境判定。
	 */
	protected boolean canStartCharge(AbstractGolemEntity<?, ?> golem) {
		// 冲锋的公共前置：骑乘/载客/远程模式（含停留模式）一律不放。
		// 原先每个冲锋 Goal 都抄一遍这三条，这里统一收口；
		// 水上/空中变体（如 riptide）覆写本方法即可。
		// 用 isRangedCombat() 而非 isInRangedMode()：后者在手持 OFFENSIVE 武器（神怒长槊 / 霆浪锚戟 / 擎雷巨锤等）时
		// 因 hasRangeAttack() 恒真，会把冲锋技能永久锁死。
		if (golem.isRidingGolemCombo() || !golem.getPassengers().isEmpty() || golem.shouldAvoidMelee()) return false;
		// 作为"玩家骑着的坐骑"身上的傀儡乘客时，也不许 AI 自己冲锋（否则会把冲锋作用到坐骑身上）
		if (golem.getVehicle() instanceof AbstractGolemEntity<?, ?> mv && mv.hasPlayerPassenger()) return false;
		return golem.onGround();
	}

	/**
	 * 冲锋 {@code canUse()} 的公共模板：
	 * <ul>
	 *   <li>位移/状态门槛 → {@link #canStartCharge}（骑乘/载客/远程模式/落地）；</li>
	 *   <li>与跳跃技能共用的 busy 锁、冷却；</li>
	 *   <li>目标有效性、可达性、距离区间。</li>
	 * </ul>
	 * 子类只需提供「取哪个目标」「距离区间」「额外门槛」，不必再抄这几条公共判定。
	 *
	 * @param target 已取好的目标，可为 null
	 * @param near   最小距离（格）
	 * @param far    最大距离（格）
	 */
	protected boolean canUseCharge(AbstractGolemEntity<?, ?> golem, LivingEntity target, double near, double far) {
		if (!canStartCharge(golem)) return false;
		// EarthquakeHelper 的 busy 标志是所有冲锋与跳跃技能共用的全局锁
		if (EarthquakeHelper.isBusy(golem)) return false;
		if (onCooldown(golem)) return false;
		if (target == null || !target.isAlive() || !golem.canAttack(target)) return false;
		if (!ChargeHelper.isTargetReachable(golem, target)) return false;
		double dist = golem.distanceTo(target);
		return dist >= near && dist <= far;
	}

	protected boolean onCooldown(AbstractGolemEntity<?, ?> golem) {
		long last = golem.getPersistentData().getLong(cooldownTag());
		return golem.level().getGameTime() < last + mod.getCooldown(golem, lv);
	}

	/**
	 * 标记本次冲锋已经起手。
	 * <p>
	 * 只置 {@code :started} 标记，<b>不写冷却</b>：冲锋的冷却等真正冲出去（{@code begin}）之后
	 * 才由 {@link #onInterrupted} 写，这样后撤步前摇被打断不会吞冷却。
	 */
	protected void markUsed(AbstractGolemEntity<?, ?> golem) {
		golem.getPersistentData().putBoolean(cooldownTag() + ":started", true);
	}

	/**
	 * 冲锋真正开始（子类 {@code begin()} 时调用）：从这里起算「正在施放」。
	 * <p>
	 * 与 {@link #markUsed} 的区别：{@code markUsed} 在后撤步之前就调了，
	 * 那时还只是前摇，属于「准备中」而不是「施放中」。
	 */
	protected void markCharging(AbstractGolemEntity<?, ?> golem) {
		golem.getPersistentData().putBoolean(cooldownTag() + ":charging", true);
	}

	/**
	 * 冲锋收尾：正在施放（已冲出去）→ 写满冷却；只是后撤步前摇 → 什么都不做。
	 * <p>
	 * 覆写自 {@link ICooldownSkill#onInterrupted}：冲锋的冷却存在 persistentData 时间戳里，
	 * 不是 Goal 的运行时字段，所以不能走默认的 {@code setRemainingCooldown}。
	 */
	@Override
	public void onInterrupted(AbstractGolemEntity<?, ?> golem) {
		boolean charging = isCasting(golem);
		golem.getPersistentData().remove(cooldownTag() + ":charging");
		golem.getPersistentData().remove(cooldownTag() + ":started");
		if (charging) {
			golem.getPersistentData().putLong(cooldownTag(), golem.level().getGameTime());
		}
	}

	/**
	 * 冲锋中（已真正冲出去、尚未收尾）—— 施放中，HUD 显示「施放中」。
	 */
	@Override
	public boolean isCasting(AbstractGolemEntity<?, ?> golem) {
		return golem.getPersistentData().getBoolean(cooldownTag() + ":charging");
	}

	/**
	 * 已起手（含后撤步前摇）—— 准备中。
	 * <p>
	 * 前摇阶段 {@link #isActive} 为 false，所以 HUD 显示「准备中」；
	 * 真正冲出去之后两者都为真，HUD 显示「施放中」。
	 */
	@Override
	public boolean isPreparing(AbstractGolemEntity<?, ?> golem) {
		return golem.getPersistentData().getBoolean(cooldownTag() + ":started") || isCasting(golem);
	}

	@Override
	public int getRemainingCooldown(AbstractGolemEntity<?, ?> golem) {
		long last = golem.getPersistentData().getLong(cooldownTag());
		return (int) Math.max(0, last + mod.getCooldown(golem, lv) - golem.level().getGameTime());
	}

	@Override
	public String getCooldownNameKey() {
		return mod.self().getDescriptionId();
	}

}
