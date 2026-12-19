package dev.xkmc.modulargolems.content.client.tracker;

import com.mojang.datafixers.util.Pair;
import dev.xkmc.l2tabs.tabs.contents.BaseTextScreen;
import dev.xkmc.l2tabs.tabs.core.ITabScreen;
import dev.xkmc.l2tabs.tabs.core.TabManager;
import dev.xkmc.l2tabs.tabs.inventory.InvTabData;
import dev.xkmc.modulargolems.content.capability.GolemConfigStorage;
import dev.xkmc.modulargolems.content.capability.GolemTracker;
import dev.xkmc.modulargolems.content.capability.TrackerDeleteToServer;
import dev.xkmc.modulargolems.content.capability.TrackerHeartBeatToServer;
import dev.xkmc.modulargolems.content.capability.TrackerRecallToServer;
import dev.xkmc.modulargolems.content.menu.registry.GolemTabRegistry;
import dev.xkmc.modulargolems.content.menu.registry.OpenEquipmentMenuToServer;
import dev.xkmc.modulargolems.editor.base.EditorSaveState;
import dev.xkmc.modulargolems.editor.base.EditorText;
import dev.xkmc.modulargolems.editor.material.MaterialHomeScreen;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import dev.xkmc.modulargolems.init.data.MGLangData;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

public abstract class GolemInfoScreen extends BaseTextScreen implements ITabScreen {

	private static int linePerPage() {
		return 14;
	}

	private int page = 0, size = 0;
	private Button left, right;
	private boolean leftAdded, rightAdded;
	/** 从该界面打开装备界面后，退出装备界面时返回此界面。 */
	public static GolemInfoScreen returnScreen;

	private UUID delId = null;
	private UUID openId = null;
	/** 进入界面时按优先级排好的 UUID 顺序；只固定顺序，数据本身仍每帧实时读取。 */
	private List<UUID> sortedOrder;

	/** 命令手杖或任意万能手杖在快捷栏即可打开装备界面。 */
	private boolean equipWandInHotbar(Player player) {
		for (int i = 0; i < 9; i++) {
			var stack = player.getInventory().getItem(i);
			if (stack.is(MGTagGen.GOLEM_OMNI_WAND) || stack.is(GolemItems.COMMAND_WAND.get())) return true;
		}
		return false;
	}

	private boolean wandInHotbar(Player player) {
		for (int i = 0; i < 9; i++) {
			var stack = player.getInventory().getItem(i);
			if (stack.is(MGTagGen.GOLEM_OMNI_WAND) || stack.is(GolemItems.RETRIEVAL_WAND.get())) return true;
		}
		return false;
	}

	private boolean aliveTracked(UUID id) {
		return getData().stream()
				.filter(p -> p.getFirst().equals(id))
				.map(Pair::getSecond)
				.anyMatch(e -> e.status == GolemTracker.Status.ALIVE);
	}

	protected GolemInfoScreen(Component title) {
		super(title, ResourceLocation.parse("l2tabs:textures/gui/empty.png"));
	}

	public List<Pair<UUID, GolemTracker.TrackedData>> getData(Predicate<GolemTracker.TrackedData> status) {
		var player = Minecraft.getInstance().player;
		if (player == null) return List.of();
		var tracker = GolemConfigStorage.get(player.level()).getTracker(player.getUUID());
		List<Pair<UUID, GolemTracker.TrackedData>> ans = new ArrayList<>();
		for (var e : tracker.data.entrySet()) {
			if (status.test(e.getValue())) {
				ans.add(Pair.of(e.getKey(), e.getValue()));
			}
		}
		ans.sort(Comparator.comparingLong(e -> -e.getSecond().timestamp));
		return ans;
	}

	public abstract List<Pair<UUID, GolemTracker.TrackedData>> getData();

	/**
	 * 进入界面时对列表排序（只排一次，缓存在 {@link #sortedData}）。
	 * <p>
	 * 默认保持 {@link #getData()} 的顺序；子类可覆写成按距离等排序。
	 */
	protected List<Pair<UUID, GolemTracker.TrackedData>> orderData(List<Pair<UUID, GolemTracker.TrackedData>> list, Player player) {
		return list;
	}

	@Override
	public void init() {
		super.init();
		this.sortedOrder = null;
		int x = (this.width + this.imageWidth) / 2 - 16;
		int y = (this.height - this.imageHeight) / 2 + 4;
		int w = 10;
		int h = 11;
		left = Button.builder(Component.literal("<"),
				(e) -> this.click(-1)).pos(x - w - 1, y).size(w, h).build();
		right = Button.builder(Component.literal(">"),
				(e) -> this.click(1)).pos(x, y).size(w, h).build();

		new TabManager<>(this, new InvTabData()).init(this::addRenderableWidget, GolemTabRegistry.TRACKER.get());
		if (EditorSaveState.canEdit()) {
			addRenderableWidget(Button.builder(EditorText.OPEN.get(), b ->
							Minecraft.getInstance().setScreen(new MaterialHomeScreen(this)))
					.bounds(width - 112, height - 30, 102, 20).build());
		}
	}

	private void click(int offset) {
		page = page + offset;
		if (page < 0) page = 0;
		if (page >= (size - 1) / linePerPage() + 1) {
			page--;
		}
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float ptick) {
		var player = Minecraft.getInstance().player;
		if (player == null) return;
		long time = player.level().getGameTime();
		// 只在进入界面后第一次 render 时定下排序顺序，之后顺序不变；
		// 但列表内容（hp、位置、时间戳、状态）仍每帧实时读取，不冻结。
		var live = getData();
		if (sortedOrder == null) {
			sortedOrder = new ArrayList<>();
			for (var e : orderData(new ArrayList<>(live), player)) sortedOrder.add(e.getFirst());
		}
		List<Pair<UUID, GolemTracker.TrackedData>> data;
		if (sortedOrder.isEmpty()) {
			data = live;
		} else {
			var byId = new HashMap<UUID, Pair<UUID, GolemTracker.TrackedData>>();
			for (var e : live) byId.put(e.getFirst(), e);
			data = new ArrayList<>(live.size());
			for (var id : sortedOrder) {
				var e = byId.remove(id);
				if (e != null) data.add(e);
			}
			data.addAll(byId.values()); // 进入后才出现的傀儡追加到末尾
		}
		size = data.size();
		updateButtons();
		super.render(g, mx, my, ptick);
		int start = page * linePerPage();
		int max = Math.min((page + 1) * linePerPage(), size);
		int x = this.leftPos + 8;
		int y = this.topPos + 6;
		g.drawString(this.font, title, x, y, 0, false);
		y += 15;
		GolemTracker.TrackedData focus = null;
		UUID focusId = null;
		int delLine = -1;
		delId = null;
		openId = null;
		// 图标的 advance 是 8px（bitmap 字体按单元格走），实际墨迹只有 5px。
		// 原来的命中区写死 12px，右侧多出 7px 空白，鼠标扫过旁边就误触。
		int iconW = Math.max(font.width("⏏"), font.width("×"));
		for (int i = 0; i < max - start; i++) {
			var ent = data.get(start + i);
			Component comp = TrackerInfo.getDesc(ent.getSecond());
			g.drawString(this.font, comp, x, y, 0, false);
			int w = Math.min(font.width(comp), imageWidth - 30);
			if (my > y && my < y + 10) {
				if (mx > x && mx < x + w) {
					focus = ent.getSecond();
					focusId = ent.getFirst();
				} else if (mx > x + imageWidth - 20 && mx < x + imageWidth - 20 + iconW) {
					delLine = start + i;
					delId = ent.getFirst();
				}
			}
			// 可回收时显示 ⏏（U+23CF，媒体「弹出」符，原版字库里有），
			// 否则显示 ×。判据与点击回收完全一致，避免「看着能收却收不了」。
			boolean canRecall = wandInHotbar(player) && aliveTracked(ent.getFirst());
			var del = Component.literal(canRecall ? "⏏" : "×").withStyle(delLine == start + i ? ChatFormatting.RED : ChatFormatting.BLACK);
			g.drawString(this.font, del, x + imageWidth - 20, y, 0, false);
			y += 10;
		}
		if (focus != null) {
			var detail = new ArrayList<>(TrackerInfo.getDetail(focus, focusId, player, time));
			if (focusId != null && equipWandInHotbar(player) && aliveTracked(focusId)) {
				detail.add(MGLangData.OPEN_EQUIPMENT.get());
				openId = focusId;
			}
			g.renderComponentTooltip(this.font, detail, mx, my);
		}
		if (delLine >= 0 && wandInHotbar(player) && aliveTracked(delId)) {
			g.renderTooltip(this.font, MGLangData.RECALL.get(), mx, my);
		}
	}

	@Override
	public void tick() {
		var player = Minecraft.getInstance().player;
		if (player == null) return;
		if (player.level().getGameTime() % 10 == 0) {
			ModularGolems.HANDLER.toServer(new TrackerHeartBeatToServer(player.getUUID()));
		}
	}

	@Override
	public boolean mouseClicked(double x, double y, int btn) {
		if (super.mouseClicked(x, y, btn)) return true;
		var player = Minecraft.getInstance().player;
		if (player == null) return false;
		if (delId != null && btn == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			if (wandInHotbar(player) && aliveTracked(delId))
				ModularGolems.HANDLER.toServer(new TrackerRecallToServer(player.getUUID(), delId));
			else
				ModularGolems.HANDLER.toServer(new TrackerDeleteToServer(player.getUUID(), delId));
			return true;
		}
		if (openId != null && btn == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			returnScreen = this;
			ModularGolems.HANDLER.toServer(new OpenEquipmentMenuToServer(openId, OpenEquipmentMenuToServer.Type.EQUIPMENT));
			return true;
		}
		return false;
	}

	private void updateButtons() {
		int pageNum = (size - 1) / linePerPage() + 1;
		if (page > 0 && !leftAdded) {
			leftAdded = true;
			addRenderableWidget(left);
		}
		if (page <= 0 && leftAdded) {
			leftAdded = false;
			removeWidget(left);
		}
		if (page < pageNum - 1 && !rightAdded) {
			rightAdded = true;
			addRenderableWidget(right);
		}
		if (page >= pageNum - 1 && rightAdded) {
			rightAdded = false;
			removeWidget(right);
		}
	}


	@Override
	public int getGuiLeft() {
		return leftPos;
	}

	@Override
	public int getGuiTop() {
		return topPos;
	}

	@Override
	public int screenWidth() {
		return width;
	}

	@Override
	public int screenHeight() {
		return height;
	}

	@Override
	public int getXSize() {
		return imageWidth;
	}

	@Override
	public int getYSize() {
		return imageHeight;
	}

}
