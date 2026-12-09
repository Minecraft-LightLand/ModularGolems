package dev.xkmc.modulargolems.content.item.equipments;

import dev.xkmc.l2damagetracker.contents.attack.AttackCache;
import dev.xkmc.l2damagetracker.contents.attack.CreateSourceEvent;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

public interface IAttackListenerWeapon {

	default void onHurt(AttackCache cache, DamageSource source, MetalGolemEntity e, ItemStack stack) {

	}

	default void onAttack(AttackCache cache, DamageSource source, MetalGolemEntity e, ItemStack stack) {

	}

	default void onDamage(AttackCache cache, DamageSource source, MetalGolemEntity e, ItemStack stack) {

	}

	default void onTick(MetalGolemEntity e, ItemStack stack, InteractionHand hand) {

	}

	/**
	 * 近战命中时调用，用于播放命中音效。
	 * <p>
	 * 走原生 {@link LivingHurtEvent}，与 eeeab 自己
	 * 播命中音效的方式一致（{@code ServerEventHandler#onLivingEntityHurt} 里判断
	 * 攻击者主手物品后 {@code playSound}）。不要用 l2damagetracker 的
	 * {@code AttackCache} 回调（onHurt / onDamage）—— 那条链路要求
	 * {@code source.is(L2DamageTypes.DIRECT)} 且只在特定 Stage 派发，实测拿不到。
	 */
	default void onMeleeHit(MetalGolemEntity e, ItemStack stack, Entity target) {

	}

	/** 攻击源创建阶段（可用于护甲穿透等 DefaultDamageState）。 */
	default void onCreateSource(AbstractGolemEntity<?, ?> golem, CreateSourceEvent event, ItemStack stack) {

	}

}
