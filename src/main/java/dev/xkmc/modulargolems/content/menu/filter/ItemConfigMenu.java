package dev.xkmc.modulargolems.content.menu.filter;

import dev.xkmc.l2library.base.menu.base.SpriteManager;
import dev.xkmc.l2library.util.Proxy;
import dev.xkmc.modulargolems.content.capability.GolemConfigEditor;
import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import dev.xkmc.modulargolems.content.capability.PickupFilterEditor;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.menu.ghost.GhostItemMenu;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

public class ItemConfigMenu extends GhostItemMenu {

	public static final SpriteManager MANAGER = new SpriteManager(ModularGolems.MODID, "config_pickup");

	public static ItemConfigMenu fromNetwork(MenuType<ItemConfigMenu> type, int wid, Inventory plInv, FriendlyByteBuf buf) {
		var id = buf.readUUID();
		int color = buf.readInt();
		// container 必须传 editor 本身：SimpleContainer 的 getItem 永远是空，幽灵格子画不出过滤项
		var filter = GolemConfigEditor.readable(id, color).getFilter();
		return new ItemConfigMenu(type, wid, plInv, filter, filter, false);
	}

	public static ItemConfigMenu fromNetworkGolem(MenuType<ItemConfigMenu> type, int wid, Inventory plInv, FriendlyByteBuf buf) {
		var editor = GolemOwnConfigEditor.readFromNetwork(buf);
		return editor == null ? null : createGolem(type, wid, plInv, editor);
	}

	public static ItemConfigMenu createGolem(MenuType<ItemConfigMenu> type, int wid, Inventory plInv, GolemConfigEditor editor) {
		// container 必须传 editor 本身：空 SimpleContainer 的 getItem 永远是空，幽灵格子里的过滤项就画不出来
		var filter = editor.getFilter();
		var ans = new ItemConfigMenu(type, wid, plInv, filter, filter, true);
		ans.bindSource(editor);
		return ans;
	}

	protected final PickupFilterEditor editor;

	/** 当前页（0 起）。和 {@link PickupFilterEditor#page} 必须一致（screen 改页码时两处一起改）。 */
	public int page;

	protected ItemConfigMenu(MenuType<?> type, int wid, Inventory plInv, Container container, PickupFilterEditor editor, boolean hideSlots) {
		super(type, wid, plInv, MANAGER, container, editor.editor(), hideSlots);
		this.editor = editor;
		addSlot("grid", e -> true);
		setPage(0);
	}

	/** 每页的槽位数：取布局里 grid 的格子数（改布局后自动跟着变，别写死）。 */
	public int perPage() {
		var rect = sprite.getComp("grid");
		return rect.rx * rect.ry;
	}

	/** 页数随内容增长：最后一页填满就自动多一页。 */
	public int pageCount() {
		return editor.pageCount();
	}

	public void setPage(int page) {
		this.page = page;
		editor.page = page;
		editor.perPage = perPage();
	}

	protected PickupFilterEditor getContainer(int slot) {
		return editor;
	}

	protected PickupFilterEditor getConfig() {
		return editor;
	}

}
