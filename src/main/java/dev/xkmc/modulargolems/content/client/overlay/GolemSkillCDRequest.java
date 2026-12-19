package dev.xkmc.modulargolems.content.client.overlay;

import dev.xkmc.l2serial.network.SerialPacketBase;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

@SerialClass
public record GolemSkillCDRequest(int golem, boolean ride) implements SerialPacketBase<GolemSkillCDRequest> {

	public static GolemSkillCDRequest of(int id) {
		return new GolemSkillCDRequest(id, false);
	}

	public static GolemSkillCDRequest ofRide(int id) {
		return new GolemSkillCDRequest(id, true);
	}

	@Override
	public void handle(Player player) {
		if (!(player instanceof ServerPlayer sp)) return;
		var e = sp.level().getEntity(golem);
		if (!(e instanceof AbstractGolemEntity<?, ?> g)) return;
		// 骑乘 HUD 需要「全部蓄冲/大跳技能（含乘客）」，即使未冷却也要列出；普通 HUD 只列冷却中的。
		var data = ride ? RideSkillHelper.collect(g) : GolemSkillCDHelper.collect(g);
		var packet = new GolemSkillCDToClient(g.getId(), ride, data);
		ModularGolems.HANDLER.toClientPlayer(packet, sp);
	}

}
