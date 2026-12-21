package dev.xkmc.modulargolems.content.client.overlay;

import dev.xkmc.l2serial.network.SerialPacketBase;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;

@SerialClass
public record GolemSkillCDToClient(@SerialField int golem, @SerialField boolean ride,
								   @SerialField ArrayList<Entry> data) implements SerialPacketBase<GolemSkillCDToClient> {

	@Override
	public void handle(Player player) {
		if (ride) ClientRideSkillCD.handle(this);
		else ClientSkillCD.handle(this);
	}

	/**
	 * @param group 该技能所属傀儡的标题（entity type 的翻译 key，空串表示不分组）
	 */
	public record Entry(String name, int cd, boolean translate, String group) {
		public Entry(String name, int cd, boolean translate) {
			this(name, cd, translate, "");
		}
	}

}
