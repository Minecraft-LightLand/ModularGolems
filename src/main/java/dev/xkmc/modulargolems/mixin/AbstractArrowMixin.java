package dev.xkmc.modulargolems.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 傀儡射出的穿透箭命中失败（目标处于无敌帧）时不要被弹回。
 * <p>
 * vanilla {@code AbstractArrow#onHitEntity} 的 else 分支（{@code hurt()} 返回 false）做了两件事：
 * <ol>
 *   <li>{@code deflect(ProjectileDeflection.REVERSE, ...)} —— REVERSE 会把速度 {@code scale(-0.5)}
 *       并把朝向转 170~190 度，<b>这才是「箭被挡回来」的真正原因</b>；</li>
 *   <li>{@code setDeltaMovement(getDeltaMovement().scale(0.2))} —— 只减速、不改方向。</li>
 * </ol>
 * 只拦第 2 句时，箭仍会被 deflect 反向弹开（速度逐次减半：1 → 0.5 → 0.25 → 0.125），
 * 表现为「多重射击只有第一支造成伤害，其余都被弹回」。
 * <p>
 * 因此这里两句一起拦：{@code pierceLevel > 0} 的傀儡箭在命中失败时保持原方向与速度，
 * 继续飞向下一个目标（与 1.20 的多重射击表现一致）。
 */
@Pseudo
@Mixin(AbstractArrow.class)
public class AbstractArrowMixin {

	/**
	 * 命中失败时跳过 deflect（反向外弹）。
	 * <p>
	 * 只对「穿透箭 + 傀儡射出」生效；普通箭与其它来源保持 vanilla 行为。
	 */
	@WrapWithCondition(method = "onHitEntity",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;deflect(Lnet/minecraft/world/entity/projectile/ProjectileDeflection;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;Z)Z"),
			require = 0)
	public boolean modulargolems$noDeflect(AbstractArrow instance, ProjectileDeflection deflection, Entity entity, Entity owner, boolean byPlayer) {
		return instance.getPierceLevel() == 0 || !(instance.getOwner() instanceof MetalGolemEntity);
	}

	/**
	 * 命中失败时跳过减速（0.2 倍）。
	 * <p>
	 * 与 {@link #modulargolems$noDeflect} 配套：不 deflect 也不减速，箭保持原速继续飞。
	 */
	@WrapWithCondition(method = "onHitEntity",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"),
			require = 0)
	public boolean modulargolems$pierce(AbstractArrow instance, Vec3 vec3) {
		return instance.getPierceLevel() == 0 || !(instance.getOwner() instanceof MetalGolemEntity);
	}

}
