package dev.xkmc.modulargolems.content.menu.equipment;

import dev.xkmc.l2screentracker.screen.source.PlayerSlot;
import dev.xkmc.l2serial.network.SimplePacketBase;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

import java.util.function.Supplier;

public class OpenItemEquipmentMenuToServer extends SimplePacketBase {

	private PlayerSlot<?> slot;

	public OpenItemEquipmentMenuToServer() {
	}

	private OpenItemEquipmentMenuToServer(PlayerSlot<?> slot) {
		this.slot = slot;
	}

	public static OpenItemEquipmentMenuToServer of(PlayerSlot<?> slot) {
		return new OpenItemEquipmentMenuToServer(slot);
	}

	public static OpenItemEquipmentMenuToServer fromNetwork(FriendlyByteBuf buf) {
		return new OpenItemEquipmentMenuToServer(PlayerSlot.read(buf));
	}

	@Override
	public void write(FriendlyByteBuf buf) {
		slot.write(buf);
	}

	@Override
	public void handle(Supplier<NetworkEvent.Context> context) {
		var player = context.get().getSender();
		if (player == null) return;
		ItemStack found = slot.getItem(player);
		if (!(found.getItem() instanceof GolemHolder<?, ?>)) return;
		GolemHolder.migrateOwnConfig(found, player.level());
		GolemHolder.syncOwnConfigTo(found, player);
		ItemEquipmentsMenuProvider pvd = new ItemEquipmentsMenuProvider(found, slot);
		NetworkHooks.openScreen(player, pvd, pvd::writeBuffer);
	}

}
