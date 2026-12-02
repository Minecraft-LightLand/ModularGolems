package dev.xkmc.modulargolems.content.menu.table;

import dev.xkmc.modulargolems.content.config.GolemMaterial;
import dev.xkmc.modulargolems.content.item.data.GolemUpgrade;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.content.item.upgrade.IUpgradeItem;
import dev.xkmc.modulargolems.content.item.upgrade.UpgradeItem;
import dev.xkmc.modulargolems.content.item.upgrade.UpgradeSort;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.function.Supplier;

public class GolemUpgradeItemHandler implements IItemHandlerModifiable {

	private static final int SIZE = 27;

	private final boolean client;
	private final Player player;
	private final Supplier<Slot> parent;

	public ItemStack golem = ItemStack.EMPTY;
	public int[] data = new int[]{0, 1};
	public int modification = 0;
	public boolean allowExtract = true;
	private GolemHolder<?, ?> holderItem = null;
	private ArrayList<GolemMaterial> materials = null;
	private GolemUpgrade upgrades = null;
	private final LinkedHashMap<IUpgradeItem, ItemStack> upgradeMap = new LinkedHashMap<>();
	private ArrayList<ItemStack> upgradeList = new ArrayList<>();
	private Item lastForbidTest = Items.AIR;

	private static final Comparator<ItemStack> UPGRADE_SORT = UpgradeSort.itemComparator();

	public GolemUpgradeItemHandler(Supplier<Slot> slot, Player player) {
		this.player = player;
		this.client = player.level().isClientSide();
		parent = slot;
	}

	public void setHolder(ItemStack stack) {
		modification++;
		golem = stack;
		lastForbidTest = Items.AIR;
		if (!(golem.getItem() instanceof GolemHolder<?, ?> holder)) {
			holderItem = null;
			materials = null;
			upgrades = null;
			golem = ItemStack.EMPTY;
			upgradeMap.clear();
			upgradeList = new ArrayList<>();
			if (!client) {
				data[0] = 0;
				data[1] = 1;
			}
			return;
		}
		holderItem = holder;
		materials = GolemHolder.getMaterial(stack);
		upgrades = GolemHolder.getUpgrades(stack);
		upgradeMap.clear();
		for (var e : upgrades.upgradeItems()) {
			if (!upgradeMap.containsKey(e))
				upgradeMap.put(e, e.asItem().getDefaultInstance());
			else upgradeMap.get(e).grow(1);
		}
		upgradeList = new ArrayList<>(upgradeMap.values());
		upgradeList.sort(UPGRADE_SORT);
		if (!client) {
			data[1] = upgradeList.size() / SIZE + 1;
		}
	}

	public ItemStack appendUpgrade(UpgradeItem upgrade) {
		if (holderItem == null || !upgrade.fitsOn(holderItem.getEntityType())) return ItemStack.EMPTY;
		var copy = new ArrayList<>(upgrades.upgrades());
		copy.add(upgrade);
		int remaining = holderItem.getRemaining(materials, new GolemUpgrade(upgrades.extraSlot(), copy));
		if (remaining < 0) return ItemStack.EMPTY;
		var map = GolemMaterial.collectModifiers(materials, upgrades);
		for (var e : upgrade.get()) {
			if (map.getOrDefault(e.mod(), 0) >= e.mod().maxLevel) return ItemStack.EMPTY;
		}
		ItemStack result = golem.copy();
		GolemUpgrade.add(result, upgrade);
		return result;
	}

	public ItemStack removeUpgrade(IUpgradeItem upgrade) {
		var list = new ArrayList<>(upgrades.upgrades());
		if (!list.remove(upgrade.asItem())) return ItemStack.EMPTY;
		if (holderItem.getRemaining(materials, new GolemUpgrade(upgrades.extraSlot(), list)) < 0)
			return ItemStack.EMPTY;
		var ans = golem.copy();
		ans.set(GolemItems.UPGRADE, new GolemUpgrade(upgrades.extraSlot(), list));
		return ans;
	}

	@Override
	public void setStackInSlot(int slot, @NotNull ItemStack stack) {
		if (golem.isEmpty()) return;
		var old = getStackInSlot(slot);
		if (client || ItemStack.matches(old, stack)) return;
		boolean match = ItemStack.isSameItemSameComponents(old, stack);
		int remove = match ? old.getCount() - stack.getCount() : old.getCount();
		int add = match ? stack.getCount() - old.getCount() : stack.getCount();
		if (remove > 0) {
			for (int i = 0; i < remove; i++) {
				extractItem(slot, 1, false);
			}
		}
		if (add > 0) {
			for (int i = 0; i < add; i++) {
				insertItem(slot, stack.copyWithCount(1), false);
			}
		}
	}

	@Override
	public int getSlots() {
		return SIZE;
	}

	@Override
	public @NotNull ItemStack getStackInSlot(int slot) {
		int index = slot + SIZE * data[0];
		if (golem.isEmpty() || index < 0 || index >= upgradeList.size()) return ItemStack.EMPTY;
		return upgradeList.get(index);
	}

	@Override
	public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
		if (holderItem == null || stack.isEmpty()) return stack;
		if (!(stack.getItem() instanceof UpgradeItem item)) return stack;
		var ans = appendUpgrade(item);
		if (ans.isEmpty()) return stack;
		if (!simulate) {
			parent.get().set(ans);
			TableSounds.play(player, SoundEvents.SMITHING_TABLE_USE);
		}
		return stack.getCount() == 1 ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - 1);
	}

	@Override
	public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
		if (!allowExtract) return ItemStack.EMPTY;
		if (holderItem == null) return ItemStack.EMPTY;
		var stack = getStackInSlot(slot);
		if (stack.isEmpty() || !(stack.getItem() instanceof UpgradeItem item)) return ItemStack.EMPTY;
		var ans = removeUpgrade(item);
		if (ans.isEmpty()) return ItemStack.EMPTY;
		if (!simulate) {
			parent.get().set(ans);
			TableSounds.play(player, SoundEvents.GRINDSTONE_USE);
		}
		return stack.copyWithCount(1);
	}

	@Override
	public int getSlotLimit(int slot) {
		return 1;
	}

	@Override
	public boolean isItemValid(int slot, @NotNull ItemStack stack) {
		if (golem.isEmpty()) return false;
		var old = getStackInSlot(slot);
		if (!old.isEmpty())
			return false;
		if (!(stack.getItem() instanceof UpgradeItem))
			return false;
		if (stack.getItem() == lastForbidTest)
			return false;
		if (insertItem(slot, stack.copyWithCount(1), true).isEmpty()) {
			return true;
		}
		lastForbidTest = stack.getItem();
		return false;
	}

}
