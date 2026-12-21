package dev.xkmc.modulargolems.content.entity.humanoid.skin;

import dev.xkmc.l2serial.network.SerialPacketBase;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemEntity;
import net.minecraft.world.entity.player.Player;
import dev.xkmc.modulargolems.content.menu.equipment.EquipmentsMenu;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetPlayerSkinToServer(int id, String skin) implements SerialPacketBase<SetPlayerSkinToServer> {

	public static SetPlayerSkinToServer of(int id, String skin) {
		return new SetPlayerSkinToServer(id, skin);
	}

	@Override
	public void handle(Player sp) {
		// 由背包物品打开的装备界面：改的是临时 dummy，直接写回物品
		if (sp.containerMenu instanceof EquipmentsMenu menu && menu.isItemMode()) {
			if (menu.golem instanceof HumanoidGolemEntity golem) {
				golem.setPlayerSkin(skin);
				menu.saveSourceNow();
			}
			return;
		}
		var entity = sp.level().getEntity(id);
		if (entity instanceof HumanoidGolemEntity golem && golem.canModify(sp)) {
			golem.setPlayerSkin(skin);
		}
	}

}
