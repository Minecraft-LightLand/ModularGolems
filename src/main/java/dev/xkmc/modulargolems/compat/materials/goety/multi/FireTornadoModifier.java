package dev.xkmc.modulargolems.compat.materials.goety.multi;

import com.Polarice3.Goety.common.entities.projectiles.FireTornado;
import dev.xkmc.modulargolems.compat.materials.goety.modifier.IApostleModifier;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.function.BiConsumer;

public class FireTornadoModifier extends GolemModifier implements IApostleModifier {

	/** 施放冷却（tick）。 */
	public static final int COOLDOWN = 200;
	/** 施放距离下限（格）；0 表示不限制。 */
	public static final int MIN_RANGE = 0;
	/** 施放距离上限（格），随等级增加。 */
	public static int maxRange(int lv) {
		return 16 + lv * 2;
	}

	public FireTornadoModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(20, new FireTornadoAttackGoal(entity, lv).withName(this.getDescriptionId()));
	}

	@Override
	public void onHurtTarget(AbstractGolemEntity<?, ?> entity, LivingHurtEvent event, int level) {
		if (event.getSource().getDirectEntity() instanceof FireTornado && event.getSource().getEntity() == entity) {
			event.setAmount(event.getAmount() * (1 + 0.5f * (level - 1)));
		}
	}

}
