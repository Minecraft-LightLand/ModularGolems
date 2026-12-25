package dev.xkmc.modulargolems.compat.materials.blazegear;

import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.function.BiConsumer;

public class BlazingModifier extends GolemModifier {

	/** 两轮连发之间的间隔（tick）：原实现为 60 tick 蓄力 + 100 tick 冷却。 */
	public static final int COOLDOWN = 160;
	/** 施放距离上限（格）。 */
	public static final int MAX_RANGE = 48;
	/** 施放的最小距离（格）；0 表示不限制。 */
	public static final int MIN_RANGE = 0;

	public BlazingModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(20, new BlazeAttackGoal(entity, lv).withName(this.getDescriptionId()));
	}

	@Override
	public void onClientTick(AbstractGolemEntity<?, ?> entity, int value) {
		entity.level().addParticle(ParticleTypes.LARGE_SMOKE, entity.getRandomX(0.5D), entity.getRandomY(), entity.getRandomZ(0.5D), 0.0D, 0.0D, 0.0D);
	}

}
