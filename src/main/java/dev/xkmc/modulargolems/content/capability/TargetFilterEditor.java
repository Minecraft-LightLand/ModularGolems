package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.modulargolems.content.menu.ghost.ReadOnlyContainer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;

public class TargetFilterEditor implements ReadOnlyContainer {

	private final GolemConfigEditor editor;
	/** 当前页（0 起）；每页显示 perPage 个槽位。 */
	public int page;
	/** 每页槽位数（来自界面布局的 hostile 格子数）。 */
	public int perPage = 1;

	public TargetFilterEditor(GolemConfigEditor editor) {
		this.editor = editor;
	}

	public GolemConfigEditor editor() {
		return editor;
	}

	public ArrayList<ItemStack> hostileList() {
		return editor.view().targetFilter.hostileTo;
	}

	public ArrayList<ItemStack> friendlyList() {
		return editor.view().targetFilter.friendlyTo;
	}

	private TargetFilterConfig getConfig() {
		return editor.view().targetFilter;
	}

	/**
	 * 重置 hostile 行：傀儡自身配置回到「跟随配置卡」，没绑配置卡就是全局默认。
	 * <p>
	 * 配置卡自身的界面没有「跟随 / 独立」这回事，重置 = 恢复这一行的默认内容。
	 */
	public void resetHostile() {
		if (editor instanceof GolemOwnConfigEditor own) {
			own.resetTargetRow(true);
		} else {
			editor.entry().targetFilter.resetHostile();
			editor.sync();
		}
	}

	/** 重置 friendly 行：语义同 {@link #resetHostile()}。 */
	public void resetFriendly() {
		if (editor instanceof GolemOwnConfigEditor own) {
			own.resetTargetRow(false);
		} else {
			editor.entry().targetFilter.resetFriendly();
			editor.sync();
		}
	}

	/** 页数随内容增长：任一组的最后一页填满就自动多一页。 */
	public int pageCount() {
		int per = Math.max(1, perPage);
		int max = Math.max(hostileList().size(), friendlyList().size());
		return max / per + 1;
	}

	@Override
	public int getContainerSize() {
		return TargetFilterConfig.LINE * 2;
	}

	@Override
	public boolean isEmpty() {
		return getConfig().hostileTo.size() == 0 && getConfig().friendlyTo.size() == 0;
	}

	/** 槽位下标是界面上的（每页 perPage 个，前 perPage 个是 hostile，后 perPage 个是 friendly）。 */
	@Override
	public ItemStack getItem(int slot) {
		boolean hostile = slot < perPage;
		int local = hostile ? slot : slot - perPage;
		int idx = page * perPage + local;
		var list = hostile ? hostileList() : friendlyList();
		return idx >= list.size() ? ItemStack.EMPTY : list.get(idx);
	}

}
