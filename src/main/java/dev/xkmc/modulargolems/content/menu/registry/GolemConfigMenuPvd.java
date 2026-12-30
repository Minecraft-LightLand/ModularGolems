package dev.xkmc.modulargolems.content.menu.registry;

import dev.xkmc.l2screentracker.screen.source.PlayerSlot;
import dev.xkmc.modulargolems.content.capability.GolemConfigEditor;
import dev.xkmc.modulargolems.content.capability.GolemConfigEntry;
import dev.xkmc.modulargolems.content.capability.GolemConfigStorage;
import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.content.menu.config.ToggleGolemConfigMenu;
import dev.xkmc.modulargolems.content.menu.filter.ItemConfigMenu;
import dev.xkmc.modulargolems.content.menu.path.PathConfigMenu;
import dev.xkmc.modulargolems.content.menu.target.TargetConfigMenu;
import dev.xkmc.modulargolems.init.registrate.GolemMiscs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** 傀儡自身配置的五个标签页（装备界面右侧）的菜单。slot 非 null 表示物品形态（背包物品）。 */
public record GolemConfigMenuPvd(int entity, OpenConfigMenuToServer.Type type, UUID ownId, boolean own,
								 @Nullable PlayerSlot<?> slot, Component title) implements IMenuPvd {

	@Override
	public void writeBuffer(FriendlyByteBuf buf) {
		buf.writeBoolean(slot != null);
		if (slot != null) slot.write(buf);
		else buf.writeInt(entity);
		buf.writeBoolean(own);
		buf.writeUUID(ownId);
	}

	@Override
	public Component getDisplayName() {
		// 用傀儡的名字做标题（与顶部三个标签页的装备界面标题一致），不显示配置卡的名字
		return title;
	}

	@Override
	public AbstractContainerMenu createMenu(int wid, Inventory inv, Player player) {
		GolemConfigEditor editor;
		GolemConfigEntry stored = GolemConfigStorage.get(player.level()).getOwnConfig(ownId);
		if (slot != null) {
			var stack = slot.getItem(player);
			if (!(stack.getItem() instanceof GolemHolder<?, ?> holder)) return null;
			var dummy = holder.createDummy(stack, player.level());
			if (dummy == null) return null;
			dummy.setOwnConfigId(ownId);
			var entry = stored != null ? stored : GolemConfigEntry.getDefault(ownId, 0, title);
			editor = new GolemOwnConfigEditor(dummy, entry, own, slot);
		} else {
			if (!(player.level().getEntity(entity) instanceof AbstractGolemEntity<?, ?> golem)) return null;
			var entry = stored != null ? stored : GolemConfigEntry.getDefault(ownId, 0, title);
			editor = new GolemOwnConfigEditor(golem, entry, own);
		}
		return switch (type) {
			case TOGGLE -> ToggleGolemConfigMenu.createGolem(GolemMiscs.GOLEM_CONFIG_TOGGLE.get(), wid, inv, editor);
			case PARAM -> ToggleGolemConfigMenu.createGolem(GolemMiscs.GOLEM_CONFIG_PARAM.get(), wid, inv, editor);
			case ITEM -> ItemConfigMenu.createGolem(GolemMiscs.GOLEM_CONFIG_PICKUP.get(), wid, inv, editor);
			case TARGET -> TargetConfigMenu.createGolem(GolemMiscs.GOLEM_CONFIG_TARGET.get(), wid, inv, editor);
			case PATH -> PathConfigMenu.createGolem(GolemMiscs.GOLEM_CONFIG_PATH.get(), wid, inv, editor);
		};
	}

}
