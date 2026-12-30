package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.l2serial.network.SimplePacketBase;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** 客户端在装备界面的配置页改动后，把傀儡自身配置送回服务端。 */
public class GolemOwnConfigUpdateToServer extends SimplePacketBase {

	private final int entity;
	private final int index;
	private final int total;
	private final byte[] data;

	private GolemOwnConfigUpdateToServer(int entity, int index, int total, byte[] data) {
		this.entity = entity;
		this.index = index;
		this.total = total;
		this.data = data;
	}

	public static void send(int entity, GolemConfigEntry entry) {
		byte[] bytes = GolemConfigNetwork.encode(entry);
		int total = GolemConfigNetwork.chunkCount(bytes);
		for (int i = 0; i < total; i++) {
			ModularGolems.HANDLER.toServer(new GolemOwnConfigUpdateToServer(entity, i, total,
					GolemConfigNetwork.chunk(bytes, i)));
		}
	}

	public static GolemOwnConfigUpdateToServer fromNetwork(FriendlyByteBuf buf) {
		int entity = buf.readInt();
		int index = buf.readVarInt();
		int total = buf.readVarInt();
		byte[] data = buf.readByteArray(GolemConfigNetwork.CHUNK_SIZE);
		return new GolemOwnConfigUpdateToServer(entity, index, total, data);
	}

	@Override
	public void write(FriendlyByteBuf buf) {
		buf.writeInt(entity);
		buf.writeVarInt(index);
		buf.writeVarInt(total);
		buf.writeByteArray(data);
	}

	@Override
	public void handle(Supplier<NetworkEvent.Context> context) {
		var sender = context.get().getSender();
		if (sender == null) return;
		GolemConfigEntry entry = GolemConfigNetwork.acceptServer(sender.getUUID(),
				"own_entity:" + entity, index, total, data);
		if (entry == null) return;
		if (!(sender.serverLevel().getEntity(entity) instanceof AbstractGolemEntity<?, ?> golem)) return;
		golem.setOwnConfig(entry);
		var stored = golem.getOwnConfig();
		if (stored != null) {
			stored.sync.heartBeat(sender.serverLevel(), sender.getUUID());
			stored.syncOwn(sender.serverLevel());
		}
	}

}
