package dev.xkmc.modulargolems.compat.curio;

import dev.xkmc.l2core.util.Proxy;
import dev.xkmc.l2menustacker.screen.source.PlayerSlot;
import dev.xkmc.l2tabs.compat.api.AccessoriesMultiplex;
import dev.xkmc.l2tabs.compat.api.IAccessoriesWrapper;
import dev.xkmc.l2tabs.compat.common.BaseCuriosListMenu;
import dev.xkmc.l2tabs.compat.common.CuriosEventHandler;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * 背包物品版的饰品界面：dummy 只存在于菜单内部，任何改动都要实时写回物品。
 */
public class GolemItemCuriosListMenu extends BaseCuriosListMenu<GolemItemCuriosListMenu> {

	@Nullable
	public static GolemItemCuriosListMenu fromNetwork(MenuType<GolemItemCuriosListMenu> type, int wid, Inventory plInv, RegistryFriendlyByteBuf buf) {
		ItemStack stack = ItemStack.STREAM_CODEC.decode(buf);
		PlayerSlot<?> slot = PlayerSlot.read(buf);
		int page = buf.readInt();
		Level level = Proxy.getLevel();
		if (level == null) return null;
		AbstractGolemEntity<?, ?> dummy = GolemItemCuriosMenuPvd.createDummy(stack, level);
		if (dummy == null) return null;
		return new GolemItemCuriosListMenu(type, wid, plInv, stack, slot, AccessoriesMultiplex.get().wrap(dummy, page));
	}

	public final ItemStack sourceStack;
	public final PlayerSlot<?> sourceSlot;

	protected GolemItemCuriosListMenu(MenuType<?> type, int wid, Inventory plInv, ItemStack stack, PlayerSlot<?> slot, IAccessoriesWrapper curios) {
		super(type, wid, plInv, curios);
		this.sourceStack = stack;
		this.sourceSlot = slot;
	}

	/** 把 dummy 当前状态写回背包里那件物品。 */
	private void saveSource() {
		if (inventory.player.level().isClientSide) return;
		ItemStack actual = sourceSlot.getItem(inventory.player);
		if (actual != sourceStack || actual.isEmpty() || !(actual.getItem() instanceof GolemHolder<?, ?>)) return;
		if (!(curios.entity instanceof AbstractGolemEntity<?, ?> golem)) return;
		@SuppressWarnings({"rawtypes", "unchecked"})
		ItemStack ans = GolemHolder.setEntity((AbstractGolemEntity) golem);
		// 饰品同样落在实体的 golem_entity 数据里（curio 存于 ForgeCaps，随 saveToItem 一起序列化）。
		// 只写回 golem_entity 组件，保留物品上其它组件；并移除冗余的 golem_equipments 防止双重收集复制。
		var entityData = GolemItems.ENTITY.get(ans);
		if (entityData == null) return;
		GolemItems.ENTITY.set(actual, entityData);
		actual.remove(GolemItems.EQUIPMENTS.get());
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (!inventory.player.level().isClientSide) {
			ItemStack actual = sourceSlot.getItem(inventory.player);
			if (actual != sourceStack || actual.isEmpty() || !(actual.getItem() instanceof GolemHolder<?, ?>)) {
				inventory.player.closeContainer();
				return;
			}
		}
		saveSource();
	}

	@Override
	public void slotsChanged(Container container) {
		super.slotsChanged(container);
		saveSource();
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		saveSource();
	}

	@Override
	public void switchPage(ServerPlayer player, int i) {
		var pvd = new GolemItemCuriosMenuPvd(sourceStack.copy(), sourceSlot, i);
		CuriosEventHandler.openMenuWrapped(player, () -> pvd.open(player));
	}

	@Override
	public boolean stillValid(Player player) {
		return player.isAlive();
	}

}
