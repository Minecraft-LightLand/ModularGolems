package dev.xkmc.modulargolems.content.entity.common;

import dev.xkmc.l2serial.network.SerialPacketBase;
import net.minecraft.world.entity.player.Player;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.modulargolems.content.menu.equipment.EquipmentsMenu;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetFormAppearanceToServer(int id, int mode) implements SerialPacketBase<SetFormAppearanceToServer> {

	public static SetFormAppearanceToServer of(int id, int mode) {
		return new SetFormAppearanceToServer(id, mode);
	}

	@Override
	public void handle(Player sp) {
		// 由背包物品打开的装备界面：改的是临时 dummy，直接写回物品
		if (sp.containerMenu instanceof EquipmentsMenu menu && menu.isItemMode()) {
			if (menu.golem != null) {
				menu.golem.setFormAppearance(mode);
				menu.saveSourceNow();
			}
			return;
		}
		var entity = sp.level().getEntity(id);
		if (entity instanceof AbstractGolemEntity<?, ?> golem && golem.canModify(sp)) {
			golem.setFormAppearance(mode);
		}
	}

}
