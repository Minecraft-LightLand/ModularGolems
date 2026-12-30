package dev.xkmc.modulargolems.content.menu.equipment;

import dev.xkmc.l2library.base.menu.base.BaseContainerScreen;
import dev.xkmc.l2library.base.menu.base.PredSlot;
import dev.xkmc.modulargolems.content.core.GolemMenuControl;
import dev.xkmc.modulargolems.content.client.tracker.GolemInfoScreen;
import dev.xkmc.modulargolems.content.entity.common.GolemFormAppearance;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemEntity;
import dev.xkmc.modulargolems.content.entity.humanoid.skin.PlayerSkinButton;
import dev.xkmc.modulargolems.content.entity.humanoid.skin.PlayerSkinInputScreen;
import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import dev.xkmc.modulargolems.content.menu.registry.ConfigGroup;
import dev.xkmc.modulargolems.content.menu.registry.EquipmentGroup;
import dev.xkmc.modulargolems.content.menu.registry.GolemTabRegistry;
import dev.xkmc.modulargolems.content.menu.tabs.GolemTabManager;
import dev.xkmc.modulargolems.content.menu.tabs.GolemTabType;
import dev.xkmc.modulargolems.content.menu.tabs.ITabScreen;
import dev.xkmc.modulargolems.util.GolemPreviewUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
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
		// 胸甲可能在界面打开期间才穿上/脱下，这里每帧刷新按钮可见性（不必重开界面）
		if (formButton != null && menu.golem != null) {
			formButton.visible = GolemFormAppearance.hasSecondAppearanceChest(menu.golem);
		}
		var sr = menu.sprite.get().getRenderer(this);
		sr.start(g);
		Optional.ofNullable(menu.ctrl).flatMap(GolemMenuControl::getScreenProvider)
				.ifPresent(screenControl -> screenControl.render(sr, g, pTick));
		renderPreview(g, mx, my);
	}

	@Override
	protected void init() {
		super.init();
		formButton = null;
		if (menu.golem == null) return;
		// 原来的装备/数值标签页移到上方；右侧是配置卡的那五个标签页（作为傀儡自身配置）
		new GolemTabManager<>(this, new EquipmentGroup(menu.golem, menu.getSourceStack(), menu.getSourceSlot()),
				GolemTabType.ABOVE, -1, false)
				.init(this::addRenderableWidget, GolemTabRegistry.EQUIPMENT);
		// 右侧配置标签页（傀儡自身配置）：物品形态也可以（slot 非 null → 改动写回物品 NBT）
		GolemOwnConfigEditor ownEditor = menu.isItemMode()
				? new GolemOwnConfigEditor(menu.golem, GolemOwnConfigEditor.effectiveCopy(menu.golem),
				menu.golem.getOwnConfig() != null, menu.getSourceSlot())
				: new GolemOwnConfigEditor(menu.golem, GolemOwnConfigEditor.effectiveCopy(menu.golem));
		// 选中态只给顶部那组：右侧这组传 null，否则两组同时显示选中
		new GolemTabManager<>(this, new ConfigGroup(ownEditor), GolemTabType.RIGHT, -1)
				.init(this::addRenderableWidget, null);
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

	/**
	 * Override to nudge this screen's preview. Defaults to the shared values, where a zero in every
	 * field means nothing is overridden.
	 */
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
