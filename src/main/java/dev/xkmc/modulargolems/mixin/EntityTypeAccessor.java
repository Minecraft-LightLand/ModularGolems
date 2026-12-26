package dev.xkmc.modulargolems.mixin;

import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * 允许在实体类型注册后直接改写 {@code EntityType} 的位置同步间隔。
 * <p>
 * 湮灭炸弹（大弹与分裂小弹）默认每 3 tick 才同步一次位置，而湮灭头盔的追踪每 tick
 * 都在改速度方向，客户端只能靠插值/自模拟，转弯时就是折线/阶梯感。
 * 这里暴露字段读写，在 {@code commonSetup} 里一次性把这两个实体类型改成每 tick 同步，
 * 不再像 {@code @Inject} 那样每次调用 {@code updateInterval()} 都查一次注册表。
 */
@Mixin(EntityType.class)
public interface EntityTypeAccessor {

	@Mutable
	@Accessor("updateInterval")
	void setUpdateInterval(int interval);

}
