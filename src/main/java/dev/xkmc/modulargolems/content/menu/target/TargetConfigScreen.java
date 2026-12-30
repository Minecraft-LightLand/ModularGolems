package dev.xkmc.modulargolems.content.menu.target;

import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import dev.xkmc.modulargolems.content.capability.GolemConfigEntry;
import dev.xkmc.modulargolems.content.menu.CardLink;
import dev.xkmc.modulargolems.content.menu.ConfigScreenLayout;
import dev.xkmc.modulargolems.content.menu.UiSound;
import dev.xkmc.modulargolems.content.menu.ghost.GhostItemScreen;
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
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public class TargetConfigScreen extends GhostItemScreen<TargetConfigMenu> {

	private boolean hoverHostile, hoverFriendly, hoverCard;
	private int page, pageCount = 1;
	private Button pagePrev, pageNext;
	private static final int PAGE_OVERRIDE_MASK = GolemConfigEntry.OV_TARGET_FILTER
			| GolemConfigEntry.OV_TARGET_HOSTILE | GolemConfigEntry.OV_TARGET_FRIENDLY;

	public TargetConfigScreen(TargetConfigMenu cont, Inventory plInv, Component title) {
		super(cont, plInv, title);
	}

	@Override
	protected void init() {
		super.init();
		new GolemTabManager<>(this, new ConfigGroup(menu.editor.editor()))
				.init(this::addRenderableWidget, GolemTabRegistry.CONFIG_TARGET);
		if (menu.editor.editor() instanceof GolemOwnConfigEditor own) {
			new GolemTabManager<>(this, new EquipmentGroup(own.golem(), own.sourceStack(), own.slot()), GolemTabType.ABOVE, -1, false)
					.init(this::addRenderableWidget, null);
		}
		pageCount = menu.pageCount();
		page = Mth.clamp(page, 0, pageCount - 1);
		menu.setPage(page);
		int bx = leftPos + ConfigScreenLayout.PAGE_BTN_X;
		int by = topPos + ConfigScreenLayout.TARGET_PAGE_BTN_Y;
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
		pageCount = menu.pageCount();
		page = Mth.clamp(page + delta, 0, pageCount - 1);
		menu.setPage(page);
		ModularGolems.HANDLER.toServer(new SetFilterPageToServer(page));
		rebuildWidgets();
	}

	@Override
	protected void renderLabels(GuiGraphics g, int x, int y) {
		super.renderLabels(g, x, y);
		drawLeft(g, MGLangData.UI_TARGET_HOSTILE.get(), 35);
		drawLeft(g, MGLangData.UI_TARGET_FRIENDLY.get(), 66);
		hoverHostile = drawRight(g, MGLangData.UI_TARGET_RESET.get().withStyle(ChatFormatting.UNDERLINE), 35, x, y);
		hoverFriendly = drawRight(g, MGLangData.UI_TARGET_RESET.get().withStyle(ChatFormatting.UNDERLINE), 66, x, y);
		if (menu.editor.editor() instanceof GolemOwnConfigEditor own) {
			drawState(g, own, x, y);
		}
	}

	private void drawState(GuiGraphics g, GolemOwnConfigEditor own, int mx, int my) {
		int x = titleLabelX;
		int y = ConfigScreenLayout.STATE_Y;
		g.drawString(font, CardLink.stateHead(own, PAGE_OVERRIDE_MASK), x, y, 4210752, false);
		var card = own.golem().getCardConfigEntry(null);
		hoverCard = CardLink.draw(font, g, card, x, y + ConfigScreenLayout.STATE_LINE_GAP,
				mx, my, leftPos, topPos);
	}

	private void drawLeft(GuiGraphics g, Component comp, int y) {
		int x = titleLabelX;
		y += titleLabelY;
		g.drawString(font, comp, x, y, 4210752, false);
	}

	private boolean drawRight(GuiGraphics g, MutableComponent comp, int y, int mx, int my) {
		int w = font.width(comp);
		int x = imageWidth - titleLabelX - w;
		y += titleLabelY;
		int h = 13;
		boolean ans = isHovering(x, y, w, h, mx, my);
		if (ans) {
			comp = comp.withStyle(ChatFormatting.ITALIC);
		}
		g.drawString(font, comp, x, y, 4210752, false);
		return ans;
	}

	@Override
	protected void renderBg(GuiGraphics poseStack, float ptick, int mx, int my) {
		var sr = menu.sprite.getRenderer(this);
		sr.start(poseStack);
		drawGolemSlots(poseStack, sr);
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
						OpenConfigMenuToServer.Type.TARGET, hoverCard, btn)) {
			return true;
		}
		if (hoverHostile) {
			UiSound.click();
			menu.getConfig().resetHostile();
			return true;
		}
		if (hoverFriendly) {
			UiSound.click();
			menu.getConfig().resetFriendly();
			return true;
		}
		boolean ans = super.mouseClicked(mx, my, btn);
		if (getFocused() instanceof net.minecraft.client.gui.components.AbstractWidget) setFocused(null);
		return ans;
	}

}
