package dev.xkmc.modulargolems.compat.materials.blazegear;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BurstRangedGoal;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.SmallFireball;

import java.util.List;

/**
 * 烈焰之臂的连发火球。
 * <p>
 * 原本是自写 {@code Goal}：60 tick 蓄力 → 每 6 tick 一发、共 {@code lv} 发 → 100 tick 冷却。
 * 现在改走 {@link BurstRangedGoal}（与灾变鸣雷槊 {@code ScyllaLightningAttackGoal} 同一套骨架），
 * 射程 / 冷却 / 让位 / 施放语音都由远程技能基类统一处理，这里只描述「打什么、怎么打」。
 * <p>
 * 节奏等价：{@link BlazingModifier#COOLDOWN} 取 160 = 原 60 tick 蓄力 + 100 tick 冷却，
 * 两者总周期一致，只是前摇并进了施放间隔。
 */
public class BlazeAttackGoal extends BurstRangedGoal {

	/** 连发时两发火球之间的间隔（tick）。 */
	private static final int BURST_DELAY = 6;

	public BlazeAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(BlazingModifier.COOLDOWN, BlazingModifier.MIN_RANGE, BlazingModifier.MAX_RANGE, golem, lv);
	}

	/** 齐射数量：每级 1 发。 */
	@Override
	protected int getBurstCount() {
		return Math.max(1, lv);
	}

	@Override
	protected int getBurstDelay() {
		return BURST_DELAY;
	}

	/** 原实现只有在能看到目标时才开火；基类默认不看视线，这里补回来，避免隔墙喷火球。 */
	@Override
	public boolean canUse() {
		var target = golem.getTarget();
		return target != null && golem.getSensing().hasLineOfSight(target) && super.canUse();
	}

	/** 全部火球都朝主目标打：原实现只锁定当前目标，不分摊给附近其它目标。 */
	@Override
	protected void collectTargets(LivingEntity main, int count, List<LivingEntity> out) {
		out.clear();
		out.add(main);
	}

	/** 弹道保持原实现的三角形散布，不额外做横向偏移（{@code lateral} 忽略）。 */
	@Override
	protected void fire(LivingEntity target, float lateral) {
		double dist = Math.sqrt(Math.sqrt(golem.distanceToSqr(target))) * 0.5D;
		double dx = target.getX() - golem.getX();
		double dy = target.getY(0.5D) - golem.getY(0.5D);
		double dz = target.getZ() - golem.getZ();
		var random = golem.getRandom();
		SmallFireball fireball = new SmallFireball(golem.level(), golem,
				random.triangle(dx, 2.297D * dist), dy, random.triangle(dz, 2.297D * dist));
		fireball.setPos(fireball.getX(), golem.getY(0.5D) + 0.5D, fireball.getZ());
		golem.level().addFreshEntity(fireball);
		if (!golem.isSilent()) {
			golem.level().levelEvent(null, 1018, golem.blockPosition(), 0);
		}
	}

}
