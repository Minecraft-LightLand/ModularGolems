package dev.xkmc.modulargolems.content.menu.equipment;

import dev.xkmc.l2screentracker.screen.source.PlayerSlot;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.content.menu.registry.IMenuPvd;
import dev.xkmc.modulargolems.init.registrate.GolemMiscs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public record ItemEquipmentsMenuProvider(ItemStack stack, PlayerSlot<?> slot) implements IMenuPvd {

	@Override
	public void writeBuffer(FriendlyByteBuf buf) {
		// 只发槽位：客户端直接从自己背包里取物品，避免大 NBT 走网络包导致界面打不开。
		slot.write(buf);
	}

	@Override
	public Component getDisplayName() {
		return stack.getHoverName();
	}

	@Override
	public AbstractContainerMenu createMenu(int wid, Inventory inv, Player player) {
		ItemStack found = slot.getItem(player);
		if (!(found.getItem() instanceof GolemHolder<?, ?>)) return null;
		return EquipmentsMenu.createItemMenu(GolemMiscs.ITEM_EQUIPMENTS.get(), wid, inv, found, slot);
	}

}
