package dev.xkmc.modulargolems.content.modifier.special;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import org.jetbrains.annotations.Nullable;

/**
 * 玩家操控骑乘时，从「坐骑本身 + 骑在它身上的所有傀儡」里挑一个可用的冲锋/大跳技能。
 * <p>
 * 先坐骑自己，再按乘客顺序；谁先有冷却好的就用谁。
 * <p>
 * <b>必须递归</b>：大型傀儡可以驮大型傀儡，人形又坐在上面。只遍历一层的话，
 * 「乘客的乘客」的技能玩家永远用不了。
 */
public final class RideSkillPick {

	private RideSkillPick() {
	}

	@Nullable
	public static ChargeHelper.Instance charge(AbstractGolemEntity<?, ?> mount) {
		ChargeHelper.Instance ins = ChargeHelper.findInstance(mount);
		if (ins != null) return ins;
		for (var e : mount.getIndirectPassengers()) {
			if (e instanceof AbstractGolemEntity<?, ?> p) {
				ins = ChargeHelper.findInstance(p);
				if (ins != null) return ins;
			}
		}
		return null;
	}

	@Nullable
	public static EarthquakeHelper.Instance jump(AbstractGolemEntity<?, ?> mount) {
		EarthquakeHelper.Instance ins = EarthquakeHelper.findMountInstance(mount);
		if (ins != null) return ins;
		for (var e : mount.getIndirectPassengers()) {
			if (e instanceof AbstractGolemEntity<?, ?> p) {
				ins = EarthquakeHelper.findMountInstance(p);
				if (ins != null) return ins;
			}
		}
		return null;
	}

}
