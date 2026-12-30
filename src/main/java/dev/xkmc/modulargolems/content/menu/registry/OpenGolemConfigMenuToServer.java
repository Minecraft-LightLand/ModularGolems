package dev.xkmc.modulargolems.content.menu.registry;

import dev.xkmc.l2serial.network.SerialPacketBase;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

import java.util.UUID;

/** 从装备界面点开「傀儡自身配置」的五个标签页。 */
@SerialClass
public class OpenGolemConfigMenuToServer extends SerialPacketBase {

	@SerialClass.SerialField
	public int entity;
	@SerialClass.SerialField
	public OpenConfigMenuToServer.Type type;

	@Deprecated
	public OpenGolemConfigMenuToServer() {

	}

	public OpenGolemConfigMenuToServer(int entity, OpenConfigMenuToServer.Type type) {
		this.entity = entity;
		this.type = type;
	}

	@Override
	public void handle(NetworkEvent.Context context) {
		var player = context.getSender();
		if (player == null) return;
		if (!(player.serverLevel().getEntity(entity) instanceof AbstractGolemEntity<?, ?> golem)) return;
		UUID ownId = golem.getOwnConfigId();
		if (ownId == null) ownId = golem.getUUID();
		var entry = golem.getOwnConfig();
		boolean own = entry != null;
		if (entry != null) {
			entry.sync.heartBeat(player.serverLevel(), player.getUUID());
			entry.sendToPlayer(player, true);
		}
		var pvd = new GolemConfigMenuPvd(entity, type, ownId, own, null, golem.getDisplayName());
		NetworkHooks.openScreen(player, pvd, pvd::writeBuffer);
	}

}
