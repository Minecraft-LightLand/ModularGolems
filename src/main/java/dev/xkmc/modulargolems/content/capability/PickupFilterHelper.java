package dev.xkmc.modulargolems.content.capability;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * 可选兼容：把其它模组的过滤器物品（如机械动力的列表/属性过滤器）当作拾取过滤条目读取。
 * 由装了对应模组的兼容层在初始化时注册；未注册时不会加载任何可选模组的类。
 */
public class PickupFilterHelper {

	public interface CustomFilter {

		/** 该物品是否是本兼容处理的过滤器物品。 */
		boolean isFilter(ItemStack stack);

		/** 用该过滤器物品测试目标物品。 */
		boolean test(ItemStack filter, ItemStack stack, Level level);

	}

	private static final List<CustomFilter> CUSTOM_FILTERS = new ArrayList<>();

	public static void register(CustomFilter filter) {
		CUSTOM_FILTERS.add(filter);
	}

	/** 是否是外部模组的过滤器物品（其内容在 NBT 里，去重时需要按 NBT 区分）。 */
	public static boolean isCustomFilter(ItemStack stack) {
		for (CustomFilter filter : CUSTOM_FILTERS) {
			if (filter.isFilter(stack)) return true;
		}
		return false;
	}

	public static boolean test(ItemStack filter, ItemStack stack, Level level) {
		for (CustomFilter custom : CUSTOM_FILTERS) {
			if (custom.isFilter(filter) && custom.test(filter, stack, level)) return true;
		}
		return false;
	}

}
