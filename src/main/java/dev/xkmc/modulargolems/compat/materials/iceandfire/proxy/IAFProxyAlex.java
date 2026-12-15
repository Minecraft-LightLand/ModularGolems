package dev.xkmc.modulargolems.compat.materials.iceandfire.proxy;

import com.github.alexthe666.iceandfire.IafConfig;
import com.github.alexthe666.iceandfire.IceAndFire;
import com.github.alexthe666.iceandfire.entity.EntityFireDragon;
import com.github.alexthe666.iceandfire.entity.EntityIceDragon;
import com.github.alexthe666.iceandfire.entity.props.EntityDataProvider;
import com.github.alexthe666.iceandfire.enums.EnumParticles;
import com.github.alexthe666.iceandfire.item.IafItemRegistry;
import com.github.alexthe666.iceandfire.misc.IafDamageRegistry;
import com.github.alexthe666.iceandfire.misc.IafSoundRegistry;
import dev.xkmc.modulargolems.compat.materials.iceandfire.IAFParticles;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

public class IAFProxyAlex implements IAFProxy {

	@Override
	public void fireHit(LivingEntity target, LivingEntity user, int level) {
		if (IafConfig.dragonWeaponFireAbility) {
			if (target instanceof EntityIceDragon) {
				target.hurt(user.level().damageSources().inFire(), 3.5F + 5 * level);
			}

			target.setSecondsOnFire(5 * level);
			target.knockback(1.0D, user.getX() - target.getX(), user.getZ() - target.getZ());
		}
	}

	@Override
	public void iceHit(LivingEntity target, LivingEntity user, int level) {
		if (IafConfig.dragonWeaponIceAbility) {
			if (target instanceof EntityFireDragon) {
				target.hurt(user.level().damageSources().drown(), 3.5F + 5 * level);
			}
			EntityDataProvider.getCapability(target).ifPresent((data) -> data.frozenData.setFrozen(target, 100 * level));
			target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, level));
			target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, level));
			target.knockback(1.0D, user.getX() - target.getX(), user.getZ() - target.getZ());
		}
	}

	@Override
	public void lightningHit(LivingEntity target, LivingEntity user, int level) {
		if (IafConfig.dragonWeaponLightningAbility) {
			boolean flag = !(user instanceof Player) || !((double) user.attackAnim > 0.2D);
			if (!user.level().isClientSide && flag) {
				LightningBolt entity = EntityType.LIGHTNING_BOLT.create(target.level());
				assert entity != null;
				entity.addTag("l2weaponry:lightning");
				entity.moveTo(target.position());
				entity.setDamage(3 + 2 * level);
				if (user instanceof ServerPlayer sp) entity.setCause(sp);
				if (!target.level().isClientSide) {
					target.level().addFreshEntity(entity);
				}
			}

			if (target instanceof EntityFireDragon || target instanceof EntityIceDragon) {
				target.hurt(user.level().damageSources().lightningBolt(), 1.5F + 4 * level);
			}

			target.knockback(1.0D, user.getX() - target.getX(), user.getZ() - target.getZ());
		}
	}

	@Override
	public DamageSource breathDamage(AbstractGolemEntity<?, ?> golem, DragonKind kind) {
		return switch (kind) {
			case FIRE -> IafDamageRegistry.causeDragonFireDamage(golem);
			case ICE -> IafDamageRegistry.causeDragonIceDamage(golem);
			case LIGHTNING -> IafDamageRegistry.causeDragonLightningDamage(golem);
		};
	}

	/**
	 * 复刻 {@code IafDragonDestructionManager.applyDragonEffect}：
	 * 火 {@code setSecondsOnFire(stage * 5 + 5)}、冰 {@code setFrozen(stage * 50)}、雷 {@code knockback(stage / 10.0)}。
	 */
	@Override
	public void breathEffect(LivingEntity target, AbstractGolemEntity<?, ?> golem, DragonKind kind, int stage) {
		switch (kind) {
			case FIRE -> target.setSecondsOnFire(stage * 5 + 5);
			case ICE -> EntityDataProvider.getCapability(target)
					.ifPresent(data -> data.frozenData.setFrozen(target, 50 * stage));
			case LIGHTNING -> target.knockback(stage / 10.0D,
					golem.getX() - target.getX(), golem.getZ() - target.getZ());
		}
	}


	/**
	 * 弹体拖尾。
	 * <p>
	 * <b>不能再用 {@code EnumParticles.DragonIce}：</b> 它对应的 {@code ParticleDragonFrost}
	 * 渲染类型是 {@code ParticleRenderType.CUSTOM}，那个 {@code begin()} 只做
	 * {@code depthMask(true)} + {@code disableBlend()}，粒子靠自己开 Tesselator 提交，
	 * 和引擎批次错开时会「某些角度突然消失、闪烁」（和吐息当初是同一个根因）。
	 * <p>
	 * 改用原版 {@code ParticleTypes}，混合与深度交给引擎；偏移仍按各弹体原版算法：
	 * 冰弹每轴 {@code 0~1} 格单向、火弹按 {@code bbWidth} 居中。
	 * <p>
	 * <b>火弹必须用 {@code FLAME}，不能换成烟雾：</b> 原版 {@code EntityDragonFireCharge.tick}
	 * 明确调的是 {@code ParticleTypes.FLAME}（mojmap 反编译确认）。
	 * 父类 {@code AbstractHurtingProjectile.getTrailParticle()} 另有一颗 {@code SMOKE}，
	 * 那是所有弹体共有的，属于原版行为，两者并存才是原样；
	 * 之前我把 FLAME 误换成烟、又额外补 {@code LARGE_SMOKE}，都是错的。
	 */
	@Override
	public void chargeTrailParticle(Entity charge, DragonKind kind) {
		var random = charge.level().random;
		if (kind == DragonKind.ICE) {
			// 原版 EntityDragonIceCharge：每轴 0~1 格单向偏移。
			// 用和吐息同一个 MG 自注册粒子（IAFParticles.DRAGON_BREATH_ICE，冰火雪花贴图），
			// 而不是冰火的 EnumParticles.DragonIce —— 后者是 CUSTOM 渲染类型会闪烁，
			// 也不是原版 ParticleTypes.SNOWFLAKE —— 那和吐息长得不一样。
			charge.level().addParticle(IAFParticles.DRAGON_BREATH_ICE.get(),
					charge.getX() + random.nextDouble() * (random.nextBoolean() ? -1.0D : 1.0D),
					charge.getY() + random.nextDouble() * (random.nextBoolean() ? -1.0D : 1.0D),
					charge.getZ() + random.nextDouble() * (random.nextBoolean() ? -1.0D : 1.0D),
					0.0D, 0.0D, 0.0D);
		} else {
			// 原版 EntityDragonFireCharge：以 bbWidth 为幅度的居中偏移。
			double w = charge.getBbWidth();
			charge.level().addParticle(net.minecraft.core.particles.ParticleTypes.FLAME,
					charge.getX() + (random.nextDouble() - 0.5D) * w,
					charge.getY() + (random.nextDouble() - 0.5D) * w,
					charge.getZ() + (random.nextDouble() - 0.5D) * w,
					0.0D, 0.0D, 0.0D);
		}
	}

	@Override
	public SoundEvent breathSound(DragonKind kind) {
		return switch (kind) {
			case FIRE -> IafSoundRegistry.FIREDRAGON_BREATH;
			case ICE -> IafSoundRegistry.ICEDRAGON_BREATH;
			// 雷龙的持续吐息播的是 CRACKLE 而不是 BREATH（见其 stimulateFire 的 324 行）。
			case LIGHTNING -> IafSoundRegistry.LIGHTNINGDRAGON_BREATH_CRACKLE;
		};
	}


	private com.github.alexthe666.iceandfire.client.particle.LightningRender lightningRender;

	@Override
	public void renderLightning(Object owner, Vec3 from, Vec3 to, float size, float partialTick,
			PoseStack stack, MultiBufferSource source) {
		if (lightningRender == null) lightningRender = new com.github.alexthe666.iceandfire.client.particle.LightningRender();
		var data = new com.github.alexthe666.iceandfire.client.particle.LightningBoltData(
				com.github.alexthe666.iceandfire.client.particle.LightningBoltData.BoltRenderInfo.ELECTRICITY, from, to, 15)
				.size(size).lifespan(4)
				.spawn(com.github.alexthe666.iceandfire.client.particle.LightningBoltData.SpawnFunction.NO_DELAY);
		lightningRender.update(owner, data, partialTick);
		lightningRender.render(partialTick, stack, source);
	}

	@Override
	public String modid() {
		return IceAndFire.MODID;
	}

	@Override
	public Supplier<Item> ingotIceSteel() {
		return IafItemRegistry.DRAGONSTEEL_ICE_INGOT;
	}

	@Override
	public Supplier<Item> ingotFireSteel() {
		return IafItemRegistry.DRAGONSTEEL_FIRE_INGOT;
	}

	@Override
	public Supplier<Item> ingotLightningSteel() {
		return IafItemRegistry.DRAGONSTEEL_LIGHTNING_INGOT;
	}

}
