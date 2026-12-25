package dev.xkmc.modulargolems.compat.materials.create.modifier;

import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.init.data.MGConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;

public class MechMobileModifier extends GolemModifier {

	public MechMobileModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	public List<MutableComponent> getDetail(int v) {
		int reduce = (int) Math.round(v * MGConfig.COMMON.mechSpeed.get() * 100);
		var val = Component.literal(reduce + "%").withStyle(ChatFormatting.AQUA);
		return List.of(Component.translatable(getDescriptionId() + ".desc", val).withStyle(ChatFormatting.GREEN));
	}

}
