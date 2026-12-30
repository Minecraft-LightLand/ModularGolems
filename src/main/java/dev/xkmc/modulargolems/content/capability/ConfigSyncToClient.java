package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.l2serial.network.SimplePacketBase;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** 配置条目分块同步：条目本身可能是几十 KB 甚至更大，不能整份塞进单个网络包。 */
public class ConfigSyncToClient extends SimplePacketBase {

	private final UUID id;
	private final int color;
	private final boolean own;
	private final int index;
	private final int total;
	private final byte[] data;

	public ConfigSyncToClient(UUID id, int color, boolean own, int index, int total, byte[] data) {
		this.id = id;
		this.color = color;
		this.own = own;
		this.index = index;
		this.total = total;
		this.data = data;
	}

	public static ConfigSyncToClient fromNetwork(FriendlyByteBuf buf) {
		UUID id = buf.readUUID();
		int color = buf.readInt();
		boolean own = buf.readBoolean();
		int index = buf.readVarInt();
		int total = buf.readVarInt();
		byte[] data = buf.readByteArray(GolemConfigNetwork.CHUNK_SIZE);
		return new ConfigSyncToClient(id, color, own, index, total, data);
	}

	@Override
	public void write(FriendlyByteBuf buf) {
		buf.writeUUID(id);
		buf.writeInt(color);
		buf.writeBoolean(own);
		buf.writeVarInt(index);
		buf.writeVarInt(total);
		buf.writeByteArray(data);
	}

	@Override
	public void handle(Supplier<NetworkEvent.Context> context) {
		ClientDataHandler.handleSync(id, color, own, index, total, data);
	}

}
