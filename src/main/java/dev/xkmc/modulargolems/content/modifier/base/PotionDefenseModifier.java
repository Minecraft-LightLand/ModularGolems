package dev.xkmc.modulargolems.content.modifier.base;

import dev.xkmc.l2library.base.effects.EffectUtil;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.init.data.MGLangData;
import dev.xkmc.modulargolems.util.RomanNumerals;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.List;
import java.util.function.Supplier;

public class PotionDefenseModifier extends GolemModifier {

	private final Supplier<MobEffect> effect;

	public PotionDefenseModifier(int maxLevel, Supplier<MobEffect> effect) {
		super(StatFilterType.HEALTH, maxLevel);
		this.effect = effect;
	}

	private MobEffectInstance getIns(int lv) {
		// 根据给定的等级 lv 创建并返回一个 MobEffectInstance 实例
		return new MobEffectInstance(effect.get(), 40, lv - 1, false, false);
	}

	@Override// 重写了从父类继承的 onAiStep 方法
	// 每个 AI 步骤（即每个游戏刻）被调用一次
	public void onAiStep(AbstractGolemEntity<?, ?> golem, int level) {
		EffectUtil.refreshEffect(golem, getIns(level), EffectUtil.AddReason.SELF, golem);
	}

	@Override
	public List<MutableComponent> getDetail(int v) {
		MobEffectInstance ins = getIns(v);
		MutableComponent lang = Component.translatable(ins.getDescriptionId());
		MobEffect mobeffect = ins.getEffect();
		if (ins.getAmplifier() > 0) {
			lang = Component.translatable("potion.withAmplifier", lang,
					Component.literal(RomanNumerals.of(ins.getAmplifier() + 1)));
		}
		lang = lang.withStyle(mobeffect.getCategory().getTooltipFormatting());
		return List.of(MGLangData.POTION_DEFENSE.get(lang).withStyle(ChatFormatting.GREEN));
	}
}
