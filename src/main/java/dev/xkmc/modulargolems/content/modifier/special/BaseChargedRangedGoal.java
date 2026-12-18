package dev.xkmc.modulargolems.content.modifier.special;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.world.entity.LivingEntity;

/**
 * 「蓄力 / 施法 → 发射」型远程技能的公共骨架，写法参照音爆 {@link SonicAttackGoal}。
 * <p>
 * 核心约定：<b>蓄力 / 施法期间不写冷却</b>。{@link #performAttack} 在施法未完成时返回
 * {@code false}（基类据此保持目标锁定、逐 tick 重试，不写冷却），到 {@link #castLength()}
 * 那一个 tick 才返回 {@code true} 让基类写入冷却。因此不需要额外的 {@code finished} 标志。
 * <p>
 * 子类只需给出 {@link #castLength()}，并按需要在 {@link #onCastStart} / {@link #tickCast} /
 * {@link #onCastFinish} 里播特效、发射。射程 / 冷却 / 让位等仍由 {@link BaseRangedAttackGoal} 管。
 */
public abstract class BaseChargedRangedGoal extends BaseRangedAttackGoal {

	/** 是否处于蓄力 / 施法中。 */
	protected boolean casting;
	/** 施法已进行 tick（从 1 开始）。 */
	protected int castTicks;
	/** 起手时锁定的目标。目标中途丢失后，已发射的招式仍用它把后续特效 / 多段结算放完。 */
	protected LivingEntity lastCastTarget;
	/**
	 * 本次施法是否已经「打出主要效果」（射出弹体 / 召唤 / 落第一段伤害）。
	 * <p>
	 * 一旦提交，即使目标随后丢失也要把整招放完并照常进冷却 —— 否则会出现「弹体已射出，
	 * 目标却被别的伤害打死，于是永远走不到 castLength、冷却永不写、还反复重新蓄力」。
	 * 未提交前目标丢失仍按「释放失败」处理：中断、不进冷却。
	 */
	protected boolean castCommitted;
	/** 冷却是否已提前写入（{@link #commitCastNow()}）。此时 {@code attackTime} 已被推后，
	 * {@code performAttack} 不会再来收尾，改由 {@link #tick()} 自行结束施法。 */
	private boolean cooldownWritten;

	protected BaseChargedRangedGoal(int waitTime, int near, int far, AbstractGolemEntity<?, ?> golem, int lv) {
		super(waitTime, near, far, golem, lv);
	}

	/** 蓄力 / 施法总长（tick）。{@code castTicks} 达到该值即完成、本招结束。 */
	protected abstract int castLength();

	/** 起手一次（播蓄力音等）。 */
	protected void onCastStart(LivingEntity target) {
	}

	/** 施法中每 tick，{@code castTicks} 已自增；发射 / 逐 tick 特效写这里。 */
	protected void tickCast(LivingEntity target) {
	}

	/** 完成那一 tick 调用（发射逻辑可放这里）。 */
	protected void onCastFinish(LivingEntity target) {
	}

	/**
	 * 施法中是否应中断。
	 * <p>
	 * 自身被移除 → 必中断；已提交（{@link #castCommitted}）→ 目标丢失也不中断（把这招放完）；
	 * 未提交时目标丢失 → 视为释放失败、中断。
	 */
	protected boolean castInterrupted(LivingEntity target) {
		if (golem.isRemoved()) return true;
		if (castCommitted) return false;
		return target == null || !target.isAlive();
	}

	/**
	 * 声明本次施法已打出主要效果：此后即使目标丢失也把整招放完并进冷却。
	 * <p>在「真正射出 / 召唤」的那一个 tick 调用（在 tickCast 里）。
	 * <p>默认冷却仍在施法结束时写。若该技能发射后剩余部分只是后摇（没有实质内容），
	 * 用 {@link #commitCastNow()} 让冷却立刻写入。
	 */
	protected void commitCast() {
		castCommitted = true;
	}

	/**
	 * 同 {@link #commitCast()}，但<b>立刻</b>按完整长度写入冷却，不等施法结束。
	 * <p>
	 * 用于「成功发射即算释放成功」的技能：弹体/召唤物已经出去了，剩余 tick 只是收招动画，
	 * 不该让玩家再等一遍。剩余动画照常播完（{@code casting} 仍为 true），只是不再影响冷却。
	 */
	protected void commitCastNow() {
		castCommitted = true;
		cooldownWritten = true;
		setRemainingCooldown(golem, getWaitTime());
	}

	/** 已提交后目标丢失时，基类要继续驱动 performAttack（用最后的有效目标）直到放完。 */
	@Override
	protected boolean finishEvenIfTargetGone() {
		return castCommitted;
	}

	/** 每 tick 都会跑（不管是否在施法），用于结算延迟下落物等。 */
	protected void tickAlways() {
	}

	@Override
	public boolean canContinueToUse() {
		return casting || super.canContinueToUse();
	}

	/**
	 * 已打出主要效果（{@link #commitCast} 之后）、仍在持续 —— 即「施放中」。
	 * <p>
	 * <b>必须覆写，不能沿用 {@link BaseRangedAttackGoal#isActive} 的 {@code lock}：</b>
	 * 准备 / 前摇阶段 {@code lock} 就已经为真，会让 HUD 把整段蓄力当成「施放中」，
	 * 从而永远看不到「准备中」，也不会在收回时按「尚未造成伤害」处理。
	 * <p>
	 * 有持续输出阶段的子类（如激光、吐息）应继续覆写本方法；
	 * 纯「蓄力→发射即结束」的技能保持此实现即可（发射后立刻进冷却，不再显示施放中）。
	 */
	@Override
	public boolean isCasting(AbstractGolemEntity<?, ?> golem) {
		return casting && castCommitted;
	}

	/** 蓄力 / 施法全程（含尚未发射的前摇）都算「正在施放」，供 HUD 显示「准备中」。 */
	@Override
	public boolean isPreparing(AbstractGolemEntity<?, ?> golem) {
		return casting || super.isPreparing(golem);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void stop() {
		// 必须先补偿冷却再清状态：onInterrupted 依赖 isActive/isCasting 读这些字段，
		// 而 super.stop() 会把 lock 等基类状态清掉。
		onInterrupted(golem);
		super.stop();
		casting = false;
		castTicks = 0;
		castCommitted = false;
		cooldownWritten = false;
		lastCastTarget = null;
		onCastStop();
	}

	/** 被中断 / 结束时的清理（每招一次的状态）。 */
	protected void onCastStop() {
	}

	@Override
	public void tick() {
		if (casting) {
			LivingEntity target = golem.getTarget();
			// 已提交后目标丢失：沿用起手锁定的目标把后续段放完（位置仍可读，避免 tickCast 拿到 null）。
			if (castCommitted && (target == null || !target.isAlive())) target = lastCastTarget;
			if (castInterrupted(target)) {
				casting = false;
			} else {
				castTicks++;
				tickCast(target);
				// 提前写过冷却时 performAttack 不会再被调用（attackTime 已推后），
				// 这里自行收尾，否则 casting 会一直为 true、拖到冷却结束才停。
				if (cooldownWritten && castTicks >= castLength()) {
					casting = false;
					onCastFinish(target);
				}
			}
		}
		tickAlways();
		super.tick();
	}

	@Override
	protected final boolean performAttack(LivingEntity target) {
		if (casting) {
			// 施法未完成：返回 false，基类保持锁定、逐 tick 重试，且不写冷却。
			if (castTicks < castLength()) return false;
			casting = false;
			onCastFinish(target);
			return true;
		}
		// 起手：招式刚开始，冷却等整招放完再写。
		castTicks = 0;
		casting = true;
		castCommitted = false;
		cooldownWritten = false;
		lastCastTarget = target;
		onCastStart(target);
		return false;
	}

}
