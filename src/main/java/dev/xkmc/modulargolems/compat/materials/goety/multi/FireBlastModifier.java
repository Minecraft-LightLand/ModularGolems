package dev.xkmc.modulargolems.compat.materials.goety.multi;

import dev.xkmc.modulargolems.compat.materials.goety.modifier.IApostleModifier;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.function.BiConsumer;

public class FireBlastModifier extends GolemModifier implements IApostleModifier {

	/** 施放冷却（tick）。 */
	public static final int COOLDOWN = 200;
	/** 施放距离下限（格）；0 表示不限制。 */
	public static final int MIN_RANGE = 0;
	/** 施放距离上限（格）。 */
	public static final int MAX_RANGE = 35;

	public FireBlastModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(20, new FireBlastAttackGoal(entity, lv).withName(this.getDescriptionId()));
	}

}
