package dev.xkmc.modulargolems.compat.materials.eeeab.realm.armor;

import dev.xkmc.modulargolems.content.client.armor.GolemModelPath;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

import static dev.xkmc.modulargolems.content.client.armor.GolemEquipmentModels.buildGolemBaseLayers;
import static dev.xkmc.modulargolems.compat.materials.eeeab.realm.armor.RealmArmorPaths.*;

/**
 * 界域头盔 / 胸甲 / 护腿的模型。
 * <p>
 * 与灾变、传奇怪物盔甲同构：<b>每个部位一份独立的 {@link LayerDefinition}</b>，
 * 只构建自己那几个 cube，贴图也是各画各的（{@code ASSETS/eeeabsmobs/textures/equipments/realm_*.png}）。
 * 这样每件护甲只加载自己那一片，不会把整张合并图整套读进来。
 */
public class RealmArmors {

	public static final ModelLayerLocation HELMET_LAYER = new ModelLayerLocation(new ResourceLocation(ModularGolems.MODID, "realm_helmet"), "main");
	public static final ModelLayerLocation CHESTPLATE_LAYER = new ModelLayerLocation(new ResourceLocation(ModularGolems.MODID, "realm_chestplate"), "main");
	public static final ModelLayerLocation SHINGUARD_LAYER = new ModelLayerLocation(new ResourceLocation(ModularGolems.MODID, "realm_shinguard"), "main");

	static {
		GolemModelPath.register(REALM_HELMETS,
				new GolemModelPath(HELMET_LAYER, List.of(
						List.of("head", "head1"),
						List.of("head", "head1", "cube_r3"),
						List.of("head", "head1", "cube_r4")
				)));

		GolemModelPath.register(REALM_CHESTPLATES,
				new GolemModelPath(CHESTPLATE_LAYER, List.of(
						List.of("body", "body1"),
						List.of("body", "body1", "cube_r1"),
						List.of("body", "body1", "cube_r2"),
						List.of("right_arm", "body2"),
						List.of("right_arm", "body2", "cube_r5"),
						List.of("right_arm", "body2", "cube_r6"),
						List.of("right_arm", "body2", "cube_r7"),
						List.of("right_arm", "body2", "cube_r8"),
						List.of("left_arm", "body3"),
						List.of("left_arm", "body3", "cube_r9"),
						List.of("left_arm", "body3", "cube_r10"),
						List.of("left_arm", "body3", "cube_r11"),
						List.of("left_arm", "body3", "cube_r12")
				)));

		GolemModelPath.register(REALM_LEGGINGS,
				new GolemModelPath(SHINGUARD_LAYER, List.of(
						List.of("body", "legs1"),
						List.of("right_leg", "legs2"),
						List.of("left_leg", "legs3")
				)));
	}

	public static LayerDefinition createHelmet() {
		MeshDefinition mesh = buildGolemBaseLayers();
		PartDefinition head = mesh.getRoot().getChild("head");
		PartDefinition head1 = head.addOrReplaceChild("head1", CubeListBuilder.create()
				.texOffs(0, 47).addBox(-4.5F, -44.5F, -8.0F, 9.0F, 11.0F, 9.0F, new CubeDeformation(0.0F))
				.texOffs(80, 35).addBox(-5.0F, -41.5F, -8.5F, 10.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
				.texOffs(98, 8).addBox(-1.0F, -45.5F, -8.5F, 2.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)),
				PartPose.offset(0.0F, 31.0F, 2.0F));

		head1.addOrReplaceChild("cube_r3", CubeListBuilder.create()
				.texOffs(48, 93).addBox(0.0F, -8.0F, -1.0F, 1.0F, 6.0F, 2.0F, new CubeDeformation(0.0F))
				.texOffs(74, 15).addBox(9.0F, -8.0F, -1.0F, 1.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-5.0F, -38.5F, -3.5F, -0.3927F, 0.0F, 0.0F));

		head1.addOrReplaceChild("cube_r4", CubeListBuilder.create()
				.texOffs(100, 60).addBox(-1.0F, -2.0F, -2.0F, 2.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
				.texOffs(62, 15).addBox(8.0F, -2.0F, -2.0F, 2.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-4.5F, -39.5F, -3.5F, -0.829F, 0.0F, 0.0F));

		return LayerDefinition.create(mesh, 128, 128);
	}

	public static LayerDefinition createChestplate() {
		MeshDefinition mesh = buildGolemBaseLayers();
		PartDefinition body = mesh.getRoot().getChild("body");
		PartDefinition right_arm = mesh.getRoot().getChild("right_arm");
		PartDefinition left_arm = mesh.getRoot().getChild("left_arm");

		PartDefinition body1 = body.addOrReplaceChild("body1", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-9.5F, -33.5F, -6.5F, 19.0F, 13.0F, 12.0F, new CubeDeformation(0.0F))
				.texOffs(54, 75).addBox(-4.0F, -33.0F, -7.0F, 8.0F, 9.0F, 2.0F, new CubeDeformation(0.0F)),
				PartPose.offset(0.0F, 31.0F, 0.0F));

		body1.addOrReplaceChild("cube_r1", CubeListBuilder.create()
				.texOffs(40, 25).addBox(-5.0F, -8.0F, -7.0F, 6.0F, 8.0F, 14.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-6.0F, -26.0F, 0.0F, 0.0436F, -0.1745F, 0.0F));

		body1.addOrReplaceChild("cube_r2", CubeListBuilder.create()
				.texOffs(0, 25).addBox(-1.0F, -8.0F, -7.0F, 6.0F, 8.0F, 14.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(6.0F, -26.0F, 0.0F, 0.0436F, 0.1745F, 0.0F));

		PartDefinition body2 = right_arm.addOrReplaceChild("body2", CubeListBuilder.create()
				.texOffs(74, 69).addBox(-15.0F, -34.0F, -4.0F, 6.0F, 10.0F, 8.0F, new CubeDeformation(0.0F))
				.texOffs(80, 15).addBox(-14.0F, -18.0F, -1.0F, 6.0F, 14.0F, 6.0F, new CubeDeformation(0.0F))
				.texOffs(0, 67).addBox(-13.5F, -17.0F, -4.0F, 5.0F, 14.0F, 8.0F, new CubeDeformation(0.0F)),
				PartPose.offset(0.0F, 31.0F, 0.0F));

		body2.addOrReplaceChild("cube_r5", CubeListBuilder.create()
				.texOffs(98, 0).addBox(-1.0F, -2.0F, -2.0F, 7.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-13.5F, -7.0F, 1.0F, 0.7854F, 0.0F, 0.0F));

		body2.addOrReplaceChild("cube_r6", CubeListBuilder.create()
				.texOffs(26, 93).addBox(-1.0F, -2.0F, -2.0F, 7.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-13.5F, -14.0F, 1.0F, 0.7854F, 0.0F, 0.0F));

		body2.addOrReplaceChild("cube_r7", CubeListBuilder.create()
				.texOffs(36, 47).addBox(-3.0F, -5.0F, -5.0F, 8.0F, 5.0F, 10.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-12.0F, -32.0F, 0.0F, 0.0F, 0.0F, -0.7418F));

		body2.addOrReplaceChild("cube_r8", CubeListBuilder.create()
				.texOffs(26, 67).addBox(0.0F, -2.0F, -2.0F, 1.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-16.0F, -28.0F, 0.0F, 0.7854F, 0.0F, 0.0F));

		PartDefinition body3 = left_arm.addOrReplaceChild("body3", CubeListBuilder.create()
				.texOffs(26, 75).addBox(-13.0F, -34.0F, -4.0F, 6.0F, 10.0F, 8.0F, new CubeDeformation(0.0F))
				.texOffs(54, 87).addBox(-14.0F, -18.0F, -1.0F, 6.0F, 14.0F, 6.0F, new CubeDeformation(0.0F))
				.texOffs(74, 47).addBox(-13.5F, -17.0F, -4.0F, 5.0F, 14.0F, 8.0F, new CubeDeformation(0.0F)),
				PartPose.offset(22.0F, 31.0F, 0.0F));

		body3.addOrReplaceChild("cube_r9", CubeListBuilder.create()
				.texOffs(100, 52).addBox(-1.0F, -2.0F, -2.0F, 7.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-13.5F, -7.0F, 1.0F, 0.7854F, 0.0F, 0.0F));

		body3.addOrReplaceChild("cube_r10", CubeListBuilder.create()
				.texOffs(100, 44).addBox(-1.0F, -2.0F, -2.0F, 7.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-13.5F, -14.0F, 1.0F, 0.7854F, 0.0F, 0.0F));

		body3.addOrReplaceChild("cube_r11", CubeListBuilder.create()
				.texOffs(62, 0).addBox(-5.0F, -5.0F, -5.0F, 8.0F, 5.0F, 10.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-10.0F, -32.0F, 0.0F, 0.0F, 0.0F, 0.7418F));

		body3.addOrReplaceChild("cube_r12", CubeListBuilder.create()
				.texOffs(26, 101).addBox(0.0F, -2.0F, -2.0F, 1.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)),
				PartPose.offsetAndRotation(-7.0F, -28.0F, 0.0F, 0.7854F, 0.0F, 0.0F));

		return LayerDefinition.create(mesh, 128, 128);
	}

	public static LayerDefinition createLeggings() {
		MeshDefinition mesh = buildGolemBaseLayers();
		PartDefinition body = mesh.getRoot().getChild("body");
		PartDefinition right_leg = mesh.getRoot().getChild("right_leg");
		PartDefinition left_leg = mesh.getRoot().getChild("left_leg");

		body.addOrReplaceChild("legs1", CubeListBuilder.create()
				.texOffs(36, 62).addBox(-5.5F, -20.0F, -4.0F, 11.0F, 5.0F, 8.0F, new CubeDeformation(0.0F)),
				PartPose.offset(0.0F, 31.0F, 0.0F));

		right_leg.addOrReplaceChild("legs2", CubeListBuilder.create()
				.texOffs(78, 87).addBox(-8.0F, -17.0F, -3.5F, 7.0F, 9.0F, 6.0F, new CubeDeformation(0.0F)),
				PartPose.offset(4.0F, 13.0F, 0.0F));

		left_leg.addOrReplaceChild("legs3", CubeListBuilder.create()
				.texOffs(0, 89).addBox(-8.0F, -17.0F, -3.5F, 7.0F, 9.0F, 6.0F, new CubeDeformation(0.0F)),
				PartPose.offset(4.0F, 13.0F, 0.0F));

		return LayerDefinition.create(mesh, 128, 128);
	}

}
