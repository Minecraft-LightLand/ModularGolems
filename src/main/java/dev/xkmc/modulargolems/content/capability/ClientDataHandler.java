package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.l2library.util.Proxy;
import net.minecraft.client.multiplayer.ClientLevel;

import java.util.UUID;

public class ClientDataHandler {

	private record Key(UUID id, int color, boolean own) {
	}

	private static final GolemConfigNetwork.Assembler<Key> ASSEMBLER = new GolemConfigNetwork.Assembler<>();

	public static void handleSync(UUID id, int color, boolean own, int index, int total, byte[] data) {
		ClientLevel level = Proxy.getClientWorld();
		if (level == null) return;
		GolemConfigEntry entry = ASSEMBLER.accept(new Key(id, color, own), index, total, data);
		if (entry == null) return;
		entry.init(id, color);
		GolemConfigStorage storage = GolemConfigStorage.get(level);
		if (own) {
			storage.replaceOwnConfig(entry);
		} else {
			storage.replaceStorage(entry);
		}
	}

	public static void handleTracked(UUID id, GolemTracker data) {
		ClientLevel level = Proxy.getClientWorld();
		if (level == null) return;
		GolemConfigStorage storage = GolemConfigStorage.get(level);
		storage.replaceTracker(id, data);
	}

}
