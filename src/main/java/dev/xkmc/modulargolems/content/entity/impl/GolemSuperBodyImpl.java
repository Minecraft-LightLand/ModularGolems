package dev.xkmc.modulargolems.content.entity.impl;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.GolemFlags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;

/**
 * 霸体升级（{@link GolemFlags#SUPER_BODY}）的免疫判定：
 * 投技抓取、击退、击飞，以及灾变 boss 直接改速度的挑飞/拉拽、爆炸击退等。
 * <p>
 * 判定逻辑都放在这里；{@link AbstractGolemEntity} 只保留无法避免的薄覆写
 * （{@code setDeltaMovement}/{@code tickEffects}/{@code hasEffect}/{@code getEffect} 与
 * {@code tick} 内的两次标记）：Java 接口的 default 方法无法覆盖父类具体方法，
 * 抓取（投技）改由 Forge 的 {@code EntityMountEvent} 拦截。
 */
public interface GolemSuperBodyImpl extends GolemImplBase {

	default boolean isSuperBody() {
		return asGolem().hasFlag(GolemFlags.SUPER_BODY);
	}

	/** 进入/离开傀儡自身 tick。自身 tick 内的速度改写都来自傀儡自己的技能或移动。 */
	default void beginOwnTick() {
		asGolem().transientManager.inOwnTick = true;
	}

	default void endOwnTick() {
		asGolem().transientManager.inOwnTick = false;
	}

	default void beginEffectTick() {
		asGolem().transientManager.inEffectTick = true;
	}

	default void endEffectTick() {
		asGolem().transientManager.inEffectTick = false;
	}

	/**
	 * 外部对速度的改写是否应被无视。
	 * 零向量放行：骑乘时原版 {@code rideTick} 会在自身 tick 之外清零速度。
	 */
	default boolean ignoresExternalMotion(Vec3 vec) {
		if (!isSuperBody()) return false;
		var container = asGolem().transientManager;
		if (container.inEffectTick) return true;
		return !container.inOwnTick && !vec.equals(Vec3.ZERO);
	}

	/**
	 * 是否影响傀儡的移动控制：降低移动速度（缓慢、灾变眩晕、l2 冰封等）、
	 * 降低游泳速度、改变重力的属性修改器，以及原版在 {@code travel} 里特判的飘浮与缓降。
	 */
	default boolean isMovementControlEffect(MobEffect effect) {
		if (effect == MobEffects.LEVITATION || effect == MobEffects.SLOW_FALLING) return true;
		for (var entry : effect.getAttributeModifiers().entrySet()) {
			if (entry.getKey() == Attributes.MOVEMENT_SPEED && entry.getValue().getAmount() < 0) {
				return true;
			}
			if (entry.getKey() == ForgeMod.SWIM_SPEED.get() && entry.getValue().getAmount() < 0) {
				return true;
			}
			if (entry.getKey() == ForgeMod.ENTITY_GRAVITY.get()) {
				return true;
			}
		}
		return false;
	}

	/**
	 * 霸体对带控制效果的 buff 只免疫其控制部分：效果本身保留，
	 * 摘掉其中的负向移速、负向游泳速度与重力属性修改器，其他属性与效果照常生效。
	 * 在傀儡 tick 开头（移动之前）与 {@code onAiStep} 各调一次。
	 */
	default void stripActiveControlModifiers() {
		if (!isSuperBody()) return;
		for (MobEffectInstance ins : asGolem().getActiveEffects()) {
			stripControlModifiers(ins);
		}
	}

	default void stripControlModifiers(MobEffectInstance ins) {
		var golem = asGolem();
		for (var entry : ins.getEffect().getAttributeModifiers().entrySet()) {
			boolean slow = entry.getKey() == Attributes.MOVEMENT_SPEED && entry.getValue().getAmount() < 0;
			boolean swim = entry.getKey() == ForgeMod.SWIM_SPEED.get() && entry.getValue().getAmount() < 0;
			boolean gravity = entry.getKey() == ForgeMod.ENTITY_GRAVITY.get();
			if (!slow && !swim && !gravity) continue;
			AttributeInstance instance = golem.getAttribute(entry.getKey());
			if (instance != null) {
				instance.removeModifier(entry.getValue().getId());
			}
		}
	}

	/**
	 * 是否对 {@code hasEffect}/{@code getEffect} 查询隐藏该效果。
	 * <p>
	 * 有些模组除了属性修改器，还会用 {@code hasEffect(眩晕)} 之类做额外控制
	 * （例如灾变眩晕：{@code canAttack} 返回 false、禁止跳跃与使用物品）。
	 * 原版也在 {@code travel} 里直接按 {@code hasEffect(飘浮/缓降)} 改变重力与下落速度。
	 * buff 本身保留，但霸体傀儡对这些查询视为没有控制类效果，从而只免疫控制部分。
	 */
	default boolean hidesControlEffect(MobEffect effect) {
		return isSuperBody() && isMovementControlEffect(effect);
	}

	/** 是否免疫被其他生物抓取/叼起（灾变 boss 的投技都是把目标变成自己的乘客）。 */
	default boolean blocksForcedRiding(Entity vehicle) {
		return !asGolem().level().isClientSide && isSuperBody()
				&& vehicle instanceof Mob
				&& !(vehicle instanceof AbstractGolemEntity<?, ?>)
				&& !(vehicle instanceof AbstractHorse);
	}

}
