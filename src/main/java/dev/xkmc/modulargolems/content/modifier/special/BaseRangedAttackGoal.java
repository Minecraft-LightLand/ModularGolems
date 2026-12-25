package dev.xkmc.modulargolems.content.modifier.special;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemEntity;
import dev.xkmc.modulargolems.content.entity.humanoid.sound.MaidSoundManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

// 基于 Minecraft 的 Goal 类，并且用于实现一个通用的远程攻击机制
public abstract class BaseRangedAttackGoal extends Goal implements ICooldownSkill {

	protected String cooldownNameKey;

	// 冷却\内限\外限
	private final int waitTime, near, far;

	// 傀儡示例
	protected final AbstractGolemEntity<?, ?> golem;
	// 傀儡等级
	protected final int lv;

	// 初始攻击延迟
	public long attackTime;
	private boolean lock;
	private BackstepHelper step;
	private boolean backstepped;
	/** 本次施放是否已经播过施放语音，避免多段施放期间每 tick 重复触发。 */
	private boolean castSoundFired;
	/**
	 * 最后一次有效的目标。
	 * <p>
	 * 多段技能（齐射、连踏、蓄力、光束……）靠 {@code performAttack} 多次返回 {@code false} 推进，
	 * 而基类原本要求「目标存在且存活」才会再次调用它。目标中途丢失/死亡时，推进就停、永远走不到
	 * {@code return true}，于是<b>冷却永远不写、技能只放出一半</b>。这里留一个快照，多段推进时用它兜底。
	 */
	private LivingEntity lastTarget;

	public BaseRangedAttackGoal(int waitTime, int near, int far, AbstractGolemEntity<?, ?> golem, int lv) {
		this.golem = golem;
		this.lv = lv;
		this.waitTime = waitTime;
		this.attackTime = 0;
		this.near = near * near;
		this.far = far * far;
	}

	/**
	 * Returns whether execution should begin. You can also read and cache any state necessary for execution in this
	 * method as well.
	 */
	public boolean canUse() {
		LivingEntity livingentity = this.golem.getTarget();
		return livingentity != null &&
				livingentity.isAlive() &&
				this.golem.canAttack(livingentity) &&
				this.golem.distanceToSqr(livingentity) < far &&
				(this.golem.getNavigation().isStuck() || this.golem.distanceToSqr(livingentity) > near);
	}

	/**
	 * Execute a one shot task or start executing a continuous task
	 */
	public void start() {
		if (attackTime == 0) {
			this.attackTime = golem.level().getGameTime() + getWaitTime();
		}
	}

	/**
	 * Ticks between two shots. Subclasses override this when the interval depends on the golem's state
	 * (health, equipment) instead of being a constant.
	 */
	protected int getWaitTime() {
		return waitTime;
	}

	/**
	 * Reset the task's internal state. Called when this task is interrupted by another one
	 */
	public void stop() {
		// 统一收尾：正在施放 → 按已释放完毕补满冷却；还没进入施放 → 不动。
		// 子类（激光 / 蓄力型）会在自己的 stop() 里先调一次，这里再调一次是无害的
		// （onInterrupted 幂等：补满后 isActive 已随状态清理而变 false）。
		onInterrupted(golem);
		if (step != null) {
			// the goal can be cut short mid leap, and leaving the hold behind would lock every charge
			// skill out for good
			step.cancel();
			step = null;
		}
		backstepped = false;
		lock = false;
		lastTarget = null;
		castSoundFired = false;
	}

	/**
	 * 多段技能（{@code performAttack} 多次返回 false 推进）在中途目标丢失后，是否仍应继续放完。
	 * <p>
	 * 默认 {@code false}：目标丢失即停止推进——蓄力/施法类正依赖这一点（{@code castInterrupted}
	 * 把丢失目标视为释放失败、不进冷却）。
	 * <p>
	 * 需要「放出来就必定放完」的技能（连段、多环、齐射）覆写返回 {@code true}：基类会保持 Goal 运行、
	 * 用最后的目标快照继续调用 {@code performAttack}，直到真正走完 {@code return true} 写入冷却。
	 */
	protected boolean finishEvenIfTargetGone() {
		return false;
	}

	/** 多段推进中（{@code lock}）且允许脱离目标放完时，不因目标丢失被停。 */
	@Override
	public boolean canContinueToUse() {
		return (finishEvenIfTargetGone() && lock) || super.canContinueToUse();
	}

	public boolean requiresUpdateEveryTick() {
		return true;
	}

	/**
	 * Keep ticking a continuous task that has already been started
	 */
	public void tick() {
		LivingEntity le = golem.getTarget();
		if (le != null && le.isAlive()) lastTarget = le;
		long time = golem.level().getGameTime();
		// the leap is ticked every frame regardless of the attack timers. Landing is what releases the
		// hold, and while the golem is still airborne it must not spend the attack cooldown either, or a
		// shot would leave in mid air and the hold would never be released once the timers moved on.
		if (step != null && step.tick()) step = null;
		if (step != null) {
			super.tick();
			return;
		}
		// 跳跃/冲锋/后撤等位移技能持有 EarthquakeHelper 的 busy 锁期间，ranged 技能不施放、
		// 也不推进冷却/攻击计时——等落地/位移结束再放，避免大跳途中被别的技能打断/瞬移走。
		// 本技能自己的后撤步在上面的 step!=null 分支已单独处理，不受影响。
		if (EarthquakeHelper.isBusy(golem)) {
			super.tick();
			return;
		}
		boolean mayAttack = golem.specialAttackCoolDown <= 0 || lock;
		// 多段推进中（lock）目标丢失时用 lastTarget 兜底继续推进——否则永远走不到返回 true，冷却不写、技能只放一半。
		LivingEntity target = (le != null && le.isAlive()) ? le : (lock && finishEvenIfTargetGone() ? lastTarget : null);
		if (attackTime <= time && target != null && mayAttack) {
			// one leap per attack. Without this a short leap lands the golem back inside the leap range
			// and it immediately starts hopping again, so the attack would never leave the golem.
			if (!backstepped && (le != null && le.isAlive()) && beginBackstep(le)) {
				backstepped = true;
				lock = true;
			} else {
				// 技能真正开始出手的那一 tick 播一次施放语音；多段施放（齐射、连踏、蓄力、
				// 光束）期间 castSoundFired 不会重置，不会重复。节流仍在 playMaidSound 内部。
				if (!castSoundFired) {
					castSoundFired = true;
					playCastSound();
				}
				if (performAttack(target)) {
					// only a completed attack clears the mark. A goal that reports false is still part way
					// through a burst, and letting it leap again would interrupt the shots it is sending.
					backstepped = false;
					castSoundFired = false;
					this.attackTime = time + getWaitTime();
					lock = false;
					golem.specialAttackCoolDown = 20;
				} else {
					lock = true;
					golem.specialAttackCoolDown = 20;
				}
			}
		}
		super.tick();
	}

	public void setInitialDelay(int delay) {
		attackTime = delay;
	}

	/** 完整冷却长度：本 Goal 的等待时间。 */
	@Override
	public int getFullCooldown(AbstractGolemEntity<?, ?> golem) {
		return getWaitTime();
	}

	/** 施放中（{@code lock} 为真表示正在走一次技能的连续流程，尚未返回完成）。 */
	@Override
	public boolean isCasting(AbstractGolemEntity<?, ?> golem) {
		return lock;
	}

	/**
	 * 后撤步也算「准备中」：那是开火前的位移前摇，还没真正放出技能。
	 * <p>
	 * 放在基类，激光 / 蓄力型子类都能直接受益（它们各自覆写 {@link #isPreparing} 时会带上本判据）。
	 */
	@Override
	public boolean isPreparing(AbstractGolemEntity<?, ?> golem) {
		return step != null;
	}

	/** Ticks until this skill can fire again; zero when ready. */
	public int getCooldownRemaining() {
		return (int) Math.max(0, this.attackTime - golem.level().getGameTime());
	}

	@Override
	public int getRemainingCooldown(AbstractGolemEntity<?, ?> golem) {
		return getCooldownRemaining();
	}

	@Override
	public void setRemainingCooldown(AbstractGolemEntity<?, ?> golem, int ticks) {
		this.attackTime = golem.level().getGameTime() + Math.max(0, ticks);
	}

	public BaseRangedAttackGoal withName(String key) {
		this.cooldownNameKey = key;
		return this;
	}

	@Override
	public String getCooldownNameKey() {
		return cooldownNameKey;
	}

	/** Human readable skill name derived from the goal class (e.g. Harbinger Death Beam). */
	public String getSkillName() {
		String name = getClass().getSimpleName();
		if (name.endsWith("AttackGoal")) name = name.substring(0, name.length() - "AttackGoal".length());
		else if (name.endsWith("Goal")) name = name.substring(0, name.length() - "Goal".length());
		return name.replaceAll("([a-z])([A-Z])", "$1 $2");
	}

	/**
	 * 技能出手时的语音：只在启用了女仆音效的人形傀儡上播，走「弹幕攻击」那一条。
	 * <p>
	 * 各类远程技能（激光 / 蓄力 / 齐射 / 踏地…）都派生自本类，统一在
	 * {@link #tick()} 里真正进入施放的那一 tick 触发，不需要每个 Goal 各自挂钩。
	 */
	protected void playCastSound() {
		if (golem instanceof HumanoidGolemEntity human) {
			human.markCombatActivity();
			MaidSoundManager.playMaidSound(human, MaidSoundManager.MaidSound.DANMAKU_ATTACK);
		}
	}

	protected abstract boolean performAttack(LivingEntity target);

	/**
	 * The backward leap this skill uses to open space before it fires, or null when it does not leap.
	 * {@link BackstepHelper} keeps the golem busy for the flight and spends the charge cooldowns when it
	 * lands, so an implementation only has to describe the movement itself.
	 */
	/**
	 * 技能落点用的实体：沿 {@code getVehicle()} 一路找到最底层坐骑。
	 * <p>
	 * 这个 Goal 挂在<b>技能拥有者</b>身上。玩家骑着没有该技能的坐骑、
	 * 由背上的乘客释放时，{@code golem} 是乘客，而技能真正发生在坐骑脚下 ——
	 * 地面类技能（震地/冲击波/召唤物落点）必须用这个实体取坐标，
	 * 否则特效和判定会跑到乘客脚下、甚至悬在半空。
	 * <p>
	 * 属性（攻击力、护甲加成、伤害来源）仍然用 {@link #golem}。
	 */
	protected AbstractGolemEntity<?, ?> anchor() {
		AbstractGolemEntity<?, ?> ans = golem;
		while (ans.getVehicle() instanceof AbstractGolemEntity<?, ?> up) ans = up;
		return ans;
	}

	protected BackstepHelper backstep() {
		return null;
	}

	/**
	 * How close the target has to be before the golem bothers to back away from it. Zero or less skips the
	 * check.
	 */
	protected double getLeapRange() {
		return 0;
	}

	/**
	 * Starts the leap when the skill is ready for it. Returns true on that tick only. The attack then waits
	 * for {@link BackstepHelper#tick()} to report the landing, so it leaves the moment the golem is back on
	 * its feet instead of after a fixed delay that would leave it standing there.
	 */
	private boolean beginBackstep(LivingEntity target) {
		if (step != null) return false;
		var next = backstep();
		if (next == null || !next.canUse(target, getLeapRange())) return false;
		step = next;
		step.start();
		return true;
	}

}

