package dev.xkmc.modulargolems.content.menu.target;

import dev.xkmc.l2library.base.menu.base.SpriteManager;
import dev.xkmc.l2library.util.Proxy;
import dev.xkmc.modulargolems.content.capability.GolemConfigEditor;
import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import dev.xkmc.modulargolems.content.capability.TargetFilterEditor;
import dev.xkmc.modulargolems.content.capability.TargetFilterLine;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.item.card.TargetFilterCard;
import dev.xkmc.modulargolems.content.menu.ghost.GhostItemMenu;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

public class TargetConfigMenu extends GhostItemMenu {

	public static final SpriteManager MANAGER = new SpriteManager(ModularGolems.MODID, "config_target");

	public static TargetConfigMenu fromNetwork(MenuType<TargetConfigMenu> type, int wid, Inventory plInv, FriendlyByteBuf buf) {
		var id = buf.readUUID();
		int color = buf.readInt();
		// container 必须传 editor 本身：SimpleContainer 的 getItem 永远是空，幽灵格子画不出过滤项
		var filter = GolemConfigEditor.readable(id, color).target();
		return new TargetConfigMenu(type, wid, plInv, filter, filter, false);
	}

	public static TargetConfigMenu fromNetworkGolem(MenuType<TargetConfigMenu> type, int wid, Inventory plInv, FriendlyByteBuf buf) {
		var editor = GolemOwnConfigEditor.readFromNetwork(buf);
		return editor == null ? null : createGolem(type, wid, plInv, editor);
	}

	public static TargetConfigMenu createGolem(MenuType<TargetConfigMenu> type, int wid, Inventory plInv, GolemConfigEditor editor) {
		var filter = editor.target();
		var ans = new TargetConfigMenu(type, wid, plInv, filter, filter, true);
		ans.bindSource(editor);
		return ans;
	}

	protected final TargetFilterEditor editor;

	/** 当前页（0 起）。和 {@link TargetFilterEditor#page} 必须一致（screen 改页码时两处一起改）。 */
	public int page;

	protected TargetConfigMenu(MenuType<?> type, int wid, Inventory plInv, Container container, TargetFilterEditor editor, boolean hideSlots) {
		super(type, wid, plInv, MANAGER, container, editor.editor(), hideSlots);
		this.editor = editor;
		addSlot("hostile", e -> e.getItem() instanceof TargetFilterCard);
		addSlot("friendly", e -> e.getItem() instanceof TargetFilterCard);
		setPage(0);
	}

	/** 每页的槽位数：取布局里 hostile 的格子数（改布局后自动跟着变，别写死）。 */
	public int perPage() {
		var rect = sprite.getComp("hostile");
		return rect.rx * rect.ry;
	}

	public int pageCount() {
		return editor.pageCount();
	}

	public void setPage(int page) {
		this.page = page;
		editor.page = page;
		editor.perPage = perPage();
	}

	/**
	 * 槽位下标是界面上的（0..perPage-1 = hostile，perPage..2*perPage-1 = friendly）；
	 * 换算成数据下标要加上 page * perPage。
	 */
	protected TargetFilterLine getContainer(int slot) {
		int per = perPage();
		boolean hostile = slot < per;
		int offset = page * per - (hostile ? 0 : per);
		return new TargetFilterLine(editor.editor(), hostile, offset);
	}

	protected TargetFilterEditor getConfig() {
		return editor;
	}

}
