package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.modulargolems.content.menu.ghost.IGhostContainer;
import net.minecraft.world.item.ItemStack;

public class PickupFilterEditor implements IGhostContainer {

	private final GolemConfigEditor editor;
	/** 当前页（0 起）；每页显示 perPage 个槽位。 */
	public int page;
	/** 每页槽位数（来自界面布局的 grid 格子数）。 */
	public int perPage = 1;

	public PickupFilterEditor(GolemConfigEditor editor) {
		this.editor = editor;
	}

	public GolemConfigEditor editor() {
		return editor;
	}

	/** 生效的过滤配置（只读）：跟随配置卡时是配置卡的那一份。 */
	public PickupFilterConfig getFilter() {
		return editor.view().pickupFilter;
	}

	/**
	 * 跟随配置卡时改动内容：先把配置卡的那一份拷进自身配置，再改（copy-on-write）。
	 * <p>
	 * 这样界面上看到的就是真正生效的内容，改完这一项就变成独立配置；「重置」可以再退回跟随。
	 */
	private void materialize() {
		if (!(editor() instanceof GolemOwnConfigEditor own)) return;
		if (own.isOverridden(GolemConfigEntry.OV_PICKUP_FILTER)) return;
		var src = editor().view().pickupFilter;
		var dst = editor().entry().pickupFilter;
		dst.filter.clear();
		dst.filter.addAll(src.filter);
		dst.blacklist = src.blacklist;
		dst.matchNBT = src.matchNBT;
		own.markOverride(GolemConfigEntry.OV_PICKUP_FILTER);
	}

	public int listSize() {
		return getFilter().filter.size();
	}

	/** 页数随内容增长：最后一页填满就自动多一页。 */
	public int pageCount() {
		int per = Math.max(1, perPage);
		return listSize() / per + 1;
	}

	public void set(int slot, ItemStack stack, boolean sync) {
		materialize();
		// 写只落在傀儡自身配置上
		var filter = editor.entry().pickupFilter;
		int i = slot < 0 ? filter.filter.size() : page * perPage + slot;
		if (i >= filter.filter.size()) {
			if (!stack.isEmpty()) {
				filter.filter.add(stack);
			}
		} else {
			if (!stack.isEmpty()) {
				filter.filter.set(i, stack);
			} else {
				filter.filter.remove(i);
			}
		}
		// 改完立刻同步：不然只动了界面里的副本，切换标签/关界面（菜单重建）就丢了
		if (sync) editor().sync();
	}

	/** 重置：回到「跟随配置卡」，没绑配置卡就是全局默认（空过滤器）。 */
	public void reset() {
		if (editor() instanceof GolemOwnConfigEditor own) own.setFollow(GolemConfigEntry.OV_PICKUP_FILTER);
	}

	public boolean internalMatch(ItemStack stack) {
		return getFilter().internalMatch(stack);
	}

	@Override
	public int getContainerSize() {
		return pageCount() * Math.max(1, perPage);
	}

	/** 页数会自己长，所以永远还能再放一格。 */
	@Override
	public boolean canAdd() {
		return true;
	}

	public ItemStack getItem(int slot) {
		var filter = getFilter();
		int i = page * perPage + slot;
		return i >= filter.filter.size() ? ItemStack.EMPTY : filter.filter.get(i);
	}

	public boolean isBlacklist() {
		return getFilter().blacklist;
	}

	public boolean isTagMatch() {
		return getFilter().matchNBT;
	}

	public void toggleTag() {
		materialize();
		var filter = editor.entry().pickupFilter;
		filter.matchNBT = !filter.matchNBT;
		editor().sync();
	}

	public void toggleFilter() {
		materialize();
		var filter = editor.entry().pickupFilter;
		filter.blacklist = !filter.blacklist;
		editor().sync();
	}
}
