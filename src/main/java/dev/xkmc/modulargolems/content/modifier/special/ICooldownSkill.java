package dev.xkmc.modulargolems.content.modifier.special;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;

/**
 * Implemented by any skill (goal or modifier) that has a cooldown worth showing on the wand panel.
 * Returns the remaining cooldown in ticks, zero when the skill is ready.
 */
public interface ICooldownSkill {

	int getRemainingCooldown(AbstractGolemEntity<?, ?> golem);

	/** Translation key for the display name, or null to fall back to the class name. */
	default String getCooldownNameKey() {
		return null;
	}

	/**
	 * 技能是否「已经打出伤害、仍在持续」。
	 * <p>
	 * 用于「收回傀儡 = 手动结束技能」：这类技能把冷却延后到释放完成才写，
	 * 被收回时按已释放完毕写满冷却。
	 * <b>蓄力 / 前摇阶段必须返回 false</b>——那时还没造成任何伤害，收回不该进冷却。
	 * 默认 false（起手即进冷却的技能无需处理）。
	 */
	default boolean isActive(AbstractGolemEntity<?, ?> golem) {
		return false;
	}

	/**
	 * 该技能的完整冷却长度（tick）。用于「收回时技能仍在释放中」按已释放完毕补满冷却。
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
