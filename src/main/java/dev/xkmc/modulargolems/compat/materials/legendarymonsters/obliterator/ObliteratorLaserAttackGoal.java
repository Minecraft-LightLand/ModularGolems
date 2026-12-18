package dev.xkmc.modulargolems.compat.materials.legendarymonsters.obliterator;

import dev.xkmc.modulargolems.compat.materials.legendarymonsters.LMProxy;
import dev.xkmc.modulargolems.compat.materials.legendarymonsters.LMTeleportBackstepHelper;
import dev.xkmc.modulargolems.compat.materials.legendarymonsters.armor.LMArmorHelper;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;
import dev.xkmc.modulargolems.content.modifier.special.BaseLaserAttackGoal;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * 湮灭光束（Boss state 21 / 42 / 43）：t1 蓄力音、t5–22 吸入粒子、t23 开火，
 * 光束 duration=10。激光结束后（t33）沿激光方向左右两侧各一排、平行飞出的小型湮灭炸弹。
 * 二阶段起开火后有概率衔接四向湮灭激光。
 * <p>
 * 分两段：
 * <ul>
 *   <li><b>蓄力</b>：在 {@link #performLaserAttack} 里用 {@code chargeTicks} 倒计时推进，
 *       与其他激光技能一致；蓄满才开火。</li>
 *   <li><b>开火后</b>：瞬移、四向激光衔接等后续时间轴在 {@link #tick} 里用 {@code postTicks} 推进。</li>
 * </ul>
 */
public class ObliteratorLaserAttackGoal extends BaseLaserAttackGoal {

	/** 蓄力音（Boss t1）。 */
	private static final int CHARGE_SOUND_TICK = 1;
	/** 吸入粒子区间（Boss t5–22）。 */
	private static final int CHARGE_PARTICLE_START = 5, CHARGE_PARTICLE_END = 22;
	/** 开火（Boss t23）。蓄力长度即开火 tick。 */
	private static final int FIRE_TICK = 23;
	/** 激光结束后若目标超出此距离则瞬移到其身边（Boss t35）。 */
	private static final float TELEPORT_RANGE = 16.0F;
	private static final int TELEPORT_TICK = 35;
	/** 二阶段四向激光衔接：起手（t32）与发射（t46）。 */
	private static final int QUAD_CHARGE_TICK = 32, QUAD_FIRE_TICK = 46;
	private static final int QUAD_PARTICLE_START = 33;
	/** 整招结束 tick：带四向 / 不带四向。 */
	private static final int END_TICK_QUAD = 70, END_TICK_SINGLE = 50;

	/** 剩余蓄力 tick；-1 = 未在蓄力。 */
	private int chargeTicks = -1;
	/** 开火后的时间轴，0 = 刚开火那一 tick。 */
	private int postTicks;
	/** 已开火，后续时间轴由 tick 推进。 */
	private boolean firing;
	private boolean quadChain;
	private boolean quadRight;
	/** 本次施放是否已真正开过火。用于区分「蓄力被打断（该退冷却）」与「打完/击杀目标（该保留冷却）」。 */
	private boolean everFired;
	private float castYaw;

	public ObliteratorLaserAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(ObliteratorLaserModifier.COOLDOWN, ObliteratorLaserModifier.MIN_RANGE,
				ObliteratorLaserModifier.MAX_RANGE, golem, lv);
	}

	@Override
	public void start() {
		super.start();
		chargeTicks = -1;
		postTicks = 0;
		firing = false;
		quadChain = false;
		everFired = false;
	}

	@Override
	protected boolean isPreparing() {
		return chargeTicks >= 0 || firing;
	}

	@Override
	public void stop() {
		super.stop();
		chargeTicks = -1;
		firing = false;
		// 蓄力/施法未真正发射就被中断（如目标丢失/被打断）：退还冷却，避免「听到音效却没放出来就进冷却」。
		// 只能用 everFired 判断：正常打完时 beamFired 已被清、isActive 变 false，若用 isActive 会把刚写好的冷却又清掉，
		// 于是「激光击杀目标后不进冷却、连续释放」。
		if (!everFired) this.attackTime = golem.level().getGameTime();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		// 只有开火后的时间轴在这里推进；蓄力在 performLaserAttack 里，两者不会同时跑。
		if (firing) {
			// 已开火后，时间轴只在本体被移除时中止。目标中途死亡也要把后续段（瞬移 / 四向激光衔接）走完，
			// 否则四向激光还没到发射 tick 就不发了、markComplete 永不触发，冷却不写还会重新蓄力连放。
			if (golem.isRemoved()) {
				firing = false;
			} else {
				LivingEntity target = golem.getTarget();
				postTicks++;
				faceCast();
				// 小型炸弹由 AnnihilationBeamEntity 自身在 onAddedToWorld 里沿光束生成（无需这里额外处理）
				// 激光结束后：若目标过远且不是远程模式，瞬移到目标身边（Boss 的「瞬移至目标身边」）。目标已死则跳过。
				if (target != null && postTicks == TELEPORT_TICK - FIRE_TICK && golem.distanceTo(target) > TELEPORT_RANGE
						&& !golem.isInRangedMode()) {
					LMProxy.obliteratorTeleportBehind(golem, -3.0);
				}
				// 二阶段衔接四向激光
				if (quadChain && postTicks == QUAD_CHARGE_TICK - FIRE_TICK) {
					LMProxy.quadLaserCharge(golem);
					LMProxy.obliteratorTeleportBehind(golem, 5.0);
				}
				if (quadChain && postTicks > QUAD_PARTICLE_START - FIRE_TICK
						&& postTicks < QUAD_FIRE_TICK - FIRE_TICK) LMProxy.obliteratorLaserChargeParticles(golem);
				if (quadChain && postTicks == QUAD_FIRE_TICK - FIRE_TICK) {
					// 四向激光打完才进冷却：登记其中一根光束，等它消失后由基类收尾。
					addBeam(LMProxy.spawnQuadLaser(golem, lv, quadRight, castYaw));
					markComplete();
				}
				// 整招（含二阶段四向激光衔接）放完：只结束时间轴。
				// 冷却的收尾时机已由 markComplete 交给基类（单发在开火时、四连发在四向激光发射时），
				// 由对应光束消失触发。
				boolean done = quadChain
						? postTicks >= END_TICK_QUAD - FIRE_TICK
						: postTicks >= END_TICK_SINGLE - FIRE_TICK;
				if (done) firing = false;
			}
		}
		super.tick();
	}

	@Override
	protected boolean performLaserAttack(LivingEntity target) {
		// 已开火：后续时间轴在 tick 里推进，这里只报告「还没结束」。
		if (firing) return false;
		// 起手：锁定朝向、开始蓄力
		if (chargeTicks < 0) {
			chargeTicks = FIRE_TICK;
			quadChain = false;
			castYaw = (float) (Mth.atan2(-(target.getX() - golem.getX()), target.getZ() - golem.getZ()) * Mth.RAD_TO_DEG);
		}
		if (chargeTicks > 0) {
			chargeTicks--;
			faceCast();
			int elapsed = FIRE_TICK - chargeTicks;
			if (elapsed == CHARGE_SOUND_TICK) LMProxy.obliteratorLaserCharge(golem);
			if (elapsed >= CHARGE_PARTICLE_START && elapsed <= CHARGE_PARTICLE_END) {
				LMProxy.obliteratorLaserChargeParticles(golem);
			}
			return false; // 准备中：不发射、不扣冷却
		}
		// 蓄满，开火
		chargeTicks = -1;
		fireBeam(LMProxy.obliteratorLaserFire(golem, target, lv, castYaw));
		everFired = true;
		golem.specialAttackCoolDown = 20;
		quadChain = LMArmorHelper.obliteratorPhaseTwo(golem)
				&& golem.getRandom().nextFloat() < ObliteratorLaserModifier.QUAD_CHANCE;
		if (quadChain) quadRight = golem.getRandom().nextBoolean();
		postTicks = 0;
		firing = true;
		// 不触发四向激光：单发光束打完就进冷却，开火即声明内容已放完。
		// 触发四向激光时不能在这里收尾，要等四向光束打完（见 tick 里 QUAD_FIRE_TICK）。
		if (!quadChain) markComplete();
		return false;
	}

	/** 施法期间锁定朝向（Boss 整个招式都不转向）。 */
	private void faceCast() {
		golem.setYRot(castYaw);
		golem.yBodyRot = castYaw;
		golem.yHeadRot = castYaw;
	}

	@Override
	protected BackstepHelper backstep() {
		return new LMTeleportBackstepHelper(golem);
	}

	@Override
	protected double getLeapRange() {
		return BackstepHelper.DEFAULT_LEAP_RANGE;
	}
}
