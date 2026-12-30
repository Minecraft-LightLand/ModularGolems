package dev.xkmc.modulargolems.content.menu.ghost;

import dev.xkmc.l2library.base.menu.base.MenuLayoutConfig;
import dev.xkmc.modulargolems.content.menu.tabs.ITabScreen;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public abstract class GhostItemScreen<T extends GhostItemMenu> extends AbstractContainerScreen<T> implements ITabScreen {

	public GhostItemScreen(T cont, Inventory plInv, Component title) {
		super(cont, plInv, title);
		this.imageHeight = this.menu.sprite.getHeight();
		this.inventoryLabelY = this.menu.sprite.getPlInvY() - 11;
	}

	public void addGhost(int ind, ItemStack stack) {
		menu.setSlotContent(ind, stack);
		ModularGolems.HANDLER.toServer(new SetItemFilterToServer(ind, stack));
	}

	public void render(GuiGraphics stack, int mx, int my, float partial) {
		super.render(stack, mx, my, partial);
		this.renderTooltip(stack, mx, my);
	}

	/** 配置卡界面顶部 9 格傀儡槽：底图 + 空槽的傀儡图标（与通用配置页一致）。 */
	protected void drawGolemSlots(GuiGraphics g, MenuLayoutConfig.ScreenRenderer sr) {
		if (menu.hideSlots || menu.golemSlots == null) return;
		var c = menu.sprite.getComp("hand");
		for (int i = 0; i < menu.golemSlots.getContainerSize(); i++) {
			int dx = (i % c.rx) * c.w, dy = (i / c.rx) * c.h;
			// 底图比格子大 1 像素，左上各偏 -1 才对齐（同通用配置页的 slot 画法）
			sr.draw(g, "hand", "slot", dx - 1, dy - 1);
			if (!menu.golemSlots.getItem(i).isEmpty()) continue;
			sr.draw(g, "hand", "altas_golem", dx, dy);
		}
	}

	/** 悬停在空的傀儡槽位上时提示“将傀儡放进这里设置配置卡”。 */
	@Override
	protected void renderTooltip(GuiGraphics g, int mx, int my) {
		if (menu.golemSlots != null && hoveredSlot != null && hoveredSlot.container == menu.golemSlots
				&& hoveredSlot.getItem().isEmpty()) {
			g.renderTooltip(font, MGLangData.CONFIG_SET.get(), mx, my);
			return;
		}
		super.renderTooltip(g, mx, my);
	}

	@Override
	public int screenWidth() {
		return width;
	}

	@Override
	public int screenHeight() {
		return height;
	}

}
