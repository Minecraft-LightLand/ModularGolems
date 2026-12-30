package dev.xkmc.modulargolems.content.menu.table;

import dev.xkmc.l2library.base.menu.base.MenuLayoutConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;

public class SpriteButton extends Button {

	private final MenuLayoutConfig config;
	private final String normal, down, inactive;

	private boolean pressed = false;

	public SpriteButton(Builder builder, MenuLayoutConfig config, String normal, String down, String inactive) {
		super(builder);
		this.config = config;
		this.normal = normal;
		this.down = down;
		this.inactive = inactive;
	}

	protected boolean getBan() {
		return !isActive();
	}

	@Override
	public void onPress() {
		pressed = true;
	}

	@Override
	public void onRelease(double mx, double my) {
		if (!pressed) return;
		pressed = false;
		if (clicked(mx, my)) {
			super.onPress();
		}
	}

	public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
		if (pressed & !clicked(mx, my)) pressed = false;
		// 用 isHovered() 而不是 isHoveredOrFocused()：点击后按钮会保持焦点，
		// 鼠标移开仍然算 focused → 高亮不释放。这里只认鼠标是否真的在上面。
		boolean hover = isHovered();
		var side = config.getSide(getBan() ?
				hover ? inactive + "_hover" : inactive :
				pressed ? (hover ? down + "_hover" : down) :
				(hover ? normal + "_hover" : normal));
		this.renderTexture(g, config.getTexture(), this.getX(), this.getY(),
				side.x, side.y, 0, this.width, this.height, 256, 256);
	}

}
