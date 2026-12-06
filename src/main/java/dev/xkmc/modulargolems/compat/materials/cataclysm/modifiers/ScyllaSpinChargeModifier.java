package dev.xkmc.modulargolems.compat.materials.cataclysm.modifiers;

import dev.xkmc.cataclysm_mux.GolemCataProxy;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.content.modifier.special.ChargeHelper;
import dev.xkmc.modulargolems.util.GolemCombatHelper;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraftforge.event.entity.living.LivingDamageEvent;

import java.util.function.BiConsumer;

public class ScyllaSpinChargeModifier extends GolemModifier implements ChargeHelper.Modifier {
	public static final int COOLDOWN = 200;

	public static final int MAX_TICKS = 60;
	public static final float SPIN_SPEED = 15.0F;
	/** 横扫刀光与伤害的间隔（tick）。本体 attackState 7 在 29 / 40 / 51 各一次，间隔 11。 */
	public static final int SWING_INTERVAL = 11;
	public static final double MAX_RANGE = 16;
	/** 冲锋的最小距离（格）；0 表示不限制。 */
	public static final int MIN_RANGE = 0;

	@Override
	public int getCooldown(AbstractGolemEntity<?, ?> golem, int lv) {
		return COOLDOWN;
	}


	public ScyllaSpinChargeModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(1, new ScyllaSpinChargeAttackGoal(entity, lv, this));
	}

	@Override
	public void onDamaged(AbstractGolemEntity<?, ?> entity, LivingDamageEvent event, int level) {
		if (ScyllaSpinChargeAttackGoal.isCharging(entity)) {
			event.setAmount(event.getAmount() * ChargeHelper.CHARGE_DAMAGE_MULT);
		}
	}

	@Override
	public void setCharging(ChargeHelper.Instance ins, boolean on) {
		ins.owner().setTransientFlag(ScyllaSpinChargeAttackGoal.KEY_ACTIVE, on);
	}

	@Override
	public void performCharge(ChargeHelper.Instance ins) {
		// 乘客释放时特效跟 anchor，属性仍用 owner。
		var anchor = ins.anchor();
		GolemCataProxy.scyllaStormParticles(anchor);
		GolemCataProxy.scyllaSpinSound(anchor);
	}

	@Override
	public void tickCharge(ChargeHelper.Instance ins) {
		// 风暴粒子/旋转/屏幕震动跟 anchor（乘客释放时在坐骑身上）。
		var anchor = ins.anchor();
		if (anchor.tickCount % 2 == 0) {
			GolemCataProxy.scyllaStormParticles(anchor);
		}
		if (anchor.tickCount % 10 == 0) {
			GolemCataProxy.scyllaSpin(anchor);
			GolemCataProxy.scyllaSpinSound(anchor);
			GolemCataProxy.screenShake(anchor, 20.0F);
		}
	}

	@Override
	public float chargeDamage(ChargeHelper.Instance ins, LivingEntity target) {
		float atk = GolemCombatHelper.getAttackDamage(ins.owner());
		return atk + Math.min(atk, target.getMaxHealth() * 0.05F);
	}

	@Override
	public List<MutableComponent> getDetail(int v) {
		return List.of(Component.translatable(getDescriptionId() + ".desc", ChargeHelper.chargeReduction()).withStyle(ChatFormatting.GREEN));
	}

}
