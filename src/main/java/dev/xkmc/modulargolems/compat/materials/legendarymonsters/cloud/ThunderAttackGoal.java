package dev.xkmc.modulargolems.compat.materials.legendarymonsters.cloud;

import dev.xkmc.modulargolems.compat.materials.legendarymonsters.LMProxy;
import dev.xkmc.modulargolems.compat.materials.legendarymonsters.armor.LMArmorHelper;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.targeting.TargetManager;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;
import dev.xkmc.modulargolems.content.modifier.special.BaseChargedRangedGoal;
import dev.xkmc.modulargolems.util.GolemTargetUtil;
import dev.xkmc.modulargolems.util.SkillSound;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.entity.EntityTypeTest;

/**
 * 雷电拳：照 Cloud_Golem state31 的三段雷击 —— 第一段一列、第二段三列、第三段双列。
 * <p>
 * 每段都沿「傀儡 → 目标」方向铺 16 根雷柱（间距 1.25、逐根延迟落地）；多列时绕傀儡张开
 * {@link ThunderModifier#SIDE_ANGLE} 弧度（取自 Boss t37 的 ±0.3）。
 * <p>
 * 每列单独索敌：第 i 列打第 i 个目标，目标不够时多余的列才按上面的张角错开。
 */
public class ThunderAttackGoal extends BaseChargedRangedGoal {

	/** 三段雷击的触发 tick（相对施放起点），对应 Boss 的 20 / 37 / 68。 */
	private static final int[] WAVE_TICKS = {0, 20, 40};
	/** 每段的列形态：0 = 一列，1 = 三列，2 = 双列。 */
	private static final int[] WAVE_MODES = {0, 1, 2};
	/** 整招总长：最后一段（t40）后 5 tick 结束。 */
	private static final int TOTAL_TICKS = 45;

	private int wave;

	public ThunderAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(ThunderModifier.cooldownFor(lv), ThunderModifier.MIN_RANGE,
				ThunderModifier.MAX_RANGE, golem, lv);
	}

	@Override
	protected int castLength() {
		return TOTAL_TICKS;
	}

	@Override
	protected void onCastStart(LivingEntity target) {
		wave = 0;
	}

	@Override
	protected void tickCast(LivingEntity target) {
		// 原逻辑在本 tick 自增前用 castTicks 判断，这里 base 已自增过，故取 castTicks - 1。
		int t = castTicks - 1;
		if (wave < WAVE_TICKS.length && t >= WAVE_TICKS[wave]) {
			fireWave(target);
			wave++;
			// 最后一段（t40）发出即算释放成功：后面 5 tick 只是收招，立刻进冷却。
			if (wave >= WAVE_TICKS.length) commitCastNow();
			else commitCast();
		}
	}

	/**
	 * 放一段雷：Boss 在每段都会播 {@code LIGHTNING_BOLT_THUNDER}（音量 10）和
	 * {@code DRAGON_FIREBALL_EXPLODE}，并伴随 {@code controlledSmashParticles}；这里保留音效，
	 * 粒子交给客户端在命中点表现。
 */
	private void fireWave(LivingEntity target) {
		int mode = WAVE_MODES[wave];
		SkillSound.playChargeOnly(golem, SoundEvents.LIGHTNING_BOLT_THUNDER, 3.0F, 1.0F);
		SkillSound.playChargeOnly(golem, SoundEvents.DRAGON_FIREBALL_EXPLODE, 1.0F, 1.2F);
		// 地面释放类：雷柱从最底层坐骑脚下铺开（乘客释放时不在乘客身上）。
		var a = anchor();
		castColumns(golem, target, columnsOf(mode), damage(), a.getX(), a.getY(), a.getZ());
	}

	private void castColumns(AbstractGolemEntity<?, ?> golem, LivingEntity main, int columns, float dmg,
			double ax, double ay, double az) {
		List<LivingEntity> targets = collectTargets(golem, main);
		for (int i = 0; i < columns; i++) {
			if (i < targets.size()) {
				LMProxy.spawnCloudGolemThunderRow(golem, targets.get(i), 0.0F, dmg, ax, ay, az);
			} else {
				float angle = ThunderModifier.SIDE_ANGLE * (1 + (i - targets.size()) / 2);
				if (i % 2 == 1) angle = -angle;
				LMProxy.spawnCloudGolemThunderRow(golem, main, angle, dmg, ax, ay, az);
			}
		}
	}

	private static List<LivingEntity> collectTargets(AbstractGolemEntity<?, ?> golem, LivingEntity main) {
		var list = golem.level().getEntities(
				EntityTypeTest.forClass(LivingEntity.class),
				golem.getBoundingBox().inflate(ThunderModifier.SEARCH_RANGE),
				e -> GolemTargetUtil.canTarget(golem, e));
		list.sort(Comparator.comparing((LivingEntity e) -> e == main ? 0 : 1)
				.thenComparing(e -> Optional.ofNullable(
						TargetManager.predicateTarget(golem, e)
				).map(Enum::ordinal).orElse(100)));
		List<LivingEntity> ans = new ArrayList<>();
		for (var e : list) {
			if (ans.size() >= 3) break;
			ans.add(e);
		}
		if (ans.isEmpty()) ans.add(main);
		return ans;
	}

	private static int columnsOf(int mode) {
		return mode == 1 ? 3 : mode == 2 ? 2 : 1;
	}

	private float damage() {
		return LMProxy.bossDamage(golem, lv, 7.0f) * LMArmorHelper.cloudHelmetMult(golem);
	}

	/** 二阶段（≤65% 生命）才开放，对应 Boss state31 只在 angry 状态使用。 */
	@Override
	public boolean canUse() {
		return LMArmorHelper.cloudFinalForm(golem) && super.canUse();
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
