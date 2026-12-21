package dev.xkmc.modulargolems.compat.materials.create.client;

import dev.xkmc.modulargolems.content.client.armor.GolemEquipmentModels;
import dev.xkmc.modulargolems.content.client.armor.GolemModelPath;
import dev.xkmc.modulargolems.content.client.armor.GolemModelPaths;
import dev.xkmc.modulargolems.content.client.pose.BowPose;
import dev.xkmc.modulargolems.content.client.pose.MetalGolemPose;
import dev.xkmc.modulargolems.content.client.weapon.GolemModelAnimations;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

import java.util.List;

/**
 * 黄铜机械弩的手臂模型：把 {@code 黄铜弩.java}（Blockbench 导出的铁傀儡 + 双臂机械弩）里
 * 挂在 right_arm / left_arm 上的 Mechanical_bow / Mechanical_bow2 挂到金属傀儡骨骼上，
 * 动画取自 {@code 黄铜弩动画.java}。
 */
public class BrassCrossbowModel {

	public static final ModelLayerLocation BRASS_CROSSBOW_MAINHAND = new ModelLayerLocation(ModularGolems.loc("brass_crossbow"), "mainhand");
	public static final ModelLayerLocation BRASS_CROSSBOW_OFFHAND = new ModelLayerLocation(ModularGolems.loc("brass_crossbow"), "offhand");

	public static final AnimationDefinition FIRE = AnimationDefinition.Builder.withLength(0.5F)
			.addAnimation("bone", new AnimationChannel(AnimationChannel.Targets.ROTATION,
					new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
					new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 360.0F), AnimationChannel.Interpolations.LINEAR)
			))
			.addAnimation("bone2", new AnimationChannel(AnimationChannel.Targets.ROTATION,
					new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
					new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 22.5F), AnimationChannel.Interpolations.LINEAR)
			))
			.addAnimation("bone3", new AnimationChannel(AnimationChannel.Targets.ROTATION,
					new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
					new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -22.5F), AnimationChannel.Interpolations.LINEAR)
			))
			.addAnimation("bone4", new AnimationChannel(AnimationChannel.Targets.SCALE,
					new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR),
					new Keyframe(0.5F, KeyframeAnimations.scaleVec(0.8F, 1.4F, 1.0F), AnimationChannel.Interpolations.LINEAR)
			))
			.addAnimation("bone5", new AnimationChannel(AnimationChannel.Targets.SCALE,
					new Keyframe(0.0F, KeyframeAnimations.scaleVec(1.0F, 1.0F, 1.0F), AnimationChannel.Interpolations.LINEAR),
					new Keyframe(0.5F, KeyframeAnimations.scaleVec(0.8F, 1.4F, 1.0F), AnimationChannel.Interpolations.LINEAR)
			))
			.addAnimation("bone6", new AnimationChannel(AnimationChannel.Targets.ROTATION,
					new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
					new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, -22.5F), AnimationChannel.Interpolations.LINEAR)
			))
			.addAnimation("bone7", new AnimationChannel(AnimationChannel.Targets.ROTATION,
					new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
					new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 22.5F), AnimationChannel.Interpolations.LINEAR)
			))
			.addAnimation("bone8", new AnimationChannel(AnimationChannel.Targets.ROTATION,
					new Keyframe(0.0F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 0.0F), AnimationChannel.Interpolations.LINEAR),
					new Keyframe(0.5F, KeyframeAnimations.degreeVec(0.0F, 0.0F, 360.0F), AnimationChannel.Interpolations.LINEAR)
			))
			.build();

	static {
		GolemModelPath.register(GolemModelPaths.BRASS_CROSSBOW_MAINHAND,
				new GolemModelPath(BRASS_CROSSBOW_MAINHAND, List.of(List.of("right_arm", "Mechanical_bow"))));
		GolemModelPath.register(GolemModelPaths.BRASS_CROSSBOW_OFFHAND,
				new GolemModelPath(BRASS_CROSSBOW_OFFHAND, List.of(List.of("left_arm", "Mechanical_bow2"))));

		// 照 GolemBows：动画只注册 mainhand（offhand 不注册）。
		GolemModelAnimations.register(GolemModelPaths.BRASS_CROSSBOW_MAINHAND, FIRE);
		MetalGolemPose.register(GolemModelPaths.BRASS_CROSSBOW_MAINHAND, BowPose.BOW);
	}

	public static LayerDefinition createMainHand() {
		MeshDefinition mesh = GolemEquipmentModels.buildGolemBaseLayers();
		PartDefinition right_arm = mesh.getRoot().getChild("right_arm");
		buildBow(right_arm, "Mechanical_bow", 0.0F);
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static LayerDefinition createOffhand() {
		MeshDefinition mesh = GolemEquipmentModels.buildGolemBaseLayers();
		PartDefinition left_arm = mesh.getRoot().getChild("left_arm");
		buildBow(left_arm, "Mechanical_bow2", 22.0F);
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static void buildBow(PartDefinition arm, String name, float xOff) {
		PartDefinition bow = arm.addOrReplaceChild(name, CubeListBuilder.create()
						.texOffs(14, 17).addBox(-12.0F, -5.0F, -1.5F, 2.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
						.texOffs(14, 10).addBox(-13.5F, -8.0F, -1.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
						.texOffs(0, 0).addBox(-12.5F, -11.0F, -4.5F, 3.0F, 12.0F, 4.0F, new CubeDeformation(0.0F))
						.texOffs(0, 16).addBox(-13.5F, -8.0F, -3.5F, 5.0F, 10.0F, 2.0F, new CubeDeformation(0.0F))
						.texOffs(14, 25).addBox(-14.0F, -12.0F, -3.5F, 6.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offset(xOff, 31.0F, 0.0F));

		bow.addOrReplaceChild("cube_r1", CubeListBuilder.create()
						.texOffs(12, 31).addBox(-2.0F, -2.0F, -1.0F, 4.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-11.0F, 2.0F, -2.0F, 0.0F, 0.0F, 0.7854F));
		bow.addOrReplaceChild("cube_r2", CubeListBuilder.create()
						.texOffs(0, 28).addBox(-0.5F, -2.5F, -1.5F, 2.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-11.5F, 1.5F, -2.5F, 0.7854F, 0.0F, 0.0F));

		PartDefinition bone4 = bow.addOrReplaceChild("bone4", CubeListBuilder.create(), PartPose.offset(-11.0F, -1.0F, -2.0F));
		bone4.addOrReplaceChild("cube_r3", CubeListBuilder.create()
						.texOffs(14, 0).addBox(-5.0F, -5.0F, 1.0F, 10.0F, 10.0F, 0.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, -6.0F, -1.5F, 0.0F, 0.0F, 0.7854F));

		PartDefinition bone3 = bow.addOrReplaceChild("bone3", CubeListBuilder.create()
						.texOffs(30, 22).addBox(-0.5F, -2.0F, -1.5F, 6.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F)),
				PartPose.offsetAndRotation(-9.0F, -1.0F, -2.0F, 0.0F, 0.0F, -0.48F));
		bone3.addOrReplaceChild("cube_r4", CubeListBuilder.create()
						.texOffs(34, 0).addBox(0.0F, -1.0F, -1.0F, 5.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(4.5F, 0.0F, 0.0F, 0.0F, 0.0F, -0.7854F));

		PartDefinition bone2 = bow.addOrReplaceChild("bone2", CubeListBuilder.create()
						.texOffs(28, 17).addBox(-5.5F, -2.0F, -2.5F, 6.0F, 3.0F, 2.0F, new CubeDeformation(-0.1F)),
				PartPose.offsetAndRotation(-13.0F, -1.0F, -1.0F, 0.0F, 0.0F, 0.4363F));
		bone2.addOrReplaceChild("cube_r5", CubeListBuilder.create()
						.texOffs(22, 33).addBox(-5.0F, -1.0F, -1.0F, 5.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-4.5F, 0.0F, -1.0F, 0.0F, 0.0F, 0.7854F));

		PartDefinition bone = bow.addOrReplaceChild("bone", CubeListBuilder.create(), PartPose.offset(-11.0F, -10.5F, -4.0F));
		bone.addOrReplaceChild("cube_r6", CubeListBuilder.create()
						.texOffs(30, 27).addBox(-2.0F, -2.0F, -1.0F, 4.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7854F));
	}

}
