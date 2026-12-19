package dev.xkmc.modulargolems.content.entity.impl;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.content.item.ranged.GolemSaddleItem;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * 大型傀儡的肩鞍座位分配与落座位置计算。
 * <p>
 * 放在 impl 里而不是实体类里：左右肩鞍容量、中间站立位、渲染用偏移都集中在一处，
 * {@link MetalGolemEntity} 只保留 Entity 回调的转发。
 */
public interface MetalSeatImpl extends GolemMountImpl {

	/** 正常体型（scale=1）的座位高度系数（相对 bbHeight）。 */
	double SEAT_RATIO_BASE = 0.71D;
	/** 体型每 +1（getScale 增量）时座位高度系数的增量。 */
	double SEAT_RATIO_PER_SCALE = 0.06D;
	/** 同一侧相邻座位的最大前后间距（格）。避免泰坦体型时按 width*0.45 拉得过开。 */
	float MAX_SEAT_PITCH = 0.8F;
	/** 左右座位相对身体中线的横向比例（越大越往外，缓解与大型傀儡头部穿模）。 */
	float SIDE_SEAT_X = 0.45F;
	/** 左右座位横向偏移的上限（格），避免大体型时被 body 宽度拉得过远。 */
	float MAX_SIDE_X = 2.0F;
	/** 双肩鞍时中间"站立位"相对普通座位的高度增量（格）。 */
	float CENTER_SEAT_STAND_Y = 0.2F;

	/** 双肩鞍时中间站立位的往后偏移（每点体型，格；负方向朝后）。 */
	float CENTER_SEAT_Z_PER_SCALE = 0.2F;
	/** 座位高度系数上限（泰坦等超大体型不要超过这个，否则乘客偏高）。 */
	double SEAT_RATIO_MAX = 0.765D;

	/**
	 * 座位在实体本地坐标中的横向/前后偏移。
	 * 实体朝向 +Z 时 +X 是它的左手侧，所以左侧座位取正 X。
	 */
	record SeatOffset(float x, float y, float z) {
	}

	/** 装箱中间结果：落在哪一侧、从第几座开始、占几座。center 为 true 时用中间站立位。 */
	record SeatSlot(boolean center, boolean left, double start, double span) {
	}

	/** {@link #packSeats} 的结果：每个乘客的槽位 + 两侧实际用量（用于居中）。 */
	record Packed(SeatSlot[] slots, @Nullable SeatSlot extra, double leftUsed, double rightUsed) {
	}

	private MetalGolemEntity metal() {
		return (MetalGolemEntity) asGolem();
	}

	/**
	 * 座位高度系数随体型变化：正常 0.71，体型升级 x2≈0.73，泰坦≈0.765（按 getScale 线性插值）。
	 * 想微调就改 {@link #SEAT_RATIO_BASE} / {@link #SEAT_RATIO_PER_SCALE}。
	 */
	default double ridingOffset() {
		double ratio = SEAT_RATIO_BASE + SEAT_RATIO_PER_SCALE * (metal().getScale() - 1.0D);
		ratio = Mth.clamp(ratio, SEAT_RATIO_BASE, SEAT_RATIO_MAX);
		return metal().getBbHeight() * ratio;
	}

	/**
	 * 每个肩鞍提供的座位数：默认 1 座，体型每过一整档 +1 座（向上取整）。
	 * 没装肩鞍返回 0。
	 */
	default double saddleSeats(ItemStack stack) {
		// ceil 而不是直接取 getScale()：体型 1.33 也要能坐 2 个占 1 座的乘客。
		// 减 1e-4 避开浮点误差，保证体型正好为 1 时仍是 1 座。
		return stack.getItem() instanceof GolemSaddleItem ? Math.max(1.0, Math.ceil(metal().getScale() - 1e-4)) : 0;
	}

	/**
	 * 总座位数：左右肩鞍各自提供，两边都装了再加一个固定的中间站立位（不随体型增加）。
	 */
	default double getSaddleSeats() {
		double left = saddleSeats(metal().getLeftShoulder().getItem());
		double right = saddleSeats(metal().getRightShoulder().getItem());
		return left + right + (left > 0 && right > 0 ? 1 : 0);
	}

	/**
	 * 中间站立位允许落座的最大座数：与<b>单边肩鞍</b>的座位数一致。
	 * <p>
	 * 单边 1 座时中间只收占 1 座的乘客，单边 4 座（泰坦）时中间也能收占 4 座的。
	 * 但中间位本身永远只有 1 个位置：不会因为坐了个占 N 座的乘客就变成 N 座，
	 * 也不消耗左右肩鞍的容量 —— 只是让大体型傀儡也能站上来，且只能站一个。
	 */
	default double centerSeatMaxWeight() {
		double left = saddleSeats(metal().getLeftShoulder().getItem());
		double right = saddleSeats(metal().getRightShoulder().getItem());
		return Math.max(left, right);
	}

	/**
	 * 把 {@code ps} 依次装箱到左右肩鞍与中间站立位，装不下就返回 {@code null}。
	 * <p>
	 * {@code extra} 非空时先装 {@code ps} 再把 {@code extra} 也装进去，用于判断"再加这一个行不行"。
	 * 装箱结果按 {@code ps} 的顺序返回（{@code extra} 的结果单独返回），位置留到调用方再算。
	 */
	private Packed packSeats(List<Entity> ps, @Nullable Entity extra) {
		double leftCount = saddleSeats(metal().getLeftShoulder().getItem());
		double rightCount = saddleSeats(metal().getRightShoulder().getItem());
		boolean hasCenter = leftCount > 0 && rightCount > 0;
		// 中间位能收多大的乘客跟着单边肩鞍走：单边 1 座收 1 座，单边 4 座收 4 座。
		double centerMax = Math.max(leftCount, rightCount);
		SeatSlot[] slots = new SeatSlot[ps.size()];
		double leftUsed = 0, rightUsed = 0;
		boolean centerUsed = false;
		for (int i = 0; i < ps.size(); i++) {
			double need = seatWeightOf(ps.get(i));
			if (hasCenter && !centerUsed && need <= centerMax) {
				centerUsed = true;
				slots[i] = new SeatSlot(true, false, 0, need);
				continue;
			}
			boolean canLeft = leftCount > 0 && leftUsed + need <= leftCount;
			boolean canRight = rightCount > 0 && rightUsed + need <= rightCount;
			// 两侧都装得下时优先已用较少的一侧，让两边坐得均匀。
			if (canLeft && (!canRight || leftUsed <= rightUsed)) {
				slots[i] = new SeatSlot(false, true, leftUsed, need);
				leftUsed += need;
			} else if (canRight) {
				slots[i] = new SeatSlot(false, false, rightUsed, need);
				rightUsed += need;
			} else {
				// 装不下：这一份装箱作废。
				return null;
			}
		}
		SeatSlot extraSlot = null;
		if (extra != null) {
			double need = seatWeightOf(extra);
			if (hasCenter && !centerUsed && need <= centerMax) {
				extraSlot = new SeatSlot(true, false, 0, need);
			} else {
				boolean canLeft = leftCount > 0 && leftUsed + need <= leftCount;
				boolean canRight = rightCount > 0 && rightUsed + need <= rightCount;
				if (canLeft && (!canRight || leftUsed <= rightUsed)) {
					extraSlot = new SeatSlot(false, true, leftUsed, need);
					leftUsed += need;
				} else if (canRight) {
					extraSlot = new SeatSlot(false, false, rightUsed, need);
					rightUsed += need;
				} else {
					return null;
				}
			}
		}
		return new Packed(slots, extraSlot, leftUsed, rightUsed);
	}

	/**
	 * 给当前每个乘客分配座位，按 {@code getPassengers()} 的顺序装箱。
	 * <p>
	 * 中间站立位只有 1 个位置，允许占 {@link #centerSeatMaxWeight()} 座以内的乘客（先到先得，只坐一个）；
	 * 其余乘客在左右肩鞍之间轮流挑「剩余容量还装得下」的一侧。一个占 N 座的乘客会一次占掉 N 个座位，
	 * 所以不会出现「占 2 座的乘客被塞进只有 1 座的中间位、两侧却空着」。
	 */
	default Map<Entity, SeatOffset> allocateSeats() {
		List<Entity> ps = metal().getPassengers();
		Packed packed = packSeats(ps, null);
		Map<Entity, SeatOffset> ans = new IdentityHashMap<>();
		if (packed == null) return ans;
		float width = metal().getBbWidth();
		float sideX = Math.min(width * SIDE_SEAT_X, MAX_SIDE_X);
		for (int i = 0; i < ps.size(); i++) {
			SeatSlot s = packed.slots()[i];
			if (s == null) continue;
			ans.put(ps.get(i), seatOffsetOf(s, packed, sideX, width));
		}
		return ans;
	}

	private SeatOffset seatOffsetOf(SeatSlot s, Packed packed, float sideX, float width) {
		if (s.center()) {
			return new SeatOffset(0, CENTER_SEAT_STAND_Y, -CENTER_SEAT_Z_PER_SCALE * metal().getScale());
		}
		double used = s.left() ? packed.leftUsed() : packed.rightUsed();
		return sideSeat(s.start(), s.span(), used, s.left() ? sideX : -sideX, width);
	}

	/**
	 * 某个乘客坐在哪个座位。座位按 {@link #allocateSeats()} 的装箱结果分配。
	 * <p>
	 * 装箱失败（座位不够）时不退回到「左侧第一格」：那会让所有装不下的人叠在同一个点上。
	 * 改为按「该乘客在列表里的序号」依次往外排，至少保证彼此不重合 —— 正常流程下
	 * {@code canAddPassenger} 会先挡住超载，这个分支只在肩鞍刚被取下的那一 tick 用到。
	 */
	default SeatOffset getSeatOffset(Entity rider) {
		SeatOffset seat = allocateSeats().get(rider);
		if (seat != null) return seat;
		int index = Math.max(0, metal().getPassengers().indexOf(rider));
		float width = metal().getBbWidth();
		float sideX = Math.min(width * SIDE_SEAT_X, MAX_SIDE_X);
		// 左右交替摊开，间距取半个身位，避免重叠。
		double side = (index % 2 == 0 ? 1 : -1) * sideX;
		return new SeatOffset((float) side, 0, -index * Math.min(width * 0.45F, MAX_SEAT_PITCH) * 0.5F);
	}

	/**
	 * 一侧肩鞍上的座位位置。
	 * <p>
	 * 该侧共 {@code count} 个座位，从 {@code start} 开始占 {@code span} 个时，取这几格的
	 * <b>中心</b> 而不是起点：占 2 座的乘客应该坐在两格中间，否则视觉上会偏向一侧。
	 */
	private SeatOffset sideSeat(double start, double span, double count, float sideX, float width) {
		// 间距不再直接按体型宽度线性放大：体型很大（泰坦）时 width*0.45 会把座位拉得过开。
		float pitch = Math.min(width * 0.45F, MAX_SEAT_PITCH);
		// 占位中心 - 整边中心；写成 start + span/2 - count/2 才能容纳 count=1.5 这种半座。
		double z = count <= 1 ? 0 : (start + span / 2 - count / 2) * pitch;
		return new SeatOffset(sideX, 0, (float) z);
	}

	/** 现有乘客 + 新来的这一个能否全部装进左右肩鞍。 */
	default boolean canSeat(Entity rider) {
		MetalGolemEntity golem = metal();
		if (!golem.hasGolemSaddle()) return false;
		if (!(rider instanceof Player) && !(rider instanceof AbstractGolemEntity<?, ?>)) return false;
		// 直接问装箱：只有「现有的所有乘客 + 新来的这一个」能全部塞进各边才算数。
		// 之前这里只看总量（Σ ≤ 总座位），和装箱的按边贪心不是同一套判断：
		// 总量够、但每一边的剩余都装不下它，就会被准入却分不到座位 → 飘在空中。
		return packSeats(golem.getPassengers(), rider) != null;
	}

	/** 把座位偏移应用到乘客身上；实体只负责决定要不要额外校正朝向。 */
	default void positionRiderBySeat(Entity rider, Entity.MoveFunction setPos) {
		MetalGolemEntity golem = metal();
		var seat = getSeatOffset(rider);
		// 座位偏移必须跟着身体朝向一起转：否则傀儡转身时乘客留在世界里的固定方向，
		// 表现为玩家一转头视角就绕着傀儡打转。
		Vec3 local = new Vec3(seat.x(), 0, seat.z()).yRot(-golem.yBodyRot * ((float) Math.PI / 180F));
		// 中间站立位是<b>站</b>姿，不能再叠加乘客自己的骑坐下沉量：
		// getMyRidingOffset() 是坐在鞍上时为了贴合马背而往下压的量，站姿照加就会把脚压进肩鞍里。
		double riderOffset = isCenterSeat(rider) ? 0 : (rider instanceof AbstractGolemEntity<?, ?> g ? g.getRidingSink() : 0);
		setPos.accept(rider, golem.getX() + local.x,
				golem.getY() + riderOffset + ridingOffset() + seat.y(), golem.getZ() + local.z);
	}

	/**
	 * 是否是双肩鞍时中间的站立位。
	 * <p>
	 * 与 {@link #packSeats} 的分配一致：中间位给列表里第一个不超过
	 * {@link #centerSeatMaxWeight()} 座的乘客。超过这个座数的会跳过它去左/右肩鞍。
	 */
	default boolean isCenterSeat(Entity rider) {
		if (saddleSeats(metal().getLeftShoulder().getItem()) <= 0) return false;
		if (saddleSeats(metal().getRightShoulder().getItem()) <= 0) return false;
		// 与 {@link #packSeats} 保持一致：第一个不超过中间位上限的乘客占据中间位。
		for (Entity p : metal().getPassengers()) {
			if (seatWeightOf(p) > centerSeatMaxWeight()) continue;
			return p == rider;
		}
		return false;
	}

}
