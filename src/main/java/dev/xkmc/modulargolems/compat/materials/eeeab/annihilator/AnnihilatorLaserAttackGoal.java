package dev.xkmc.modulargolems.compat.materials.eeeab.annihilator;

import dev.xkmc.modulargolems.compat.materials.eeeab.EEEABProxy;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;
import dev.xkmc.modulargolems.content.modifier.special.BaseLaserAttackGoal;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * 湮灭者激光的 Goal（单体），见 {@link AnnihilatorLaserModifier}。
 * 前摇：先出红外预警射线 {@code EntityInfraredRay}，之后生成 {@code EntityGuardianLaser} 造成持续光束伤害。
 * <p>
 * 蓄力/预警阶段还没造成任何伤害，{@link #isActive} 为 false：此时收回傀儡不进冷却；
 * 光束结束（实体被移除）才收尾进冷却。
 */
public class AnnihilatorLaserAttackGoal extends BaseLaserAttackGoal {

	/** boss 的 LASER_ANIMATION：tick9 红外预警射线，tick49 实际激光。 */

	private int chargeTicks = -1;
	private Entity infraredRay;

	public AnnihilatorLaserAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(AnnihilatorLaserModifier.COOLDOWN, AnnihilatorLaserModifier.MIN_RANGE, AnnihilatorLaserModifier.MAX_RANGE, golem, lv);
	}

	@Override
	protected boolean isPreparing() {
		return chargeTicks >= 0;
	}

	@Override
	public void stop() {
		super.stop();
		chargeTicks = -1;
		if (infraredRay != null && !infraredRay.isRemoved()) infraredRay.discard();
		infraredRay = null;
	}

	@Override
	protected int getWaitTime() {
		return AnnihilatorLaserModifier.cooldownFor(lv);
	}

	@Override
	protected boolean performLaserAttack(LivingEntity target) {
		if (golem.level().isClientSide) return true;
		if (chargeTicks < 0) {
			chargeTicks = AnnihilatorLaserModifier.CHARGE_TICKS;
			return false;
		}
		if (chargeTicks > 0) {
			// EntityInfraredRay 只跟随 EntityRelicAnnihilator，故每 tick 用傀儡头部位置/朝向更新，使预警线跟随傀儡
			if (chargeTicks <= AnnihilatorLaserModifier.CHARGE_TICKS - AnnihilatorLaserModifier.WARN_TICK) {
				if (infraredRay == null || infraredRay.isRemoved()) {
					infraredRay = EEEABProxy.annihilatorInfraredRay(golem);
				} else {
					EEEABProxy.annihilatorInfraredRayUpdate(infraredRay, golem);
				}
			}
			chargeTicks--;
			return false;
		}
		chargeTicks = -1;
		if (infraredRay != null && !infraredRay.isRemoved()) infraredRay.discard();
		infraredRay = null;
		Entity laser = EEEABProxy.spawnAnnihilatorLaser(golem);
		// 发射失败（没能生成光束）：按「释放失败」处理，直接放行、不进冷却。
		if (laser == null) return true;
		fireBeam(laser);
		golem.specialAttackCoolDown = 20;
		// 等光束结束后才收尾（基类据此延后冷却）。
		markComplete();
		return false;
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
