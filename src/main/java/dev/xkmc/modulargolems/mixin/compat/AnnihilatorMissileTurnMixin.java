package dev.xkmc.modulargolems.mixin.compat;

import dev.xkmc.modulargolems.compat.materials.eeeab.realm.armor.RealmArmorHelper;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * 界域头盔：让歼灭导弹的转向力度随时间线性增强。
 * <p>
 * {@code EntityAnnihilatorMissile#tick()} 每 tick 把速度方向朝 {@code targetPos} 掰
 * {@code turnFactor}（原版固定 0.16）。穿界域头盔时改成：
 * 从开始转向那一刻算起，{@link #RAMP_TICKS} tick 内从 {@link #TURN_START} 线性升到
 * {@link #TURN_END}。
 * <p>
 * 这样出膛瞬间转向柔和（有弧线、不突兀），飞到目标附近时已经接近直追（不易绕圈）。
 * <p>
 * <b>只改转向系数，不动速度、不动追踪延迟</b>：速度仍由弹体自己的加速逻辑决定，
 * 在外面 {@code setDeltaMovement} 会跳过这里的插值，表现为直冲 + 抽搐（已踩过）。
 * <p>
 * 常量必须写成 {@code 0.16D}：源码是 {@code double turnFactor = 0.16;}，
 * 写成 {@code 0.16F} 类型不匹配，{@code require = 0} 会静默失效。
 * 该值在 {@code tick()} 内唯一（全文件仅此一处），注入点安全。
 */
@Pseudo
@Mixin(targets = "com.eeeab.eeeabsmobs.sever.entity.effect.projectile.EntityAnnihilatorMissile")
public class AnnihilatorMissileTurnMixin {

	/** 起始转向系数（原版值）。 */
	private static final double TURN_START = 0.16D;

	/** 最终转向系数。1.0 = 每 tick 直接指向目标。 */
	private static final double TURN_END = 1.0D;

	/** 从开始转向到拉满所用的 tick 数（40 tick = 2 秒）。 */
	private static final int RAMP_TICKS = 40;

	@ModifyConstant(method = "tick", require = 0, remap = false,
			constant = @Constant(doubleValue = 0.16D))
	private double modulargolems$rampTurn(double original) {
		if (!(((Projectile) (Object) this).getOwner() instanceof AbstractGolemEntity<?, ?> golem))
			return original;
		if (!RealmArmorHelper.helmet(golem)) return original;
		// 从「弹体开始转向」那一 tick 起算，保证刚开追时就是 0.16。
		int start = ((AnnihilatorMissileTargetAccessor) (Object) this).getTrackingDelayTime();
		int elapsed = ((Entity) (Object) this).tickCount - start;
		if (elapsed <= 0) return TURN_START;
		float progress = Mth.clamp(elapsed / (float) RAMP_TICKS, 0.0F, 1.0F);
		return TURN_START + (TURN_END - TURN_START) * progress;
	}

}
