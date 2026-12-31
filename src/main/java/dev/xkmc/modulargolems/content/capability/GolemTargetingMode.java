package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.network.chat.Component;

/**
 * 配置卡「索敌模式」：傀儡主动寻找目标时的评分权重策略。
 * <p>
 * 默认沿用原来的评分；其余模式会大幅提高对应指标的权重。
 * 玩家用命令手杖指定的目标始终由 {@code FORCED} 分支保护，不会被这些权重覆盖。
 */
public enum GolemTargetingMode {

	DEFAULT(MGLangData.UI_DEFAULT, MGLangData.CONFIG_TARGETING_DEFAULT_TOOLTIP),
	SELF(MGLangData.CONFIG_TARGETING_SELF, MGLangData.CONFIG_TARGETING_SELF_TOOLTIP),
	OWNER(MGLangData.CONFIG_TARGETING_OWNER, MGLangData.CONFIG_TARGETING_OWNER_TOOLTIP),
	HIGHEST_HEALTH(MGLangData.CONFIG_TARGETING_HIGHEST_HEALTH, MGLangData.CONFIG_TARGETING_HIGHEST_HEALTH_TOOLTIP),
	LOWEST_HEALTH(MGLangData.CONFIG_TARGETING_LOWEST_HEALTH, MGLangData.CONFIG_TARGETING_LOWEST_HEALTH_TOOLTIP),
	BOSS(MGLangData.CONFIG_TARGETING_BOSS, MGLangData.CONFIG_TARGETING_BOSS_TOOLTIP),
	NON_BOSS(MGLangData.CONFIG_TARGETING_NON_BOSS, MGLangData.CONFIG_TARGETING_NON_BOSS_TOOLTIP);

	public final MGLangData name;
	public final MGLangData tooltip;

	GolemTargetingMode(MGLangData name, MGLangData tooltip) {
		this.name = name;
		this.tooltip = tooltip;
	}

	public Component getName() {
		return name.get();
	}

	public Component getTooltip() {
		return tooltip.get();
	}

	public int getId() {
		return ordinal();
	}

	public static GolemTargetingMode get(int id) {
		var vals = values();
		return id >= 0 && id < vals.length ? vals[id] : DEFAULT;
	}

}
