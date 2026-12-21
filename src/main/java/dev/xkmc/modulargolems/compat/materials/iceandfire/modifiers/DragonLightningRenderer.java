package dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.modulargolems.compat.materials.iceandfire.proxy.IAFProxy;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * 雷龙吐息闪电束的渲染器，复刻冰火 {@code RenderLightningDragon.render}。
 * <p>
 * <b>不能直接 import 冰火的 {@code LightningRender}：</b> Alex 版在
 * {@code com.github.alexthe666.iceandfire.client.particle}，CE 版在
 * {@code com.iafenvoy.iceandfire.particle}，类名相同、包名不同。
 * 渲染器是在资源重载时被 {@code EntityRenderers} 反射构造的，只要 import 了其中一边，
 * 另一个版本就会在构造时抛 {@code NoClassDefFoundError} 直接崩客户端
 * （实测 CE 1.3.2 崩在 {@code new LightningRender()} 这一行）。
 * <p>
 * 所以实际绘制交给 {@link IAFProxy#renderLightning}，两个实现各用自己版本的类。
 * <p>
 * 原版画闪电的关键步骤（缺一不可）：
 * <ul>
 *   <li>{@code new LightningBoltData(BoltRenderInfo.ELECTRICITY, from, to, 15)}；</li>
 *   <li>{@code .size(...).lifespan(4).spawn(SpawnFunction.NO_DELAY)}；</li>
 *   <li>{@code render.update(owner, data, partialTicks)}；</li>
 *   <li><b>{@code stack.translate(-x, -y, -z)}</b>：{@code LightningRender} 的顶点是世界坐标，
 *       而实体渲染 pose 原点在实体位置，必须挪到世界原点才能对上；
 *       少了这一步闪电会画到远处，看起来就是「完全没特效」。</li>
 * </ul>
 */
public class DragonLightningRenderer extends EntityRenderer<DragonLightningEntity> {

	private static final ResourceLocation FALLBACK =
			ResourceLocation.fromNamespaceAndPath("minecraft", "textures/particle/particles.png");

	public DragonLightningRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public void render(DragonLightningEntity entity, float yaw, float partialTicks, PoseStack stack,
			MultiBufferSource source, int light) {
		Vec3 from = new Vec3(entity.getX(), entity.getY(), entity.getZ());
		Vec3 to = entity.getTargetVec();
		if (from.distanceToSqr(to) < 0.01D) return;
		stack.pushPose();
		// 顶点是世界坐标，pose 原点在实体位置 → 挪到世界原点。
		stack.translate(-entity.getX(), -entity.getY(), -entity.getZ());
		// owner 必须用实体本身区分：本渲染器是该实体类型的单例，多个闪电束共享同一个
		// LightningRender；若 owner 都传 null 会互相覆盖，只剩最后一条。
		IAFProxy.get().renderLightning(entity, from, to,
				0.05F * boundedScale(entity.getScale()), partialTicks, stack, source);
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
