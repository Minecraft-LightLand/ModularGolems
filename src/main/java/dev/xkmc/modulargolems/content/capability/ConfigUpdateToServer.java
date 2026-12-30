package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.l2serial.network.SimplePacketBase;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** 配置卡配置修改：客户端 → 服务端，按 NBT 分块传输。 */
public class ConfigUpdateToServer extends SimplePacketBase {

	private final UUID id;
	private final int color;
	private final int index;
	private final int total;
	private final byte[] data;

	private ConfigUpdateToServer(UUID id, int color, int index, int total, byte[] data) {
		this.id = id;
		this.color = color;
		this.index = index;
		this.total = total;
		this.data = data;
	}

	public static void send(GolemConfigEntry entry) {
		byte[] bytes = GolemConfigNetwork.encode(entry);
		int total = GolemConfigNetwork.chunkCount(bytes);
		for (int i = 0; i < total; i++) {
			ModularGolems.HANDLER.toServer(new ConfigUpdateToServer(entry.getID(), entry.getColor(), i, total,
					GolemConfigNetwork.chunk(bytes, i)));
		}
	}

	public static ConfigUpdateToServer fromNetwork(FriendlyByteBuf buf) {
		UUID id = buf.readUUID();
		int color = buf.readInt();
		int index = buf.readVarInt();
		int total = buf.readVarInt();
		byte[] data = buf.readByteArray(GolemConfigNetwork.CHUNK_SIZE);
		return new ConfigUpdateToServer(id, color, index, total, data);
	}

	@Override
	public void write(FriendlyByteBuf buf) {
		buf.writeUUID(id);
		buf.writeInt(color);
		buf.writeVarInt(index);
		buf.writeVarInt(total);
		buf.writeByteArray(data);
	}

	@Override
	public void handle(Supplier<NetworkEvent.Context> context) {
		var sender = context.get().getSender();
		if (sender == null) return;
		GolemConfigEntry entry = GolemConfigNetwork.acceptServer(sender.getUUID(),
				"card:" + id + ":" + color, index, total, data);
		if (entry == null) return;
		entry.init(id, color);
		var storage = GolemConfigStorage.get(sender.serverLevel());
		var stored = storage.getOrCreateStorage(id, color, entry.getDisplayName());
		GolemOwnConfigEditor.copyInto(entry, stored);
		stored.init(id, color);
		stored.sync(sender.serverLevel());
	}

}
