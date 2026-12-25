package dev.xkmc.modulargolems.compat.materials.eeeab.guardian;

import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.function.BiConsumer;

/**
 * 无名守卫 - 招式7：激光束。
 * 对应 {@code GuardianShootLaserGoal} 的 {@code LASER_ANIMATION}（120 tick），使用 {@code EntityGuardianLaser}。
 * <p>
 * <b>⚠ 未使用：</b>本 Modifier <b>没有</b>在 {@code EEEABCompatRegistry} 里 {@code reg(...)} 注册，
 * 也没有对应的 {@code modifier.modulargolems.guardian_laser} 语言键，因此不会出现在任何傀儡身上。
 * 保留它（连同 {@link GuardianLaserAttackGoal}）作为复刻参考；
 * 真正在用、带红线预警的是 {@code AnnihilatorLaserModifier}（湮灭者激光）。
 */
public class GuardianLaserModifier extends GolemModifier {	public static final int COOLDOWN = 100;
	public static final int MIN_RANGE = 4, MAX_RANGE = 32;
	/** 等级只缩短冷却（每级减半，最低 1），与其它技能一致。 */
	public static int cooldownFor(int lv) {
		return Math.max(1, COOLDOWN >> (lv - 1));
	}


	public GuardianLaserModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(10, new GuardianLaserAttackGoal(entity, lv).withName(this.getDescriptionId()));
	}

}
