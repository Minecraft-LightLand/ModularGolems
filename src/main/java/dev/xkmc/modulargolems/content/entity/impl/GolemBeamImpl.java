package dev.xkmc.modulargolems.content.entity.impl;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

public interface GolemBeamImpl extends GolemImplBase, GolemBeamSource {

	double BEAM_RANGE = 64.0;

	default Vec3 getBeamOrigin() {
		var self = asGolem();
		var mount = getHeadMount().scaled(self.getScale());
		double body = Math.toRadians(self.yBodyRot);
		var forward = new Vec3(-Math.sin(body), 0, Math.cos(body));
		var pivot = self.position()
				.add(0, mount.pivotY(), 0)
				.add(forward.scale(mount.pivotZ()));
		double yaw = Math.toRadians(self.yHeadRot);
		double pitch = Math.toRadians(self.getXRot());
		double cosPitch = Math.cos(pitch), sinPitch = Math.sin(pitch);
		var headForward = new Vec3(-Math.sin(yaw) * cosPitch, -sinPitch, Math.cos(yaw) * cosPitch);
		var headUp = new Vec3(-Math.sin(yaw) * sinPitch, cosPitch, Math.cos(yaw) * sinPitch);
		return pivot.add(GolemBeamSource.muzzleOffset(headForward, headUp, mount));
	}

	default GolemBeamSource.HeadMount getHeadMount() {
		return GolemBeamSource.HeadMount.METAL;
	}

	default boolean isBreathAttack() {
		return entityData().get(AbstractGolemEntity.BREATH_ATTACK);
	}

	default void setBreathAttack(boolean flag) {
		entityData().set(AbstractGolemEntity.BREATH_ATTACK, flag);
	}

	/** 冰火龙息状态：{@code -1} 未吐息，{@code 0/1/2} = 火/冰/雷。 */
	default int getDragonBreathKind() {
		return entityData().get(AbstractGolemEntity.DRAGON_BREATH);
	}

	default boolean isDragonBreath() {
		return getDragonBreathKind() >= 0;
	}

	default void setDragonBreath(int kind) {
		entityData().set(AbstractGolemEntity.DRAGON_BREATH, kind);
	}

	default void clearDragonBreath() {
		entityData().set(AbstractGolemEntity.DRAGON_BREATH, -1);
	}

	@Override
	default boolean isBeamActive() {
		return isBreathAttack();
	}

	/**
	 * 光束渐入 / 渐出进度，0~1。复刻原版 {@code TremorzillaEntity.getBeamProgress}：
	 * {@code (prev + (cur - prev) * partialTicks) * 0.2F}，其中进度字段 0~5、每 tick 一步。
	 * <p>
	 * 渲染宽度 = 本值 × 1.5（外层再 +0.25），峰值与原版一致（{@code 5 * 0.2 = 1.0}）；
	 * 区别只是有了 5 tick 的生长/收缩过程，而非一出现就满粗。
	 */
	@Override
	default float getBeamProgress(float partialTicks) {
		var self = asGolem();
		float prev = self.getPrevBeamProgress();
		float cur = self.getCurrentBeamProgress();
		return (prev + (cur - prev) * partialTicks) * 0.2F;
	}

	@Override
	default Vec3 getBeamMouth(float partialTicks) {
		return getBeamOrigin();
	}

	@Override
	default Vec3 getBeamEnd(float partialTicks) {
		Vec3 from = getBeamMouth(partialTicks);
		Vec3 to = from.add(GolemBeamSource.lookVector(asGolem(), partialTicks).normalize().scale(BEAM_RANGE));
		return asGolem().level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, asGolem())).getLocation();
	}

	default void setDashYaw(float yaw) {
		entityData().set(AbstractGolemEntity.DASH_YAW, yaw);
	}

	default boolean isDashing() {
		return !Float.isNaN(entityData().get(AbstractGolemEntity.DASH_YAW));
	}

	default float getDashYaw() {
		return entityData().get(AbstractGolemEntity.DASH_YAW);
	}

}
