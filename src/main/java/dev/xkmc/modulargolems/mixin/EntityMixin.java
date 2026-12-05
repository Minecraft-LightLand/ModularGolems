package dev.xkmc.modulargolems.mixin;

import dev.xkmc.modulargolems.content.entity.common.GuardedEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(Entity.class)
public class EntityMixin {

	/**
	 * 站姿渲染期间让实体「看起来没在骑乘」。
	 * <p>
	 * 模型包自带的动画脚本直接读 {@code getVehicle()} 判断骑乘姿势，不看坐骑的
	 * {@code shouldRiderSit()}。大型傀儡肩鞍中间位要求站姿，只能在这里临时遮蔽，
	 * 渲染结束立刻恢复 —— 由 {@link dev.xkmc.modulargolems.util.StandingRiderUtil} 控制范围。
	 */
	@Inject(at = @At("HEAD"), method = "getVehicle", cancellable = true, require = 0)
	public void modulargolems$hideVehicle(CallbackInfoReturnable<Entity> cir) {
		if (dev.xkmc.modulargolems.util.StandingRiderUtil.isStanding((Entity) (Object) this)) {
			cir.setReturnValue(null);
		}
	}

	/**
	 * 站姿渲染期间还要「看起来站在地上」。
	 * <p>
	 * 遮蔽 {@code getVehicle()} 之后模型不再摆坐姿，但乘客本身不在方块上，
	 * {@code onGround()} 仍是 false，模型会退回滞空/下落动作。
	 * 这一段渲染期间直接报 true，让模型走站立动画。
	 */
	@Inject(at = @At("HEAD"), method = "onGround", cancellable = true, require = 0)
	public void modulargolems$standOnGround(CallbackInfoReturnable<Boolean> cir) {
		if (dev.xkmc.modulargolems.util.StandingRiderUtil.isStanding((Entity) (Object) this)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(at = @At("HEAD"), method = "setRemoved", require = 0)
	public void modulargolems$setRemoved(Entity.RemovalReason reason, CallbackInfo ci) {
		Object self = this;
		if (self instanceof GuardedEntity e) {
			e.onRemove(reason);
		}
	}

}
