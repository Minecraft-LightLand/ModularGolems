package dev.xkmc.modulargolems.compat.materials.l2complements;

import dev.xkmc.l2damagetracker.contents.attack.DamageData;
import dev.xkmc.l2damagetracker.contents.attack.DamageModifier;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.content.modifier.special.ChargeHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.List;
import java.util.function.BiConsumer;

public class PoseidonRiptideModifier extends GolemModifier implements ChargeHelper.Modifier {

	public static final int COOLDOWN = 100;

	public PoseidonRiptideModifier() {
		super(StatFilterType.HEAD, 1);
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(1, new PoseidonRiptideChargeAttackGoal(entity, lv, this));
	}

	@Override
	public void onDamaged(AbstractGolemEntity<?, ?> entity, DamageData.Defence event, int level) {
		if (PoseidonRiptideChargeAttackGoal.isCharging(entity)) {
			event.addDealtModifier(DamageModifier.multTotal(ChargeHelper.CHARGE_DAMAGE_MULT, getRegistryName()));
		}
	}

	@Override
	public boolean canCharge(AbstractGolemEntity<?, ?> golem, int lv) {
		return golem.isInWaterRainOrBubble();
	}

	@Override
	public int getCooldown(AbstractGolemEntity<?, ?> golem, int lv) {
		return COOLDOWN;
	}

	@Override
	public boolean hasChargeParticle() {
		return false;
	}

	@Override
	public void performCharge(ChargeHelper.Instance ins) {
		// 音效跟 anchor（乘客释放时在坐骑身上），技能状态留在 owner 自己身上。
		var golem = ins.owner();
		ins.anchor().playSound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.0F, 1.0F);
		golem.setRiptideSpin(true);
		golem.fallDistance = 0;
	}

	@Override
	public void tickCharge(ChargeHelper.Instance ins) {
		ins.owner().fallDistance = 0;
	}

	@Override
	public void endCharge(ChargeHelper.Instance ins) {
		ins.owner().setRiptideSpin(false);
	}

	@Override
	public double getChargeDistance(AbstractGolemEntity<?, ?> golem, int lv) {
		return 10;
	}

	@Override
	public List<MutableComponent> getDetail(int v) {
		return List.of(Component.translatable(getDescriptionId() + ".desc", ChargeHelper.chargeReduction()).withStyle(ChatFormatting.GREEN));
	}

}