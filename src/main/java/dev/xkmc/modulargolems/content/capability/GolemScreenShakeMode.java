package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

/**
 * 配置卡「震动幅度」：傀儡各种技能造成的屏幕震动强度。
 * <p>
 * 默认 1 倍；减弱 = 幅度 / 2；关 = 完全不出屏幕震动。
 */
public enum GolemScreenShakeMode {

	DEFAULT(1.0F, MGLangData.UI_DEFAULT),
	REDUCED(0.5F, MGLangData.CONFIG_SCREEN_SHAKE_REDUCED),
	OFF(0.0F, MGLangData.CONFIG_SCREEN_SHAKE_OFF);

	public final float factor;
	public final MGLangData name;

	GolemScreenShakeMode(float factor, MGLangData name) {
		this.factor = factor;
		this.name = name;
	}

	public Component getName() {
		return name.get();
	}

	public int getId() {
		return ordinal();
	}

	public static GolemScreenShakeMode get(int id) {
		var vals = values();
		return id >= 0 && id < vals.length ? vals[id] : DEFAULT;
	}

	/** 该傀儡的屏幕震动倍率；不是傀儡就返回 1（不变）。 */
	public static float factorOf(LivingEntity e) {
		if (!(e instanceof AbstractGolemEntity<?, ?> golem)) return 1.0F;
		var config = golem.getConfigEntry(null);
		return (config == null ? DEFAULT : get(config.screenShakeMode)).factor;
	}

}
