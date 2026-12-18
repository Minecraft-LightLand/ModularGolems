package dev.xkmc.modulargolems.content.client.overlay;

import dev.xkmc.l2serial.network.SerialPacketBase;
import dev.xkmc.l2serial.serialization.SerialClass;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;

@SerialClass
public class GolemSkillCDToClient extends SerialPacketBase {

	@SerialClass.SerialField
	public int golem;
	@SerialClass.SerialField
	public boolean ride;
	@SerialClass.SerialField
	public ArrayList<Entry> data = new ArrayList<>();

	public GolemSkillCDToClient() {

	}

	@Override
	public void handle(NetworkEvent.Context context) {
		if (ride) ClientRideSkillCD.handle(this);
		else ClientSkillCD.handle(this);
	}

	/**
	 * @param group   该技能所属傀儡的标题（entity type 的翻译 key，空串表示不分组）
	 * @param casting 技能是否「正在施放」（{@code isActive} 为真，已打出伤害仍在持续）。
	 *                这类技能释放期间冷却还没开始写，HUD 显示「施放中」并排到最上面。
	 * @param preparing 技能是否「正在准备 / 前摇」（{@code isCasting} 为真但 {@code isActive} 为假）。
	 *                 蓄力期还没造成伤害（收回不进冷却），但玩家要能看到它在放，HUD 显示「准备中」。
	 */
	public record Entry(String name, int cd, boolean translate, String group, boolean casting, boolean preparing) {
		public Entry(String name, int cd, boolean translate) {
			this(name, cd, translate, "", false, false);
		}

		public Entry(String name, int cd, boolean translate, String group) {
			this(name, cd, translate, group, false, false);
		}

		public Entry(String name, int cd, boolean translate, String group, boolean casting) {
			this(name, cd, translate, group, casting, false);
		}

		/** 施放中或准备中：HUD 需要置顶显示，且不显示秒数。 */
		public boolean inProgress() {
			return casting || preparing;
		}
	}

}
