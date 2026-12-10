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
 * Fires the atomic breath beam for a random duration, hitting everything in radius along the beam.
 * Mirrors {@code TremorzillaEntity.tickBreath()}, minus block destruction.
 * <p>
 * Built on {@link BaseRangedAttackGoal} like the other beam skills, so it shares
 * {@code specialAttackCoolDown} with the melee goals and declares no goal flags, meaning it cannot
 * be preempted by the movement goals.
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

	/** 蓄力阶段还没造成伤害，收回不进冷却；吐息开始后才算释放中。 */
	@Override
	public boolean isActive(AbstractGolemEntity<?, ?> golem) {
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
	protected boolean isCasting() {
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
			return false; // 蓄力中：不发射、不扣冷却，基类逐 tick 重试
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
		for (float walked = 0; walked < len; walked += AtomicBreathModifier.WALK_STEP) {
			hurtAround(from.add(dir.scale(walked + AtomicBreathModifier.STEP)));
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
