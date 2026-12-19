package dev.xkmc.modulargolems.content.menu.equipment;

import dev.xkmc.l2core.base.menu.base.BaseContainerScreen;
import dev.xkmc.l2core.base.menu.base.PredSlot;
import dev.xkmc.l2tabs.tabs.core.ITabScreen;
import dev.xkmc.l2tabs.tabs.core.TabManager;
import dev.xkmc.modulargolems.content.client.tracker.GolemInfoScreen;
import dev.xkmc.modulargolems.content.core.GolemMenuControl;
import dev.xkmc.modulargolems.content.entity.common.GolemFormAppearance;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemEntity;
import dev.xkmc.modulargolems.content.entity.humanoid.skin.PlayerSkinButton;
import dev.xkmc.modulargolems.content.entity.humanoid.skin.PlayerSkinInputScreen;
import dev.xkmc.modulargolems.content.menu.registry.EquipmentGroup;
import dev.xkmc.modulargolems.content.menu.registry.GolemTabRegistry;
import dev.xkmc.modulargolems.util.GolemPreviewUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;

public class EquipmentsScreen extends BaseContainerScreen<EquipmentsMenu> implements ITabScreen {

	private FormAppearanceButton formButton;

	public EquipmentsScreen(EquipmentsMenu cont, Inventory plInv, Component title) {
		super(cont, plInv, title);
	}

	@Override
	public void onClose() {
		var back = GolemInfoScreen.returnScreen;
		if (back != null) {
			GolemInfoScreen.returnScreen = null;
			Minecraft.getInstance().setScreen(back);
			return;
		}
		super.onClose();
	}

	@Override
	protected void renderBg(GuiGraphics g, float pTick, int mx, int my) {
		if (formButton != null && menu.golem != null) {
			formButton.visible = GolemFormAppearance.hasSecondAppearanceChest(menu.golem);
		}
		var sr = getRenderer();
		sr.start(g);
		Optional.ofNullable(menu.ctrl).flatMap(GolemMenuControl::getScreenProvider)
				.ifPresent(screenControl -> screenControl.render(sr, g, pTick));
		renderPreview(g, mx, my);

	}

	@Override
	protected void init() {
		super.init();
		if (menu.golem == null) return;
		// 物品界面也给出标签页：数值页直接可用，饰品页会带着物品重新打开饰品界面。
		new TabManager<>(this, new EquipmentGroup(menu.golem, menu.getSourceStack(), menu.getSourceSlot()))
				.init(this::addRenderableWidget, GolemTabRegistry.EQUIPMENT.get());
		formButton = null;
		if (menu.golem instanceof HumanoidGolemEntity golem) {
			addRenderableWidget(new PlayerSkinButton(leftPos + 160, topPos + 6, golem, b ->
					Minecraft.getInstance().setScreen(new PlayerSkinInputScreen(golem, menu.isItemMode() ? this : null))));
		} else if (menu.golem != null) {
			formButton = addRenderableWidget(new FormAppearanceButton(leftPos + 160, topPos + 6, menu.golem));
			formButton.visible = GolemFormAppearance.hasSecondAppearanceChest(menu.golem);
		}
	}

	@Override
	protected void renderTooltip(GuiGraphics g, int mx, int my) {
		super.renderTooltip(g, mx, my);
		if (menu.getCarried().isEmpty() && hoveredSlot instanceof PredSlot && !hoveredSlot.hasItem()) {
			List<Component> list = Optional.ofNullable(menu.ctrl).flatMap(GolemMenuControl::getScreenProvider)
					.map(ctrl -> ctrl.addSlotTooltip(hoveredSlot)).orElse(List.of());
			if (!list.isEmpty()) {
				g.renderTooltip(this.font, list, Optional.empty(), ItemStack.EMPTY, mx, my);
			}
		}
	}

	protected GolemPreviewUtil.Adjustment previewAdjustment() {
		return GolemPreviewUtil.Adjustment.none();
	}

	private void renderPreview(GuiGraphics g, int mx, int my) {
		if (menu.golem == null) return;
		GolemPreviewUtil.render(g, leftPos, topPos, menu.golem, menu.golem.getPreviewScale(),
				previewAdjustment(), mx, my);
	}

	@Override
	public int screenWidth() {
		return width;
	}

	@Override
	public int screenHeight() {
		return height;
	}

	public <T extends GuiEventListener & Renderable & NarratableEntry> T addSkinWidget(T pWidget) {
		return addRenderableWidget(pWidget);
	}

}
