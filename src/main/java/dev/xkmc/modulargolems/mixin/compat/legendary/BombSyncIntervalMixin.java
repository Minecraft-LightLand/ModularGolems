package dev.xkmc.modulargolems.mixin.compat.legendary;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 湮灭炸弹（大弹与分裂小弹）的位置同步间隔改成 1 tick（每 tick 都发）。
 * <p>
 * 默认 {@code EntityType.updateInterval()} 是 3，而湮灭头盔的追踪每 tick 都在改速度方向：
 * 客户端只在每 3 tick 收到一次位置，中间靠插值/自模拟，转弯时就是折线/阶梯感。
 * 遗魂沙暴看着流畅，是因为它虽然把 {@code updateInterval} 设成了 {@code Integer.MAX_VALUE}，
 * 却每 tick 调 {@code setLifespan(getLifespan() - 1)} 修改 synced entity data，
 * 而 {@code ServerEntity.sendChanges} 的条件是「到间隔 || hasImpulse || entityData.isDirty()」，
 * 数据每 tick 变脏 → 位置包实际上每 tick 都发。这里直接把间隔设成 1，效果相同且更直白。
 * <p>
 * 按注册名判断，不直接引用 LM 的类，LM 未加载时也不会类加载失败。
 */
@Pseudo
@Mixin(EntityType.class)
public class BombSyncIntervalMixin {

	/** 湮灭炸弹的位置同步间隔（tick）。 */
	private static final int BOMB_SYNC_INTERVAL = 1;

	@Inject(method = "updateInterval()I", at = @At("HEAD"), cancellable = true, require = 0)
	private void modulargolems$bombSyncInterval(CallbackInfoReturnable<Integer> cir) {
		EntityType<?> self = (EntityType<?>) (Object) this;
		ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(self);
		if (id == null || !"legendary_monsters".equals(id.getNamespace())) return;
		String path = id.getPath();
		if ("dimensional_bomb".equals(path) || "small_dimensional_bomb".equals(path)) {
			cir.setReturnValue(BOMB_SYNC_INTERVAL);
		}
	}
}
