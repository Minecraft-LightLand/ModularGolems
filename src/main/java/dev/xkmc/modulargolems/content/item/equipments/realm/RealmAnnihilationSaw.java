package dev.xkmc.modulargolems.content.item.equipments.realm;

import dev.xkmc.modulargolems.compat.materials.eeeab.EEEABProxy;
import dev.xkmc.modulargolems.content.client.armor.GolemModelPaths;
import dev.xkmc.modulargolems.content.client.weapon.IEntityModelWeapon;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.content.item.equipments.IAttackListenerWeapon;
import dev.xkmc.modulargolems.content.item.equipments.MetalGolemWeaponItem;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * 歼灭刃锯（界域联动，大型傀儡专属）。属性同下界合金巨剑；手臂锯刃模型见 {@code RealmAnnihilationSawModel}，
 * 攻击行为见 {@code RealmAnnihilationSawBehavior}（由 MobWeaponAPI 驱动：不挥击、锯刃持续旋转高频切割）。
 */
public class RealmAnnihilationSaw extends MetalGolemWeaponItem implements IEntityModelWeapon, IAttackListenerWeapon {

	public RealmAnnihilationSaw(Properties properties) {
		super(properties, 10, 0, 1, 2);
	}

	/**
	 * 挥砍命中音效（歼击者锯刃）：播放 {@code item.chainsword.cut_hit} 并喷斩击粒子。
	 * <p>
	 * 由 {@code ModifierEventListeners#onWeaponMeleeHit} 在原生 {@code LivingHurtEvent}
	 * 上回调。锯刃另有 {@code tickUsing} 的高频切割音效，那条在
	 * {@code RealmAnnihilationSawBehavior} 里单独处理。
	 */
	@Override
	public void onMeleeHit(MetalGolemEntity e, ItemStack stack, Entity target) {
		if (target instanceof LivingEntity le) {
			EEEABProxy.chainswordHitEffect(e, le.getBoundingBox().getCenter(), 1.0F);
		}
	}

	/** 必须为正，否则 startUsingItem 当帧即结束、永远进不了"使用中"，tickUsing 不会触发（对照绞肉锯/音波炮=72000）。 */
	@Override
	public int getUseDuration(ItemStack stack) {
		return 72000;
	}

	@Override
	public ResourceLocation getModelForHand(InteractionHand hand) {
		return hand == InteractionHand.OFF_HAND ? GolemModelPaths.SAW_OFFHAND : GolemModelPaths.SAW_MAINHAND;
	}

	@Override
	public ResourceLocation getModelTexture(MetalGolemEntity entity, ItemStack stack, InteractionHand hand) {
		return ModularGolems.loc("textures/equipments/realm_annihilation_saw.png");
	}

	@Override
	public boolean emissive() {
		return true;
	}

	@Override
	public ResourceLocation getEmissiveTexture(MetalGolemEntity entity, ItemStack stack, InteractionHand hand) {
		return ModularGolems.loc("textures/equipments/realm_annihilation_saw_emissive.png");
	}

	@Override
	public boolean shouldPlayAnimation(LivingEntity user, ItemStack stack, InteractionHand hand) {
		// 无限持握时 isUsingItem 恒为 true、getTarget 客户端不同步；用同步的 isAggressive（在攻击/战斗）判定
		return user instanceof AbstractGolemEntity<?, ?> golem && golem.isAggressive();
	}

	@Override
	public float getAnimationSpeed(LivingEntity user, ItemStack stack, InteractionHand hand) {
		return 1.0F;
	}

	@Override
	public float getAnimationTick(LivingEntity user, ItemStack stack, InteractionHand hand) {
		return user.tickCount;
	}

}
