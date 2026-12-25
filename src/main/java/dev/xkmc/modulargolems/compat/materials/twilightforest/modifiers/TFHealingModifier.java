package dev.xkmc.modulargolems.compat.materials.twilightforest.modifiers;

import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.init.data.MGConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import twilightforest.init.TFDimensionSettings;

import java.util.List;

public class TFHealingModifier extends GolemModifier {

	public TFHealingModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public double onInventoryHealTick(double heal, HealingContext ctx, int level) {
		if (ctx.owner().level().dimensionTypeId().equals(TFDimensionSettings.TWILIGHT_DIM_TYPE)) {
			return heal * (1 + MGConfig.COMMON.compatTFHealing.get() * level);
		}
		return heal;
	}

	public List<MutableComponent> getDetail(int v) {
		int bonus = (int) Math.round((MGConfig.COMMON.compatTFHealing.get() * v) * 100);
		var val = Component.literal(bonus + "%").withStyle(ChatFormatting.AQUA);
		return List.of(Component.translatable(getDescriptionId() + ".desc", val).withStyle(ChatFormatting.GREEN));
	}

}
