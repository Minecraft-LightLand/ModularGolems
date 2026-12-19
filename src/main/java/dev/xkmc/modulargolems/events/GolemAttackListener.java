package dev.xkmc.modulargolems.events;

import dev.xkmc.l2damagetracker.contents.attack.AttackListener;
import dev.xkmc.l2damagetracker.contents.attack.CreateSourceEvent;
import dev.xkmc.l2damagetracker.contents.attack.DamageData;
import dev.xkmc.l2damagetracker.contents.attack.DamageModifier;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemEntity;
import dev.xkmc.modulargolems.content.item.equipments.IAttackListenerWeapon;
import dev.xkmc.modulargolems.content.modifier.special.ChargeHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.resources.ResourceLocation;

/**
 * 把傀儡的伤害钩子接到 l2damagetracker 的分发链上。
 * <p>
 * 1.21 的 {@code AttackListener} 已从 1.20 的 {@code AttackCache} 改为 {@link DamageData} 体系，
 * 钩子只剩 {@code onCreateSource / onHurt / onDamage / onDamageFinalized}，
 * 对应到 {@code GolemModifier} 的 {@code modifySource / onHurtTarget / onDamaged / postDamaged}。
 */
public class GolemAttackListener implements AttackListener {

	private static final ResourceLocation WEAPON_INHERENT = ModularGolems.loc("weapon_inherent");

	@Override
	// 当攻击源创建时触发。如果攻击者是 AbstractGolemEntity 的实例，则遍历该傀儡的修饰符，并调用每个修饰符的 modifySource 方法来修改攻击源。
	public void onCreateSource(CreateSourceEvent event) {
		if (event.getAttacker() instanceof AbstractGolemEntity<?, ?> golem) {
			for (var e : golem.getModifiersExtended().entrySet()) {
				e.getKey().modifySource(golem, event, e.getValue());
			}
			var weapon = golem.getMainHandItem();
			if (weapon.getItem() instanceof IAttackListenerWeapon w)
				w.onCreateSource(golem, event, weapon);
		}
	}

	/**
	 * 受击前置（1.20 里 `ModifierEventListeners#onAttackPre` + `onAttacked` 两条 LivingAttackEvent）。
	 * 攻击者是傀儡时先做 canAttack 检查并分发 onAttackTarget；受击者是傀儡时分发 onAttacked，任一返回 true 即取消受击。
	 */
	@Override
	public boolean onAttack(DamageData.Attack cache) {
		if (cache.getAttacker() instanceof AbstractGolemEntity<?, ?> golem) {
			if (!golem.canAttack(cache.getTarget())) return true;
			for (var entry : golem.getModifiersExtended().entrySet()) {
				entry.getKey().onAttackTarget(golem, cache, entry.getValue());
			}
		}
		boolean cancel = false;
		if (cache.getTarget() instanceof AbstractGolemEntity<?, ?> golem) {
			if (cache.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
			for (var entry : golem.getModifiersExtended().entrySet()) {
				if (entry.getKey().onAttacked(golem, cache, entry.getValue())) cancel = true;
			}
		}
		return cancel;
	}

	/** 攻击者结算前：修改对目标的伤害。 */
	@Override
	public void onHurt(DamageData.Offence event) {
		if (event.getAttacker() instanceof AbstractGolemEntity<?, ?> golem) {
			event.addHurtModifier(DamageModifier.nonlinearPre(-1000,
					dmg -> dmg + golem.getMainHandItem().getItem().getAttackDamageBonus(event.getTarget(), dmg, event.getSource()),
					WEAPON_INHERENT));
			for (var entry : golem.getModifiersExtended().entrySet()) {
				entry.getKey().onHurtTarget(golem, event, entry.getValue());
			}
			var weapon = golem.getMainHandItem();
			if (weapon.getItem() instanceof IAttackListenerWeapon w)
				w.onHurt(event, event.getSource(), golem instanceof dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity m ? m : null, weapon);
		}
	}

	/** 受击方结算前：取消伤害 / 减免。 */
	@Override
	public void onDamage(DamageData.Defence event) {
		if (event.getTarget() instanceof AbstractGolemEntity<?, ?> golem) {
			if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
			for (var entry : golem.getModifiersExtended().entrySet()) {
				entry.getKey().onDamaged(golem, event, entry.getValue());
			}
			// 冲锋中的傀儡由技能自己减伤，但技能只认自己的拥有者：
			// 同乘的另一只傀儡和骑乘者仍要在这里减伤
			DogGolemEntity mount = golem instanceof DogGolemEntity self ? self
					: golem.getVehicle() instanceof DogGolemEntity ride ? ride : null;
			if (mount != null && mount.isMountCharging()) {
				ChargeHelper.Instance rider = mount.getChargeRider();
				ChargeHelper.Instance own = mount.getChargeMount();
				boolean covered = golem == mount
						? own != null && own.owner() == mount
						: rider != null && rider.owner() == golem;
				if (!covered) {
					event.addDealtModifier(DamageModifier.multTotal(ChargeHelper.CHARGE_DAMAGE_MULT, ModularGolems.loc("charge_reduction")));
				}
			}
		} else if (event.getTarget() instanceof Player player
				&& player.getVehicle() instanceof DogGolemEntity mount && mount.isMountCharging()) {
			// 骑乘者算作其所驾身体的一部分
			event.addDealtModifier(DamageModifier.multTotal(ChargeHelper.CHARGE_DAMAGE_MULT, ModularGolems.loc("charge_reduction")));
		}
	}

	/** 结算完成：后置回调。 */
	@Override
	public void onDamageFinalized(DamageData.DefenceMax event) {
		if (event.getAttacker() instanceof AbstractGolemEntity<?, ?> golem) {
			var owner = golem.getOwner();
			// 如果傀儡有主人，则将伤害者设为主人
			if (owner != null) {
				event.getTarget().setLastHurtByPlayer(owner);
			}
			for (var entry : golem.getModifiersExtended().entrySet()) {
				entry.getKey().postHurtTarget(golem, event, entry.getValue());
			}
		}
		if (event.getTarget() instanceof AbstractGolemEntity<?, ?> golem) {
			for (var entry : golem.getModifiersExtended().entrySet()) {
				entry.getKey().postDamaged(golem, event, entry.getValue());
			}
		}
	}

}
