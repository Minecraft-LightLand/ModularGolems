package dev.xkmc.modulargolems.compat.materials.compositematerial.modifier;

import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.init.data.MGConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;

import java.util.List;

public class ObsidianModifier extends GolemModifier {

	public ObsidianModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onDamaged(AbstractGolemEntity<?, ?> entity, LivingDamageEvent event, int level) {
		int factor = MGConfig.COMMON.obsidianDamageReduction.get();
		event.setAmount(Math.max(0, event.getAmount() - level * factor));
	}

	public List<MutableComponent> getDetail(int v) {
		// flat damage reduction in points, not a percentage
		int factor = v * MGConfig.COMMON.obsidianDamageReduction.get();
		var val = Component.literal("" + factor).withStyle(ChatFormatting.AQUA);
		return List.of(Component.translatable(getDescriptionId() + ".desc", val).withStyle(ChatFormatting.GREEN));
	}
}
