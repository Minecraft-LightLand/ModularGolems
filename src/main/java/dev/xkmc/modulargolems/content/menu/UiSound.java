package dev.xkmc.modulargolems.content.menu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/**
 * 自绘按钮（文字 / 图标，不是 {@code Button} 控件）点击时的 UI 音效。
 * 与 {@code AbstractWidget#playDownSound} 用同一个声音。
 */
public final class UiSound {

	private UiSound() {
	}

	public static void click() {
		Minecraft.getInstance().getSoundManager()
				.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
	}

}
