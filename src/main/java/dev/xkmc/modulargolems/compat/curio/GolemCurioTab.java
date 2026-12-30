package dev.xkmc.modulargolems.compat.curio;

import dev.xkmc.modulargolems.compat.curio.OpenItemCurioMenuToServer;
import dev.xkmc.modulargolems.content.menu.registry.EquipmentGroup;
import dev.xkmc.modulargolems.content.menu.registry.OpenEquipmentMenuToServer;
import dev.xkmc.modulargolems.content.menu.tabs.GolemTabBase;
import dev.xkmc.modulargolems.content.menu.tabs.GolemTabManager;
import dev.xkmc.modulargolems.content.menu.tabs.GolemTabToken;
import dev.xkmc.modulargolems.content.menu.tabs.GolemTabType;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.Curios;

public class GolemCurioTab extends GolemTabBase<EquipmentGroup, GolemCurioTab> {

	public GolemCurioTab(int index, GolemTabToken<EquipmentGroup, GolemCurioTab> token, GolemTabManager<EquipmentGroup> manager, ItemStack stack, Component title) {
		super(index, token, manager, stack, title);
	}

	@Override
	public void onTabClicked() {
		if (manager.token.isItemMode()) {
			// 物品界面：世界里没有实体，走物品版饰品界面（改动实时写回物品）
			ModularGolems.HANDLER.toServer(OpenItemCurioMenuToServer.of(manager.token.sourceSlot));
			return;
		}
		ModularGolems.HANDLER.toServer(new OpenEquipmentMenuToServer(manager.token.golem.getUUID(), OpenEquipmentMenuToServer.Type.CURIOS));
	}

	@Override
	protected void renderIcon(GuiGraphics g) {
		// 顶部（ABOVE）标签的图标偏移和右侧不一样：14x14 的图标在 24x28 的格子居中 → +5, +7
		boolean above = manager.type == GolemTabType.ABOVE;
		g.blit(new ResourceLocation(Curios.MODID, "textures/gui/inventory.png"),
				getX() + (above ? 5 : 7), getY() + (above ? 7 : 5), 50, 14, 14, 14);
	}

}
