package dev.xkmc.modulargolems.content.menu.registry;

import dev.xkmc.l2serial.network.SerialPacketBase;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.l2screentracker.screen.source.PlayerSlot;
import dev.xkmc.modulargolems.content.capability.GolemConfigStorage;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

import java.util.UUID;

/** 物品形态（背包物品）装备界面的傀儡自身配置标签页。 */
@SerialClass
public class OpenItemGolemConfigMenuToServer extends SerialPacketBase {

	@SerialClass.SerialField
	public PlayerSlot<?> slot;
	@SerialClass.SerialField
	public OpenConfigMenuToServer.Type type;

	@Deprecated
	public OpenItemGolemConfigMenuToServer() {

	}

	public OpenItemGolemConfigMenuToServer(PlayerSlot<?> slot, OpenConfigMenuToServer.Type type) {
		this.slot = slot;
		this.type = type;
	}

	@Override
	public void handle(NetworkEvent.Context context) {
		var player = context.getSender();
		if (player == null) return;
		var stack = slot.getItem(player);
		if (!(stack.getItem() instanceof GolemHolder<?, ?> holder)) return;
		GolemHolder.migrateOwnConfig(stack, player.level());
		var dummy = holder.createDummy(stack, player.level());
		if (dummy == null) return;
		UUID ownId = GolemHolder.getOwnConfigId(stack);
		if (ownId == null) ownId = dummy.getOwnConfigId();
		if (ownId == null) ownId = UUID.randomUUID();
		if (GolemHolder.getOwnConfigId(stack) == null) GolemHolder.setOwnConfigId(stack, ownId);
		var entry = GolemConfigStorage.get(player.level()).getOwnConfig(ownId);
		boolean own = entry != null;
		if (entry != null) {
			entry.sync.heartBeat(player.serverLevel(), player.getUUID());
			entry.sendToPlayer(player, true);
		}
		var pvd = new GolemConfigMenuPvd(-1, type, ownId, own, slot, dummy.getDisplayName());
		NetworkHooks.openScreen(player, pvd, pvd::writeBuffer);
	}

}
