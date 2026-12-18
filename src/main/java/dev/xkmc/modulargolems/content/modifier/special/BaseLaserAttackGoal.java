package dev.xkmc.modulargolems.content.modifier.special;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * 激光类技能的公共骨架：统一处理「蓄力 → 发射光束 → 光束持续 → 结束」的生命周期，
 * 并把冷却延后到<b>光束真正结束</b>才写。
 * <p>
 * 之前每个激光 Goal 各自抄一份 {@code beam} 字段 + {@code canContinueToUse} + 跟随瞄准，
 * 且发射后立刻 {@code return true}，于是刚开火就进冷却。这里收拢成一份：
 * <ul>
 *   <li>{@link #performLaserAttack} 返回 {@code false} 表示「还在进行、别写冷却」；</li>
 *   <li>发射时调 {@link #fireBeam} 登记光束、调 {@link #markComplete} 声明内容已放完；</li>
 *   <li>基类在光束存活期间一直返回 {@code false}，光束结束后才返回 {@code true} 让
 *       {@link BaseRangedAttackGoal} 写入冷却。</li>
 * </ul>
 * <p>
 * {@link #isActive} 以「是否已发射过光束」为准：蓄力/前摇阶段还没造成伤害，
 * 此时玩家收回傀儡不该进冷却。
 */
public abstract class BaseLaserAttackGoal extends BaseRangedAttackGoal {

	private Entity beam;
	/** 追加光束（如连招的后续激光）；与主光束一起决定技能是否结束。 */
	private final List<Entity> extraBeams = new ArrayList<>();
	/** 内容已放完，等光束结束后收尾（下次 performAttack 返回 true 进冷却）。 */
	private boolean awaitingBeam;
	/** 本次施放是否已发射过光束。{@link #isActive} 用它判断「已造成伤害」。 */
	private boolean beamFired;

	protected BaseLaserAttackGoal(int waitTime, int near, int far, AbstractGolemEntity<?, ?> golem, int lv) {
		super(waitTime, near, far, golem, lv);
	}

	/** 当前光束实体；未发射或已结束时为 {@code null}。 */
	protected final Entity beam() {
		return beam;
	}

	/** 本次施放是否已发射过光束（{@code false} 表示仍在蓄力/前摇，场上还没有光束）。 */
	protected final boolean beamFired() {
		return beamFired;
	}

	/** 登记刚发射的光束。 */
	protected final void fireBeam(Entity beam) {
		this.beam = beam;
		this.beamFired = true;
	}

	/** 声明本次内容已全部放完（含四连发等衔接段）；基类随后等光束结束再收尾。 */
	protected final void markComplete() {
		this.awaitingBeam = true;
	}

	/** 登记一根追加光束（不替换主光束）。 */
	protected final void addBeam(Entity beam) {
		if (beam != null) extraBeams.add(beam);
	}

	/** 光束是否仍在持续。 */
	protected final boolean beamAlive() {
		if (beam != null && !beam.isRemoved()) return true;
		extraBeams.removeIf(Entity::isRemoved);
		return !extraBeams.isEmpty();
	}

	/**
	 * 光束是否仍处于蓄力/预警阶段（已经显示出来，但还没开始造成伤害）。
	 * <p>
	 * 有些激光技能（如天穹激光）在蓄力时就把光束雏形画出来当预警线，
	 * 蓄满才真正开火。这类技能覆写本方法，{@link #isActive} 便会在蓄力期返回 false，
	 * 于是「蓄力期收回傀儡」不会进冷却。
	 */
	protected boolean beamCharging() {
		return false;
	}

	/** 子类自己的蓄力/施法阶段是否仍在进行（不依赖光束实体）。 */
	protected boolean isPreparing() {
		return false;
	}

	/**
	 * 光束一旦发射（{@code beamFired}），即使目标中途丢失也要等光束走完再收尾进冷却。
	 * 否则 {@code awaitingBeam} 永远清不掉，冷却也就永远不写（激光已打出伤害却像「白嫖」）。
	 * <p>蓄力/前摇阶段目标丢失仍按「释放失败」处理（{@code beamFired} 为 false，不放行）。
	 */
	@Override
	protected boolean finishEvenIfTargetGone() {
		return beamFired;
	}

	@Override
	public boolean canContinueToUse() {
		return awaitingBeam || beamAlive() || isPreparing() || super.canContinueToUse();
	}

	@Override
	public void stop() {
		// 必须先补偿冷却再清状态：onInterrupted 依赖 isActive/isCasting 读这些字段，
		// 而 super.stop() 会把 beamFired 等状态清掉。
		onInterrupted(golem);
		super.stop();
		beam = null;
		extraBeams.clear();
		awaitingBeam = false;
		beamFired = false;
		onLaserStop();
	}

	@Override
	public void tick() {
		if (beam != null && beam.isRemoved()) beam = null;
		if (beamAlive()) {
			LivingEntity target = golem.getTarget();
			if (target != null) golem.getLookControl().setLookAt(target, 30, 90);
		}
		super.tick();
		// 激光打出去、光束持续期间不该占用其它技能：基类因为 performAttack 一直返回 false，
		// 每 tick 都会把全局短锁 specialAttackCoolDown 设为 20。这里在「已开火、持续输出」阶段
		// 清掉它，让其它技能照常释放；蓄力/前摇阶段不清（那属于技能施放，正常占用）。
		if (firingPhase()) {
			golem.specialAttackCoolDown = 0;
		}
	}

	/**
	 * 是否处于「已开火、正在持续输出」阶段（此阶段不占用其它技能的公共短锁）。
	 * <p>默认：本次施放进行中、已发射光束、且不在蓄力/预警阶段。
	 * 没有光束实体的持续技能（如原子吐息）可覆写。
	 */
	protected boolean firingPhase() {
		return (awaitingBeam || beamAlive() || isPreparing()) && beamFired && !beamCharging();
	}

	/**
	 * 已打出伤害、仍在持续。
	 * <p>
	 * 以「是否已发射过光束」为准：准备阶段为 {@code false}，此时收回傀儡不进冷却。
	 */
	@Override
	public boolean isCasting(AbstractGolemEntity<?, ?> golem) {
		// 已发射，且不在蓄力/预警阶段（光束雏形已过、真正开始造成伤害）。
		return beamFired && !beamCharging();
	}

	/**
	 * 蓄力 / 施法全程都算「正在施放」，供 HUD 显示「准备中」。
	 * <p>
	 * 与 {@link #isActive} 的区别只在蓄力期：那时还没造成伤害（不收冷却），
	 * 但玩家仍要看到技能正在放。
	 */
	@Override
	public boolean isPreparing(AbstractGolemEntity<?, ?> golem) {
		// 无参的 isPreparing() 是子类的「施法阶段」钩子，与接口方法同名但不同签名（重载）。
		// super 带上后撤步（开火前的位移前摇）。
		return isPreparing() || isCasting(golem) || super.isPreparing(golem);
	}

	@Override
	protected final boolean performAttack(LivingEntity target) {
		if (awaitingBeam) {
			// 光束还在：技能未结束，继续返回 false，基类就不会写冷却。
			if (beamAlive()) return false;
			awaitingBeam = false;
			beam = null;
			beamFired = false;   // 本招结束，复位「已发射」标记，避免空闲时 isActive/firingPhase 残留为真
			return true;
		}
		boolean done = performLaserAttack(target);
		if (done) beamFired = false;   // 无光束实体的持续技能（如原子吐息）以返回值结束
		return done;
	}

	/**
	 * 走一次「蓄力 → 发射」。
	 *
	 * @return {@code true} 表示本轮已彻底结束（进冷却）；{@code false} 表示还在进行
	 * （不进冷却，基类逐 tick 继续调用）。发射光束时请调 {@link #fireBeam} + {@link #markComplete}。
	 */
	protected abstract boolean performLaserAttack(LivingEntity target);

	/** 光束结束或技能被中断时的清理。 */
	protected void onLaserStop() {
	}

}
