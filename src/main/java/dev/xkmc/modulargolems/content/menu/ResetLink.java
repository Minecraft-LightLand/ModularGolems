package dev.xkmc.modulargolems.content.menu;

import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.MutableComponent;

/**
 * 自绘的文字「重置」（不是 {@code Button} 控件）：与攻击目标页那两行重置完全一致的外观。
 * <p>
 * 在 {@code renderLabels} 里绘制（坐标相对界面左上角），返回值存成 hover 字段，
 * 在 {@code mouseClicked} 里判断并调用 {@link UiSound#click()}。
 */
public final class ResetLink {

	private ResetLink() {
	}

	/**
	 * @param x         文字左边界（相对界面左上角）
	 * @param y         文字上边界（相对界面左上角）
	 * @param mx,my     renderLabels 原样传入的鼠标坐标
	 * @param leftPos   界面左上角（isHovering 用）
	 * @param topPos    界面左上角（isHovering 用）
	 * @return 鼠标是否悬停在文字上
	 */
	public static boolean draw(Font font, GuiGraphics g, int x, int y,
							   double mx, double my, int leftPos, int topPos) {
		MutableComponent reset = MGLangData.UI_TARGET_RESET.get().withStyle(ChatFormatting.UNDERLINE);
		int w = font.width(reset);
		boolean hover = mx - leftPos >= x && mx - leftPos < x + w
				&& my - topPos >= y && my - topPos < y + ConfigScreenLayout.RESET_TEXT_H;
		if (hover) reset = reset.withStyle(ChatFormatting.ITALIC);
		g.drawString(font, reset, x, y, 4210752, false);
		return hover;
	}

	/** 右对齐到界面右边缘（与攻击目标页两行重置同一套算法）的 x。 */
	public static int rightAlignedX(Font font, int imageWidth, int titleLabelX) {
		return imageWidth - titleLabelX - font.width(MGLangData.UI_TARGET_RESET.get());
	}

}
