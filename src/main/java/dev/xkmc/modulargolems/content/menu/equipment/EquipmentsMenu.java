package dev.xkmc.modulargolems.content.menu.equipment;

import dev.xkmc.l2core.base.menu.base.BaseContainerMenu;
import dev.xkmc.l2core.base.menu.base.PredSlot;
import dev.xkmc.l2core.base.menu.base.SpriteManager;
import dev.xkmc.l2core.base.menu.base.BaseContainerMenu;
import dev.xkmc.l2core.base.menu.base.PredSlot;
import dev.xkmc.l2core.base.menu.base.SpriteManager;
import dev.xkmc.l2core.util.Proxy;
import dev.xkmc.l2menustacker.screen.source.PlayerSlot;
import dev.xkmc.l2serial.util.Wrappers;
import dev.xkmc.mob_weapon_api.api.ai.ItemWrapper;
import dev.xkmc.modulargolems.content.core.GolemMenuControl;
import dev.xkmc.modulargolems.content.core.GolemType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class EquipmentsMenu extends BaseContainerMenu<EquipmentsMenu> {

	public static EquipmentsMenu fromNetwork(MenuType<EquipmentsMenu> type, int wid, Inventory plInv, RegistryFriendlyByteBuf buf) {
		Entity entity = plInv.player.level().getEntity(buf.readInt());
		return new EquipmentsMenu(type, wid, plInv, entity instanceof AbstractGolemEntity<?, ?> golem ? golem : null);
	}

	public static EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	public static EquipmentSlot[] DOG_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.BODY};

	public static final SpriteManager MANAGER = new SpriteManager(ModularGolems.MODID, "equipments");

	private static final int PLAYER_SLOTS = 36;

	private final List<String> slotNames = new ArrayList<>();
	private final Map<String, Supplier<ItemWrapper>> slotWrappers = new HashMap<>();
	private final Set<String> noQuickMoveSlots = new HashSet<>();
	/**
	 * Slots that accept any item and should therefore be offered last on shift click, so that the
	 * specialised slots (armor, banner, skin, patrol path) get first pick of whatever fits them.
	 */
	private final Set<String> lowPrioritySlots = new HashSet<>();

	@Nullable
	public final AbstractGolemEntity<?, ?> golem;
	@Nullable
	public final GolemMenuControl<?> ctrl;
	protected final EquipmentSlot[] equipmentSlots;
	@Nullable
	private final ItemStack sourceStack;
	@Nullable
	private final PlayerSlot<?> sourceSlot;

	protected EquipmentsMenu(MenuType<?> type, int wid, Inventory plInv, @Nullable AbstractGolemEntity<?, ?> golem) {
		this(type, wid, plInv, golem, null, null);
	}

	protected EquipmentsMenu(MenuType<?> type, int wid, Inventory plInv, @Nullable AbstractGolemEntity<?, ?> golem,
							@Nullable ItemStack sourceStack, @Nullable PlayerSlot<?> sourceSlot) {
		super(type, wid, plInv, MANAGER, EquipmentsContainer::new, false);
		this.golem = golem;
		this.sourceStack = sourceStack;
		this.sourceSlot = sourceSlot;
		if (golem == null) {
			equipmentSlots = SLOTS;
			ctrl = null;
			return;
		}
		ctrl = GolemType.getGolemType(golem.getType()).menuControl(this, Wrappers.cast(golem));
		equipmentSlots = ctrl.getSlotDefinition();
		ctrl.fillMenu();
	}

	public static EquipmentsMenu fromNetworkItem(MenuType<EquipmentsMenu> type, int wid, Inventory inv, RegistryFriendlyByteBuf buf) {
		ItemStack stack = ItemStack.STREAM_CODEC.decode(buf);
		PlayerSlot<?> slot = PlayerSlot.read(buf);
		return createItemMenu(type, wid, inv, stack, slot);
	}

	public static EquipmentsMenu createItemMenu(MenuType<EquipmentsMenu> type, int wid, Inventory inv, ItemStack stack,
												PlayerSlot<?> slot) {
		AbstractGolemEntity<?, ?> dummy = stack.getItem() instanceof GolemHolder<?, ?> holder
				? holder.createDummy(stack, inv.player.level()) : null;
		return new EquipmentsMenu(type, wid, inv, dummy, stack, slot);
	}

	public boolean isItemMode() {
		return sourceStack != null && sourceSlot != null;
	}

	@Nullable
	public ItemStack getSourceStack() {
		return sourceStack;
	}

	@Nullable
	public PlayerSlot<?> getSourceSlot() {
		return sourceSlot;
	}

	/** 立即把 dummy 状态写回物品（皮肤、形态外观等不走槽位同步的改动）。 */
	public void saveSourceNow() {
		saveSource();
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		saveSource();
	}

	private void saveSource() {
		if (sourceStack == null || sourceSlot == null || golem == null) return;
		if (inventory.player.level().isClientSide) return;
		ItemStack actual = sourceSlot.getItem(inventory.player);
		if (actual != sourceStack || actual.isEmpty() || !(actual.getItem() instanceof GolemHolder<?, ?>)) return;
		@SuppressWarnings({"rawtypes", "unchecked"})
		ItemStack ans = GolemHolder.setEntity((AbstractGolemEntity) golem);
		// 装备/饰品/旗帜/箭头/肩部/皮肤/路线等全部存在于实体的 golem_entity 数据里（由 saveToItem 序列化）。
		// 只把这一个组件从 setEntity 的结果写回物品，保留物品上其它组件（图标、显示血量、编组、归属、冷却等）。
		var entityData = GolemItems.ENTITY.get(ans);
		if (entityData == null) return;
		GolemItems.ENTITY.set(actual, entityData);
		// 未召唤的成品物品用 golem_equipments 存装备；本次编辑已把它实化为 golem_entity，
		// 必须移除冗余的 golem_equipments，否则 collectFromGolem 会同时从两处收集导致物品复制。
		actual.remove(GolemItems.EQUIPMENTS.get());
	}

	/** 每 tick 把 dummy 的装备实时写回物品；物品一旦离开原槽位立即关闭界面，防止刷物品。 */
	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (sourceStack == null || sourceSlot == null || golem == null || inventory.player.level().isClientSide) return;
		ItemStack actual = sourceSlot.getItem(inventory.player);
		if (actual != sourceStack || actual.isEmpty() || !(actual.getItem() instanceof GolemHolder<?, ?>)) {
			inventory.player.closeContainer();
			return;
		}
		saveSource();
	}

	@Override
	public void slotsChanged(Container container) {
		super.slotsChanged(container);
		if (sourceStack != null && golem != null && !inventory.player.level().isClientSide) saveSource();
	}

	private boolean isSourceSlot(int slotId, Player player) {
		if (sourceStack == null || sourceSlot == null || slotId < 0 || slotId >= slots.size()) return false;
		Slot slot = slots.get(slotId);
		if (slot.getItem().isEmpty()) return false;
		return slot.getItem() == sourceStack || ItemStack.matches(slot.getItem(), sourceStack);
	}

	@Override
	public void clicked(int slotId, int button, ClickType type, Player player) {
		if (isSourceSlot(slotId, player)) return;
		super.clicked(slotId, button, type, player);
	}

	@Override
	public boolean stillValid(Player player) {
		if (golem == null || !player.isAlive()) return false;
		golem.inventoryTick = 5;
		return !golem.isRemoved() && golem.getGuardedDataImpl() > 0;
	}

	@Override
	public PredSlot getAsPredSlot(String name, int i, int j) {
		return super.getAsPredSlot(name, i, j);
	}

	@Override
	public ItemStack quickMoveStack(Player pl, int id) {
		if (sourceStack != null && id >= 0 && id < slots.size()) {
			Slot slot = slots.get(id);
			if (!slot.getItem().isEmpty() && (slot.getItem() == sourceStack || ItemStack.matches(slot.getItem(), sourceStack)))
				return ItemStack.EMPTY;
		}
		if (golem != null && ctrl != null) {
			ItemStack stack = this.slots.get(id).getItem();
			boolean placed;
			if (id >= PLAYER_SLOTS) {
				placed = this.moveItemStackTo(stack, 0, PLAYER_SLOTS, true);
			} else {
				ctrl.handleQuickMove(stack);
				placed = false;
				for (int pass = 0; pass < 2 && !placed; pass++) {
					boolean wantLow = pass == 1;
					for (int i = 0; i < slotNames.size(); i++) {
						String name = slotNames.get(i);
						if (noQuickMoveSlots.contains(name)) continue;
						if (lowPrioritySlots.contains(name) != wantLow) continue;
						int dest = PLAYER_SLOTS + i;
						if (dest == id) continue;
						if (this.moveItemStackTo(stack, dest, dest + 1, false)) {
							placed = true;
							break;
						}
					}
				}
			}
			if (placed) {
				this.slots.get(id).setChanged();
				this.container.setChanged();
			}
		}
		return ItemStack.EMPTY;
	}

	@Override
	public void addSlot(String name, Predicate<ItemStack> pred) {
		slotNames.add(name);
		super.addSlot(name, pred);
	}

	@Override
	public void addSlot(String name, BiPredicate<Integer, ItemStack> pred) {
		slotNames.add(name);
		super.addSlot(name, pred);
	}

	@Override
	public void addSlot(String name, Predicate<ItemStack> pred, Consumer<PredSlot> consumer) {
		slotNames.add(name);
		super.addSlot(name, pred, consumer);
	}

	public void bindSlot(String name, Supplier<ItemWrapper> wrapper, boolean quickMovable) {
		slotWrappers.put(name, wrapper);
		if (!quickMovable) noQuickMoveSlots.add(name);
	}

	public void markLowPriority(String name) {
		lowPrioritySlots.add(name);
	}

	public String getSlotNameAt(int index) {
		return index >= 0 && index < slotNames.size() ? slotNames.get(index) : "";
	}

	public String getSlotNameAtMenuSlot(int containerSlot) {
		return getSlotNameAt(containerSlot - PLAYER_SLOTS);
	}

	public int getSlotIndex(String name) {
		return slotNames.indexOf(name);
	}

	public ItemWrapper getWrapperAt(int index) {
		var supplier = slotWrappers.get(getSlotNameAt(index));
		return supplier == null ? ItemWrapper.EMPTY : supplier.get();
	}

	public boolean isSlotEmpty(String name) {
		int index = getSlotIndex(name);
		if (index < 0) return true;
		int position = (slots.size() - slotNames.size()) + index;
		return position >= slots.size() || slots.get(position).getItem().isEmpty();
	}

	@Override
	public boolean moveItemStackTo(ItemStack p_38904_, int p_38905_, int p_38906_, boolean p_38907_) {
		return super.moveItemStackTo(p_38904_, p_38905_, p_38906_, p_38907_);
	}

}
