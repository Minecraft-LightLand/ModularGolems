package dev.xkmc.modulargolems.compat.curio;

import dev.xkmc.l2library.util.Proxy;
import dev.xkmc.l2screentracker.screen.source.PlayerSlot;
import dev.xkmc.l2tabs.compat.BaseCuriosListMenu;
import dev.xkmc.l2tabs.compat.CuriosEventHandler;
import dev.xkmc.l2tabs.compat.CuriosWrapper;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.content.menu.SourceItemGuard;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

/**
 * 背包物品版的饰品界面：dummy 只存在于菜单内部，任何改动都要实时写回物品。
 */
public class GolemItemCuriosListMenu extends BaseCuriosListMenu<GolemItemCuriosListMenu> {

	@Nullable
	public static GolemItemCuriosListMenu fromNetwork(MenuType<GolemItemCuriosListMenu> type, int wid, Inventory plInv, FriendlyByteBuf buf) {
		PlayerSlot<?> slot = PlayerSlot.read(buf);
		int page = buf.readInt();
		ItemStack stack = slot.getItem(plInv.player);
		Level level = Proxy.getWorld();
		if (level == null) return null;
		AbstractGolemEntity<?, ?> dummy = GolemItemCuriosMenuPvd.createDummy(stack, level);
		if (dummy == null) return null;
		return new GolemItemCuriosListMenu(type, wid, plInv, stack, slot, new CuriosWrapper(dummy, page));
	}

	public final ItemStack sourceStack;
	public final PlayerSlot<?> sourceSlot;
	/**
	 * 物品形态：来源物品保护。点击槽位里的当前物品必须与来源槽位里的当前物品是同一个实例；
	 * 不能用建菜单时的副本或内容比较，背包同步会换实例、写回 NBT 会改内容。
	 */
	@Nullable
	private final SourceItemGuard sourceGuard;

	protected GolemItemCuriosListMenu(MenuType<?> type, int wid, Inventory plInv, ItemStack stack, PlayerSlot<?> slot, CuriosWrapper curios) {
		super(type, wid, plInv, curios);
		this.sourceStack = stack;
		this.sourceSlot = slot;
		this.sourceGuard = SourceItemGuard.of(slot, stack);
	}

	/** 把 dummy 当前状态写回背包里那件物品。 */
	private void saveSource() {
		if (inventory.player.level().isClientSide) return;
		ItemStack actual = sourceSlot.getItem(inventory.player);
		if (actual != sourceStack || actual.isEmpty() || !(actual.getItem() instanceof GolemHolder<?, ?>)) return;
		if (!(curios.entity instanceof AbstractGolemEntity<?, ?> golem)) return;
		@SuppressWarnings({"rawtypes", "unchecked"})
		ItemStack ans = GolemHolder.setEntity((AbstractGolemEntity) golem);
		CompoundTag src = ans.getTag();
		if (src == null) return;
		CompoundTag dst = actual.getOrCreateTag();
		for (String key : src.getAllKeys()) dst.put(key, src.get(key).copy());
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (!inventory.player.level().isClientSide) {
			if (sourceGuard != null && sourceGuard.isGone(inventory.player)) {
				inventory.player.closeContainer();
				return;
			}
		}
		saveSource();
	}

	/** 物品形态：禁止把傀儡物品从背包里拿走 / 丢出（与装备界面、配置标签页同一套）。 */
	@Override
	public void clicked(int slotId, int button, ClickType type, Player player) {
		if (sourceGuard != null && sourceGuard.isSourceSlot(slotId, slots, player)) return;
		super.clicked(slotId, button, type, player);
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		if (sourceGuard != null && sourceGuard.isSourceSlot(index, slots, player)) return ItemStack.EMPTY;
		return super.quickMoveStack(player, index);
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
		if (sourceGuard != null && sourceGuard.isSourceStack(slot.getItem(), inventory.player)) return false;
		return super.canTakeItemForPickAll(stack, slot);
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
		var pvd = new GolemItemCuriosMenuPvd(sourceStack, sourceSlot, i);
		CuriosEventHandler.openMenuWrapped(player, () -> NetworkHooks.openScreen(player, pvd, pvd::writeBuffer));
	}

	@Override
	public boolean stillValid(Player player) {
		return player.isAlive();
	}

}
