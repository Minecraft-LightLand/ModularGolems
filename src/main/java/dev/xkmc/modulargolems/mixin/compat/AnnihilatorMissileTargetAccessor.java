package dev.xkmc.modulargolems.mixin.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.jetbrains.annotations.Nullable;

/**
 * 界域头盔要让导弹「持续咬住它锁定的那个目标」。
 * <p>
 * 弹体自带完整的平滑转向：{@code tickCount > trackingDelayTime} 后每 tick 把速度方向
 * 朝 {@code targetPos} 掰 {@code turnFactor}，并逐步加速 —— 有弧度、不会抽搐。
 * 但它只在 {@code tickCount == trackingDelayTime} 那一帧刷新一次 {@code targetPos}。
 * <p>
 * 所以正确做法是<b>只更新 {@code targetPos}</b>，转向仍交给弹体自己。
 * 千万不要在外面 {@code setDeltaMovement} —— 那会跳过插值，表现为直冲 + 抽搐（已踩过）。
 * <p>
 * {@code target} 字段用来<b>记住这枚导弹锁的是谁</b>：不记的话每 tick 按距离重排目标列表，
 * 导弹飞近某个目标时会突然改追别人（表现为「接近目标时突然转向」）。
 */
@Pseudo
@Mixin(targets = "com.eeeab.eeeabsmobs.sever.entity.effect.projectile.EntityAnnihilatorMissile")
public interface AnnihilatorMissileTargetAccessor {

	@Accessor(value = "targetPos", remap = false)
	void setTargetPosVec(Vec3 pos);

	@Accessor(value = "target", remap = false)
	@Nullable
	LivingEntity getLockedTarget();

	@Accessor(value = "target", remap = false)
	void setLockedTarget(@Nullable LivingEntity target);

	/** 弹体开始转向的那一 tick（= 3~10 的随机延迟）。 */
	@Accessor(value = "trackingDelayTime", remap = false)
	int getTrackingDelayTime();

}
