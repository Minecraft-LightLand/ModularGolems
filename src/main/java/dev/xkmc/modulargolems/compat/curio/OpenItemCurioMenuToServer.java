package dev.xkmc.modulargolems.compat.curio;

import dev.xkmc.l2screentracker.screen.source.PlayerSlot;
import dev.xkmc.l2serial.network.SimplePacketBase;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

import java.util.function.Supplier;

/**
 * 由背包里的傀儡物品打开饰品界面。物品没有实体，服务端按物品数据造 dummy，界面里读写的饰品都写回物品。
 */
public class OpenItemCurioMenuToServer extends SimplePacketBase {

	private PlayerSlot<?> slot;

	public OpenItemCurioMenuToServer() {
	}

	private OpenItemCurioMenuToServer(PlayerSlot<?> slot) {
		this.slot = slot;
	}

	public static OpenItemCurioMenuToServer of(PlayerSlot<?> slot) {
		return new OpenItemCurioMenuToServer(slot);
	}

	public static OpenItemCurioMenuToServer fromNetwork(FriendlyByteBuf buf) {
		return new OpenItemCurioMenuToServer(PlayerSlot.read(buf));
	}

	@Override
	public void write(FriendlyByteBuf buf) {
		slot.write(buf);
	}

	@Override
	public void handle(Supplier<NetworkEvent.Context> context) {
		var player = context.get().getSender();
		if (player == null) return;
		if (CurioCompatRegistry.get() == null) return;
		ItemStack found = slot.getItem(player);
		if (!(found.getItem() instanceof GolemHolder<?, ?>)) return;
		GolemHolder.migrateOwnConfig(found, player.level());
		GolemHolder.syncOwnConfigTo(found, player);
		// dummy 造不出来时不要发界面包，否则 createMenu 返回 null 会在服务端 NPE
		if (GolemItemCuriosMenuPvd.createDummy(found, player.level()) == null) return;
		var pvd = new GolemItemCuriosMenuPvd(found, slot, 0);
		NetworkHooks.openScreen(player, pvd, pvd::writeBuffer);
	}

}
