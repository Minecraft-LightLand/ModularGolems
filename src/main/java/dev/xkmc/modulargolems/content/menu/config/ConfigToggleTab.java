package dev.xkmc.modulargolems.content.menu.config;

import dev.xkmc.l2menustacker.init.MouseCache;
import dev.xkmc.l2tabs.tabs.core.TabBase;
import dev.xkmc.l2tabs.tabs.core.TabManager;
import dev.xkmc.l2tabs.tabs.core.TabToken;
import dev.xkmc.modulargolems.content.menu.registry.ConfigGroup;
import dev.xkmc.modulargolems.content.menu.registry.OpenConfigMenuToServer;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class ConfigToggleTab extends TabBase<ConfigGroup, ConfigToggleTab> {

	public ConfigToggleTab(int index, TabToken<ConfigGroup, ConfigToggleTab> token, TabManager<ConfigGroup> manager, Component title) {
		super(index, token, manager, title);
	}

	/** 图标用当前配置卡颜色的配置卡物品。 */
	@Override
	protected void renderIcon(GuiGraphics g) {
		int color = Math.floorMod(manager.token.editor.entry().getColor(), GolemItems.CARD.length);
		token.getType().drawIcon(g, getX(), getY(), new ItemStack(GolemItems.CARD[color].get()));
	}

	@Override
	public void onTabClicked() {
		MouseCache.cacheMousePos();
		var entry = manager.token.editor.entry();
		ModularGolems.HANDLER.toServer(new OpenConfigMenuToServer(entry.getID(), entry.getColor(), OpenConfigMenuToServer.Type.TOGGLE));
	}

}
