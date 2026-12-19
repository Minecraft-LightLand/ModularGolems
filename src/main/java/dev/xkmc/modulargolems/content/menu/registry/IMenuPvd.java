package dev.xkmc.modulargolems.content.menu.registry;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;

public interface IMenuPvd extends MenuProvider {

	void writeBuffer(RegistryFriendlyByteBuf buf);

	/** 打开这个菜单。1.21 的 MenuProvider 不再有 openMenu 便捷方法。 */
	default void open(Player player) {
		if (player instanceof ServerPlayer sp) {
			sp.openMenu(this, this::writeBuffer);
		}
	}

}
