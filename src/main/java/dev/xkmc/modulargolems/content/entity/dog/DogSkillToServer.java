package dev.xkmc.modulargolems.content.entity.dog;

import dev.xkmc.l2serial.network.SerialPacketBase;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.content.modifier.special.ChargeHelper;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import dev.xkmc.modulargolems.content.modifier.special.RideSkillPick;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * 骑乘技能请求。
 * <p>
 * {@code modifier} 为空且 {@code auto} 为真时，由服务端按真实冷却自行挑一个可用冲锋
 * （客户端拿不到冷却，不能自己判定）；否则按 {@code owner} 定位技能拥有者。
 */
@SerialClass
public record DogSkillToServer(@SerialField ResourceLocation modifier, @SerialField int owner,
							   @SerialField boolean auto) implements SerialPacketBase<DogSkillToServer> {

	public static DogSkillToServer autoCharge() {
		return new DogSkillToServer(null, -1, true);
	}

	public static DogSkillToServer of(ChargeHelper.Instance ins) {
		return new DogSkillToServer(((GolemModifier) ins.modifier()).getRegistryName(), ins.owner().getId(), false);
	}

	public static DogSkillToServer of(EarthquakeHelper.Instance ins) {
		return new DogSkillToServer(((GolemModifier) ins.modifier()).getRegistryName(), ins.owner().getId(), false);
	}

	/**
	 * {@code rider} 是否骑在 {@code mount} 上（含多层嵌套）。
	 */
	private static boolean isRiderOf(AbstractGolemEntity<?, ?> mount, AbstractGolemEntity<?, ?> rider) {
		for (var e : mount.getIndirectPassengers()) {
			if (e == rider) return true;
		}
		return false;
	}

	public void handle(Player sp) {
		if (sp == null) return;
		var mount = sp.getVehicle();
		if (!(mount instanceof AbstractGolemEntity<?, ?> golem)) return;
		if (!(golem instanceof MountChargeManager.View view)) return;
		if (auto) {
			// 服务端按真实冷却挑一个冲锋：坐骑优先，再按乘客顺序
			var picked = RideSkillPick.charge(golem);
			if (picked == null) return;
			if (golem.isInRangedMode()) return;
			view.chargeManager().startMountCharge(picked);
			picked.addCD();
			return;
		}
		if (!GolemTypes.MODIFIERS.get().containsKey(modifier)) return;
		var mod = GolemTypes.MODIFIERS.get().get(modifier);
		// 技能可能属于坐骑本身，也可能属于骑在它身上的傀儡乘客：优先用客户端指定的所有者
		AbstractGolemEntity<?, ?> skillOwner = null;
		int lv = 0;
		var byId = sp.level().getEntity(this.owner);
		if (byId instanceof AbstractGolemEntity<?, ?> cand && (cand == golem || isRiderOf(golem, cand))) {
			int l = cand.getModifiers().getOrDefault(mod, 0);
			if (l > 0) {
				skillOwner = cand;
				lv = l;
			}
		}
		if (skillOwner == null) {
			int l = golem.getModifiers().getOrDefault(mod, 0);
			if (l > 0) {
				skillOwner = golem;
				lv = l;
			}
		}
		if (skillOwner == null) {
			// 必须递归：大型傀儡可以驮大型傀儡，人形又坐在上面。
			for (var e : golem.getIndirectPassengers()) {
				if (e instanceof AbstractGolemEntity<?, ?> p) {
					int l = p.getModifiers().getOrDefault(mod, 0);
					if (l > 0) {
						skillOwner = p;
						lv = l;
						break;
					}
				}
			}
			if (skillOwner == null) return;
		}
		if (mod instanceof ChargeHelper.Modifier charge) {
			if (golem.isInRangedMode()) return;
			var ins = new ChargeHelper.Instance(skillOwner, charge, lv);
			if (ins.isValid() && charge.canCharge(skillOwner, lv)) {
				view.chargeManager().startMountCharge(ins);
				ins.addCD();
			}
			return;
		}
		if (mod instanceof EarthquakeHelper.Modifier jump) {
			var ins = new EarthquakeHelper.Instance(skillOwner, jump, lv);
			if (ins.isValid()) {
				view.chargeManager().startMountJump(ins);
			}
		}
	}

}
