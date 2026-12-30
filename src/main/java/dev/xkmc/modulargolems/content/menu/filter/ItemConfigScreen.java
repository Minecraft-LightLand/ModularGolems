package dev.xkmc.modulargolems.content.menu.filter;

import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import dev.xkmc.modulargolems.content.capability.GolemConfigEntry;
import dev.xkmc.modulargolems.content.menu.CardLink;
import dev.xkmc.modulargolems.content.menu.ConfigScreenLayout;
import dev.xkmc.modulargolems.content.menu.ResetLink;
import dev.xkmc.modulargolems.content.menu.UiSound;
import dev.xkmc.modulargolems.content.menu.ghost.GhostItemScreen;
import dev.xkmc.modulargolems.content.menu.ghost.ItemTarget;
import dev.xkmc.modulargolems.content.menu.ghost.SetFilterPageToServer;
import dev.xkmc.modulargolems.content.menu.registry.ConfigGroup;
import dev.xkmc.modulargolems.content.menu.registry.EquipmentGroup;
import dev.xkmc.modulargolems.content.menu.registry.GolemTabRegistry;
import dev.xkmc.modulargolems.content.menu.registry.OpenConfigMenuToServer;
import dev.xkmc.modulargolems.content.menu.table.SpriteButton;
import dev.xkmc.modulargolems.content.menu.tabs.GolemTabManager;
import dev.xkmc.modulargolems.content.menu.tabs.GolemTabType;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;

public class ItemConfigScreen extends GhostItemScreen<ItemConfigMenu> {

	private int page, pageCount = 1;
	private Button pagePrev, pageNext;
	private boolean hoverCard, hoverReset;

	public ItemConfigScreen(ItemConfigMenu cont, Inventory plInv, Component title) {
		super(cont, plInv, title);
	}

	@Override
	protected void init() {
		super.init();
		new GolemTabManager<>(this, new ConfigGroup(menu.editor.editor()))
				.init(this::addRenderableWidget, GolemTabRegistry.CONFIG_ITEM);
		if (menu.editor.editor() instanceof GolemOwnConfigEditor own) {
			new GolemTabManager<>(this, new EquipmentGroup(own.golem(), own.sourceStack(), own.slot()), GolemTabType.ABOVE, -1, false)
					.init(this::addRenderableWidget, null);
		}
		pageCount = menu.pageCount();
		page = Mth.clamp(page, 0, pageCount - 1);
		menu.setPage(page);
		int bx = leftPos + ConfigScreenLayout.PAGE_BTN_X;
		int by = topPos + ConfigScreenLayout.ITEM_PAGE_BTN_Y;
		pagePrev = addRenderableWidget(Button.builder(Component.empty(), e -> turnPage(-1))
				.pos(bx, by).size(ConfigScreenLayout.PAGE_BTN_SIZE, ConfigScreenLayout.PAGE_BTN_SIZE)
				.build(b -> new SpriteButton(b, menu.sprite, "page_prev_on", "page_prev_down", "page_prev_ban")));
		pageNext = addRenderableWidget(Button.builder(Component.empty(), e -> turnPage(1))
				.pos(bx + ConfigScreenLayout.PAGE_BTN_STEP, by).size(ConfigScreenLayout.PAGE_BTN_SIZE, ConfigScreenLayout.PAGE_BTN_SIZE)
				.build(b -> new SpriteButton(b, menu.sprite, "page_next_on", "page_next_down", "page_next_ban")));
		refreshPages();
	}

	/** 页数随内容变化（放到最后一格会多一页）：每 tick 刷新按钮状态，并把被挤掉的页码夹回来。 */
	private void refreshPages() {
		int count = menu.pageCount();
		if (count != pageCount) pageCount = count;
		int clamped = Mth.clamp(page, 0, pageCount - 1);
		if (clamped != page) {
			page = clamped;
			menu.setPage(page);
			ModularGolems.HANDLER.toServer(new SetFilterPageToServer(page));
		}
		if (pagePrev != null) pagePrev.active = page > 0;
		if (pageNext != null) pageNext.active = page < pageCount - 1;
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		refreshPages();
	}

	private void turnPage(int delta) {
		page = Mth.clamp(page + delta, 0, pageCount - 1);
		menu.setPage(page);
		ModularGolems.HANDLER.toServer(new SetFilterPageToServer(page));
		rebuildWidgets();
	}

	@Override
	public void onClose() {
		if (CardLink.close(!(menu.editor.editor() instanceof GolemOwnConfigEditor))) return;
		super.onClose();
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {
		super.renderLabels(g, mx, my);
		if (menu.editor.editor() instanceof GolemOwnConfigEditor own) {
			drawState(g, own, mx, my);
		}
	}

	private void drawState(GuiGraphics g, GolemOwnConfigEditor own, int mx, int my) {
		int x = titleLabelX;
		int y = ConfigScreenLayout.STATE_Y;
		g.drawString(font, CardLink.stateHead(own, GolemConfigEntry.OV_PICKUP_FILTER), x, y, 4210752, false);
		var card = own.golem().getCardConfigEntry(null);
		hoverCard = CardLink.draw(font, g, card, x, y + ConfigScreenLayout.STATE_LINE_GAP,
				mx, my, leftPos, topPos);
		// 重置：回到跟随配置卡（没绑配置卡就是全局默认 = 空过滤器）。与攻击目标页同一套文字按钮
		hoverReset = ResetLink.draw(font, g, ResetLink.rightAlignedX(font, imageWidth, titleLabelX),
				ConfigScreenLayout.RESET_TEXT_Y, mx, my, leftPos, topPos);
	}

	@Override
	protected void renderBg(GuiGraphics poseStack, float ptick, int mx, int my) {
		var sr = menu.sprite.getRenderer(this);
		sr.start(poseStack);
		drawGolemSlots(poseStack, sr);
		var config = menu.getConfig();
		if (config.isBlacklist()) sr.draw(poseStack, "filter", "filter_on");
		if (config.isTagMatch()) sr.draw(poseStack, "match", "match_on");
	}

	@Override
	public boolean mouseClicked(double mx, double my, int btn) {
		if (menu.editor.editor() instanceof GolemOwnConfigEditor own
				&& CardLink.click(own.golem().getCardConfigEntry(null), own,
						OpenConfigMenuToServer.Type.ITEM, hoverCard, btn)) {
			return true;
		}
		if (hoverReset) {
			UiSound.click();
			menu.getConfig().reset();
			rebuildWidgets();
			return true;
		}
		if (menu.sprite.within("filter", mx - leftPos, my - topPos)) {
			UiSound.click();
			menu.getConfig().toggleFilter();
			return true;
		}
		if (menu.sprite.within("match", mx - leftPos, my - topPos)) {
			UiSound.click();
			menu.getConfig().toggleTag();
			return true;
		}
		boolean ans = super.mouseClicked(mx, my, btn);
		if (getFocused() instanceof net.minecraft.client.gui.components.AbstractWidget) setFocused(null);
		return ans;
	}

	@Override
	protected void renderTooltip(GuiGraphics g, int mx, int my) {
		if (menu.getCarried().isEmpty()) {
			var c = menu.getConfig();
			if (menu.sprite.within("filter", mx - leftPos, my - topPos)) {
				g.renderTooltip(font, (c.isBlacklist() ? MGLangData.UI_BLACKLIST : MGLangData.UI_WHITELIST).get(), mx, my);
			}
			if (menu.sprite.within("match", mx - leftPos, my - topPos)) {
				g.renderTooltip(font, (c.isTagMatch() ? MGLangData.UI_MATCH_TAG : MGLangData.UI_MATCH_ITEM).get(), mx, my);
			}
		}
		super.renderTooltip(g, mx, my);
	}

	public List<ItemTarget> getTargets() {
		List<ItemTarget> ans = new ArrayList<>();
		var rect = menu.sprite.getComp("grid");
		for (int y = 0; y < rect.ry; y++) {
			for (int x = 0; x < rect.rx; x++) {
				int id = y * rect.rx + x;
				ans.add(new ItemTarget(rect.x + x * rect.w + leftPos, rect.y + y * rect.h + topPos, 16, 16, stack -> addGhost(id, stack)));
			}
		}
		return ans;
	}

}
