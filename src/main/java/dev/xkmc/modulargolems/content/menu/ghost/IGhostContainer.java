package dev.xkmc.modulargolems.content.menu.ghost;

import net.minecraft.world.item.ItemStack;

public interface IGhostContainer extends ReadOnlyContainer {

	ItemStack getItem(int slot);

	boolean internalMatch(ItemStack stack);

	/**
	 * @param sync 修改后是否立即把配置同步回服务端。客户端点击只做本地预测（false），
	 *             由服务端处理同一次点击后统一修改并同步，避免同一格被处理两次。
	 */
	void set(int slot, ItemStack stack, boolean sync);

	int listSize();

	int getContainerSize();

	/** 还能不能再加一格（页数会随内容增长的容器覆写成恒 true）。 */
	default boolean canAdd() {
		return listSize() < getContainerSize();
	}

	@Override
	default boolean isEmpty() {
		return listSize() == 0;
	}

}
