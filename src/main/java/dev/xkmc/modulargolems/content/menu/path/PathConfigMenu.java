package dev.xkmc.modulargolems.content.menu.path;

import dev.xkmc.l2library.base.menu.base.SpriteManager;
import dev.xkmc.l2library.util.Proxy;
import dev.xkmc.modulargolems.content.capability.GolemConfigEditor;
import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import dev.xkmc.modulargolems.content.capability.PathEditor;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.menu.ghost.GhostItemMenu;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

public class PathConfigMenu extends GhostItemMenu {

	public static final SpriteManager MANAGER = new SpriteManager(ModularGolems.MODID, "config_path");

	public static PathConfigMenu fromNetwork(MenuType<PathConfigMenu> type, int wid, Inventory plInv, FriendlyByteBuf buf) {
		var id = buf.readUUID();
		int color = buf.readInt();
		// container 必须传 editor 本身：SimpleContainer 的 getItem 永远是空，幽灵格子画不出过滤项
		var filter = GolemConfigEditor.readable(id, color).getPath();
		return new PathConfigMenu(type, wid, plInv, filter, filter, false);
	}

	public static PathConfigMenu fromNetworkGolem(MenuType<PathConfigMenu> type, int wid, Inventory plInv, FriendlyByteBuf buf) {
		var editor = GolemOwnConfigEditor.readFromNetwork(buf);
		return editor == null ? null : createGolem(type, wid, plInv, editor);
	}

	public static PathConfigMenu createGolem(MenuType<PathConfigMenu> type, int wid, Inventory plInv, GolemConfigEditor editor) {
		var filter = editor.getPath();
		var ans = new PathConfigMenu(type, wid, plInv, filter, filter, true);
		ans.bindSource(editor);
		return ans;
	}

	protected final PathEditor editor;

	protected PathConfigMenu(MenuType<?> type, int wid, Inventory plInv, Container container, PathEditor editor, boolean hideSlots) {
		super(type, wid, plInv, MANAGER, container, editor.editor(), hideSlots);
		this.editor = editor;
		addSlot("grid", e -> true);
	}

	protected PathEditor getContainer(int slot) {
		return editor;
	}

	protected PathEditor getConfig() {
		return editor;
	}

}
