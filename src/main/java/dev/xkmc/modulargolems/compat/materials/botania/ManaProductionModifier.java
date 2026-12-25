package dev.xkmc.modulargolems.compat.materials.botania;

import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.init.data.MGConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;

public class ManaProductionModifier extends ManaModifier {

	public ManaProductionModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public double onHealTick(double heal, AbstractGolemEntity<?, ?> entity, int level) {
		int prod = MGConfig.COMMON.manaProductionVal.get() * level;
		new BotUtils(entity).generateMana(prod);
		return heal;
	}

	public List<MutableComponent> getDetail(int v) {
		var prod = MGConfig.COMMON.manaProductionVal.get() * v;
		var cprod = Component.literal("" + prod).withStyle(ChatFormatting.AQUA);
		return List.of(Component.translatable(getDescriptionId() + ".desc", cprod).withStyle(ChatFormatting.GREEN));
	}
}
