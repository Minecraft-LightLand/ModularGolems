package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.network.chat.Component;

/**
 * 配置卡「拉扯模式」：傀儡贴身/保持距离的策略。
 * <p>
 * 默认沿用原来的判据（傀儡的实体距离属性 {@code ForgeMod.ENTITY_REACH}）；
 * 「始终」取消最小触及距离限制，但仍只在目标进入触及距离后后撤；「禁用」则死战不退。
 */
public enum GolemKitingMode {

	/** 默认：按傀儡实体距离属性决定要不要后撤拉扯。 */
	DEFAULT(MGLangData.UI_DEFAULT, MGLangData.CONFIG_KITING_DEFAULT_TOOLTIP),
	/** 始终：不受最小触及距离限制，进入触及距离后保持距离。 */
	ALWAYS(MGLangData.CONFIG_KITING_ALWAYS, MGLangData.CONFIG_KITING_ALWAYS_TOOLTIP),
	/** 禁用：死战不退。 */
	DISABLED(MGLangData.CONFIG_KITING_DISABLED, MGLangData.CONFIG_KITING_DISABLED_TOOLTIP);

	public final MGLangData name;
	public final MGLangData tooltip;

	GolemKitingMode(MGLangData name, MGLangData tooltip) {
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

	public static GolemKitingMode get(int id) {
		var vals = values();
		return id >= 0 && id < vals.length ? vals[id] : DEFAULT;
	}

}
