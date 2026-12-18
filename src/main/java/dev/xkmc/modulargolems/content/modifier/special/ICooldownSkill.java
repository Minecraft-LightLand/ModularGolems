package dev.xkmc.modulargolems.content.modifier.special;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;

/**
 * Implemented by any skill (goal or modifier) that has a cooldown worth showing on the wand panel.
 * Returns the remaining cooldown in ticks, zero when the skill is ready.
 * <p>
 * <b>施放状态只有两个判据</b>（{@link #isPreparing} / {@link #isCasting}），技能只需如实回答
 * 「我现在处于哪个阶段」，冷却时机与 HUD 显示由基类统一处理：
 * <table border="1">
 *   <tr><th>阶段</th><th>isPreparing</th><th>isCasting</th><th>HUD</th><th>打断 / 收回</th></tr>
 *   <tr><td>准备 / 前摇</td><td>true</td><td><b>false</b></td><td>准备中</td><td>不进冷却</td></tr>
 *   <tr><td>正在施放</td><td>true</td><td><b>true</b></td><td>施放中</td><td>按已释放完毕补满</td></tr>
 *   <tr><td>已结束</td><td>false</td><td>false</td><td>冷却</td><td>—</td></tr>
 * </table>
 */
public interface ICooldownSkill {

	int getRemainingCooldown(AbstractGolemEntity<?, ?> golem);

	/** Translation key for the display name, or null to fall back to the class name. */
	default String getCooldownNameKey() {
		return null;
	}

	/**
	 * 技能是否「<b>正在施放</b>」——已经越过准备阶段、真正进入施放。
	 * <p>
	 * <b>注意不是「已造成伤害」</b>：有些技能本身不造成伤害（纯位移、纯召唤、纯增益），
	 * 只要它确实在放，就算施放中。判据是「准备阶段是否已经结束、招式是否还在进行」。
	 * <p>
	 * 用途：
	 * <ul>
	 *   <li>HUD 显示「施放中」；</li>
	 *   <li>被打断 / 收回时按已释放完毕补满冷却（{@link #onInterrupted}）。</li>
	 * </ul>
	 * <b>准备 / 前摇阶段必须返回 false</b>——那时招式还没真正开始，收回不该进冷却。
	 * 默认 false（起手即进冷却的瞬发技能无需处理）。
	 */
	default boolean isCasting(AbstractGolemEntity<?, ?> golem) {
		return false;
	}

	/**
	 * 技能是否「<b>正在准备 / 前摇</b>」，即已经起手但还没进入施放阶段。
	 * <p>
	 * 只用于 HUD 显示「准备中」：这段 {@link #isCasting} 为 false（收回不进冷却），
	 * 但玩家需要看到「这个技能正在准备」。
	 * <p>
	 * 默认复用 {@link #isCasting}：对瞬发技能两者都恒为 false，不会多显示一行。
	 */
	default boolean isPreparing(AbstractGolemEntity<?, ?> golem) {
		return isCasting(golem);
	}

	/**
	 * 技能被打断 / 傀儡被收回时的统一收尾：<b>正在施放 → 按已释放完毕补满冷却</b>，
	 * 否则（准备中 / 未开始）不动。
	 * <p>
	 * 由各基类的 {@code stop()} 统一调用，技能本身不用再管冷却补偿。
	 * 默认实现已覆盖绝大多数技能；把冷却存在 persistentData 里的
	 * （如 {@link BaseChargeGoal}）覆写本方法即可。
	 */
	default void onInterrupted(AbstractGolemEntity<?, ?> golem) {
		if (isCasting(golem)) {
			setRemainingCooldown(golem, Math.max(getFullCooldown(golem), getRemainingCooldown(golem)));
		}
	}

	/**
	 * 该技能的完整冷却长度（tick）。用于「打断 / 收回时技能仍在施放」按已释放完毕补满冷却。
	 * 默认 0 = 无从得知，调用方退回 {@link #getRemainingCooldown} 的原值。
	 */
	default int getFullCooldown(AbstractGolemEntity<?, ?> golem) {
		return 0;
	}

	/** 用于在回收/放置之间保存冷却的稳定键。 */
	default String getCooldownSaveKey() {
		String key = getCooldownNameKey();
		return key != null ? key : getClass().getName();
	}

	/**
	 * 把剩余冷却恢复成 ticks。只有把冷却存在"运行时字段"里的技能需要覆写；
	 * 存在 persistentData 时间戳里的技能默认不用做任何事。
	 */
	default void setRemainingCooldown(AbstractGolemEntity<?, ?> golem, int ticks) {
	}

}
