package dev.xkmc.modulargolems.compat.materials.eeeab.guardian;

import dev.xkmc.modulargolems.compat.materials.eeeab.EEEABProxy;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BaseLaserAttackGoal;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;

/**
 * Ranged goal for {@link GuardianLaserModifier}.
 * Reference: {@code GuardianShootLaserGoal} and {@code HarbingerDeathBeamAttackGoal}
 * <p>
 * <b>⚠ 未使用：</b>对应的 {@link GuardianLaserModifier} 没有在 {@code EEEABCompatRegistry} 里注册，
 * 因此没有任何傀儡会挂载本 Goal，玩家触发不到。保留代码作为「无名守卫激光」的复刻参考。
 * 真正在用、带红线预警的是 {@code AnnihilatorLaserAttackGoal}（湮灭者激光）。
 * <p>
 * Original logic (decompiled):
 * <pre>
 *  double px = guardian.getX(), py = guardian.getY()+1.4, pz = guardian.getZ()
 *  EntityGuardianLaser laser = new EntityGuardianLaser(level, caster, px, py, pz, 70)
 *  laser.setDamage(attackDamage/3)
 *  level.addFreshEntity(laser)
 * </pre>
 * See: /tmp/eeeab_out/com/eeeab/eeeabsmobs/sever/entity/ai/goal/animate/GuardianShootLaserGoal.java:43-48
 * and com/eeeab/eeeabsmobs/sever/entity/effect/EntityGuardianLaser.java:76-95
 */
public class GuardianLaserAttackGoal extends BaseLaserAttackGoal {

	public GuardianLaserAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		// wait 100, range 4..32 (matches EntityGuardianLaser.UserType.NAMELESS_GUARDIAN.beamLength = 32)
		super(GuardianLaserModifier.COOLDOWN, GuardianLaserModifier.MIN_RANGE, GuardianLaserModifier.MAX_RANGE, golem, lv);
	}


	@Override
	protected int getWaitTime() {
		return GuardianLaserModifier.cooldownFor(lv);
	}

	protected boolean performLaserAttack(LivingEntity target) {
		if (golem.level().isClientSide) return true;
		Entity laser = EEEABProxy.spawnGuardianLaser(golem, lv);
		// 没生成光束 = 释放失败，不进冷却。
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
