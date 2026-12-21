package dev.xkmc.modulargolems.content.entity.impl;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 犬形傀儡的座位布局与落座位置计算。
 * <p>
 * 放在 impl 里而不是实体类里：座位参数、容量装箱、渲染用偏移都集中在一处，
 * {@link DogGolemEntity} 只保留 Entity 回调的转发。
 */
public interface DogSeatImpl extends GolemMountImpl {

	/**
	 * 背部上表面在模型里的像素高度（模型坐标 y 向下，脚底在 24 像素处）。
	 * <p>
	 * 出处：{@code GolemEquipmentModels#createDogLayer} 里 {@code upper_body} 的
	 * pivot 是 {@code (-1, 14, -3)}、box 是 {@code addBox(-3,-3,-3, 8,6,7)}、{@code xRot = 90°}。
	 * 绕 X 轴转 90° 后「模型局部 z」变成「世界 y」，所以上表面 = {@code 14 - 4 = 10} 像素。
	 * <p>
	 * 和肩炮 {@code CannonPoseUtil} 同一套思路：全部用「模型像素 / 16」定义，
	 * 每个数字都精确对应模型上的一个位置，不用按体型反复试参数。
	 */
	double SEAT_BACK_PX = 11.0D;
	/** 模型脚底在模型坐标里的像素高度（原版狼模型高 24 像素）。 */
	double MODEL_FOOT_PX = 24.0D;

	/** 乘客相对背部上表面的额外下沉（格，模型空间）。正值往下压，避免悬在背上方。 */
	double SEAT_SINK = 0.2D;

	// ---- 座位布局参数（都在这里调，渲染层与 positionRider 共用同一份）----

	/** 前排座位数：主驾驶 1 个 + 左右两翼 2 个。 */
	int FRONT_SEATS = 3;
	/** 后排座位数（非泰坦体型的上限）。 */
	int BACK_SEATS = 4;
	/** 泰坦体型在后排额外增加的座位数。 */
	int TITAN_BACK_BONUS = 2;

	/**
	 * 体型达到这个倍数才把后排排成两列；否则单列排开。
	 * <p>
	 * 4.0 = 泰坦升级（+300% 体型）。普通体型升级（每次 +0.5 倍）不会触发两列。
	 */
	double TWO_COLUMN_SCALE = 4.0D;

	// ---- 体型放大时各类偏移的增幅（1.0 = 完全跟随体型，0.0 = 完全不跟随）----

	/**
	 * 座位<b>整体位置</b>（前后基准点、横向基准点）跟随体型的幅度。
	 * <p>
	 * 身体变大后背部整体也变大，所以基准点应该跟着移动，默认 1.0 完全跟随。
	 */
	double SCALE_POSITION = 0.0D;
	/**
	 * 座位<b>之间的间距</b>（左右列间距、前后排行距）跟随体型的幅度。
	 * <p>
	 * 间距不需要和身体一样等比放大：完全跟随会让泰坦体型的乘客拉得过于分散，
	 * 默认只跟 35%。觉得挤就调大，觉得散就调小。
	 */
	double SCALE_SPACING = -0.15D;
	/**
	 * 座位<b>高度偏移</b>（前后排高差、整体微调）跟随体型的幅度。
	 * <p>
	 * 基准高度由 {@link #ridingOffset()} 精确给出（已跟随体型），
	 * 这里只管那些手调的微调量。
	 */
	double SCALE_HEIGHT = 1.0D;
	/**
	 * 主驾驶前后位置跟随体型的幅度。
	 * <p>
	 * 主驾驶坐在脖子附近，那一小段随体型增长的比例和整个身体不一样：
	 * 完全跟随会让小体型太靠前、大体型太靠后。默认只跟 30%。
	 */
	double SCALE_DRIVER = 0.40D;

	/** 主驾驶的前后偏移（体宽倍数，正值朝前）。 */
	float DRIVER_Z = 0.2F;
	/** 前排两翼的前后偏移（体宽倍数）。 */
	float FRONT_Z = 0.10F;
	/** 前排两翼的横向偏移（体宽倍数）。 */
	float FRONT_SIDE = 0.30F;
	/**
	 * 所有座位的整体高度微调（格，会乘以体型倍数），负值下沉、正值抬高。
	 * <p>
	 * 基准高度来自 {@link #ridingOffset()}。穿模就调小这个值；浮空就调大。
	 * 改这一处对所有体型、前后排同时生效。
	 */
	float SEAT_HEIGHT_OFFSET = 0.0F;
	/** 前排相对后排的额外抬高（格），让主驾驶坐在背脊较高的一段上。 */
	float FRONT_LIFT = 0.0635F;

	/** 后排第一个座位的 z 起点（体宽倍数，正值朝前）。 */
	float BACK_Z = -0.6F;
	/** 后排两列的横向偏移（体宽倍数）。 */
	float BACK_SIDE = 0.2F;
	/** 后排相邻两排的前后间距（体宽倍数）。 */
	float BACK_PITCH = 0.6F;
	/** 后排相对前排的下沉量（格，会乘以体型倍数）。 */
	float BACK_DROP = 0.0F;

	/**
	 * 座位布局：
	 * <ul>
	 * <li>index 0 是主驾驶，坐在身体前沿（脖子/肩部那一段，比后面略高）。</li>
	 * <li>其余乘客在身后分左右两列，沿前后均匀铺开。</li>
	 * </ul>
	 * 两列是为了让泰坦体型下的乘客不挤成一长条：同排左右各一个，纵向只需一半的长度。
	 */
	record SeatPos(double x, double y, double z) {
	}

	/** 座位分配结果：坐哪一层、该层从第几座开始、占几座。 */
	record SeatSlot(boolean front, int start, int span) {
	}

	/** {@link #packSeats} 的结果：每个乘客的槽位 + 最后一人的槽位（供 canAddPassenger 用）。 */
	record Packed(SeatSlot[] slots, @Nullable SeatSlot last, double frontUsed, double backUsed) {
	}

	/**
	 * 座位基准高度：从脚底到背部上表面的模型距离，乘上体型倍数。
	 * <p>
	 * 推导（{@code LivingEntityRenderer#render} 的变换链）：
	 * <pre>
	 *   translate(0, -1.501, 0) → scale(getScale()) → scale(-1, -1, 1) → setupRotations
	 * </pre>
	 * 原版渲染链里那个 {@code translate(0, -1.501, 0)} 只是让脚底贴地的补偿量，
	 * 算「相对脚底」时它会完全抵消，所以净高度就是像素差 {@code (24 - 10) / 16 = 0.875} 格。
	 * 再乘 {@code getScale()} 才能跟上模型放大 —— 漏乘的话所有体型高度都一样，
	 * 体型越大乘客相对越低。
	 */
	default double ridingOffset() {
		return (MODEL_FOOT_PX - SEAT_BACK_PX) / 16.0D * asGolem().getScale() - SEAT_SINK;
	}

	/** 某个乘客当前应坐的本地偏移。{@code slot} 由 {@link #slotOf} 算出。 */
	default SeatPos seatPos(Entity rider) {
		var golem = asGolem();
		return seatPos(golem.getBbWidth(), golem.getScale(), seatBackCount(), slotOf(rider));
	}

	/**
	 * 某个座位槽的本地偏移。
	 * <p>
	 * 占多座的乘客取它所占那几格的<b>平均位置</b>，于是自然落在中间。
	 * <p>
	 * {@code backCount} 是后排<b>总座位数</b>：座位按这个数围绕 {@code BACK_Z} 对称铺开，
	 * 所以只有 1 个乘客时它会正好落在后排中心，而不是贴在起点上。
	 */
	private SeatPos seatPos(float width, double scale, int backCount, SeatSlot slot) {
		// 位置和间距用不同的体型增幅：位置跟着身体走，间距只跟一部分，避免大体型拉得过散。
		float posW = (float) (width * lerpScale(scale, SCALE_POSITION));
		float spacingW = (float) (width * lerpScale(scale, SCALE_SPACING));
		int span = Math.max(1, slot.span());
		double x = 0, z = 0;
		for (int i = 0; i < span; i++) {
			int index = slot.start() + i;
			// 主驾驶用单独的幅度：它坐在脖子那一小段，不该和整个身体等比放大。
			float w = slot.front() && index <= 0
					? (float) (width * lerpScale(scale, SCALE_DRIVER))
					: posW;
			SeatPos one = slotPos(w, spacingW, scale, backCount, slot.front(), index);
			x += one.x();
			z += one.z();
		}
		double y = (SEAT_HEIGHT_OFFSET + (slot.front() ? FRONT_LIFT : -BACK_DROP))
				* lerpScale(scale, SCALE_HEIGHT);
		return new SeatPos(x / span, y, z / span);
	}

	/**
	 * 把体型倍数按给定幅度缩放：{@code factor = 1} 完全跟随体型，{@code 0} 完全不跟随。
	 * <p>
	 * 用线性插值而不是乘方，是为了让「幅度」这个参数直观：0.35 就是只走 35% 的增量。
	 */
	private static double lerpScale(double scale, double factor) {
		return 1.0D + (scale - 1.0D) * factor;
	}

	/** 单格的本地偏移（未取平均）。{@code posW} 管基准位置，{@code spacingW} 管格间间距。 */
	private static SeatPos slotPos(float posW, float spacingW, double scale, int backCount, boolean front, int index) {
		if (front) {
			if (index <= 0) return new SeatPos(0, 0, posW * DRIVER_Z);
			double side = (index == 1 ? -1 : 1) * posW * FRONT_SIDE;
			return new SeatPos(side, 0, posW * FRONT_Z);
		}
		if (scale < TWO_COLUMN_SCALE) {
			int n = Math.max(1, backCount);
			double base = posW * BACK_Z;
			double offset = (index - (n - 1) / 2.0D) * spacingW * BACK_PITCH;
			return new SeatPos(0, 0, base - offset);
		}
		int rows = Math.max(1, (backCount + 1) / 2);
		int row = index / 2;
		int col = index % 2;
		double side = (col == 0 ? 1 : -1) * posW * BACK_SIDE;
		double base = posW * BACK_Z;
		double offset = (row - (rows - 1) / 2.0D) * spacingW * BACK_PITCH;
		return new SeatPos(side, 0, base - offset);
	}

	/** 把座位偏移应用到乘客身上；实体只负责决定要不要额外校正朝向。 */
	default void positionRiderBySeat(Entity rider, Entity.MoveFunction setPos) {
		var golem = asGolem();
		var seat = seatPos(rider);
		// seat 的量已经是世界尺度，直接相加，不再乘 scale。
		// 模型空间 -> 世界尺度的换算只发生在渲染层（/scale），这里重复缩放会让体型越大偏得越多。
		double dy = (rider instanceof AbstractGolemEntity<?, ?> g ? g.getRidingSink() : 0) + ridingOffset() + seat.y();
		Vec3 vec3 = new Vec3(seat.x(), 0, seat.z()).yRot(-golem.yBodyRot * ((float) Math.PI / 180F));
		setPos.accept(rider, golem.getX() + vec3.x, golem.getY() + dy, golem.getZ() + vec3.z);
	}

	/**
	 * 总座位数：默认 1 座，体型每 +0.5 倍多 1 座。
	 * <p>
	 * 于是 0 次升级 = 1、1 次 = 2、2 次 = 3、…、泰坦（+300%，即 4 倍）= 7 座。
	 */
	default double totalCapacity() {
		return 1.0D + sizeScale() * 2.0D + titanBackBonus();
	}

	/** 泰坦体型才有的额外后排座位数，其余体型为 0。 */
	private double titanBackBonus() {
		return asGolem().getScale() >= TWO_COLUMN_SCALE ? TITAN_BACK_BONUS : 0;
	}

	/**
	 * 前排容量：默认（无体型升级）0 座；有升级时先给 1 个主驾驶位，
	 * 泰坦体型才展开成「主驾驶 + 左右两翼」共 {@link #FRONT_SEATS} 座。
	 * <p>
	 * 两翼要占横向空间，体型不够时并排会互相穿模，所以只在泰坦体型下开放。
	 */
	default double frontCapacity() {
		double scale = asGolem().getScale();
		if (scale >= TWO_COLUMN_SCALE) return FRONT_SEATS;
		return scale > 1.0D ? 1 : 0;
	}

	/** 后排容量：总容量减去前排。前排只占 1 座（泰坦 3 座），剩下的都归后排。 */
	default double backCapacity() {
		return Math.max(0.0D, totalCapacity() - frontCapacity());
	}

	/**
	 * 按「先前排、后后排」的顺序给乘客装箱，两层各自独立限容。
	 * 前排只在泰坦体型存在（3 座），其余体型全部座位都在后排。
	 * <p>
	 * 独立限容是关键：和大型傀儡左右肩鞍一样，占多座的乘客必须整块塞进某一层，
	 * 不能跨层拼凑 —— 否则它会坐在两层交界处，看上去飘在空中。
	 * <p>
	 * 传 {@code extra} 表示「如果再加这一个乘客会怎样」，用于 {@code canAddPassenger}。
	 */
	default SeatSlot allocate(@Nullable Entity extra) {
		Packed packed = packSeats(extra);
		return packed == null ? null : packed.last();
	}

	/**
	 * 把现有乘客（外加可选的 {@code extra}）依次装箱到前排 / 后排，装不下返回 {@code null}。
	 * <p>
	 * 非泰坦体型时前排只有 1 座、后排也小，像大型傀儡这种一次占 3 座的乘客会两边都塞不进。
	 * 这时走 {@link #mergesLayers} 的通道：把前排座位并进后排池，让它整块坐到后排上。
	 */
	private Packed packSeats(@Nullable Entity extra) {
		boolean merge = mergesLayers(extra);
		int frontCap = merge ? 0 : (int) frontCapacity();
		int backCap = (int) backCapacity() + (merge ? (int) frontCapacity() : 0);
		List<Entity> ps = asGolem().getPassengers();
		SeatSlot[] slots = new SeatSlot[ps.size()];
		int front = 0, back = 0;
		for (int i = 0; i < ps.size(); i++) {
			int need = seatSlots(ps.get(i));
			if (front + need <= frontCap) {
				slots[i] = new SeatSlot(true, front, need);
				front += need;
			} else if (back + need <= backCap) {
				slots[i] = new SeatSlot(false, back, need);
				back += need;
			} else {
				return null;
			}
		}
		SeatSlot last = null;
		if (extra != null) {
			int need = seatSlots(extra);
			if (front + need <= frontCap) {
				last = new SeatSlot(true, front, need);
				front += need;
			} else if (back + need <= backCap) {
				last = new SeatSlot(false, back, need);
				back += need;
			} else {
				return null;
			}
		}
		return new Packed(slots, last, front, back);
	}

	/**
	 * 乘客实际占用的<b>整数</b>座位格数。
	 * <p>
	 * 容量判断和落座必须用同一个数：{@link #seatWeightOf} 是连续的（如 1.4），
	 * 但座位是按整格铺开的。之前容量判断用 1.4、落座用 ceil 后的 2，
	 * 于是泰坦前排 3 格能通过 2 个 1.4 座的乘客（2.8 ≤ 3），实际却占了 4 格 —— 模型重叠。
	 */
	default int seatSlots(Entity e) {
		return (int) Math.ceil(seatWeightOf(e));
	}

	/**
	 * 当前实际生效的后排座位数。
	 * <p>
	 * 并层时前排的座位被并进后排池，居中铺开也必须按并层后的总数算 ——
	 * 否则占满全部座位的乘客（如 3 座的大型傀儡骑 3 座的犬形）会按较小的数字铺开，
	 * 平均位置偏向一侧，表现为坐在最后一个座位上而不是正中。
	 */
	default int seatBackCount() {
		double front = frontCapacity();
		double back = backCapacity();
		return (int) (mergesLayers(null) ? back + front : back);
	}

	private boolean mergesLayers(@Nullable Entity extra) {
		if (asGolem().getScale() >= TWO_COLUMN_SCALE) return false;
		int cap = Math.max((int) frontCapacity(), (int) backCapacity());
		if (extra != null && seatSlots(extra) > cap) return true;
		for (var e : asGolem().getPassengers()) {
			if (seatSlots(e) > cap) return true;
		}
		return false;
	}

	/** 某个乘客坐在哪一层、第几座、占几座。找不到时退回前排首座，避免渲染取到 null。 */
	default SeatSlot slotOf(Entity rider) {
		Packed packed = packSeats(null);
		if (packed != null) {
			int index = asGolem().getPassengers().indexOf(rider);
			if (index >= 0) {
				SeatSlot slot = packed.slots()[index];
				if (slot != null) return slot;
			}
		}
		// 兜底：装不下时退回后排首座，至少不会取到 null。
		return new SeatSlot(false, 0, 1);
	}

}
