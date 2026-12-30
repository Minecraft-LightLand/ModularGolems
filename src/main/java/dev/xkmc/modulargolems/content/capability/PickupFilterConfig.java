package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.l2serial.serialization.SerialClass;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;

@SerialClass
public class PickupFilterConfig {

	public static final int SIZE = 27;

	@SerialClass.SerialField
	protected final ArrayList<ItemStack> filter = new ArrayList<>();

	@SerialClass.SerialField
	protected boolean blacklist = true;

	@SerialClass.SerialField
	protected boolean matchNBT = false;

	public boolean internalMatch(ItemStack stack) {
		for (ItemStack filter : filter) {
			// 外部过滤器物品的内容在 NBT 里，按完整 NBT 判重，避免不同内容的过滤器被当成重复项
			if (PickupFilterHelper.isCustomFilter(filter)) {
				if (ItemStack.isSameItemSameTags(stack, filter)) return true;
				continue;
			}
			if (stack.getItem() == filter.getItem()) {
				if (matchNBT) {
					if (ItemStack.isSameItemSameTags(stack, filter)) {
						return true;
					}
				} else {
					return true;
				}
			}
		}
		return false;
	}

	/** 判断物品是否命中过滤条目（含外部模组过滤器物品的内容）。 */
	public boolean matches(Level level, ItemStack stack) {
		for (ItemStack filter : filter) {
			if (PickupFilterHelper.isCustomFilter(filter)) {
				if (PickupFilterHelper.test(filter, stack, level)) return true;
				continue;
			}
			if (stack.getItem() == filter.getItem() && (!matchNBT || ItemStack.isSameItemSameTags(stack, filter))) {
				return true;
			}
		}
		return false;
	}

	public boolean allowPickup(Level level, ItemStack stack) {
		return matches(level, stack) != blacklist;
	}

}
