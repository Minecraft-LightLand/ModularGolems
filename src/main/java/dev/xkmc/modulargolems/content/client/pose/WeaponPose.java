package dev.xkmc.modulargolems.content.client.pose;

import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemModel;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.util.Mth;

public class WeaponPose extends MetalGolemPose {

	public static final MetalGolemPose WEAPON = new WeaponPose();

	@Override
	public void attackModel(MetalGolemEntity entity, MetalGolemModel model, float atkTick) {
		AnimationUtils.swingWeaponDown(model.rightArm, model.leftArm, entity, model.attackTime, atkTick);
		model.leftArm.xRot = 0;
		model.rightForeArm.xRot = 0;
		model.leftForeArm.xRot = 0;
	}

	@Override
	public void aggressive(MetalGolemEntity entity, MetalGolemModel model, float walkTick, float speed, float pTick) {
		// 主手（rightArm）保持举武器的姿态。
		model.rightArm.xRot = -1.8f;
		// 另一只手照走路摆动 —— 原来硬设 0，移动时那条胳膊完全不动，很僵。
		// 公式与 MetalGolemPose#walking 的 leftArm 一致（反相摆臂）。
		model.leftArm.xRot = (-0.2F - 1.5F * Mth.triangleWave(walkTick, 13.0F)) * speed;
		model.rightForeArm.xRot = 0;
		model.leftForeArm.xRot = 0;
	}

	public void walking(MetalGolemEntity entity, MetalGolemModel model, float walkTick, float speed, float pTick) {
		super.walking(entity, model, walkTick, speed, pTick);
	}

}
