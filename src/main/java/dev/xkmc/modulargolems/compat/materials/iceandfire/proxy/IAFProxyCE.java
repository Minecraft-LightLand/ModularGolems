package dev.xkmc.modulargolems.compat.materials.iceandfire.proxy;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.entity.IceDragonEntity;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import com.iafenvoy.iceandfire.registry.IafItems;
import dev.xkmc.modulargolems.init.ModularGolems;
import com.iafenvoy.iceandfire.registry.IafSounds;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

public class IAFProxyCE implements IAFProxy {

	@Override
	public void fireHit(LivingEntity target, LivingEntity user, int level) {
		try {
			if (IafCommonConfig.INSTANCE.tools.dragonFireAbility.getValue()) {
				if (target instanceof IceDragonEntity) {
					target.hurt(user.level().damageSources().inFire(), 3.5F + 5 * level);
				}
				target.igniteForSeconds(5 * level);
				target.knockback(1.0, user.getX() - target.getX(), user.getZ() - target.getZ());
			}
		} catch (Throwable ignored) {
		}
	}

	@Override
	public void iceHit(LivingEntity target, LivingEntity user, int level) {
		try {
			if (IafCommonConfig.INSTANCE.tools.dragonIceAbility.getValue()) {
				if (target instanceof FireDragonEntity) {
					target.hurt(user.level().damageSources().drown(), 3.5F + 5 * level);
				}

				target.addEffect(new MobEffectInstance(com.iafenvoy.iceandfire.registry.IafMobEffects.FROZEN, 100 * level));
				target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, level));
				target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, level));
				target.knockback(1.0, user.getX() - target.getX(), user.getZ() - target.getZ());
			}
		} catch (Throwable ignored) {
		}
	}

	@Override
	public void lightningHit(LivingEntity target, LivingEntity user, int level) {
		try {
			if (IafCommonConfig.INSTANCE.tools.dragonLightningAbility.getValue()) {
				boolean flag = !(user instanceof Player) || !((double) user.attackAnim > 0.2);

				if (!user.level().isClientSide && flag) {
					LightningBolt lightningboltentity = EntityType.LIGHTNING_BOLT.create(target.level());

					assert lightningboltentity != null;

					lightningboltentity.getTags().add("iceandfire.bolt_skip_loot");
					lightningboltentity.getTags().add(user.getStringUUID());
					lightningboltentity.addTag("l2weaponry:lightning");
					lightningboltentity.setDamage(3 + 2 * level);
					lightningboltentity.moveTo(target.position());
					if (!target.level().isClientSide) {
						target.level().addFreshEntity(lightningboltentity);
					}
				}

				if (target instanceof FireDragonEntity || target instanceof IceDragonEntity) {
					target.hurt(user.level().damageSources().lightningBolt(), 1.5F + 4 * level);
				}

				target.knockback(1.0, user.getX() - target.getX(), user.getZ() - target.getZ());
			}
		} catch (Throwable ignored) {
		}
	}

	/**
	 * 龙息伤害源：用冰火自己的三种龙伤害类型，与真龙一致。
	 * <p>
	 * 默认实现退回 {@code mobAttack}，会让傀儡龙息失去「龙焰/龙霜/龙霆」伤害类型，
	 * 连带失去对应的抗性/免疫判定，所以这里必须覆写。
	 */
	@Override
	public DamageSource breathDamage(AbstractGolemEntity<?, ?> golem, DragonKind kind) {
		try {
			return switch (kind) {
				case FIRE -> IafDamageTypes.causeDragonFireDamage(golem);
				case ICE -> IafDamageTypes.causeDragonIceDamage(golem);
				case LIGHTNING -> IafDamageTypes.causeDragonLightningDamage(golem);
			};
		} catch (Throwable ignored) {
			return golem.damageSources().mobAttack(golem);
		}
	}

	/**
	 * 龙息附加效果：火点燃、冰冻结、雷击退，与 {@code destroyAreaBreath} 一致。
	 * <p>
	 * 默认实现的冰只是「缓慢」而不是真冻结，这里用 CE 的 {@code frozenData} 补上。
	 */
	@Override
	public void breathEffect(LivingEntity target, AbstractGolemEntity<?, ?> golem, DragonKind kind, int stage) {
		try {
			switch (kind) {
				case FIRE -> target.igniteForSeconds(stage * 5 + 5);
				case ICE -> target.addEffect(new net.minecraft.world.effect.MobEffectInstance(com.iafenvoy.iceandfire.registry.IafMobEffects.FROZEN, 50 * stage));
				case LIGHTNING -> target.knockback(stage / 10.0D,
						golem.getX() - target.getX(), golem.getZ() - target.getZ());
			}
		} catch (Throwable ignored) {
		}
	}

	/** 三种龙的吐息音效，取自 CE 的 {@code IafSounds}。 */
	@Override
	public SoundEvent breathSound(DragonKind kind) {
		try {
			return switch (kind) {
				case FIRE -> IafSounds.FIREDRAGON_BREATH.get();
				case ICE -> IafSounds.ICEDRAGON_BREATH.get();
				// 雷龙持续吐息播的是 CRACKLE 而不是 BREATH。
				case LIGHTNING -> IafSounds.LIGHTNINGDRAGON_BREATH_CRACKLE.get();
			};
		} catch (Throwable ignored) {
			return null;
		}
	}

	/**
	 * 弹体拖尾。CE 没有 {@code EnumParticles} 那套旧 API，用原版粒子代替，
	 * 但<b>偏移算法要和 Alex 版一致</b>（冰弹每轴 0~1 格单向、火弹按 bbWidth 居中），
	 * 否则同一技能在两个版本下视觉差异明显。
	 */
	@Override
	public void chargeTrailParticle(Entity charge, DragonKind kind) {
		var random = charge.level().random;
		if (kind == DragonKind.ICE) {
			charge.level().addParticle(dev.xkmc.modulargolems.compat.materials.iceandfire.IAFParticles.DRAGON_BREATH_ICE.get(),
					charge.getX() + random.nextDouble() * (random.nextBoolean() ? -1.0D : 1.0D),
					charge.getY() + random.nextDouble() * (random.nextBoolean() ? -1.0D : 1.0D),
					charge.getZ() + random.nextDouble() * (random.nextBoolean() ? -1.0D : 1.0D),
					0.0D, 0.0D, 0.0D);
		} else {
			double w = charge.getBbWidth();
			charge.level().addParticle(dev.xkmc.modulargolems.compat.materials.iceandfire.IAFParticles.DRAGON_BREATH_FIRE.get(),
					charge.getX() + (random.nextDouble() - 0.5D) * w,
					charge.getY() + (random.nextDouble() - 0.5D) * w,
					charge.getZ() + (random.nextDouble() - 0.5D) * w,
					0.0D, 0.0D, 0.0D);
		}
	}

	private com.iafenvoy.iceandfire.render.misc.LightningRenderer lightningRender;

	@Override
	public void renderLightning(Object owner, Vec3 from, Vec3 to, float size, float partialTick,
			PoseStack stack, MultiBufferSource source) {
		try {
			if (lightningRender == null)
				lightningRender = new com.iafenvoy.iceandfire.render.misc.LightningRenderer();
			var data = new com.iafenvoy.iceandfire.render.misc.LightningBoltData(
					com.iafenvoy.iceandfire.render.misc.LightningBoltData.BoltRenderInfo.ELECTRICITY, from, to, 15)
					.size(size).lifespan(4)
					.spawn(com.iafenvoy.iceandfire.render.misc.LightningBoltData.SpawnFunction.NO_DELAY);
			lightningRender.update(owner, data, partialTick);
			lightningRender.render(partialTick, stack, source);
		} catch (Throwable ignored) {
		}
	}

	@Override
	public String modid() {
		return IceAndFire.MOD_ID;
	}

	@Override
	public Supplier<Item> ingotIceSteel() {
		return IafItems.DRAGONSTEEL_ICE_INGOT;
	}

	@Override
	public Supplier<Item> ingotFireSteel() {
		return IafItems.DRAGONSTEEL_FIRE_INGOT;
	}

	@Override
	public Supplier<Item> ingotLightningSteel() {
		return IafItems.DRAGONSTEEL_LIGHTNING_INGOT;
	}


}
