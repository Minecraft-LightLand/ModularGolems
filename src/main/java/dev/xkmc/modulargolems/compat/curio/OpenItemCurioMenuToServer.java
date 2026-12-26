package dev.xkmc.modulargolems.compat.curio;

import dev.xkmc.l2menustacker.screen.source.PlayerSlot;
import dev.xkmc.l2serial.network.SimplePacketBase;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 由背包里的傀儡物品打开饰品界面。物品没有实体，服务端按物品数据造 dummy，
 * 界面里读写的饰品都写回物品。
 */
public class OpenItemCurioMenuToServer implements SimplePacketBase {

	public static final StreamCodec<RegistryFriendlyByteBuf, OpenItemCurioMenuToServer> STREAM_CODEC =
			StreamCodec.of((buf, p) -> p.slot.write(buf),
					buf -> new OpenItemCurioMenuToServer(PlayerSlot.read(buf)));

	private final PlayerSlot<?> slot;

	public OpenItemCurioMenuToServer(PlayerSlot<?> slot) {
		this.slot = slot;
	}

	public static OpenItemCurioMenuToServer of(PlayerSlot<?> slot) {
		return new OpenItemCurioMenuToServer(slot);
	}

	@Override
	public void handle(IPayloadContext ctx) {
		var player = ctx.player();
		if (player == null) return;
		if (CurioCompatRegistry.get() == null) return;
		ItemStack found = slot.getItem(player);
		if (!(found.getItem() instanceof GolemHolder<?, ?>)) return;
		if (GolemItemCuriosMenuPvd.createDummy(found, player.level()) == null) return;
		var pvd = new GolemItemCuriosMenuPvd(found, slot, 0);
		pvd.open(player);
	}

}
