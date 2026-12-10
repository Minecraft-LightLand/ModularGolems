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
	 * 施法中是否应中断。默认：目标丢失或自身被移除。
	 * <p>有些技能（如风暴之怒）允许目标死后沿用起手时锁定的目标继续打完，覆写放宽即可。
	 */
	protected boolean castInterrupted(LivingEntity target) {
		return target == null || golem.isRemoved();
	}

	/** 每 tick 都会跑（不管是否在施法），用于结算延迟下落物等。 */
	protected void tickAlways() {
	}

	@Override
	public boolean canContinueToUse() {
		return casting || super.canContinueToUse();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void stop() {
		super.stop();
		casting = false;
		castTicks = 0;
		onCastStop();
	}

	/** 被中断 / 结束时的清理（每招一次的状态）。 */
	protected void onCastStop() {
	}

	@Override
	public void tick() {
		if (casting) {
			LivingEntity target = golem.getTarget();
			if (castInterrupted(target)) {
				casting = false;
			} else {
				castTicks++;
				tickCast(target);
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
		onCastStart(target);
		return false;
	}

}
