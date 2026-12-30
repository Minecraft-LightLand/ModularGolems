package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.modulargolems.content.item.card.TargetFilterCard;
import dev.xkmc.modulargolems.content.menu.ghost.IGhostContainer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;

/**
 * 攻击目标页的一行（hostile / friendly）。读走生效配置（跟随配置卡时是配置卡的那一份），
 * 写只落在傀儡自身配置上；跟随配置卡时改动会先拷一份过来（copy-on-write），改完这行即独立配置。
 */
public record TargetFilterLine(GolemConfigEditor editor, boolean hostile, int offset)
		implements IGhostContainer {

	private ArrayList<ItemStack> list() {
		var config = editor.view().targetFilter;
		return hostile ? config.hostileTo : config.friendlyTo;
	}

	public TargetFilterConfig getFilter() {
		return editor.view().targetFilter;
	}

	/**
	 * 跟随配置卡时改动内容：先把配置卡的那一行拷进自身配置，再改（copy-on-write）。
	 * <p>
	 * 这样界面上看到的就是真正生效的内容，改完这一行就变成独立配置；「重置」可以再退回跟随。
	 */
	private void materialize() {
		if (!(editor instanceof GolemOwnConfigEditor own)) return;
		if (own.isTargetRowOverridden(hostile)) return;
		var src = editor.view().targetFilter;
		var dst = editor.entry().targetFilter;
		if (hostile) {
			dst.hostileTo.clear();
			dst.hostileTo.addAll(src.hostileTo);
		} else {
			dst.friendlyTo.clear();
			dst.friendlyTo.addAll(src.friendlyTo);
		}
		own.markOverride(hostile ? GolemConfigEntry.OV_TARGET_HOSTILE : GolemConfigEntry.OV_TARGET_FRIENDLY);
	}

	public int listSize() {
		return list().size();
	}

	public int getContainerSize() {
		return TargetFilterConfig.LINE;
	}

	/** 页数会随内容增长，所以永远还能再放一格。 */
	@Override
	public boolean canAdd() {
		return true;
	}

	public void set(int slot, ItemStack stack, boolean sync) {
		if (!stack.isEmpty() && !(stack.getItem() instanceof TargetFilterCard)) return;
		materialize();
		var config = editor.entry().targetFilter;
		var list = hostile ? config.hostileTo : config.friendlyTo;
		// offset = 这一行第 0 格对应的数据下标（分页后整段往后挪）
		int i = slot < 0 ? list.size() : offset + slot;
		if (i >= list.size()) {
			if (!stack.isEmpty())
				list.add(stack);
		} else {
			if (!stack.isEmpty())
				list.set(i, stack);
			else
				list.remove(i);
		}
		if (sync) editor.sync();
	}

	public boolean internalMatch(ItemStack stack) {
		return getFilter().internalMatch(list(), stack);
	}

	public ItemStack getItem(int slot) {
		var list = list();
		int i = offset + slot;
		return i < 0 || i >= list.size() ? ItemStack.EMPTY : list.get(i);
	}

}
