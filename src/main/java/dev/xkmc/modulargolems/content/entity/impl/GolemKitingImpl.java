package dev.xkmc.modulargolems.content.entity.impl;

import dev.xkmc.modulargolems.content.capability.GolemKitingMode;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.goals.GolemMoveControl;
import dev.xkmc.modulargolems.content.entity.mode.GolemModes;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.util.GolemTargetUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 拉扯（kiting）策略：决定傀儡该往哪个方向退、退不动时往哪突围。
 * <p>
 * 只看 MC 自己的寻路与方块，不依赖具体傀儡形态，因此三种傀儡共用这一份默认实现。
 * 判定统一用 {@link #clearAt}（方向开阔度）这一把尺，避免「后退」「突围」各用一套标准互相打架。
 */
public interface GolemKitingImpl extends GolemAttackModeImpl {

	/** 主人在候选落点附近多近算「挡住」：再退就要撞上 / 越过主人。 */
	double OWNER_CLEARANCE = 6.0;
	/** 落点离主人多近算「退到主人身上」，直接不给这个方向。 */
	double OWNER_BLOCK = 2.0;
	/** 允许后撤拉扯所需的最小攻击触及距离（格）：触及距离更短的傀儡/武器一味贴脸，退了也打不着。 */
	double RETREAT_MIN_REACH = 2.4;
	/** 开阔度判定半径（格）：这个距离内没有怪就算这个方向是通的。 */
	double CLEAR_RANGE = 6.0;
	/** 侧方威胁权重的作用半径（格）：这个距离内的敌人把后撤方向往反侧推开。 */
	double THREAT_RANGE = 8.0;
	/** 主目标在斥力里的额外权重。取 0：它的距离权重本来就最大，再加权会让合力塌回正后方。 */
	double THREAT_TARGET_BIAS = 0.0;
	/** 侧方威胁在方向评分里的增益：每偏离合力方向 1 弧度（约 57°）扣这么多分。 */
	double THREAT_WEIGHT = 4.0;
	/**
	 * 近战贴身时允许的最大侧偏角（弧度）。格挡式后撤只用小角度侧移，
	 * 侧方绕行交给 {@link #tickLateral}，两者各管一段距离。
	 */
	double MELEE_SWAY = Math.toRadians(25.0);
	/** 远程模式允许的最大侧偏角（弧度）：远程可以把侧移开得很大，能绕到完全侧向。 */
	double RANGED_SWAY = Math.toRadians(60.0);
	/**
	 * 判定「被怪堆围住」所需的贴身敌人数。达到这个数量才认为是围困，
	 * 单个贴脸的怪不算 —— 那种情况正常后撤就行。
	 */
	int SURROUND_MIN = 3;
	/** 贴身判定半径（格）：这个距离内的可攻击目标算「逼上来了」。 */
	double SURROUND_RANGE = 3.5;
	/** 候选落点的开阔度至少要比原地好这么多，才值得退。 */
	double CLEAR_GAIN = 0.1;
	/** 朝同一个突围方向冲了这么多 tick 还是被围住，才允许换一次方向（顶到墙角）。 */
	int BREAKOUT_SWITCH_TICKS = 40;
	/** 后撤方向探测距离（格）：先看 2 格，走不通再看 1 格。 */
	double RETREAT_PROBE = 2.0;
	double RETREAT_PROBE_SHORT = 1.0;
	/** 活动范围边缘留出的余量（格），避免拉扯到回传距离边上被传回去。 */
	double RETREAT_RANGE_MARGIN = 1.0;
	/** 活动范围软边宽度（格）：进入这个范围后就越远越优先往回收。 */
	double RETREAT_RANGE_SOFT = 6.0;

	/** 扫描的方向数。 */
	int DIRECTION_COUNT = 16;
	/** 被排除的方向的评分：低于任何合法候选。 */
	double INVALID_SCORE = -1.0E9;

	/**
	 * 一次拉扯扫描的中间结果。接口字段是常量，可变状态放这里。
	 * <p>
	 * 全部是绝对量（格数 / 世界方向），没有「相对当前帧才成立」的缓存，
	 * 因此 {@link #pickRetreatDir} 内部会重扫一遍也不会读错东西。
	 */
	final class Scan {
		/**
		 * 已锁定的突围方向：一旦选定就<b>一直朝它冲</b>，直到 {@link #isSurrounded} 转假。
		 * 中途不重算，否则怪一动方向就换，看起来像原地抽搐。
		 */
		@Nullable
		Vec3 chargeDir;
		/** 朝 {@link #chargeDir} 已经冲了多少 tick，用于判断是否顶在墙角该换方向。 */
		int chargeTick;
	}

	/**
	 * 每个傀儡一份扫描状态：按实体存放，避免写进数据同步。
	 * <p>
	 * {@link WeakHashMap} 只用来让实体卸载后不阻止回收；不能让扫描逻辑依赖它的回收时机
	 * （被回收只是换方向时多绕几 tick，不会有别的影响）。注意 {@code WeakHashMap} 按
	 * {@code equals} 比较，实体不要拿长久存活的 Entity 当键。
	 */
	Map<AbstractGolemEntity<?, ?>, Scan> KITING_SCAN = new WeakHashMap<>();

	default Scan scan() {
		return KITING_SCAN.computeIfAbsent(asGolem(), e -> new Scan());
	}

	/** 实体移除时清掉扫描缓存（由 {@code AbstractGolemEntity#remove} 调用）。 */
	default void clearKitingScan() {
		KITING_SCAN.remove(asGolem());
	}

	/** 拉扯模式：默认按实体距离属性；始终 = 不受最小触及距离限制；禁用 = 死战不退。 */
	default GolemKitingMode getKitingMode() {
		var entry = asGolem().getConfigEntry(null);
		return entry == null ? GolemKitingMode.DEFAULT : GolemKitingMode.get(entry.kitingMode);
	}

	/**
	 * 这一帧该不该拉扯（而不是贴上去打）。
	 * <p>
	 * {@code reach} 是攻击触及距离：默认只在 {@code reach > RETREAT_MIN_REACH} 时才允许
	 * 「太近就后撤」，短触及距离的傀儡退了也够不着，只会一味贴脸。{@code ALWAYS} 只取消这个
	 * 最小触及距离限制，仍然只在目标进入 {@code reach - 0.5} 后才后退，避免退到打不到目标。
	 * 普通近战与近战 HOLD 武器共用这一条。
	 */
	default boolean shouldKite(double dist, double reach) {
		boolean always = getKitingMode() == GolemKitingMode.ALWAYS;
		return (dist < reach - 0.5 && (always || reach > RETREAT_MIN_REACH))
				|| shouldAvoidMelee();
	}

	/** 执行一次拉扯：退回 {@code false} 表示这一帧应该改成贴近追击。 */
	default boolean tickKiting(LivingEntity target, double dist, double end) {
		if (getKitingMode() == GolemKitingMode.DISABLED) return false;
		var self = asGolem();
		if (!self.getNavigation().isDone()) self.getNavigation().stop();

		List<LivingEntity> targets = collectNearbyTargets();
		Scan scan = scan();
		// 近战贴身时后撤是原地格挡，速度减半；远程模式满速。ALWAYS 仍按近战拉扯处理，
		// 不再因为模式本身获得满速/大角度侧退，避免刚进入触及距离就被推远。
		boolean hasRange = shouldAvoidMelee();

		// 被怪堆围住：锁定一个方向一直冲，直到不再被围。
		// 方向只在「刚被围上」或「换个向挤了这么久还是没挤开」时才定，中途不重算 ——
		// 怪一动就换方向会变成原地打转。
		if (isSurrounded(targets, target)) return chargeOut(target, targets);

		scan.chargeDir = null;

		double baseClear = clearAt(self.getX(), self.getZ(), targets);
		Vec3 dir = pickRetreatDir(target, targets, threatRepulsion(target, targets));
		if (dir != null) moveIn(dir, hasRange ? 1.0F : 0.5F);
		else if (!tickLateral(target, targets)) {
			// 扇形内全不可退、也侧不开：朝目标方向贴上去（突围逻辑由上面的围困判定接走）。
			Vec3 out = new Vec3(target.getX() - self.getX(), 0, target.getZ() - self.getZ());
			if (out.lengthSqr() < 1.0E-4) return false;
			moveIn(out.normalize(), 1.0F);
		}
		return true;
	}

	/**
	 * 是否被怪堆围住：贴身（{@link #SURROUND_RANGE}）内至少 {@link #SURROUND_MIN} 个可攻击目标。
	 * 只算「逼上来」的，远处那几只不算 —— 三只远远看着的怪不算合围。
	 */
	default boolean isSurrounded(List<LivingEntity> targets, LivingEntity target) {
		var self = asGolem();
		int near = 0;
		for (LivingEntity e : targets) {
			if (e == self) continue;
			double dx = e.getX() - self.getX();
			double dz = e.getZ() - self.getZ();
			double dy = e.getY() - self.getY();
			if (dx * dx + dz * dz + dy * dy > SURROUND_RANGE * SURROUND_RANGE) continue;
			if (++near >= SURROUND_MIN) return true;
		}
		return false;
	}

	/**
	 * 朝锁定的突围方向一直冲，直到不被围住。
	 * <p>
	 * 方向只在两个时机重新挑：刚被围上（{@code chargeDir == null}），
	 * 或者朝当前方向冲了 {@link #BREAKOUT_SWITCH_TICKS} tick 仍然被围（顶到墙角）。
	 * 其余时间<b>不重算</b>：每 tick 用怪的位置重算的话，怪一挪方向就变，
	 * 表现为在原地左右抽搐而不是冲出去。
	 */
	default boolean chargeOut(LivingEntity target, List<LivingEntity> targets) {
		Scan scan = scan();
		if (scan.chargeDir == null) {
			scan.chargeDir = pickBreakoutDir(null, targets);
			scan.chargeTick = 0;
		} else if (++scan.chargeTick > BREAKOUT_SWITCH_TICKS) {
			// 顶满一个换向周期还没挤开：排除当前方向另选一个。仍然只换一次，不是随机换。
			scan.chargeTick = 0;
			Vec3 next = pickBreakoutDir(scan.chargeDir, targets);
			if (next != null) scan.chargeDir = next;
		}
		Vec3 out = scan.chargeDir;
		if (out == null) {
			// 没有任何能站的方向：朝目标硬挤（原版这里是 strafe(1, 0)，即朝目标方向）
			out = new Vec3(target.getX() - asGolem().getX(), 0, target.getZ() - asGolem().getZ());
			if (out.lengthSqr() < 1.0E-4) return false;
		}
		moveIn(out.normalize(), 1.0F);
		return true;
	}

	/**
	 * 侧移（横移绕行）：挑一个比当前更空旷的侧向落点，横过去。
	 * <p>
	 * 后撤方向本身只在小角度内摆动（{@link #MELEE_SWAY} / {@link #RANGED_SWAY}），
	 * 因为偏得太多就从远离目标变成横向平移，回头看像「原地左右蹭」。
	 * 真正的大幅侧行放在这里：横着走到一个更空旷的位置，再继续退 ——
	 * 这就是怪从侧面摸上来时该做的绕行。
	 * <p>
	 * 每个候选落点都在 <b>世界坐标</b> 上量开阔度，而不是沿后撤方向的投影：
	 * 单目标时沿主轴投影处处相等，一个 22.5° 的侧移会被判成「没有改善」而永远不走。
	 *
	 * @return {@code true} 表示这一帧已经横移，不需要再做后撤
	 */
	default boolean tickLateral(LivingEntity target, List<LivingEntity> targets) {
		var self = asGolem();
		double bx = self.getX() - target.getX();
		double bz = self.getZ() - target.getZ();
		double bl = Math.sqrt(bx * bx + bz * bz);
		if (bl < 1.0E-4) return false;
		bx /= bl;
		bz /= bl;
		// 两侧法线：(-bz, bx) 与 (bz, -bx)。往哪边侧由威胁决定 —— 走合力更小的一侧，
		// 没有侧敌时两侧等价，固定走一侧。不再按计时器随机换边：那正是当初被判为
		// 「无意义侧移」而删掉的东西，没有侧敌时只会让傀儡左右乱晃。
		double nx = -bz, nz = bx;
		Vec3 rep = threatRepulsion(target, targets);
		if (rep.x * nx + rep.z * nz > 0) {
			nx = -nx;
			nz = -nz;
		}
		double baseClear = clearAt(self.getX(), self.getZ(), targets);
		Vec3 best = null;
		double bestClear = baseClear;
		// 先看小侧偏（22.5°），再看大侧偏（45°）：小角度够用就不绕大圈
		for (double angle : new double[]{Math.PI / 8, Math.PI / 4}) {
			double cs = Math.cos(angle), sn = Math.sin(angle);
			double dx = bx * cs + nx * sn;
			double dz = bz * cs + nz * sn;
			double px = self.getX() + dx * RETREAT_PROBE;
			double pz = self.getZ() + dz * RETREAT_PROBE;
			if (!canStandAt(px, pz)) continue;
			if (!pathClear(new Vec3(dx, 0, dz), RETREAT_PROBE)) continue;
			double clear = clearAt(px, pz, targets);
			if (clear > bestClear + CLEAR_GAIN) {
				bestClear = clear;
				best = new Vec3(dx, 0, dz);
			}
		}
		if (best == null) return false;
		moveIn(best, 0.5F);
		return true;
	}

	/**
	 * 把世界方向换算成相对朝向的 strafe(forward, right) 并交给移动控制器（允许 1 格台阶）。
	 * <p>
	 * {@link AbstractGolemEntity} 构造器里固定装 {@link GolemMoveControl}，子类都不覆盖移动控制器，
	 * 所以这里直接强转：原版 {@code MoveControl.strafe(forward, right)} 会因脚部那格不是 WALKABLE
	 * 而把方向改成正前方（退上台阶时表现为往目标方向冲）。
	 */
	default void moveIn(Vec3 dir, float mag) {
		var self = asGolem();
		double yaw = Math.toRadians(self.getYRot());
		double sin = Math.sin(yaw), cos = Math.cos(yaw);
		float fwd = (float) (-dir.x * sin + dir.z * cos) * mag;
		float right = (float) (dir.x * cos + dir.z * sin) * mag;
		((GolemMoveControl) self.getMoveControl()).strafeAllowStep(fwd, right);
	}

	/**
	 * 挑一个安全的拉扯方向：扫 16 个方向评分，并<b>内部完成验证</b>（站立 / 主人 / 路径 / 开阔度提升）。
	 * 用与选择相同的 probe 验证，避免「pick 用 1 格选、isSafe 用 2 格否」的不一致。
	 * 全都不行返回 null（交给 {@link #tickLateral} 侧绕）。
	 */
	@Nullable
	default Vec3 pickRetreatDir(LivingEntity target) {
		List<LivingEntity> targets = collectNearbyTargets();
		return pickRetreatDir(target, targets, threatRepulsion(target, targets));
	}

	/**
	 * {@link #pickRetreatDir(LivingEntity)} 的主体：{@code targets} 与 {@code repulsion}
	 * 由调用方一次算好传入，避免同一帧重复扫描实体。
	 *
	 * @param repulsion 附近敌人的归一化斥力合力，见 {@link #threatRepulsion}
	 */
	@Nullable
	default Vec3 pickRetreatDir(LivingEntity target, List<LivingEntity> targets, Vec3 repulsion) {
		var self = asGolem();
		Player owner = self.getOwner();
		Vec3 center = getMode() == GolemModes.FREE_WANDER ? null : getTargetPos();
		double limit = getRetreatLimit();
		double baseClear = clearAt(self.getX(), self.getZ(), targets);
		double sway = shouldAvoidMelee() ? RANGED_SWAY : MELEE_SWAY;
		for (double probe : new double[]{RETREAT_PROBE, RETREAT_PROBE_SHORT}) {
			Vec3 best = null;
			double bestScore = INVALID_SCORE;
			for (int i = 0; i < DIRECTION_COUNT; i++) {
				double a = Math.PI * 2 * i / DIRECTION_COUNT;
				double dx = Math.cos(a), dz = Math.sin(a);
				// 只要在后撤方向附近摆动：偏太多就从「后退」变成「横着走」
				double yawOff = Math.abs(Math.atan2(dx * repulsion.z - dz * repulsion.x, dx * repulsion.x + dz * repulsion.z));
				if (yawOff > sway) continue;
				double score = scoreRetreatDir(dx, dz, yawOff, owner, center, limit, probe, targets, baseClear);
				if (score > bestScore) {
					bestScore = score;
					best = new Vec3(dx, 0, dz);
				}
			}
			if (best != null && isSafeRetreat(best, probe, targets, baseClear)) return best;
		}
		// 扇形内全不可退：交给 tickLateral 侧绕；连侧绕都不可行时才朝目标贴上去。
		return null;
	}

	/**
	 * 选出的方向是否值得退：落点能站、不贴主人、不撞墙，且比原地更空旷。
	 * <p>
	 * 开阔度按<b>落点</b>量（不是按方向），与 {@link #scoreRetreatDir} 用同一把尺。
	 */
	default boolean isSafeRetreat(Vec3 dir, double probe, List<LivingEntity> targets, double baseClear) {
		var self = asGolem();
		Player owner = self.getOwner();
		double px = self.getX() + dir.x * probe;
		double pz = self.getZ() + dir.z * probe;
		if (!canStandAt(px, pz)) return false;
		if (owner != null) {
			double odx = owner.getX() - px, odz = owner.getZ() - pz;
			if (odx * odx + odz * odz < OWNER_BLOCK * OWNER_BLOCK) return false;
		}
		if (!pathClear(dir, probe)) return false;
		return clearAt(px, pz, targets) > baseClear + CLEAR_GAIN;
	}

	/**
	 * 长时间突围无果时换个突围方向：在 16 个方向里排除当前 {@code current}，取落点最空旷的一个。
	 * 不是随机方向 —— 被围时随机方向就是往怪堆里撞。
	 */
	@Nullable
	default Vec3 pickBreakoutDir(@Nullable Vec3 current, List<LivingEntity> targets) {
		var self = asGolem();
		Vec3 best = null;
		double bestClear = -1.0;
		for (int i = 0; i < DIRECTION_COUNT; i++) {
			double a = Math.PI * 2 * i / DIRECTION_COUNT;
			double dx = Math.cos(a), dz = Math.sin(a);
			if (current != null && dx * current.x + dz * current.z > 0.9) continue;
			double px = self.getX() + dx * RETREAT_PROBE;
			double pz = self.getZ() + dz * RETREAT_PROBE;
			if (!canStandAt(px, pz)) continue;
			double clear = clearAt(px, pz, targets);
			if (clear > bestClear) {
				bestClear = clear;
				best = new Vec3(dx, 0, dz);
			}
		}
		return best;
	}

	/**
	 * 附近所有可攻击目标对傀儡的「斥力」合力，单位为格：越近的敌人权重越大，总模长不超过 1。
	 * <p>
	 * 这是「侧方来敌」唯一的入口：只看主目标的话，从侧面摸上来那只完全不影响后撤方向；
	 * 把每只敌人的反方向加权相加，侧方有敌人就会把合力往反侧推，后撤方向随之侧移。
	 * <p>
	 * 权重取 {@code 1 - d/THREAT_RANGE}（线性衰减）再按累计权重归一，而不是老版本那样
	 * 直接累加 {@code 1/d²}：后者无界，一只贴脸的怪就能把合力拉到几十，
	 * 所有远处威胁全被淹没，方向死跟着最近那只走。归一后模长恒 ≤ 1，与落点开阔度可比较。
	 * <p>
	 * 主目标额外加权 {@link #THREAT_TARGET_BIAS}，保证它被别的怪挡住时仍然主要远离它。
	 * <p>
	 * 这里<b>不对</b>「是否背对」再降权：一旦按 cos 衰减，背对主目标的敌人和侧向的敌人
	 * 权重量级被拉开，后撤方向就塌回正后方、再把自己判成「不安全」。
	 * 真正的角度约束放在 {@link #scoreRetreatDir}，由增益项决定侧偏多少。
	 * <p>
	 * 附近没有敌人时退回「背离主目标」；两者方向相反（正好被围在正中）时合力趋零，
	 * 由 {@link #pickRetreatDir} 的开阔度项接管，不会原地打转。
	 */
	default Vec3 threatRepulsion(LivingEntity target, List<LivingEntity> targets) {
		var self = asGolem();
		double ax = 0, az = 0, weight = 0;
		for (LivingEntity e : targets) {
			if (e == self) continue;
			double dx = self.getX() - e.getX();
			double dz = self.getZ() - e.getZ();
			double d = Math.sqrt(dx * dx + dz * dz);
			if (d < 1.0E-4) continue;
			double w = 1.0 - Math.min(1.0, d / THREAT_RANGE);
			if (w <= 0) continue;
			if (e == target) w += THREAT_TARGET_BIAS;
			ax += dx / d * w;
			az += dz / d * w;
			weight += w;
		}
		if (weight > 1.0E-4) return new Vec3(ax / weight, 0, az / weight);
		double tx = self.getX() - target.getX();
		double tz = self.getZ() - target.getZ();
		double tl = Math.sqrt(tx * tx + tz * tz);
		if (tl < 1.0E-4) return Vec3.ZERO;
		return new Vec3(tx / tl, 0, tz / tl);
	}

	/** 每帧一次：收集附近可攻击目标，供 clearAt 复用。 */
	default List<LivingEntity> collectNearbyTargets() {
		var self = asGolem();
		List<LivingEntity> list = new ArrayList<>();
		for (LivingEntity e : self.level().getEntitiesOfClass(LivingEntity.class,
				self.getBoundingBox().inflate(CLEAR_RANGE + 2, 4, CLEAR_RANGE + 2))) {
			if (GolemTargetUtil.canTarget(self, e)) list.add(e);
		}
		return list;
	}

	/**
	 * 世界坐标 (x, z) 处的开阔度（0~1）：最近的可攻击目标到该点的水平距离 / {@link CLEAR_RANGE}。
	 * <p>
	 * 只看最近那一只而不是把附近所有怪加起来：怪越密，加法总和越大、各方向全被拉平，
	 * 于是「怎么走都一样差」，既选不出方向也判成退无可退。
	 * <p>
	 * 入参是<b>采样点</b>而不是方向：候选方向的落点、原地、突围落点都必须按各自的坐标量，
	 * 否则「A 点有多少怪」和「B 点有多少怪」不可比，所有阈值都会失效。
	 */
	default double clearAt(double x, double z, List<LivingEntity> targets) {
		double best = CLEAR_RANGE;
		for (LivingEntity e : targets) {
			double dx = e.getX() - x, dz = e.getZ() - z;
			double d = Math.sqrt(dx * dx + dz * dz);
			if (d < best) best = d;
		}
		return Math.min(1.0, best / CLEAR_RANGE);
	}

	/** 落点能否站人：允许 maxUpStep 内的台阶和 1 格下落；墙 / 陡坡 / 悬崖不行。 */
	default boolean canStandAt(double x, double z) {
		var self = asGolem();
		Level level = self.level();
		int fy = (int) Math.ceil(self.getY());
		int maxUp = Math.min(2, Math.max(0, (int) Math.floor(self.maxUpStep())));
		int need = Math.max(2, (int) Math.ceil(self.getBbHeight()));
		// 大体型不能只看中心一格：宽度每侧超过半格时就补两个采样点，避免「中心能站、身子卡墙」。
		double off = self.getBbWidth() > 1.0F ? Math.min(1.0F, self.getBbWidth() * 0.45) : 0.0;
		double[] ox = off == 0 ? new double[]{0} : new double[]{0, -off, off};
		for (int dy = maxUp; dy >= -1; dy--) {
			boolean column = true;
			for (double dx : ox) {
				for (double dz : ox) {
					BlockPos feet = new BlockPos((int) Math.floor(x + dx), fy + dy, (int) Math.floor(z + dz));
					if (!canStandColumn(level, feet, need)) {
						column = false;
						break;
					}
				}
				if (!column) break;
			}
			if (column) return true;
		}
		return false;
	}

	/** 单根方柱：脚下有支撑，且身体高度内没有碰撞方块。 */
	private boolean canStandColumn(Level level, BlockPos feet, int need) {
		if (passable(level, feet.below())) return false;
		for (int i = 0; i < need; i++) {
			if (!passable(level, feet.above(i))) return false;
		}
		return true;
	}

	/**
	 * 退路上不能撞墙：沿方向每隔半格都要能站，直到 probe 为止。
	 * 中间断档（1.5 格能站、2.5 格是墙）不能放行。
	 */
	default boolean pathClear(Vec3 dir, double probe) {
		var self = asGolem();
		for (double d = 0.5; d <= probe + 1.0E-4; d += 0.5) {
			if (!canStandAt(self.getX() + dir.x * d, self.getZ() + dir.z * d)) return false;
		}
		return true;
	}

	static boolean passable(Level level, BlockPos pos) {
		return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	default double getRetreatLimit() {
		double max = MGConfig.COMMON.maxWanderRadius.get();
		var entry = asGolem().getConfigEntry(null);
		if (entry != null && entry.teleportDistance > 0) max = entry.teleportDistance;
		return Math.max(1.0, max - RETREAT_RANGE_MARGIN);
	}

	/**
	 * 单个候选方向的评分：落点站不住 / 撞墙 / 退到主人身上直接排除。
	 * 其余是「朝远离威胁的一侧退」「落点比原地空旷多少」，再叠加活动范围与主人的软惩罚。
	 */
	default double scoreRetreatDir(double dx, double dz, double yawOff, @Nullable Player owner,
								   @Nullable Vec3 center, double limit, double probe,
								   List<LivingEntity> targets, double baseClear) {
		var self = asGolem();
		double px = self.getX() + dx * probe;
		double pz = self.getZ() + dz * probe;
		if (!canStandAt(px, pz)) return INVALID_SCORE;
		if (!pathClear(new Vec3(dx, 0, dz), probe)) return INVALID_SCORE;
		if (owner != null && owner.distanceToSqr(px, owner.getY(), pz) < OWNER_BLOCK * OWNER_BLOCK) return INVALID_SCORE;
		// 朝远离威胁合力的一侧退：侧方来敌会把合力推偏，后撤方向随之侧移。
		// 用角度而不是点积：点积在正后方附近几乎平坦（±30° 内都只差几个百分点），
		// 侧方威胁再大也挤不动方向；换算成偏离主目标反向的角度后，同样大小的侧偏立刻表现出来。
		double score = -THREAT_WEIGHT * yawOff;
		// 安全是相对的：落点有多空旷减去原地有多空旷
		double clear = clearAt(px, pz, targets);
		score += 2.0 * (clear - baseClear);
		// 活动范围：越接近边缘越优先往回
		if (center != null) {
			double oy = self.getY() - center.y;
			double od = Math.sqrt(Math.pow(px - center.x, 2) + oy * oy + Math.pow(pz - center.z, 2));
			double soft = Math.max(0.0, limit - RETREAT_RANGE_SOFT);
			if (od > soft) {
				score -= 0.5 * (od - soft);
				if (od > limit) score -= 6.0 + (od - limit) * 2.0;
			}
		}
		// 主人挡在退路上也要换方向
		if (owner != null) {
			double d = Math.sqrt(owner.distanceToSqr(px, owner.getY(), pz));
			if (d < OWNER_CLEARANCE) score -= 2.0 * (1.0 - d / OWNER_CLEARANCE);
		}
		return score;
	}

}
