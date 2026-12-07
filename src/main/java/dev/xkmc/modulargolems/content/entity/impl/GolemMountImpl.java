package dev.xkmc.modulargolems.content.entity.impl;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.UUID;

public interface GolemMountImpl extends GolemImplBase {

	@Nullable
	default AbstractGolemEntity<?, ?> getGolemController() {
		var p = asGolem().getControllingPassenger();
		return p instanceof AbstractGolemEntity<?, ?> g ? g : null;
	}

	/** 是否有玩家正骑着我（区分"玩家操控"与"载着其它傀儡时的 AI 自主行动"）。 */
	@Nullable
	default Player getPlayerPassenger() {
		for (var e : asGolem().getPassengers()) {
			if (e instanceof Player p) return p;
		}
		return null;
	}

	default boolean hasPlayerPassenger() {
		return getPlayerPassenger() != null;
	}

	/**
	 * 体型相对该种类默认值的倍数（{@link #getScale()} 去掉「材质缺失时返回 1」的保护）。
	 * <p>
	 * 座位相关的计算全部以它为基准：用 GOLEM_SIZE 的绝对差值会被百分比体型升级放大得离谱
	 * （例如 +300% 会让 GOLEM_SIZE 从 3 跳到 12），而按倍数算就是朴素的比例。
	 */
	default double sizeScale() {
		return Math.max(0.0, asGolem().getScale() - 1.0);
	}

	/**
	 * 作为乘客时占用的座位数：基础 {@code 1} 座，体型每 +0.5 倍多占 1 座。
	 * 子类覆写给出各自的基础座位（大型傀儡 3、人形傀儡 1）。
	 */
	default double seatWeight() {
		return 1.0 + sizeScale() * 2.0;
	}

	/** 某实体作为乘客时占用的座位数，只算它自己。 */
	default double seatWeightOf(Entity e) {
		return e instanceof AbstractGolemEntity<?, ?> golem ? golem.seatWeight() : 1.0;
	}

	/**
	 * 傀儡组信息只存在物品上；放出来之后实体本身不带组。
	 * <p>
	 * 但「手持组内某只傀儡右键某个坐骑」时需要知道它原本属于哪个组、该骑在谁身上，
	 * 才能在落地后回到原来的位置。所以在放置时把这两项写进实体的持久化数据。
	 * <p>
	 * 用 {@code getPersistentData()} 而不是 synced data：这份信息只在服务端判断，
	 * 客户端用不到，没必要占同步带宽。
	 */
	String TAG_BOND_ID = "golem_bond_id";
	String TAG_BOND_ITEM_ID = "golem_bond_item_id";
	String TAG_BOND_RIDE_ON = "golem_bond_ride_on";

	default void setBondInfo(@Nullable UUID bondId, @Nullable UUID itemId, @Nullable UUID rideOn) {
		var data = asGolem().getPersistentData();
		if (bondId != null) data.putUUID(TAG_BOND_ID, bondId);
		else data.remove(TAG_BOND_ID);
		if (itemId != null) data.putUUID(TAG_BOND_ITEM_ID, itemId);
		else data.remove(TAG_BOND_ITEM_ID);
		if (rideOn != null) data.putUUID(TAG_BOND_RIDE_ON, rideOn);
		else data.remove(TAG_BOND_RIDE_ON);
	}

	@Nullable
	default UUID getBondId() {
		var data = asGolem().getPersistentData();
		return data.hasUUID(TAG_BOND_ID) ? data.getUUID(TAG_BOND_ID) : null;
	}

	@Nullable
	default UUID getBondItemId() {
		var data = asGolem().getPersistentData();
		return data.hasUUID(TAG_BOND_ITEM_ID) ? data.getUUID(TAG_BOND_ITEM_ID) : null;
	}

	@Nullable
	default UUID getBondRideOn() {
		var data = asGolem().getPersistentData();
		return data.hasUUID(TAG_BOND_RIDE_ON) ? data.getUUID(TAG_BOND_RIDE_ON) : null;
	}

}
