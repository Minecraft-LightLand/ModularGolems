package dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.github.alexthe666.iceandfire.client.particle.LightningBoltData;
import com.github.alexthe666.iceandfire.client.particle.LightningRender;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * 雷龙吐息闪电束的渲染器，复刻冰火 {@code RenderLightningDragon.render}。
 * <p>
 * 原版画闪电的关键步骤（缺一不可）：
 * <ul>
 *   <li>{@code new LightningBoltData(BoltRenderInfo.ELECTRICITY, from, to, 15)}；</li>
 *   <li>{@code .size(...).lifespan(4).spawn(SpawnFunction.NO_DELAY)}；</li>
 *   <li>{@code render.update(null, data, partialTicks)}（owner 传 null）；</li>
 *   <li><b>{@code stack.translate(-x, -y, -z)}</b>：{@code LightningRender} 的顶点是世界坐标，
 *       而实体渲染 pose 原点在实体位置，必须挪到世界原点才能对上；
 *       少了这一步闪电会画到远处，看起来就是「完全没特效」。</li>
 * </ul>
 */
public class DragonLightningRenderer extends EntityRenderer<DragonLightningEntity> {

	private static final ResourceLocation FALLBACK =
			new ResourceLocation("minecraft", "textures/particle/particles.png");

	private final LightningRender render = new LightningRender();

	public DragonLightningRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public void render(DragonLightningEntity entity, float yaw, float partialTicks, PoseStack stack,
			MultiBufferSource source, int light) {
		Vec3 from = new Vec3(entity.getX(), entity.getY(), entity.getZ());
		Vec3 to = entity.getTargetVec();
		if (from.distanceToSqr(to) < 0.01D) return;
		LightningBoltData data = new LightningBoltData(
				LightningBoltData.BoltRenderInfo.ELECTRICITY, from, to, 15)
				.size(0.05F * boundedScale(entity.getScale()))
				.lifespan(4)
				.spawn(LightningBoltData.SpawnFunction.NO_DELAY);
		// owner 必须用实体本身区分：本渲染器是该实体类型的单例，多个闪电束共享同一个
		// LightningRender；若 owner 都传 null 会互相覆盖，只剩最后一条。
		render.update(entity, data, partialTicks);
		stack.pushPose();
		// 顶点是世界坐标，pose 原点在实体位置 → 挪到世界原点。
		stack.translate(-entity.getX(), -entity.getY(), -entity.getZ());
		render.render(partialTicks, stack, source);
		stack.popPose();
		super.render(entity, yaw, partialTicks, stack, source, light);
	}

	/** 复刻原版 {@code getBoundedScale(0.5, 2.0, scale)} = 2.0 + 0.5 * (scale - 2.0)。 */
	private static float boundedScale(float scale) {
		return 2.0F + 0.5F * (scale - 2.0F);
	}

	@Override
	public ResourceLocation getTextureLocation(DragonLightningEntity entity) {
		return FALLBACK;
	}

}