package dev.xkmc.modulargolems.events;

import dev.xkmc.l2screentracker.click.writable.ClickedPlayerSlotResult;
import dev.xkmc.l2screentracker.click.writable.RealContainerCallback;
import dev.xkmc.l2screentracker.click.writable.WritableStackClickHandler;
import dev.xkmc.l2screentracker.screen.base.ScreenTracker;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.content.menu.equipment.ItemEquipmentsMenuProvider;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkHooks;

public class GolemSlotClickListener extends WritableStackClickHandler {

	public GolemSlotClickListener() {
		super(ModularGolems.loc("item_equipment"));
	}

	@Override
	public boolean isAllowed(ItemStack stack) {
		return stack.getItem() instanceof GolemHolder<?, ?>;
	}

	@Override
	protected void handle(ServerPlayer player, ClickedPlayerSlotResult result) {
		if (!player.containerMenu.getCarried().isEmpty()) return;
		if (!(result.stack().getItem() instanceof GolemHolder<?, ?>)) return;
		GolemHolder.migrateOwnConfig(result.stack(), player.level());
		GolemHolder.syncOwnConfigTo(result.stack(), player);
		// 从箱子、饰品栏等其它容器打开时，关闭界面后要回到原来的容器
		if (result.container() instanceof RealContainerCallback) {
			ScreenTracker.onServerOpen(player);
		}
		ItemEquipmentsMenuProvider pvd = new ItemEquipmentsMenuProvider(result.stack(), result.slot());
		NetworkHooks.openScreen(player, pvd, pvd::writeBuffer);
	}

}
