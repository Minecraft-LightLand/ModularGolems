package dev.xkmc.modulargolems.content.menu;

import dev.xkmc.l2screentracker.screen.source.PlayerSlot;
import dev.xkmc.modulargolems.content.capability.GolemConfigEditor;
import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 物品形态（背包里的傀儡物品）打开的界面：禁止把傀儡物品从背包里拿走 / 丢出。
 * <p>
 * 装备 / 数值 / 饰品三个标签页与右侧的五个配置标签页都走这一套。
 * <p>
 * 命中判定用<b>现场身份比较</b>：点击槽位里的当前物品，必须与来源槽位里的当前物品是同一个实例。
 * 不能用建菜单时的快照比较——客户端背包里的实例会被容器同步包整个换掉，物品 NBT 也会变化；
 * 也不能用 {@code ItemStack.matches}——每 tick 写回物品 NBT 会让内容比较失效。
 */
public class SourceItemGuard {

	@Nullable
	private final PlayerSlot<?> slot;
	@Nullable
	private final ItemStack stack;

	public SourceItemGuard(@Nullable PlayerSlot<?> slot, @Nullable ItemStack stack) {
		this.slot = slot;
		this.stack = stack;
	}

	/** 傀儡自身配置（物品形态）才需要这层保护；配置卡自己的界面不需要。 */
	@Nullable
	public static SourceItemGuard of(GolemConfigEditor editor, Player player) {
		if (editor instanceof GolemOwnConfigEditor own && own.slot() != null) {
			return new SourceItemGuard(own.slot(), own.sourceStack(player));
		}
		return null;
	}

	/** 装备 / 数值 / 饰品三个标签页：直接给来源物品与槽位。 */
	@Nullable
	public static SourceItemGuard of(@Nullable PlayerSlot<?> slot, @Nullable ItemStack stack) {
		if (slot == null || stack == null || stack.isEmpty()) return null;
		return new SourceItemGuard(slot, stack);
	}

	public boolean active() {
		return slot != null && stack != null;
	}

	/** 操作的槽位是不是放着来源傀儡物品的那个槽位。 */
	public boolean isSourceSlot(int slotId, List<Slot> slots, Player player) {
		if (!active() || slotId < 0 || slotId >= slots.size()) return false;
		return isSourceStack(slots.get(slotId).getItem(), player);
	}

	/** 当前物品是不是来源槽位里那件正在使用的傀儡物品。 */
	public boolean isSourceStack(ItemStack item, Player player) {
		if (!active() || item.isEmpty()) return false;
		ItemStack actual = slot.getItem(player);
		return !actual.isEmpty() && item == actual;
	}

	/** 来源物品已经不在原槽位（被移动 / 换掉 / 丢掉）→ 该关界面了。 */
	public boolean isGone(Player player) {
		if (!active()) return false;
		ItemStack actual = slot.getItem(player);
		return actual.isEmpty() || actual != stack;
	}

}
