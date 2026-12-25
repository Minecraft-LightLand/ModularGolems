package dev.xkmc.modulargolems.compat.materials.botania;

import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.init.data.MGConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.List;
import java.util.function.BiConsumer;

public class ManaBurstModifier extends ManaModifier {

	/** 施放冷却（tick）。 */
	public static final int COOLDOWN = 40;
	/** 施放距离下限（格）；0 表示不限制。 */
	public static final int MIN_RANGE = 0;
	/** 施放距离上限（格）。 */
	public static final int MAX_RANGE = 48;

	public ManaBurstModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(20, new ManaBurstAttackGoal(entity, lv).withName(this.getDescriptionId()));
	}

	public List<MutableComponent> getDetail(int v) {
		int prob = (int) Math.round((MGConfig.COMMON.manaBurstDamage.get() * v) * 100);
		int manaCost = MGConfig.COMMON.manaBurstCost.get() * v;
		var cprob = Component.literal(prob + "%").withStyle(ChatFormatting.AQUA);
		var ccost = Component.literal("" + manaCost).withStyle(ChatFormatting.AQUA);
		return List.of(Component.translatable(getDescriptionId() + ".desc", cprob, ccost).withStyle(ChatFormatting.GREEN));
	}

}
