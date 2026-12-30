package dev.xkmc.modulargolems.content.capability;

import dev.xkmc.modulargolems.content.item.card.PathRecordCard;
import dev.xkmc.modulargolems.content.menu.ghost.IGhostContainer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public record PathEditor(GolemConfigEditor editor) implements IGhostContainer {

	/** 生效的巡逻配置（只读）：跟随配置卡时是配置卡的那一份。 */
	public PathConfig getFilter() {
		return editor.view().pathConfig;
	}

	/**
	 * 跟随配置卡时改动内容：先把配置卡的那一份拷进自身配置，再改（copy-on-write）。
	 * <p>
	 * 这样界面上看到的就是真正生效的内容，改完这一项就变成独立配置；「重置」可以再退回跟随。
	 */
	private void materialize() {
		if (!(editor() instanceof GolemOwnConfigEditor own)) return;
		if (own.isOverridden(GolemConfigEntry.OV_PATH_CONFIG)) return;
		var src = editor().view().pathConfig;
		var dst = editor().entry().pathConfig;
		dst.path.clear();
		dst.path.addAll(src.path);
		own.markOverride(GolemConfigEntry.OV_PATH_CONFIG);
	}

	public int listSize() {
		return getFilter().path.isEmpty() ? 0 : 1;
	}

	public void set(int slot, ItemStack stack, boolean sync) {
		if (!stack.isEmpty() && !(stack.getItem() instanceof PathRecordCard)) return;
		if (slot >= 0 && slot != 0) return;
		ItemStack current = getItem(0);
		if (current.isEmpty() == stack.isEmpty() && (stack.isEmpty() || ItemStack.matches(current, stack))) return;
		materialize();
		stack = stack.copy();
		// 界面只有一格，且 PathConfig.getList() 也只取第一张手册：清掉旧数据里可能残留的多余卡片
		var filter = editor.entry().pathConfig;
		filter.path.clear();
		if (!stack.isEmpty()) filter.path.add(stack);
		if (sync) editor().sync();
	}

	/** 重置：回到「跟随配置卡」，没绑配置卡就是全局默认（空路线）。 */
	public void reset() {
		if (editor() instanceof GolemOwnConfigEditor own) own.setFollow(GolemConfigEntry.OV_PATH_CONFIG);
	}

	public List<PathRecordCard.Pos> getRoute() {
		return getFilter().getList();
	}

	public boolean internalMatch(ItemStack stack) {
		return false;
	}

	@Override
	public int getContainerSize() {
		return 1;
	}

	public ItemStack getItem(int slot) {
		var filter = getFilter();
		return slot != 0 || filter.path.isEmpty() ? ItemStack.EMPTY : filter.path.get(0);
	}

}
