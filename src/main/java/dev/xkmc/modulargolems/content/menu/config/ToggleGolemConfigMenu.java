package dev.xkmc.modulargolems.content.menu.config;

import dev.xkmc.l2library.base.menu.base.BaseContainerMenu;
import dev.xkmc.l2library.base.menu.base.SpriteManager;
import dev.xkmc.l2library.util.Proxy;
import dev.xkmc.modulargolems.content.capability.GolemConfigEditor;
import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.content.menu.SourceItemGuard;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class ToggleGolemConfigMenu extends BaseContainerMenu<ToggleGolemConfigMenu> {

	protected static final SpriteManager MANAGER = new SpriteManager(ModularGolems.MODID, "config_toggle");

	public static ToggleGolemConfigMenu fromNetwork(MenuType<ToggleGolemConfigMenu> type, int wid, Inventory inv, FriendlyByteBuf buf) {
		var id = buf.readUUID();
		int color = buf.readInt();
		return new ToggleGolemConfigMenu(type, wid, inv, GolemConfigEditor.readable(id, color));
	}

	final GolemConfigEditor editor;
	/** 装备界面的傀儡自身配置页：不显示那九个手部槽位。 */
	public final boolean hideSlots;
	/** 物品形态（背包里的傀儡物品）时的来源物品保护。 */
	@Nullable
	private final SourceItemGuard sourceGuard;

	protected ToggleGolemConfigMenu(MenuType<?> type, int wid, Inventory plInv, GolemConfigEditor editor) {
		this(type, wid, plInv, editor, false);
	}

	protected ToggleGolemConfigMenu(MenuType<?> type, int wid, Inventory plInv, GolemConfigEditor editor, boolean hideSlots) {
		super(type, wid, plInv, MANAGER, menu -> new BaseContainer<>(9, menu), true);
		this.editor = editor;
		this.hideSlots = hideSlots;
		this.sourceGuard = SourceItemGuard.of(editor, plInv.player);
		if (!hideSlots) this.addSlot("hand", e -> e.getItem() instanceof GolemHolder<?, ?>);
	}

	public static ToggleGolemConfigMenu fromNetworkGolem(MenuType<ToggleGolemConfigMenu> type, int wid, Inventory inv, FriendlyByteBuf buf) {
		var editor = GolemOwnConfigEditor.readFromNetwork(buf);
		return editor == null ? null : createGolem(type, wid, inv, editor);
	}

	public static ToggleGolemConfigMenu createGolem(MenuType<ToggleGolemConfigMenu> type, int wid, Inventory inv, GolemConfigEditor editor) {
		return new ToggleGolemConfigMenu(type, wid, inv, editor, true);
	}

	@Override
	protected void securedServerSlotChange(Container cont) {
		for (int i = 0; i < cont.getContainerSize(); i++) {
			if (!cont.getItem(i).isEmpty())
				GolemHolder.setGolemConfig(cont.getItem(i), editor.entry().getID(), editor.entry().getColor());
		}
	}

	/** 物品形态：禁止把傀儡物品从背包里拿走 / 丢出。 */
	@Override
	public void clicked(int slotId, int dragType, ClickType clickTypeIn, Player player) {
		if (sourceGuard != null && sourceGuard.isSourceSlot(slotId, slots, player)) return;
		super.clicked(slotId, dragType, clickTypeIn, player);
	}

	@Override
	public ItemStack quickMoveStack(Player playerIn, int index) {
		if (sourceGuard != null && sourceGuard.isSourceSlot(index, slots, playerIn)) return ItemStack.EMPTY;
		return super.quickMoveStack(playerIn, index);
	}

	@Override
	public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
		if (sourceGuard != null && sourceGuard.isSourceStack(slot.getItem(), inventory.player)) return false;
		return super.canTakeItemForPickAll(stack, slot);
	}

	/** 物品形态：来源物品离开原槽位就关掉界面。 */
	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (sourceGuard == null || inventory.player.level().isClientSide) return;
		if (sourceGuard.isGone(inventory.player)) inventory.player.closeContainer();
	}

}
