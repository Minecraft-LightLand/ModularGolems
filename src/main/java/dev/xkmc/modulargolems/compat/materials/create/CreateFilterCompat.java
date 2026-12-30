package dev.xkmc.modulargolems.compat.materials.create;

import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import dev.xkmc.modulargolems.content.capability.PickupFilterHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 机械动力过滤器兼容：把列表过滤器 / 属性过滤器 / 包裹过滤器当作拾取过滤条目读取，
 * 其内部配置（白/黑名单、是否匹配 NBT、嵌套过滤器）全部交给 Create 的 {@link FilterItemStack} 判定。
 */
public class CreateFilterCompat implements PickupFilterHelper.CustomFilter {

	public static void register() {
		PickupFilterHelper.register(new CreateFilterCompat());
	}

	@Override
	public boolean isFilter(ItemStack stack) {
		return stack.getItem() instanceof FilterItem;
	}

	@Override
	public boolean test(ItemStack filter, ItemStack stack, Level level) {
		// 传副本：FilterItemStack.of 会就地裁剪过滤器 NBT（移除附魔/属性修饰）
		return FilterItemStack.of(filter.copy()).test(level, stack);
	}

}
