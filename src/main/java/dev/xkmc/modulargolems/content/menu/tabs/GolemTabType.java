package dev.xkmc.modulargolems.content.menu.tabs;

import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public enum GolemTabType {
	ABOVE(0, 120, 24, 28, 7),
	BELOW(72, 120, 24, 28, 7),
	LEFT(0, 176, 28, 24, 7),
	RIGHT(84, 176, 28, 24, 7);

	private final static ResourceLocation TEXTURE = new ResourceLocation(ModularGolems.MODID, "textures/gui/tabs.png");

	public final int max;
	private final int textureX;
	private final int textureY;
	final int width;
	final int height;

	GolemTabType(int tx, int ty, int w, int h, int max) {
		this.textureX = tx;
		this.textureY = ty;
		this.width = w;
		this.height = h;
		this.max = max;
	}

	public void draw(GuiGraphics g, int x, int y, boolean selected, int index) {
		draw(g, x, y, selected, index, -1, true, true);
	}

	/**
	 * @param count    本组标签数；&lt;= 0 表示按整页 {@link #max} 处理（分页时的旧行为）
	 * @param centered 顶部标签是否居中。居中时不用端盖（对齐不上），靠左时才需要左侧端盖
	 * @param farEdge  标签条是否真的排到了远侧边缘（贴边才用末端端盖；没排满就不该用）
	 */
	public void draw(GuiGraphics g, int x, int y, boolean selected, int index, int count, boolean centered, boolean farEdge) {
		index = index % max;
		// 居中的顶部条不贴 GUI 边缘，端盖对不上，所以一律用中间贴图；靠左时按实际首尾取端盖
		boolean plain = this == ABOVE && centered;
		int tx = this.textureX;
		if (plain || index > 0) {
			tx += this.width;
		}

		boolean last = count > 0 ? index == count - 1 : index == max - 1;
		if (!plain && farEdge && last) {
			tx += this.width;
		}

		int ty = selected ? this.textureY + this.height : this.textureY;
		g.blit(TEXTURE, x, y, tx, ty, this.width, this.height);
	}

	public void drawIcon(GuiGraphics g, int x, int y, int index, ItemStack stack) {
		int i = x;
		int j = y;
		switch (this) {
			case ABOVE -> {
				i += 4;
				j += 6;
			}
			case BELOW -> {
				i += 6;
				j += 6;
			}
			case LEFT, RIGHT -> {
				i += 6;
				j += 4;
			}
        }
		g.renderFakeItem(stack, i, j);
		g.renderItemDecorations(Minecraft.getInstance().font, stack, i, j);
	}

public int getX(int w, int h, int index, int split, int count) {
		return getX(w, h, index, split, count, true);
	}

	public int getX(int w, int h, int index, int split, int count, boolean centered) {
		int space = split < 0 ? 0 : w - (width + 1) * max + 1;
		return switch (this) {
			case ABOVE, BELOW -> (centered ? center(w, count) : 0) + (width + 1) * index + (index >= split ? space : 0);
			case LEFT -> -width + 4;
			case RIGHT -> w - 4;
		};
	}

/**
 * Offset that centers the whole tab strip. Tabs are laid out one after another, so the strip is as
 * wide as the tabs shown on a page, not as wide as a single tab.
 */
private int center(int w, int count) {
	int perPage = Math.min(count, max);
	return (w - ((width + 1) * perPage - 1)) / 2;
}

	public int getY(int w, int h, int index, int split) {
		int space = split < 0 ? 0 : h - (height + 1) * max + 1;
		return switch (this) {
			case ABOVE -> -height + 4;
			case BELOW -> h - 4;
			case LEFT, RIGHT -> (height + 1) * index + (index >= split ? space : 0);
		};
	}

}
