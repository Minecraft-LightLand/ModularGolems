package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.l2serial.network.SimplePacketBase;
import dev.xkmc.l2screentracker.screen.source.PlayerSlot;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** 物品形态（背包里的傀儡物品）的自身配置改动：写入世界级自身配置存储。 */
public class GolemOwnConfigItemUpdateToServer extends SimplePacketBase {

	private final PlayerSlot<?> slot;
	private final int index;
	private final int total;
	private final byte[] data;

	private GolemOwnConfigItemUpdateToServer(PlayerSlot<?> slot, int index, int total, byte[] data) {
		this.slot = slot;
		this.index = index;
		this.total = total;
		this.data = data;
	}

	public static void send(PlayerSlot<?> slot, GolemConfigEntry entry) {
		byte[] bytes = GolemConfigNetwork.encode(entry);
		int total = GolemConfigNetwork.chunkCount(bytes);
		for (int i = 0; i < total; i++) {
			ModularGolems.HANDLER.toServer(new GolemOwnConfigItemUpdateToServer(slot, i, total,
					GolemConfigNetwork.chunk(bytes, i)));
		}
	}

	public static GolemOwnConfigItemUpdateToServer fromNetwork(FriendlyByteBuf buf) {
		PlayerSlot<?> slot = PlayerSlot.read(buf);
		int index = buf.readVarInt();
		int total = buf.readVarInt();
		byte[] data = buf.readByteArray(GolemConfigNetwork.CHUNK_SIZE);
		return new GolemOwnConfigItemUpdateToServer(slot, index, total, data);
	}

	@Override
	public void write(FriendlyByteBuf buf) {
		slot.write(buf);
		buf.writeVarInt(index);
		buf.writeVarInt(total);
		buf.writeByteArray(data);
	}

	@Override
	public void handle(Supplier<NetworkEvent.Context> context) {
		var sender = context.get().getSender();
		if (sender == null) return;
		GolemConfigEntry entry = GolemConfigNetwork.acceptServer(sender.getUUID(),
				"own_item:" + slot, index, total, data);
		if (entry == null) return;
		var stored = GolemOwnConfigEditor.applyItemConfig(sender, slot, entry);
		if (stored != null) {
			stored.sync.heartBeat(sender.serverLevel(), sender.getUUID());
			stored.syncOwn(sender.serverLevel());
		}
	}

}
