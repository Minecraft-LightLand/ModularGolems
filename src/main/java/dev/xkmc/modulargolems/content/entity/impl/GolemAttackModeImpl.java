package dev.xkmc.modulargolems.content.entity.impl;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.mode.GolemModes;

public interface GolemAttackModeImpl extends GolemConfigImpl {

	default boolean hasRangeAttack() {
		return false;
	}

	default boolean canSweep() {
		return false;
	}

	default boolean isInRangedMode() {
		return isRangedCombat() || hasRangeAttack();
	}

	/**
	 * 傀儡是否<b>真的</b>处于远程作战状态：待命模式，或正在用远程武器出手。
	 * <p>
	 * 与 {@link #isInRangedMode()} 的区别是<b>不看 {@link #hasRangeAttack()}</b>。后者只表示「手里有能远程用的武器」，
	 * 拿着 OFFENSIVE 武器（神怒长槊 / 霆浪锚戟 / 擎雷巨锤 / 漩涡护手…）时它也恒为真，于是：
	 * <ul>
	 *   <li>{@code BaseChargeGoal.canStartCharge} 认为「处于远程模式」→ 冲锋技能永不触发；</li>
	 *   <li>{@code GolemMeleeGoal.tickMove} 的 hasRange 恒真 → 近战 goal 无条件后撤，贴不上也打不着。</li>
	 * </ul>
	 * 冲锋/大跳/近战追击这些「需要贴身」的行为应当用本方法判断。
	 */
	default boolean isRangedCombat() {
		return asGolem().getMode() == GolemModes.STAND || entityData().get(AbstractGolemEntity.IS_IN_RANGE_ATTACK);
	}

	/**
	 * 傀儡是否该放弃贴身行为（冲锋 / 近战追击 / 后撤）：处于远程模式，或手里握着纯远程武器。
	 * <p>
	 * 与 {@link #isRangedCombat()} 的区别是多判了一条「纯远程武器」。{@link #isRangedCombat()} 只看模式，
	 * 而手持射线枪 / 恐惧之弓这类 {@code RANGED} 武器时傀儡并不在 STAND 模式，于是冲锋照放 ——
	 * 表现为「举着枪冲上去撞人」。
	 * <p>
	 * 只看 {@code RANGED}（纯远程），不看 {@code OFFENSIVE}：神怒长槊 / 霆浪锚戟 / 擎雷巨锤 / 漩涡护手
	 * 这些既能挥砍又能远程，持有它们时冲锋与贴身都是合理行为，不能被锁死。
	 */
	default boolean shouldAvoidMelee() {
		return isRangedCombat() || hasPureRangedWeapon();
	}

	/**
	 * 手里是否握着纯远程且当前可用的武器。默认 false，由 {@code SweepGolemEntity} 覆写。
	 */
	default boolean hasPureRangedWeapon() {
		return false;
	}

}
