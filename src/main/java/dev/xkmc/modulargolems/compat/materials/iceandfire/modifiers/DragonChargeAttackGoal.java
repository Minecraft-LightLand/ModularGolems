package dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers;

import dev.xkmc.modulargolems.compat.materials.iceandfire.IAFCompatRegistry;
import dev.xkmc.modulargolems.compat.materials.iceandfire.proxy.IAFProxy;
import dev.xkmc.modulargolems.compat.materials.iceandfire.proxy.IAFProxy.DragonKind;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;
import dev.xkmc.modulargolems.content.modifier.special.BaseChargedRangedGoal;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * 龙炎弹：蓄力 {@link DragonChargeModifier#CHARGE_TICKS} tick 后发射一枚冰火原版弹体。
 * <p>
 * 复刻龙的 {@code HOVER_BLAST}：{@code ANIMATION_FIRECHARGE} 第 20 tick 才真正射出。
 * 弹体已射出即算释放成功（{@code commitCastNow}），剩余只是收招动画。
 */
public class DragonChargeAttackGoal extends BaseChargedRangedGoal {

	private final DragonChargeModifier mod;
	private final DragonKind kind;

	public DragonChargeAttackGoal(AbstractGolemEntity<?, ?> golem, int lv, DragonChargeModifier mod) {
		super(DragonChargeModifier.COOLDOWN, DragonChargeModifier.MIN_RANGE,
				DragonChargeModifier.MAX_RANGE, golem, lv);
		this.mod = mod;
		this.kind = mod.kind();
	}

	@Override
	protected int castLength() {
		return DragonChargeModifier.CHARGE_TICKS + 4;
	}

	@Override
	protected void tickCast(LivingEntity target) {
		if (castTicks != DragonChargeModifier.CHARGE_TICKS) return;
		fire(target);
		// 弹体已射出即算释放成功：后面几 tick 只是收招，立刻进冷却。
		commitCastNow();
	}

	/**
	 * 发射一枚龙炎弹。复刻原版 {@code shootFireAtMob}：
	 * 先播吐息音效（音量 4.0），再从头部朝目标生成弹体。
	 * <p>
	 * 用自建的 {@link DragonChargeEntity} 而不是冰火原版弹体：
	 * 原版 {@code onHit} 的伤害结算被 {@code owner instanceof EntityDragonBase} 包死，
	 * 傀儡当 owner 时命中不掉血。
	 */
	private void fire(LivingEntity target) {
		var sound = IAFProxy.get().breathSound(kind);
		if (sound != null) golem.playSound(sound, 4.0F, 1.0F);
		// getBeamOrigin() 是头部挂点，弹体从那里出发视觉上偏高，整体下移一点。
		Vec3 from = golem.getBeamOrigin().add(0.0D, DragonChargeModifier.MUZZLE_DROP, 0.0D);
		Vec3 dir = target.getEyePosition().subtract(from).normalize();
		int stage = DragonBreathModifier.stage(golem);
		DragonChargeEntity charge = new DragonChargeEntity(
				IAFCompatRegistry.DRAGON_CHARGE.get(), golem.level(), golem, kind, stage,
				mod.directDamageFactor(),
				from.x, from.y, from.z, dir.x, dir.y, dir.z);
		golem.level().addFreshEntity(charge);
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