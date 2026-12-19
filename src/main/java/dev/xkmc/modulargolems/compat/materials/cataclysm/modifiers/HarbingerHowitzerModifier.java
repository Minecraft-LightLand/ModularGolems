package dev.xkmc.modulargolems.compat.materials.cataclysm.modifiers;

import dev.xkmc.modulargolems.compat.materials.cataclysm.armor.CataArmorHelper;
import java.util.List;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.function.BiConsumer;

public class HarbingerHowitzerModifier extends GolemModifier {
	public static final int COOLDOWN = 200;
	/** 施放距离上限（格）。 */
	public static final int MAX_RANGE = 16;
	/** 施放的最小距离（格）；0 表示不限制。 */
	public static final int MIN_RANGE = 0;


	public HarbingerHowitzerModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(1, new HarbingerHowitzerAttackGoal(entity, lv).withName(this.getDescriptionId()));
	}

	/** 单侧基础榴弹数；二阶段（或穿胸甲）每侧增加 {@link #POWERED_BONUS} 发。 */
	public static final int SIDE_COUNT = 5;
	public static final int POWERED_BONUS = 2;

	/** 单侧榴弹数。 */
	public static int sideCount(AbstractGolemEntity<?, ?> golem) {
		return SIDE_COUNT + (CataArmorHelper.harbingerFinalForm(golem) ? POWERED_BONUS : 0);
	}

	@Override
	public List<MutableComponent> getDetail(int v) {
		var aqua = ChatFormatting.AQUA;
		int count = SIDE_COUNT * Math.max(1, Math.min(v, 2));
		var num = Component.literal(String.valueOf(count)).withStyle(aqua);
		var thr = CataArmorHelper.healthPct(CataArmorHelper.HALF_HEALTH).copy().withStyle(aqua);
		// 二阶段每侧多抛 POWERED_BONUS 枚。
		var powered = Component.literal(String.valueOf((SIDE_COUNT + POWERED_BONUS) * Math.max(1, Math.min(v, 2))))
				.withStyle(aqua);
		return List.of(Component.translatable(getDescriptionId() + ".desc", num, thr, powered)
				.withStyle(ChatFormatting.GREEN));
	}

}
