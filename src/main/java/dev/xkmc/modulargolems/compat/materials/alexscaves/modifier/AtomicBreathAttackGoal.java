package dev.xkmc.modulargolems.compat.materials.alexscaves.modifier;

import com.github.alexmodguy.alexscaves.server.misc.ACDamageTypes;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import com.github.alexmodguy.alexscaves.server.potion.ACEffectRegistry;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BaseLaserAttackGoal;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import dev.xkmc.modulargolems.util.GolemTargetUtil;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;

/**
 * 原子吐息：持续一段随机时长地射出光束，命中光束沿途半径内的所有实体。
 * 复刻 {@code TremorzillaEntity.tickBreath()}，但不破坏方块。
 * <p>
 * 和其它光束技能一样基于 {@link BaseRangedAttackGoal}：与近战 Goal 共用 {@code specialAttackCoolDown}，
 * 且不声明任何 goal flag，因此不会被移动类 Goal 抢占。
 */
public class AtomicBreathAttackGoal extends BaseLaserAttackGoal {

	private static final float BEAM_SOUND_VOLUME = 2.0F;
	/** 起手蓄力 tick：Boss Tremorzilla 的 PREPARE_BREATH 动画在 tick &gt; 15 才真正开火。 */
	private static final int CHARGE_TICKS = 35;

	private int breathTicks;
	private int breathDuration;
	/** 剩余蓄力 tick；-1 = 未在蓄力。计数在 performAttack 里推进，避免基类跳过开火帧时空转。 */
	private int chargeTicks = -1;
	/** 本次吐息是否已经开始过（用于吐息结束时收尾）。 */
	private boolean breathStarted;

	public AtomicBreathAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(AtomicBreathModifier.COOLDOWN, AtomicBreathModifier.MIN_RANGE,
				AtomicBreathModifier.MAX_RANGE, golem, lv);
	}


	/** 吐息持续期间（相当于激光开火阶段）不占用其它技能短锁。 */
	@Override
	protected boolean firingPhase() {
		return golem.isBreathAttack();
	}

	/**
	 * 吐息一旦开始（{@code breathStarted}），即使目标中途丢失也要把剩下这段吐完、照常进冷却。
	 * <p>
	 * 原子吐息没有光束实体（{@code beamFired} 恒 false），不能靠基类按光束判断；否则目标一死
	 * {@code performAttack} 不再被调用，吐息段走不到结束、冷却永远不写。
	 */
	@Override
	protected boolean finishEvenIfTargetGone() {
		return breathStarted;
	}

	/** 准备阶段还没造成伤害，收回不进冷却；吐息开始后才算释放中。 */
	@Override
	public boolean isCasting(AbstractGolemEntity<?, ?> golem) {
		return breathStarted;
	}

	/** 核能强化期间冷却减半，见 {@link AtomicBreathModifier#cooldownFor}。 */
	@Override
	protected int getWaitTime() {
		return AtomicBreathModifier.cooldownFor(golem);
	}

	@Override
	public boolean canUse() {
		if (golem.isRidingGolemCombo() || !golem.getPassengers().isEmpty()) return false;
		if (golem.isBreathAttack()) return false;
		return super.canUse();
	}

	@Override
	protected boolean isPreparing() {
		return golem.isBreathAttack();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void stop() {
		chargeTicks = -1;
		breathStarted = false;
		if (golem.isBreathAttack()) {
			golem.setBreathAttack(false);
			golem.playSound(ACSoundRegistry.TREMORZILLA_BEAM_END.get(), BEAM_SOUND_VOLUME, 1.0F);
		}
		super.stop();
	}

	@Override
	public void tick() {
		if (golem.isBreathAttack()) {
			this.breathTicks++;
			if (this.breathTicks >= this.breathDuration) {
				golem.setBreathAttack(false);
				golem.playSound(ACSoundRegistry.TREMORZILLA_BEAM_END.get(), BEAM_SOUND_VOLUME, 1.0F);
			} else {
				LivingEntity target = golem.getTarget();
				if (target != null) golem.getLookControl().setLookAt(target, 30, 90);
				if (this.breathTicks % AtomicBreathModifier.DAMAGE_INTERVAL == 0) {
					damageAlongBeam();
				}
			}
		}
		super.tick();
	}

	@Override
	protected boolean performLaserAttack(LivingEntity target) {
		// 吐息进行中：什么都不做，只报告「还没结束」。少了这一条会掉进下面的蓄力分支，
		// 于是每 tick 重新起手一次 —— 表现就是蓄力音与发射音不停重复。
		if (golem.isBreathAttack()) return false;
		// 吐息结束：技能完成，放行让基类写冷却。
		if (breathStarted) {
			breathStarted = false;
			return true;
		}
		// 起手：第一次进入蓄力时播一次蓄力音（-1 表示还没开始这次蓄力）
		if (chargeTicks < 0) {
			chargeTicks = CHARGE_TICKS;
			golem.playSound(ACSoundRegistry.TREMORZILLA_CHARGE_COMPLETE.get(), BEAM_SOUND_VOLUME, 1.0F);
		}
		if (chargeTicks > 0) {
			chargeTicks--;
			golem.getLookControl().setLookAt(target, 30, 90);
			return false; // 准备中：不发射、不扣冷却，基类逐 tick 重试
		}
		chargeTicks = -1;
		startBreath();
		// 不在这里返回 true：要等吐息持续时间结束才算释放完毕，冷却据此延后。
		return false;
	}

	/** 蓄力结束，真正开始吐息。 */
	private void startBreath() {
		this.breathTicks = 0;
		this.breathDuration = AtomicBreathModifier.DURATION;
		breathStarted = true;
		golem.setBreathAttack(true);
		golem.playSound(ACSoundRegistry.TREMORZILLA_BEAM_START.get(), BEAM_SOUND_VOLUME, 1.0F);
	}

	private void damageAlongBeam() {
		Vec3 from = AtomicBreathModifier.shootFrom(golem);
		Vec3 to = AtomicBreathModifier.beamEnd(golem);
		Vec3 dir = to.subtract(from);
		float len = (float) dir.length();
		if (len < 1) return;
		dir = dir.scale(1 / len);
		// 采样圆心沿光束排列，间距 WALK_STEP（远小于直径 12，整条光束无缝隙）。
		// 首个圆心放在「半径」处而不是原版的 7.5：原 boss 体型大、嘴在身前很远，7.5 起也够贴脸；
		// 傀儡嘴就在身上，若也 7.5 起会漏掉贴脸目标，从 0 起半径 6 的球又会罩到身后。
		// 圆心 = 半径时，球面最近点正好落在发射点：覆盖从 0 开始、且绝不越到身后。
		double radius = AtomicBreathModifier.radius();
		for (float walked = 0; walked <= len; walked += AtomicBreathModifier.WALK_STEP) {
			hurtAround(from.add(dir.scale(Math.min(walked + radius, len))));
		}
		hurtAround(to);
	}

	private void hurtAround(Vec3 center) {
		double radius = AtomicBreathModifier.radius();
		var aabb = new AABB(center.subtract(radius, radius, radius), center.add(radius, radius, radius));
		double damage = AtomicBreathModifier.damage(lv);
		double force = AtomicBreathModifier.force();
		var source = ACDamageTypes.causeTremorzillaBeamDamage(golem.level().registryAccess(), golem);
		for (LivingEntity living : golem.level().getEntitiesOfClass(LivingEntity.class, aabb,
				e -> e instanceof Player player ? !player.isCreative() && !player.isSpectator() : true)) {
			if (living == golem || !GolemTargetUtil.canTarget(golem, living)) continue;
			if (living.distanceToSqr(center) > radius * radius) continue;
			Vec3 eye = living.position().add(0, living.getBbHeight() * 0.5, 0);
			if (!AtomicBreathModifier.canSee(golem, center, eye)) continue;
			if (!living.hurt(source, (float) damage)) continue;
			living.knockback(force, golem.getX() - living.getX(), golem.getZ() - living.getZ());
			living.addEffect(new MobEffectInstance(ACEffectRegistry.IRRADIATED.get(),
					AtomicBreathModifier.IRRADIATED_DURATION, AtomicBreathModifier.IRRADIATED_AMPLIFIER));
		}
	}

	@Override
	protected BackstepHelper backstep() {
		return new BackstepHelper(golem, BackstepHelper.DEFAULT_DISTANCE, BackstepHelper.DEFAULT_HEIGHT);
	}

	@Override
	protected double getLeapRange() {
		return BackstepHelper.DEFAULT_LEAP_RANGE;
	}
}
