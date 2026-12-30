package dev.xkmc.modulargolems.content.menu.path;

import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import dev.xkmc.modulargolems.content.capability.GolemConfigEntry;
import dev.xkmc.modulargolems.content.item.card.PathRecordCard;
import dev.xkmc.modulargolems.content.menu.CardLink;
import dev.xkmc.modulargolems.content.menu.ConfigScreenLayout;
import dev.xkmc.modulargolems.content.menu.ResetLink;
import dev.xkmc.modulargolems.content.menu.UiSound;
import dev.xkmc.modulargolems.content.menu.ghost.GhostItemScreen;
import dev.xkmc.modulargolems.content.menu.registry.ConfigGroup;
import dev.xkmc.modulargolems.content.menu.registry.EquipmentGroup;
import dev.xkmc.modulargolems.content.menu.registry.GolemTabRegistry;
import dev.xkmc.modulargolems.content.menu.registry.OpenConfigMenuToServer;
import dev.xkmc.modulargolems.content.menu.tabs.GolemTabManager;
import dev.xkmc.modulargolems.content.menu.tabs.GolemTabType;
import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class PathConfigScreen extends GhostItemScreen<PathConfigMenu> {

	private boolean hoverCard, hoverReset;
	/** 0 = 未拖拽，1 = 旋转，2 = 平移。 */
	private int viewDrag = 0;

	public PathConfigScreen(PathConfigMenu cont, Inventory plInv, Component title) {
		super(cont, plInv, title);
	}

	@Override
	protected void init() {
		super.init();
		new GolemTabManager<>(this, new ConfigGroup(menu.editor.editor()))
				.init(this::addRenderableWidget, GolemTabRegistry.CONFIG_PATH);
		if (menu.editor.editor() instanceof GolemOwnConfigEditor own) {
			new GolemTabManager<>(this, new EquipmentGroup(own.golem(), own.sourceStack(), own.slot()), GolemTabType.ABOVE, -1, false)
					.init(this::addRenderableWidget, null);
		}
	}

	@Override
	public void onClose() {
		if (CardLink.close(!(menu.editor.editor() instanceof GolemOwnConfigEditor))) return;
		super.onClose();
	}

	@Override
	public boolean mouseClicked(double mx, double my, int btn) {
		if (menu.editor.editor() instanceof GolemOwnConfigEditor own
				&& CardLink.click(own.golem().getCardConfigEntry(null), own,
						OpenConfigMenuToServer.Type.PATH, hoverCard, btn)) {
			return true;
		}
		if (hoverReset) {
			UiSound.click();
			menu.getConfig().reset();
			rebuildWidgets();
			return true;
		}
		if (inView(mx, my)) {
			if (btn == 2) {
				PathRouteView.reset();
				UiSound.click();
				return true;
			}
			if (btn == 0 || btn == 1) {
				viewDrag = btn == 1 || Screen.hasShiftDown() ? 2 : 1;
				return true;
			}
		}
		return super.mouseClicked(mx, my, btn);
	}

	@Override
	public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
		if (viewDrag == 1) {
			PathRouteView.rotate(dx, dy);
			return true;
		}
		if (viewDrag == 2) {
			PathRouteView.pan(dx, dy);
			return true;
		}
		return super.mouseDragged(mx, my, btn, dx, dy);
	}

	@Override
	public boolean mouseReleased(double mx, double my, int btn) {
		if (viewDrag != 0) {
			viewDrag = 0;
			return true;
		}
		return super.mouseReleased(mx, my, btn);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double delta) {
		if (inView(mx, my)) {
			PathRouteView.zoom(delta);
			return true;
		}
		return super.mouseScrolled(mx, my, delta);
	}

	private int viewX0() {
		return leftPos + ConfigScreenLayout.MARGIN;
	}

	private int viewX1() {
		return leftPos + imageWidth - ConfigScreenLayout.MARGIN;
	}

	private int viewY0() {
		return topPos + ConfigScreenLayout.ROUTE_TOP;
	}

	private int viewY1() {
		return topPos + ConfigScreenLayout.ROUTE_BOTTOM;
	}

	private boolean inView(double mx, double my) {
		return mx >= viewX0() && mx < viewX1() && my >= viewY0() && my < viewY1();
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {
		super.renderLabels(g, mx, my);
		if (menu.editor.editor() instanceof GolemOwnConfigEditor own) {
			drawState(g, own, mx, my);
		}
		drawRouteHint(g);
	}

	/** 巡逻手册槽右侧的两行操作提示，仅在槽里放了巡逻手册时显示。 */
	private void drawRouteHint(GuiGraphics g) {
		if (!(menu.getConfig().getItem(0).getItem() instanceof PathRecordCard)) return;
		var rect = menu.sprite.getComp("grid");
		int x = rect.x + rect.w + 4;
		int y = rect.y;
		g.drawString(font, MGLangData.CONFIG_ROUTE_HINT_LINE1.get(), x, y, 4210752, false);
		g.drawString(font, MGLangData.CONFIG_ROUTE_HINT_LINE2.get(), x, y + 10, 4210752, false);
	}

	private void drawState(GuiGraphics g, GolemOwnConfigEditor own, int mx, int my) {
		int x = titleLabelX;
		int y = ConfigScreenLayout.STATE_Y;
		g.drawString(font, CardLink.stateHead(own, GolemConfigEntry.OV_PATH_CONFIG), x, y, 4210752, false);
		var card = own.golem().getCardConfigEntry(null);
		hoverCard = CardLink.draw(font, g, card, x, y + ConfigScreenLayout.STATE_LINE_GAP,
				mx, my, leftPos, topPos);
		// 重置：回到跟随配置卡（没绑配置卡就是全局默认 = 空路线）。与攻击目标页同一套文字按钮
		hoverReset = ResetLink.draw(font, g, ResetLink.rightAlignedX(font, imageWidth, titleLabelX),
				ConfigScreenLayout.RESET_TEXT_Y, mx, my, leftPos, topPos);
	}

	@Override
	protected void renderBg(GuiGraphics poseStack, float ptick, int mx, int my) {
		var sr = menu.sprite.getRenderer(this);
		sr.start(poseStack);
		drawGolemSlots(poseStack, sr);
		PathRouteView.render(poseStack, font, viewX0(), viewY0(), viewX1(), viewY1(), menu.editor.getRoute());
	}

}
