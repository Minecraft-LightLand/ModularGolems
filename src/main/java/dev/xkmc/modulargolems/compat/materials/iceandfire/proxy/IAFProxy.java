package dev.xkmc.modulargolems.compat.materials.iceandfire.proxy;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

public interface IAFProxy {

	class Provider {

		private static IAFProxy CACHE;

		private static IAFProxy get() {
			if (CACHE != null) return CACHE;
			try {
				CACHE = new IAFProxyAlex();
				CACHE.ingotLightningSteel();
				return CACHE;
			} catch (Throwable ignore) {

			}
			try {
				CACHE = new IAFProxyCE();
				CACHE.ingotLightningSteel();
				return CACHE;
			} catch (Throwable ignore) {
			}
			throw new IllegalStateException("No valid IaF target");
		}

	}

	static IAFProxy get() {
		return Provider.get();
	}

	String modid();

	Supplier<Item> ingotIceSteel();

	Supplier<Item> ingotFireSteel();

	Supplier<Item> ingotLightningSteel();

	void fireHit(LivingEntity target, LivingEntity user, int level);

	void iceHit(LivingEntity target, LivingEntity user, int level);

	void lightningHit(LivingEntity target, LivingEntity user, int level);

	/**
	 * 龙息命中的伤害来源。Alex 版覆写成 {@code IafDamageRegistry.causeDragon*Damage}，
	 * 让傀儡的龙息吃和真龙同一套伤害类型；CE 版退回通用近战伤害源。
	 */
	default DamageSource breathDamage(AbstractGolemEntity<?, ?> golem, DragonKind kind) {
		return golem.damageSources().mobAttack(golem);
	}

	/**
	 * 龙息附加效果：火点燃、冰冻结、雷击退。{@code stage} 为 1~5，对应龙的成长阶段。
	 * <p>默认实现只用原版效果（冰退化成缓慢），Alex 版覆写成与真龙一致的冻结。
	 */
	default void breathEffect(LivingEntity target, AbstractGolemEntity<?, ?> golem, DragonKind kind, int stage) {
		switch (kind) {
			case FIRE -> target.setSecondsOnFire(stage * 5 + 5);
			case ICE -> {
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50 * stage, 2));
				target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 50 * stage, 2));
			}
			case LIGHTNING -> target.knockback(stage / 10.0D,
					golem.getX() - target.getX(), golem.getZ() - target.getZ());
		}
	}


	/**
	 * 龙炎弹飞行拖尾粒子。复刻原版 {@code EntityDragonFireCharge.tick}：
	 * 每 tick 4 颗 {@code ParticleTypes.FLAME}，带 ±0.5 随机偏移。
	 * 冰 / 雷弹用对应的原版粒子。
	 */
	default void chargeTrailParticle(Entity charge, DragonKind kind) {
		charge.level().addParticle(ParticleTypes.FLAME,
				charge.getX() + (charge.level().random.nextDouble() - 0.5D) * charge.getBbWidth(),
				charge.getY() + (charge.level().random.nextDouble() - 0.5D) * charge.getBbWidth(),
				charge.getZ() + (charge.level().random.nextDouble() - 0.5D) * charge.getBbWidth(),
				0.0D, 0.0D, 0.0D);
	}

	/** 三种龙的吐息音效；{@code null} 表示不播。 */
	@Nullable
	default SoundEvent breathSound(DragonKind kind) {
		return null;
	}

	/**
	 * 画一条雷龙吐息的闪电束（复刻 {@code RenderLightningDragon.render}）。
	 * <p>
	 * <b>必须由实现类自己画</b>：Alex 版是 {@code com.github.alexthe666.iceandfire.client.particle.LightningRender}，
	 * CE 版是 {@code com.iafenvoy.iceandfire.particle.LightningRender}，两者类名相同、包名不同。
	 * 渲染器里直接 import 任意一边，另一个版本就会在构造渲染器时抛 {@code NoClassDefFoundError} 崩客户端。
	 * <p>
	 * 顶点是世界坐标，而实体渲染的 pose 原点在实体位置，实现里必须自己平移到世界原点。
	 *
	 * @param owner      用来区分不同闪电束的 key（同一渲染器实例会被多条闪电复用）
	 * @param from       起点
	 * @param to         终点
	 * @param partialTick 渲染插值
	 */
	default void renderLightning(Object owner, Vec3 from, Vec3 to, float size, float partialTick,
			PoseStack stack, MultiBufferSource source) {
	}

	/** 龙种。用于把三个技能的分支收在一处。 */
	enum DragonKind {
		FIRE, ICE, LIGHTNING
	}

}
