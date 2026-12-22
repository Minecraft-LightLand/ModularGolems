package dev.xkmc.modulargolems.mixin.compat.cataclysm;

import com.github.L_Ender.cataclysm.entity.projectile.EarthQuake_Entity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.xkmc.modulargolems.compat.materials.cataclysm.armor.CataArmorHelper;
import dev.xkmc.modulargolems.compat.materials.cataclysm.modifiers.AncientRemnantLeapModifier;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 远古金属护腿：尾巴震击的冲击波无视目标受击无敌帧后，同一波次会有大量冲击波命中同一目标，
 * 每道命中都调 {@code strongKnockback}，叠加成超高击退。
 * <p>
 * 复用伤害用的「同批次」状态（{@link AncientRemnantLeapModifier#isRepeatShockwaveKnockback}）：
 * 同一目标在本批次里第一次被命中时击退照常（原强度），后续冲击波的击退强度乘 15%。
 * 批次由冲击波实体自己携带的 id 决定，所以两次施放互不影响。
 * <p>
 * 只作用于「傀儡释放且穿远古金属护腿」的冲击波，灾变本体自己的地震不受影响。
 */
@Pseudo
@Mixin(targets = "com.github.L_Ender.cataclysm.entity.projectile.EarthQuake_Entity")
public class EarthQuakeKnockbackMixin {

	/** 同波次后续冲击波的击退强度倍率（15%）。 */
	private static final double REPEAT_KNOCKBACK_MULT = 0.15D;

	@WrapOperation(method = "onUpdateInAir",
			at = @At(value = "INVOKE",
					target = "Lcom/github/L_Ender/cataclysm/entity/projectile/EarthQuake_Entity;strongKnockback(Lnet/minecraft/world/entity/Entity;D)V",
					remap = false),
			require = 0)
	private void mg$scaleShockwaveKnockback(EarthQuake_Entity self, Entity target, double strength, Operation<Void> op) {
		if (self.getOwner() instanceof AbstractGolemEntity<?, ?> golem && CataArmorHelper.ancientLegs(golem)
				&& target instanceof LivingEntity living
				&& AncientRemnantLeapModifier.isRepeatShockwaveKnockback(golem, self, living)) {
			strength *= REPEAT_KNOCKBACK_MULT;
		}
		op.call(self, target, strength);
	}

}
