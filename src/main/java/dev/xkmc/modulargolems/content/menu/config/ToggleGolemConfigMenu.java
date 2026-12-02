package dev.xkmc.modulargolems.content.menu.config;

import dev.xkmc.l2core.base.menu.base.BaseContainerMenu;
import dev.xkmc.l2core.base.menu.base.SpriteManager;
import dev.xkmc.modulargolems.content.capability.GolemConfigEditor;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

public class ToggleGolemConfigMenu extends BaseContainerMenu<ToggleGolemConfigMenu> {

	protected static final SpriteManager MANAGER = new SpriteManager(ModularGolems.MODID, "config_toggle");

	public static ToggleGolemConfigMenu fromNetwork(MenuType<ToggleGolemConfigMenu> type, int wid, Inventory inv, RegistryFriendlyByteBuf buf) {
		var id = buf.readUUID();
		int color = buf.readInt();
		return new ToggleGolemConfigMenu(type, wid, inv, GolemConfigEditor.readable(id, color));
	}

	final GolemConfigEditor editor;

	protected ToggleGolemConfigMenu(MenuType<?> type, int wid, Inventory plInv, GolemConfigEditor editor) {
		super(type, wid, plInv, MANAGER, menu -> new BaseContainer<>(9, menu), true);
		this.editor = editor;
		this.addSlot("hand", (i, e) -> e.getItem() instanceof GolemHolder<?, ?>);
	}

	@Override
	protected void securedServerSlotChange(Container cont) {
		// 多格槽位：每个放进来的傀儡都要绑定到这张配置卡
		for (int i = 0; i < cont.getContainerSize(); i++) {
			if (!cont.getItem(i).isEmpty())
				GolemHolder.setGolemConfig(cont.getItem(i), editor.entry().getID(), editor.entry().getColor());
		}
	}

}
