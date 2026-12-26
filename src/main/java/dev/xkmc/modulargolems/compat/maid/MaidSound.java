package dev.xkmc.modulargolems.compat.maid;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 女仆行为音效的种类。只保存音效事件的 ResourceLocation，不直接引用可选模组 TLM 的
 * {@code InitSounds} 类，避免没装 TLM 时加载枚举就抛 NoClassDefFoundError。
 * 真正的音效查找放在 {@link #play} 里、isLoaded 之后。
 */
public enum MaidSound {
	ATTACK("maid.mode.attack"),
	RANGE_ATTACK("maid.mode.range_attack"),
	DANMAKU_ATTACK("maid.mode.danmaku_attack"),
	FIND_TARGET("maid.ai.find_target"),
	ITEM_GET("maid.ai.item_get");

	private static final String TLM_MOD_ID = "touhou_little_maid";

	/**
	 * 行为音效（攻击 / 弹幕 / 发现目标 / 拾取）的共用节流间隔（tick）。
	 * 女仆同类语音走环境音通道，平均约 100~120 tick 一次，这里取 100 对齐。
	 */
	public static final int BEHAVIOR_SOUND_INTERVAL = 100;

	private final ResourceLocation id;

	MaidSound(String path) {
		this.id = new ResourceLocation(TLM_MOD_ID, path);
	}

	public ResourceLocation getLocation() {
		return id;
	}

	/** 行为音效：只在启用了女仆音效（女仆模型或音效包）的傀儡上播，且共用同一个节流窗口。 */
	public void play(AbstractGolemEntity<?, ?> e) {
		if (!ModList.get().isLoaded(TLM_MOD_ID)) return;
		if (e.level().isClientSide) return;
		if (!e.useMaidSounds()) return;
		if (!ForgeRegistries.SOUND_EVENTS.containsKey(id)) return;
		SoundEvent event = ForgeRegistries.SOUND_EVENTS.getValue(id);
		if (event == null) return;
		if (!e.tryPlayMaidSound(BEHAVIOR_SOUND_INTERVAL)) return;
		e.playSound(event, 1.0F, 1.0F);
	}
}
