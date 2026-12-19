package dev.xkmc.modulargolems.compat.materials.cataclysm.modifiers;

import dev.xkmc.cataclysm_mux.GolemCataProxy;
import dev.xkmc.modulargolems.compat.materials.cataclysm.armor.CataArmorHelper;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BaseChargedRangedGoal;
import dev.xkmc.modulargolems.util.GolemTargetUtil;
import net.minecraft.world.entity.LivingEntity;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;

public class ScyllaLightningStormAttackGoal extends BaseChargedRangedGoal {

	private LivingEntity castTarget;

	public ScyllaLightningStormAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(ScyllaLightningStormModifier.COOLDOWN, ScyllaLightningStormModifier.MIN_RANGE, ScyllaLightningStormModifier.MAX_RANGE, golem, lv);
	}

	@Override
	public boolean canUse() {
		// 风暴之怒只在完整形态（半血以下，或被风暴胸甲钉住）可用
		return CataArmorHelper.stormFinalForm(golem) && super.canUse();
	}

	@Override
	protected int castLength() {
		return ScyllaLightningStormModifier.CLOUD_TICKS + ScyllaLightningStormModifier.SPEAR_TICKS + 1;
	}

	/** 只有傀儡本身没了才中断，目标死了沿用起手目标继续打完。 */
	@Override
	protected boolean castInterrupted(LivingEntity target) {
		return golem.isRemoved();
	}

	@Override
	protected void onCastStart(LivingEntity target) {
		castTarget = target;
		// 风暴之怒本身是范围技：一旦起手就放完（castInterrupted 已放宽为只在本体消失时中断）。
		commitCast();
	}

	@Override
	protected void onCastStop() {
		castTarget = null;
	}

	@Override
	protected void tickCast(LivingEntity target) {
		if (castTicks % 3 == 0) GolemCataProxy.scyllaStormParticles(golem);
		// 幻影水蛇属于风暴之怒本体，起手特效与召唤始终按时序推进；
		// 召唤数量只看生命值（2/3 以下一对、1/3 以下再来一对）。
		if (castTicks <= ScyllaLightningStormModifier.CLOUD_TICKS) {
			serpentPhase();
		}
		double x = golem.getX();
		double y = golem.getY() + golem.getBbHeight() * 2.8;
		double z = golem.getZ();
		if (castTicks <= ScyllaLightningStormModifier.CLOUD_TICKS) {
			// 本体 attackState 9 在 tick 56~114 每 tick 推开 5.5 格内的目标，防止贴脸
			stormKnockback();
			GolemCataProxy.scyllaThunderCloudStorm(golem, x, y, z);
			GolemCataProxy.scyllaThunderCloudLightning(golem, x, y, z);
		} else if (castTicks == ScyllaLightningStormModifier.CLOUD_TICKS + 1) {
			// 本体 attackState 9 tick 114：雷云收束时的 SUPER_LIGHTNING + 闪电爆裂
			GolemCataProxy.scyllaThunderCloudBurst(golem);
		} else if (castTicks <= ScyllaLightningStormModifier.CLOUD_TICKS + ScyllaLightningStormModifier.SPEAR_TICKS) {
			LivingEntity t = golem.getTarget();
			if (t == null || t.isRemoved()) {
				t = castTarget;
			}
			if (t != null && !t.isRemoved()) {
				GolemCataProxy.scyllaThunderCloudSpear(golem, t, x, y, z);
			}
		}
	}

	/**
	 * 幻影水蛇起手，时序对齐本体 {@code SummonSnake}（attackState 26）。
 */
	private void serpentPhase() {
		var anchor = anchor();
		GolemCataProxy.scyllaSummonGather(golem, castTicks);
		if (castTicks == SERPENT_TICK_1) {
			if (CataArmorHelper.stormFinalFormAt(golem, CataArmorHelper.TWO_THIRDS)) {
				summonSerpents(ScyllaLightningStormModifier.SERPENT_SPREAD_1);
			}
		} else if (castTicks == SERPENT_TICK_2) {
			if (CataArmorHelper.stormFinalFormAt(golem, CataArmorHelper.ONE_THIRD)) {
				summonSerpents(ScyllaLightningStormModifier.SERPENT_SPREAD_2);
			}
		}
		if (castTicks == ScyllaLightningStormModifier.SERPENT_RING_TICK) {
			GolemCataProxy.scyllaSummonRing(golem, anchor.position(), anchor.getYRot());
			GolemCataProxy.scyllaSummonRoar(golem);
		}
		for (int i = 1; i <= ScyllaLightningStormModifier.SERPENT_ROAR_COUNT; i++) {
			if (castTicks == ScyllaLightningStormModifier.SERPENT_RING_TICK + i * ScyllaLightningStormModifier.SERPENT_ROAR_GAP) {
				GolemCataProxy.scyllaSummonRoar(golem);
			}
		}
		if (castTicks > ScyllaLightningStormModifier.SERPENT_RING_TICK
				&& castTicks < ScyllaLightningStormModifier.SERPENT_ORB_END) {
			GolemCataProxy.scyllaStormParticles(golem);
		}
	}

	private void summonSerpents(float spread) {
		LivingEntity target = golem.getTarget();
		if (target == null || target.isRemoved()) target = castTarget;
		if (target == null || target.isRemoved()) return;
		float half = spread / 2.0F;
		double area = CataArmorHelper.serpentAreaScale(golem);
		var anchor = anchor();
		GolemCataProxy.summonStormSerpent(golem, anchor.position(), anchor.getYRot(), target, -half, 0, area);
		GolemCataProxy.summonStormSerpent(golem, anchor.position(), anchor.getYRot(), target, half, 8, area);
	}

	/** 本体 {@code SummonSnake} 的召唤帧：attackTicks 28 / 40。 */
	private static final int SERPENT_TICK_1 = 28, SERPENT_TICK_2 = 40;

	/**
	 * 复刻本体 {@code Scylla_Entity.Stormknockback(0.7F, 5.5D)}。
 */
	private void stormKnockback() {
		if (golem.level().isClientSide()) return;
		double radius = ScyllaLightningStormModifier.STORM_KNOCKBACK_RADIUS;
		for (LivingEntity e : golem.level().getEntitiesOfClass(LivingEntity.class,
				golem.getBoundingBox().inflate(radius))) {
			if (!GolemTargetUtil.canTarget(golem, e)) continue;
			double dx = e.getX() - golem.getX();
			double dz = e.getZ() - golem.getZ();
			double d2 = Math.max(dx * dx + dz * dz,
					ScyllaLightningStormModifier.STORM_KNOCKBACK_MIN_DIST * ScyllaLightningStormModifier.STORM_KNOCKBACK_MIN_DIST);
			double power = e.isShiftKeyDown()
					? ScyllaLightningStormModifier.STORM_KNOCKBACK / 3
					: ScyllaLightningStormModifier.STORM_KNOCKBACK;
			e.push(dx / d2 * power, 0.0, dz / d2 * power);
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
