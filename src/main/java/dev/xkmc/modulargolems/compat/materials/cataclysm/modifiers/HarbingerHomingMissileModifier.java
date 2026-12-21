package dev.xkmc.modulargolems.compat.materials.cataclysm.modifiers;

import dev.xkmc.modulargolems.compat.materials.cataclysm.armor.CataArmorHelper;
import java.util.List;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import dev.xkmc.cataclysm_mux.GolemCataProxy;
import dev.xkmc.l2damagetracker.contents.attack.DamageData;
import dev.xkmc.l2damagetracker.contents.attack.DamageModifier;
import dev.xkmc.modulargolems.compat.materials.cataclysm.CataCompatRegistry;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGConfig;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import dev.xkmc.modulargolems.compat.materials.cataclysm.armor.CataArmorHelper;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.function.BiConsumer;

public class HarbingerHomingMissileModifier extends GolemModifier {
	public static final int COOLDOWN = 100;
	public static final int SHOT_COUNT = 3;
	public static final int MAX_RANGE = 36;
	/** 施放的最小距离（格）；0 表示不限制。 */
	public static final int MIN_RANGE = 0;

	public static int cooldownFor(int lv) {
		return Math.max(1, COOLDOWN >> (lv - 1));
	}


	public HarbingerHomingMissileModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(5, new HarbingerHomingMissileAttackGoal(entity, lv).withName(this.getDescriptionId()));
	}


	@Override
	public List<MutableComponent> getDetail(int v) {
		var aqua = ChatFormatting.AQUA;
		// 单侧 3 发；两臂都装时两侧各 3 发，二阶段改为同 tick 双侧齐射（仍是 3 轮）。
		int count = SHOT_COUNT * Math.max(1, Math.min(v, 2));
		var num = Component.literal(String.valueOf(count)).withStyle(aqua);
		var thr = CataArmorHelper.healthPct(CataArmorHelper.HALF_HEALTH).copy().withStyle(aqua);
		// 第三个占位符是技能等级：到这一级（双臂 = 2 级）导弹才变齐射。
		var lvl = Component.literal(String.valueOf(Math.min(v, 2))).withStyle(aqua);
		return List.of(Component.translatable(getDescriptionId() + ".desc", num, thr, lvl)
				.withStyle(ChatFormatting.GREEN));
	}

}
