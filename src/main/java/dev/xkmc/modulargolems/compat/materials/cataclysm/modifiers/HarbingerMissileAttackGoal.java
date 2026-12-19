package dev.xkmc.modulargolems.compat.materials.cataclysm.modifiers;

import dev.xkmc.modulargolems.compat.materials.cataclysm.armor.CataArmorHelper;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemPartType;
import dev.xkmc.modulargolems.compat.materials.cataclysm.CataCompatRegistry;
import dev.xkmc.cataclysm_mux.MWCataProxy;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BurstRangedGoal;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;

/**
 * Fires three tracking missiles in a row, spreading them over nearby targets and dumping every missile
 * on the same one when there is nobody else in range. Shares {@link BurstRangedGoal} with the other
 * three shot skills, which is what spreads a burst over several ticks and cycles the target list.
 */
public class HarbingerMissileAttackGoal extends BurstRangedGoal {

	/** 本轮齐射内的发射序号，用于取 右 → 左 → 中。 */
	private int shotIndex = 0;

	@Override
	public void start() {
		super.start();
		shotIndex = 0;
	}

	public HarbingerMissileAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(HarbingerMissileModifier.cooldownFor(lv), HarbingerMissileModifier.MIN_RANGE, HarbingerMissileModifier.MAX_RANGE, golem, lv);
	}

	/**
	 * 1 级 1 发；2 级 3 发（右、左、中）。
	 * <p>
	 * 原 boss 是三个头各自独立开火（各 3 发、间隔 30~50 tick），这里简化成一轮齐射。
	 */
	@Override
	protected int getBurstCount() {
		return lv >= 2 ? 3 : 1;
	}

	/** 原 boss MissileLaunchGoal：80/84/88 一侧三发，98/102/106 另一侧三发。 */
	@Override
	protected int getBurstDelay() {
		return 4;
	}

	/**
	 * 发射顺序：右 → 左 → 中。
	 * <p>
	 * 右 / 左取手臂高度，中取头部高度 —— 对应原 boss 的 {@code getHeadY}：
	 * {@code head<=0} 是 {@code Y+3.0}（头部），{@code head>0} 是 {@code Y+2.6}（手臂）。
	 * 原 boss 三个头各自独立开火，这里简化成一轮各一发。
	 * <p>
	 * 1 级只发 1 发：人形 / 金属随机选一侧手臂，犬形从正中发射。
	 */
	@Override
	protected void fire(LivingEntity target, float lateral) {
		// 犬形没有手臂：从正中（头部）出膛。
		if (golem.getType() == GolemTypes.ENTITY_DOG.get()) {
			shoot(target, false, true);
			return;
		}
		// 1 级只发一发：人形 / 金属随机选一侧手臂。
		if (lv < 2) {
			shoot(target, golem.getRandom().nextBoolean(), false);
			return;
		}
		// 2 级 3 发：按本轮的序号取右 → 左 → 中。
		// 不能用 lateral：它是「同一目标第几次被打」的槽位（0 / -0.5 / +0.5），
		// 单目标时恰好是 0/-0.5/+0.5，映射到中/右/左，与我们要的顺序不符。
		int idx = shotIndex++ % 3;
		if (idx == 0) shoot(target, true, false);
		else if (idx == 1) shoot(target, false, false);
		else shoot(target, false, true);
	}

	/**
	 * @param right 从右侧手臂发射
	 * @param head  从头部中心发射（高度取头部，横向不偏移）
	 */
	private void shoot(LivingEntity target, boolean right, boolean head) {
		// 先转向目标：{@link AbstractGolemEntity#getBeamOrigin()} 依赖头部朝向，
		// 放在转向之前会用到上一 tick 的朝向。
		var flat = new Vec3(target.getX() - golem.getX(), 0, target.getZ() - golem.getZ()).normalize();
		float faceYaw = (float) (Mth.atan2(-flat.x, flat.z) * Mth.RAD_TO_DEG);
		golem.setYRot(faceYaw);
		golem.yBodyRot = faceYaw;
		golem.yHeadRot = faceYaw;

		Vec3 from;
		if (head) {
			// 中间那发与死亡激光共用同一个发射点（头部的 pivot + muzzle），
			// 这样高度和激光完全一致。
			from = golem.getBeamOrigin();
		} else {
			double yaw = golem.yBodyRot * Mth.DEG_TO_RAD;
			double w = 0.4F * golem.getBbWidth();
			double dx = Math.cos(yaw) * w;
			double dz = Math.sin(yaw) * w;
			// 左右两发仍从手臂高度发出。
			from = golem.position().add(right ? -dx : dx, golem.getBbHeight() * 0.62, right ? -dz : dz);
		}
		Vec3 dir = target.getEyePosition().subtract(from).normalize();
		MWCataProxy.shootMissile(golem, dir, from);
	}


	private boolean hasArm(boolean right) {
		if (golem.getType() != GolemTypes.ENTITY_GOLEM.get()) return true;
		return golem.getMaterials().get((right ? MetalGolemPartType.RIGHT : MetalGolemPartType.LEFT).ordinal())
				.modifiers().containsKey(CataCompatRegistry.HARBINGER_WITHER_MISSILE.get());
	}

	@Override
	protected BackstepHelper backstep() {
		return new BackstepHelper(golem, BackstepHelper.DEFAULT_DISTANCE, BackstepHelper.DEFAULT_HEIGHT);
	}


	@Override
	protected double getLeapRange() {
		return BackstepHelper.DEFAULT_LEAP_RANGE;
	}
	/** 冷却固定，不再因二阶段缩短。 */
	/** 生命值低于上限的一半（或穿胸甲）时冷却减半，与原 boss 一致。 */
	@Override
	protected int getWaitTime() {
		int base = super.getWaitTime();
		return CataArmorHelper.harbingerFinalForm(golem) ? Math.max(1, base / 2) : base;
	}

}
