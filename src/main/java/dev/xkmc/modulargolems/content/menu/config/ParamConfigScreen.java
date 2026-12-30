package dev.xkmc.modulargolems.content.menu.config;

import dev.xkmc.l2library.base.menu.base.BaseContainerScreen;
import dev.xkmc.modulargolems.content.capability.GolemConfigEntry;
import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import dev.xkmc.modulargolems.content.menu.CardLink;
import dev.xkmc.modulargolems.content.menu.ConfigScreenLayout;
import dev.xkmc.modulargolems.content.menu.UiSound;
import dev.xkmc.modulargolems.content.menu.registry.ConfigGroup;
import dev.xkmc.modulargolems.content.menu.registry.EquipmentGroup;
import dev.xkmc.modulargolems.content.menu.registry.GolemTabRegistry;
import dev.xkmc.modulargolems.content.menu.registry.OpenConfigMenuToServer;
import dev.xkmc.modulargolems.content.menu.tabs.GolemTabManager;
import dev.xkmc.modulargolems.content.menu.tabs.GolemTabType;
import dev.xkmc.modulargolems.content.menu.tabs.ITabScreen;
import dev.xkmc.modulargolems.content.menu.table.SpriteButton;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.init.data.MGLangData;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;

public class ParamConfigScreen extends BaseContainerScreen<ToggleGolemConfigMenu> implements ITabScreen {

	private record Row(int x, int y, int w, int h, Component label, List<Component> tooltip, EditBox box, String hint) {
	}

	private final List<Row> rows = new ArrayList<>();
	private boolean hoverReset, hoverCard;
	private static final int TOTAL_ROWS = 4;
	private static final int PAGE_OVERRIDE_MASK = GolemConfigEntry.OV_FOLLOW_DISTANCE | GolemConfigEntry.OV_STOP_DISTANCE
			| GolemConfigEntry.OV_TELEPORT_DISTANCE | GolemConfigEntry.OV_WANDER_RADIUS;
	private int page, pageCount = 1;
	private Button pagePrev, pageNext;

	public ParamConfigScreen(ToggleGolemConfigMenu cont, Inventory plInv, Component title) {
		super(cont, plInv, title);
	}

	@Override
	protected void init() {
		super.init();
		rows.clear();
		new GolemTabManager<>(this, new ConfigGroup(menu.editor))
				.init(this::addRenderableWidget, GolemTabRegistry.CONFIG_PARAM);
		if (menu.editor instanceof GolemOwnConfigEditor own) {
			new GolemTabManager<>(this, new EquipmentGroup(own.golem(), own.sourceStack(), own.slot()), GolemTabType.ABOVE, -1, false)
					.init(this::addRenderableWidget, null);
		}
		int left = getGuiLeft();
		int top = getGuiTop();
		int width = getXSize();
		pageCount = (TOTAL_ROWS + ConfigScreenLayout.PAGE_SIZE - 1) / ConfigScreenLayout.PAGE_SIZE;
		page = Mth.clamp(page, 0, pageCount - 1);
		addRow(left, top, width, 0, MGLangData.CONFIG_FOLLOW_DISTANCE,
				MGLangData.CONFIG_FOLLOW_DISTANCE_TOOLTIP, GolemConfigEntry.OV_FOLLOW_DISTANCE,
				menu.editor::setFollowDistance, defaultValue(GolemConfigEntry.OV_FOLLOW_DISTANCE, MGConfig.COMMON.startFollowRadius.get()));
		addRow(left, top, width, 1, MGLangData.CONFIG_STOP_DISTANCE,
				MGLangData.CONFIG_STOP_DISTANCE_TOOLTIP, GolemConfigEntry.OV_STOP_DISTANCE,
				menu.editor::setStopDistance, defaultValue(GolemConfigEntry.OV_STOP_DISTANCE, 3));
		addRow(left, top, width, 2, MGLangData.CONFIG_TELEPORT_DISTANCE,
				MGLangData.CONFIG_TELEPORT_DISTANCE_TOOLTIP, GolemConfigEntry.OV_TELEPORT_DISTANCE,
				menu.editor::setTeleportDistance, defaultValue(GolemConfigEntry.OV_TELEPORT_DISTANCE, MGConfig.COMMON.maxWanderRadius.get()));
		addRow(left, top, width, 3, MGLangData.CONFIG_WANDER_RADIUS,
				MGLangData.CONFIG_WANDER_RADIUS_TOOLTIP, GolemConfigEntry.OV_WANDER_RADIUS,
				menu.editor::setWanderRadius, defaultValue(GolemConfigEntry.OV_WANDER_RADIUS, MGConfig.COMMON.stopWanderRadius.get()));

		// 翻页按钮常显，不能翻时置灰（SpriteButton 用 ban 贴图）
		int bx = left + ConfigScreenLayout.PAGE_BTN_X;
		int by = top + ConfigScreenLayout.CONFIG_PAGE_BTN_Y;
		pagePrev = addRenderableWidget(Button.builder(Component.empty(), e -> turnPage(-1))
				.pos(bx, by).size(ConfigScreenLayout.PAGE_BTN_SIZE, ConfigScreenLayout.PAGE_BTN_SIZE)
				.build(b -> new SpriteButton(b, menu.sprite.get(), "page_prev_on", "page_prev_down", "page_prev_ban")));
		pageNext = addRenderableWidget(Button.builder(Component.empty(), e -> turnPage(1))
				.pos(bx + ConfigScreenLayout.PAGE_BTN_STEP, by).size(ConfigScreenLayout.PAGE_BTN_SIZE, ConfigScreenLayout.PAGE_BTN_SIZE)
				.build(b -> new SpriteButton(b, menu.sprite.get(), "page_next_on", "page_next_down", "page_next_ban")));
		pagePrev.active = page > 0;
		pageNext.active = page < pageCount - 1;
	}

	private void turnPage(int delta) {
		page = Mth.clamp(page + delta, 0, pageCount - 1);
		rebuildWidgets();
	}

	private void addRow(int left, int top, int width, int index, MGLangData label, MGLangData tooltip,
						int bit, DoubleConsumer setter, double defaultValue) {
		if (index / ConfigScreenLayout.PAGE_SIZE != page) return;
		int rowY = ConfigScreenLayout.FIRST_ROW + ConfigScreenLayout.ROW_STEP * (index % ConfigScreenLayout.PAGE_SIZE);
		EditBox box = new EditBox(this.font,
				left + ConfigScreenLayout.MARGIN + ConfigScreenLayout.LABEL_WIDTH, top + rowY,
				width - ConfigScreenLayout.MARGIN * 2 - ConfigScreenLayout.LABEL_WIDTH, ConfigScreenLayout.ROW_HEIGHT, Component.empty());
		box.setMaxLength(6);
		// 未改过 / 未配置的数值留空，留空时用半透明虚影显示默认数值（无卡 → 全局默认，有卡 → 配置卡里的值）
		boolean shown = !(menu.editor instanceof GolemOwnConfigEditor own) || own.isOverridden(bit);
		double raw = rawField(menu.editor.entry(), bit);
		if (shown && raw > 0) box.setValue(formatDistance(raw));
		box.setResponder(s -> {
			String t = s.trim();
			if (t.isEmpty()) {
				if (menu.editor instanceof GolemOwnConfigEditor own) own.setFollow(bit);
				else setter.accept(0);
				return;
			}
			try {
				double v = Double.parseDouble(t);
				if (v >= 1 && v <= 1000) setter.accept(v);
			} catch (NumberFormatException ignored) {
			}
		});
		addRenderableWidget(box);
		rows.add(new Row(left + ConfigScreenLayout.MARGIN, top + rowY,
				width - ConfigScreenLayout.MARGIN * 2, ConfigScreenLayout.ROW_HEIGHT, label.get(),
				List.of(tooltip.get(), MGLangData.CONFIG_DEFAULT_VALUE.get(formatDistance(defaultValue))), box,
				formatDistance(defaultValue)));
	}

	private double defaultValue(int bit, double global) {
		if (menu.editor instanceof GolemOwnConfigEditor own) {
			var card = own.golem().getCardConfigEntry(null);
			if (card != null) {
				double raw = rawField(card, bit);
				if (raw > 0) return raw;
			}
		}
		return global;
	}

	private static double rawField(GolemConfigEntry entry, int bit) {
		return switch (bit) {
			case GolemConfigEntry.OV_FOLLOW_DISTANCE -> entry.followDistance;
			case GolemConfigEntry.OV_STOP_DISTANCE -> entry.stopDistance;
			case GolemConfigEntry.OV_TELEPORT_DISTANCE -> entry.teleportDistance;
			case GolemConfigEntry.OV_WANDER_RADIUS -> entry.wanderRadius;
			default -> 0;
		};
	}

	@Override
	protected void renderBg(GuiGraphics g, float pTick, int mx, int my) {
		var sr = menu.sprite.get().getRenderer(this);
		sr.start(g);
		if (!menu.hideSlots) {   // 装备界面的傀儡自身配置页不显示那九个手部槽位
			int count = menu.container.getContainerSize();
			var c = menu.sprite.get().getComp("hand");
			for (int i = 0; i < count; i++) {
				int dx = (i % c.rx) * c.w, dy = (i / c.rx) * c.h;
				// 槽位底图也在代码里画（模板里 hand 的 sprite 改成 empty，不再预画）。
				// 底图比格子大 1 像素，左上各偏 -1 才对齐（同 GolemDisinegrateScreen 的 slot 画法）
				sr.draw(g, "hand", "slot", dx - 1, dy - 1);
				if (!menu.container.getItem(i).isEmpty()) continue;
				sr.draw(g, "hand", "altas_golem", dx, dy);
			}
		}
		for (var row : rows) {
			g.drawString(this.font, row.label().getString(), row.x() + 2, row.y() + (row.h() - 8) / 2, 0x404040, false);
		}
	}

	/** 空傀儡槽位提示与通用配置页一致。 */
	@Override
	protected void renderTooltip(GuiGraphics g, int mx, int my) {
		if (hoveredSlot != null && hoveredSlot.container == menu.container && hoveredSlot.getItem().isEmpty()) {
			g.renderTooltip(this.font, MGLangData.CONFIG_SET.get(), mx, my);
			return;
		}
		super.renderTooltip(g, mx, my);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float pt) {
		super.render(g, mx, my, pt);
		for (var row : rows) {
			if (row.box().getValue().isEmpty()) {
				// 自绘半透明虚影：EditBox 自带 hint 的灰色不透明，和真输入的数字分不清
				g.drawString(this.font, row.hint(), row.box().getX() + 4,
						row.box().getY() + (row.box().getHeight() - 8) / 2, 0x66FFFFFF, false);
			}
		}
		for (var row : rows) {
			if (mx >= row.x() && mx <= row.x() + row.w() && my >= row.y() && my <= row.y() + row.h()) {
				g.renderComponentTooltip(this.font, row.tooltip(), mx, my);
			}
		}
	}

	@Override
	protected void renderLabels(GuiGraphics g, int mx, int my) {
		super.renderLabels(g, mx, my);
		if (!(menu.editor instanceof GolemOwnConfigEditor own)) return;
		// 左上：当前状态（是否绑定了配置卡，以及卡名）
		g.drawString(this.font, CardLink.stateHead(own, PAGE_OVERRIDE_MASK), titleLabelX, titleLabelY + ConfigScreenLayout.STATE_HEAD_Y, 4210752, false);
		var card = own.golem().getCardConfigEntry(null);
		hoverCard = CardLink.draw(this.font, g, card, titleLabelX,
				titleLabelY + ConfigScreenLayout.STATE_HEAD_Y + ConfigScreenLayout.STATE_LINE_GAP,
				mx, my, leftPos, topPos);
		// 右上：重置（同攻击目标界面的重置）—— 重置为默认
		var reset = MGLangData.UI_TARGET_RESET.get().copy().withStyle(ChatFormatting.UNDERLINE);
		int w = this.font.width(reset);
		int rx = imageWidth - titleLabelX - w;
		int ry = titleLabelY + ConfigScreenLayout.STATE_HEAD_Y;
		hoverReset = isHovering(rx, ry, w, 8, mx, my);
		if (hoverReset) reset = reset.withStyle(ChatFormatting.ITALIC);
		g.drawString(this.font, reset, rx, ry, 4210752, false);
	}

	@Override
	public void onClose() {
		if (CardLink.close(!(menu.editor instanceof GolemOwnConfigEditor))) return;
		super.onClose();
	}

	@Override
	public boolean mouseClicked(double mx, double my, int btn) {
		if (menu.editor instanceof GolemOwnConfigEditor own
				&& CardLink.click(own.golem().getCardConfigEntry(null), own,
						OpenConfigMenuToServer.Type.PARAM, hoverCard, btn)) {
			return true;
		}
		if (hoverReset) {
			UiSound.click();
			if (menu.editor instanceof GolemOwnConfigEditor own) {
				// 只重置本页的四个数值：回到「跟随配置卡 / 全局默认」
				own.resetBits(PAGE_OVERRIDE_MASK);
				rebuildWidgets();
			}
			return true;
		}
		for (var row : rows) {
			EditBox box = row.box();
			if (box.isFocused() && !isOver(box, mx, my)) box.setFocused(false);
		}
		boolean ans = super.mouseClicked(mx, my, btn);
		// 点击后按钮会保持焦点（isHoveredOrFocused）→ 高亮不释放；输入框的焦点要保留
		if (getFocused() instanceof net.minecraft.client.gui.components.AbstractWidget w
				&& !(w instanceof EditBox)) setFocused(null);
		return ans;
	}

	@Override
	public boolean keyPressed(int key, int scan, int mods) {
		for (var row : rows) {
			EditBox box = row.box();
			if (!box.isFocused()) continue;
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
				box.setFocused(false);
				return true;
			}
			if (key == GLFW.GLFW_KEY_ESCAPE) {
				box.setFocused(false);
				return super.keyPressed(key, scan, mods);
			}
			if (box.keyPressed(key, scan, mods)) return true;
			if (key == GLFW.GLFW_KEY_TAB) box.setFocused(false);
			return true;
		}
		return super.keyPressed(key, scan, mods);
	}

	private static boolean isOver(EditBox box, double mx, double my) {
		return mx >= box.getX() && mx <= box.getX() + box.getWidth()
				&& my >= box.getY() && my <= box.getY() + box.getHeight();
	}

	private static String formatDistance(double d) {
		if (d == Math.rint(d)) return Long.toString((long) d);
		return String.format(Locale.ROOT, "%.1f", d);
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
