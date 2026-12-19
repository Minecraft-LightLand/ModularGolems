package dev.xkmc.modulargolems.compat.materials.cataclysm.modifiers;

import dev.xkmc.l2damagetracker.contents.attack.DamageData;
import dev.xkmc.l2damagetracker.contents.attack.DamageModifier;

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


import java.util.function.BiConsumer;

public class EnderGuardianRocketPunchModifier extends GolemModifier implements ChargeHelper.Modifier {
	public static final int COOLDOWN = 300;
	public static final int MAX_TICKS = 40;
	public static final double MAX_RANGE = 16;
	public static final int MIN_RANGE = 0;

	@Override
	public int getCooldown(AbstractGolemEntity<?, ?> golem, int lv) {
		return 160;
	}


	public EnderGuardianRocketPunchModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(1, new EnderGuardianRocketPunchAttackGoal(entity, lv, this));
	}

	@Override
	public void onDamaged(AbstractGolemEntity<?, ?> entity, DamageData.Defence event, int level) {
		if (EnderGuardianRocketPunchAttackGoal.isCharging(entity)) {
			event.addDealtModifier(DamageModifier.multTotal(ChargeHelper.CHARGE_DAMAGE_MULT, getRegistryName()));
		}
	}

	@Override
	public void setCharging(ChargeHelper.Instance ins, boolean on) {
		ins.owner().setTransientFlag(EnderGuardianRocketPunchAttackGoal.KEY_ACTIVE, on);
	}

	@Override
	public void performCharge(ChargeHelper.Instance ins) {
		// 乘客释放时落点在坐骑身上：音效跟 anchor。
		GolemCataProxy.guardianExplosionSound(ins.anchor());
	}

	@Override
	public void tickCharge(ChargeHelper.Instance ins) {
		// 特效/弹幕跟 anchor（乘客释放时在坐骑身上）。
		var anchor = ins.anchor();
		GolemCataProxy.gravityPull(anchor);
		if (anchor.tickCount % 20 == 0) {
			EnderGuardianRocketPunchAttackGoal.fireBulletFan(anchor);
		}
	}

	@Override
	public void endCharge(ChargeHelper.Instance ins) {
		// 火箭拳从 anchor（坐骑）发出，目标仍取 owner 的。
		var anchor = ins.anchor();
		GolemCataProxy.rocketPunch(anchor, ins.owner().getTarget());
	}

	@Override
	public float chargeDamage(ChargeHelper.Instance ins, LivingEntity target) {
		float atk = GolemCombatHelper.getAttackDamage(ins.owner());
		return atk * 1.1F + Math.min(atk * 1.1F, target.getMaxHealth() * 0.05F);
	}

	@Override
	public void onChargeTouch(ChargeHelper.Instance ins, LivingEntity target) {
		GolemCataProxy.inflictStun(ins.owner(), target, EnderGuardianRocketPunchAttackGoal.STUN_TICKS);
	}

	@Override
	public List<MutableComponent> getDetail(int v) {
		return List.of(Component.translatable(getDescriptionId() + ".desc", ChargeHelper.chargeReduction()).withStyle(ChatFormatting.GREEN));
	}

}
