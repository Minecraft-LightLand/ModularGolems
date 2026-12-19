package dev.xkmc.modulargolems.content.modifier.special;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.item.ranged.SonicCannonItem;
import dev.xkmc.modulargolems.util.GolemTargetUtil;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Fires a sonic beam that damages everything along its path. Built on {@link BaseChargedRangedGoal}
 * like the other charged ranged skills:「蓄力（{@link #CHARGE_DELAY} tick）→ 发射」期间不写冷却，
 * 打完才进冷却。光束扫过整条线，只有在傀儡能横扫时才命中额外目标。
 */
public class SonicAttackGoal extends BaseChargedRangedGoal {

	private static final double BEAM_LENGTH = 16;
	/** 前摇：发射前 CHARGE_DELAY tick 蓄力（播蓄力音效并锁定目标眼睛位置）。 */
	private static final int CHARGE_DELAY = 34;

	/** 蓄力期间锁定的目标眼睛位置，发射时用它而不是发射瞬间再取。 */
	private Vec3 targetPos;

	public SonicAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(200, 0, 16, golem, lv);
	}

	@Override
	public boolean canUse() {
		// 主手拿着声波炮时不放本技能：交给声波炮本身处理，避免叠加
		if (golem.getMainHandItem().getItem() instanceof SonicCannonItem) return false;
		return super.canUse();
	}

	@Override
	protected int castLength() {
		return CHARGE_DELAY;
	}

	@Override
	protected void onCastStart(LivingEntity target) {
		golem.playSound(SoundEvents.WARDEN_SONIC_CHARGE, 3.0F, 1.0F);
	}

	@Override
	protected void tickCast(LivingEntity target) {
		// 蓄力期间不断锁定目标眼睛位置，发射时用它而不是发射瞬间再取。
		targetPos = target.getEyePosition();
	}

	@Override
	protected void onCastFinish(LivingEntity le) {
		// the boom leaves from the body rather than a fixed height, so it lines up on the shorter golems too
		Vec3 src = golem.position().add(0.0D, golem.getBbHeight() * 0.6F, 0.0D);
		// 优先用蓄力期间锁定的位置；没有则退回当前目标眼睛位置
		Vec3 dst = targetPos != null ? targetPos : le.getEyePosition();
		Vec3 dir = dst.subtract(src).normalize();
		targetPos = null;

		for (int i = 1; i < 17; ++i) {
			Vec3 vec33 = src.add(dir.scale(i));
			if (golem.level() instanceof ServerLevel level)
				level.sendParticles(ParticleTypes.SONIC_BOOM, vec33.x, vec33.y, vec33.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
		}

		golem.playSound(SoundEvents.WARDEN_SONIC_BOOM, 3.0F, 1.0F);
		var attr = golem.getAttribute(GolemTypes.GOLEM_SWEEP.holder());
		List<LivingEntity> target = new ArrayList<>();
		if (attr != null && attr.getValue() > 0) {
			AABB aabb = new AABB(src, src.add(dir.scale(BEAM_LENGTH)));
			for (var e : golem.level().getEntities(golem, aabb)) {
				if (e instanceof LivingEntity x && GolemTargetUtil.canTarget(golem, x)) {
					target.add(x);
				}
			}
		}
		if (GolemTargetUtil.canTarget(golem, le) && !target.contains(le)) {
			target.add(le);
		}
		for (var e : target) {
			e.hurt(golem.level().damageSources().sonicBoom(golem), 10 * lv);
			double d1 = 0.5D * (1.0D - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
			double d0 = 2.5D * (1.0D - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
			e.push(dir.x() * d0, dir.y() * d1, dir.z() * d0);
		}
	}

	@Override
	protected void onCastStop() {
		targetPos = null;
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
