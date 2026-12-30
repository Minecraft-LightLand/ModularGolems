package dev.xkmc.modulargolems.content.menu.ghost;

import dev.xkmc.l2library.base.menu.base.MenuLayoutConfig;
import dev.xkmc.l2library.base.menu.base.PredSlot;
import dev.xkmc.l2library.base.menu.base.SpriteManager;
import dev.xkmc.modulargolems.content.capability.GolemConfigEditor;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.content.menu.SourceItemGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

public abstract class GhostItemMenu extends AbstractContainerMenu {

	protected final Inventory inventory;
	public final MenuLayoutConfig sprite;
	protected final Container container;
	/** 物品形态（背包里的傀儡物品）时的来源物品保护。 */
	@Nullable
	protected SourceItemGuard sourceGuard;

	/** 配置卡界面顶部的 9 格傀儡槽（放入的傀儡绑定到该配置卡）；傀儡自身配置界面隐藏。 */
	public final boolean hideSlots;
	/** 顶部 9 格傀儡槽的容器；hideSlots 时为 null。 */
	@Nullable
	public final SimpleContainer golemSlots;
	/** 顶部傀儡槽在 slots 中的起始下标；hideSlots 时为 -1。 */
	private final int golemStart;
	/** 幽灵格在 slots 中的起始下标（玩家背包 36 格 + 可能的 9 格傀儡槽之后）。 */
	private final int ghostStart;
	/** 给傀儡槽里的傀儡绑定配置卡用的编辑器。 */
	private final GolemConfigEditor config;

	private int added = 0;

	protected GhostItemMenu(MenuType<?> type, int wid, Inventory plInv, SpriteManager manager, Container container,
							GolemConfigEditor config, boolean hideSlots) {
		super(type, wid);
		this.inventory = plInv;
		this.sprite = manager.get();
		this.container = container;
		this.config = config;
		this.hideSlots = hideSlots;

		int x = sprite.getPlInvX();
		int y = sprite.getPlInvY();
		this.bindPlayerInventory(plInv, x, y);

		if (hideSlots) {
			this.golemSlots = null;
			this.golemStart = -1;
		} else {
			var slots = new GolemSlotContainer();
			this.golemSlots = slots;
			this.golemStart = this.slots.size();
			int[] index = {0};
			this.sprite.getSlot("hand",
					(x0, y0) -> new PredSlot(slots, index[0]++, x0, y0, e -> e.getItem() instanceof GolemHolder<?, ?>),
					(n, i, j, s) -> addSlot(s));
		}
		this.ghostStart = this.slots.size();
	}

	/** 9 格傀儡槽容器：内容变化时在服务端把放入的傀儡绑定到当前配置卡。 */
	private final class GolemSlotContainer extends SimpleContainer {

		GolemSlotContainer() {
			super(9);
		}

		@Override
		public void setChanged() {
			super.setChanged();
			if (inventory.player.level().isClientSide) return;
			var entry = config.entry();
			for (int i = 0; i < getContainerSize(); i++) {
				ItemStack stack = getItem(i);
				if (!stack.isEmpty()) {
					GolemHolder.setGolemConfig(stack, entry.getID(), entry.getColor());
				}
			}
		}

	}

	protected void bindPlayerInventory(Inventory plInv, int x, int y) {
		int k;
		for (k = 0; k < 3; ++k) {
			for (int j = 0; j < 9; ++j) {
				this.addSlot(new Slot(plInv, j + k * 9 + 9, x + j * 18, y + k * 18));
			}
		}
		for (k = 0; k < 9; ++k) {
			this.addSlot(new Slot(plInv, k, x + k * 18, y + 58));
		}
	}

	protected void addSlot(String name, Predicate<ItemStack> pred) {
		this.sprite.getSlot(name, (x, y) -> new PredSlot(this.container, this.added++, x, y, pred), (n, i, j, s) -> addSlot(s));
	}

	/** 物品形态（背包里的傀儡物品）：记住来源槽位，禁止把傀儡物品从背包里拿走 / 丢出。 */
	protected void bindSource(GolemConfigEditor editor) {
		this.sourceGuard = SourceItemGuard.of(editor, inventory.player);
	}

	protected abstract IGhostContainer getContainer(int slot);

	protected ItemStack getSlotContent(int slot) {
		return getContainer(slot).getItem(slot);
	}

	public void setSlotContent(int slot, ItemStack stack) {
		// 客户端只做本地预测，真正的修改与同步由服务端处理这次点击后完成
		setSlotContent(slot, stack, !inventory.player.level().isClientSide);
	}

	public void setSlotContent(int slot, ItemStack stack, boolean sync) {
		if (stack.isEmpty()) {
			removeContent(slot, sync);
		} else if (getContainer(slot).getItem(slot).isEmpty()) {
			tryAddContent(slot, stack, sync);
		} else {
			stack = stack.copy();
			stack.setCount(1);
			if (getContainer(slot).internalMatch(stack)) return;
			getContainer(slot).set(slot, stack, sync);
		}
	}

	protected void tryAddContent(int slot, ItemStack stack, boolean sync) {
		var cont = getContainer(slot);
		if (cont.canAdd()) {
			stack = stack.copy();
			stack.setCount(1);
			if (cont.internalMatch(stack)) return;
			cont.set(-1, stack, sync);
		}
	}

	protected void removeContent(int slot, boolean sync) {
		if (slot < 0 || getContainer(slot).getItem(slot).isEmpty())
			return;
		getContainer(slot).set(slot, ItemStack.EMPTY, sync);
	}

	public void clicked(int slotId, int dragType, ClickType clickTypeIn, Player player) {
		if (sourceGuard != null && sourceGuard.isSourceSlot(slotId, slots, player)) return;
		if (slotId < ghostStart) {
			super.clicked(slotId, dragType, clickTypeIn, player);
		} else if (clickTypeIn != ClickType.THROW) {
			ItemStack held = getCarried();
			int slot = slotId - ghostStart;
			ItemStack insert;
			if (clickTypeIn == ClickType.CLONE) {
				if (player.isCreative() && held.isEmpty()) {
					insert = getSlotContent(slot).copy();
					insert.setCount(insert.getMaxStackSize());
					setCarried(insert);
				}
			} else {
				if (held.isEmpty()) {
					insert = ItemStack.EMPTY;
				} else {
					insert = held.copy();
					insert.setCount(1);
				}
				setSlotContent(slot, insert);
			}
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return player.isAlive();
	}

	public ItemStack quickMoveStack(Player playerIn, int index) {
		if (sourceGuard != null && sourceGuard.isSourceSlot(index, slots, playerIn)) return ItemStack.EMPTY;
		boolean server = !inventory.player.level().isClientSide;
		if (index < 36) {
			ItemStack stack = getSlot(index).getItem();
			if (golemSlots != null && stack.getItem() instanceof GolemHolder<?, ?>) {
				if (moveItemStackTo(stack, golemStart, ghostStart, false)) {
					getSlot(index).onTake(playerIn, stack);
				}
				return ItemStack.EMPTY;
			}
			tryAddContent(0, stack, server);
		} else if (index < ghostStart) {
			ItemStack stack = getSlot(index).getItem();
			if (moveItemStackTo(stack, 0, 36, false)) {
				getSlot(index).onTake(playerIn, stack);
			}
		} else {
			removeContent(index - ghostStart, server);
		}
		return ItemStack.EMPTY;
	}

	/** 关闭界面时把傀儡槽里的傀儡还给玩家（与通用配置页一致）。 */
	@Override
	public void removed(Player player) {
		if (golemSlots != null && !player.level().isClientSide) {
			boolean drop = !player.isAlive() || player instanceof ServerPlayer sp && sp.hasDisconnected();
			for (int i = 0; i < golemSlots.getContainerSize(); i++) {
				ItemStack stack = golemSlots.removeItemNoUpdate(i);
				if (stack.isEmpty()) continue;
				if (drop) player.drop(stack, false);
				else player.getInventory().placeItemBackInInventory(stack);
			}
		}
		super.removed(player);
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
		if (sourceGuard != null && sourceGuard.isSourceStack(slot.getItem(), inventory.player)) return false;
		return super.canTakeItemForPickAll(stack, slot);
	}

	/** 物品形态：来源物品离开原槽位就关掉界面（防止配置写到别的物品上）。 */
	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (sourceGuard == null || inventory.player.level().isClientSide) return;
		if (sourceGuard.isGone(inventory.player)) inventory.player.closeContainer();
	}

}
