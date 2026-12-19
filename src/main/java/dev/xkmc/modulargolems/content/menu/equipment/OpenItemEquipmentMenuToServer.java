package dev.xkmc.modulargolems.content.menu.equipment;

import dev.xkmc.l2menustacker.screen.source.PlayerSlot;
import dev.xkmc.l2serial.network.SimplePacketBase;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 由背包里的傀儡物品打开装备界面。物品没有实体，服务端按物品数据造 dummy，
 * 界面里读写的装备都写回物品。
 */
public class OpenItemEquipmentMenuToServer implements SimplePacketBase {

	public static final StreamCodec<RegistryFriendlyByteBuf, OpenItemEquipmentMenuToServer> STREAM_CODEC =
			StreamCodec.of((buf, p) -> p.slot.write(buf),
					buf -> new OpenItemEquipmentMenuToServer(PlayerSlot.read(buf)));

	private final PlayerSlot<?> slot;

	public OpenItemEquipmentMenuToServer(PlayerSlot<?> slot) {
		this.slot = slot;
	}

	public static OpenItemEquipmentMenuToServer of(PlayerSlot<?> slot) {
		return new OpenItemEquipmentMenuToServer(slot);
	}

	@Override
	public void handle(IPayloadContext ctx) {
		var player = ctx.player();
		if (player == null) return;
		ItemStack found = slot.getItem(player);
		if (!(found.getItem() instanceof GolemHolder<?, ?>)) return;
		ItemEquipmentsMenuProvider pvd = new ItemEquipmentsMenuProvider(found, slot);
		pvd.open(player);
	}

}
