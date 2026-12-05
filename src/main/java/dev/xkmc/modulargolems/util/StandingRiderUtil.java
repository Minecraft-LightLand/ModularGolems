package dev.xkmc.modulargolems.util;

import net.minecraft.world.entity.Entity;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * 正在以「站姿」渲染的乘客。
 * <p>
 * 大型傀儡双肩鞍的中间位要求乘客站着，但模型动画（尤其是女仆模型包里自带的脚本）
 * 直接读 {@code Entity#getVehicle()} 判断要不要摆骑乘姿势，完全不看坐骑的
 * {@code shouldRiderSit()}。所以只能在渲染这一小段时间里把它伪装成「没在骑」，
 * 渲染结束立刻移除 —— 位置计算（{@code positionRider}）不受影响。
 */
public final class StandingRiderUtil {

	private static final Set<Entity> STANDING =
			Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

	private StandingRiderUtil() {
	}

	public static void push(Entity rider) {
		STANDING.add(rider);
	}

	public static void pop(Entity rider) {
		STANDING.remove(rider);
	}

	public static boolean isStanding(Entity rider) {
		return STANDING.contains(rider);
	}

}