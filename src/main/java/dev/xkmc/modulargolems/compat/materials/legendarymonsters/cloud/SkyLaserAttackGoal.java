package dev.xkmc.modulargolems.compat.materials.legendarymonsters.cloud;

import dev.xkmc.modulargolems.compat.materials.legendarymonsters.LMCompatRegistry;
import dev.xkmc.modulargolems.compat.materials.legendarymonsters.armor.LMArmorHelper;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;
import dev.xkmc.modulargolems.content.modifier.special.BaseLaserAttackGoal;
import dev.xkmc.modulargolems.util.GolemCombatHelper;
import net.miauczel.legendary_monsters.sound.ModSounds;
import net.minecraft.world.entity.LivingEntity;

/**
 * 天穹激光的施放骨架（对应 Cloud_Golem state 14）：悬停充能后发射一道持续能量光束。
 * <p>
 * <b>完全照原 boss</b>：蓄力期场上<b>没有</b>光束实体，只有傀儡自身悬停充能
 * （{@code Cloud_GolemEntity} 直到 {@code attackTicks == 19} 才生成 {@code EnergyBeamEntity}）。
 * 蓄满后才生成 {@link CloudLaserEntity}，实体一出现就画起手/落点贴图。
 * <p>
 * 实体生成后的前 {@link #CHARGE_TICKS} tick 是它自己的<b>出场动画</b>（贴图由小变大、
 * 不画闪电、不结算伤害），这也是 {@code EnergyBeamRender2d} 里 {@code tickCount <= 20} 守卫的语义 ——
 * 那是「实体出场中」，不是「boss 蓄力中」。
 */
public class SkyLaserAttackGoal extends BaseLaserAttackGoal {

	/**
	 * 光束实体的出场动画时长（tick）：对应 {@code EnergyBeamRender2d} 里 {@code tickCount <= 20} 不画闪电、
	 * 以及 {@code EnergyBeamEntity.tick} 里 {@code tickCount > 20} 才结算伤害。
	 * <p>注意这是<b>实体出场</b>，不是 boss 蓄力 —— boss 蓄力期光束还不存在。
	 */
	private static final int CHARGE_TICKS = 20;

	/** 本次施放已蓄力的 tick 数（蓄满才生成光束实体）。 */
	private int chargeTicks;

	public SkyLaserAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(SkyLaserModifier.COOLDOWN, SkyLaserModifier.MIN_RANGE, SkyLaserModifier.MAX_RANGE, golem, lv);
	}

	/** 光束还没生成 = 傀儡仍在蓄力（此阶段要持续 tick 推进蓄力，且收回不进冷却）。 */
	@Override
	protected boolean isCasting() {
		return !beamFired();
	}

	/** 光束已生成但还在出场动画（不结算伤害）：此阶段收回也不进冷却。 */
	@Override
	protected boolean beamCharging() {
		return beam() instanceof CloudLaserEntity laser && laser.isCharging();
	}

	/** 二阶段（≤65% 生命）才开放，对应 Boss 激光只在 angry 状态使用。 */
	@Override
	public boolean canUse() {
		return LMArmorHelper.cloudFinalForm(golem) && super.canUse();
	}

	@Override
	protected boolean performLaserAttack(LivingEntity target) {
		if (golem.level().isClientSide) return true;
		golem.getLookControl().setLookAt(target, 30, 90);
		// 蓄力期：场上还没有光束，傀儡自己悬停充能（原 boss 在 attackTicks 19 才生成光束实体）。
		if (!beamFired()) {
			if (chargeTicks < CHARGE_TICKS) {
				if (chargeTicks == 0) {
					// 原 boss 蓄力音：光束实体原本在 tick 1 播，现在蓄力期还没有实体，由这里播。
					golem.playSound(ModSounds.BEAM_CHARGE.get(), 3.0F, 1.0F);
				}
				chargeTicks++;
				return false;
			}
			// 蓄满：生成光束，实体自带 20 tick 出场动画，动画结束才开始结算伤害。
			var beam = new CloudLaserEntity(LMCompatRegistry.CLOUD_LASER.get(), golem.level(), golem,
					// 原 boss：EnergyBeamEntity(..., 75, ...)，其中前 20 tick 是实体出场动画。
					SkyLaserModifier.BEAM_DURATION, CHARGE_TICKS,
					// 浮云头盔：天穹激光伤害 +50%
					GolemCombatHelper.getAttackDamage(golem) * SkyLaserModifier.BEAM_DAMAGE
							* LMArmorHelper.cloudHelmetMult(golem));
			golem.level().addFreshEntity(beam);
			fireBeam(beam);
			markComplete();
			return false;
		}
		// 光束已生成：等它自己走完（基类在 beamAlive 为 false 时收尾进冷却）。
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


	@Override
	public void stop() {
		super.stop();
		chargeTicks = 0;
	}
}
