package dev.xkmc.modulargolems.content.client.override;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.modulargolems.content.client.particle.GolemAfterimageParticle;
import dev.xkmc.modulargolems.content.core.IGolemPart;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemRenderer;
import dev.xkmc.modulargolems.content.entity.common.IGolemModel;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

public class ModelOverride {

	public static ModelOverride texturePredicate(Function<AbstractGolemEntity<?, ?>, String> modifier) {
		return new ModelOverride() {

			@Override
			public ResourceLocation getTexture(AbstractGolemEntity<?, ?> golem, ResourceLocation id) {
				return super.getTexture(golem, id).withSuffix(modifier.apply(golem));
			}

		};

	}

	public ModelOverride() {
	}

	public ResourceLocation getTexture(AbstractGolemEntity<?, ?> golem, ResourceLocation id) {
		return id;
	}

	public synchronized <M extends EntityModel<T> & IGolemModel<T, P, M>, T extends AbstractGolemEntity<T, P>, P extends IGolemPart<P>> void renderAll(
			AbstractGolemRenderer<T, P, M> renderer, T entity, P part, PoseStack pose, MultiBufferSource buffer, ResourceLocation mat,
			int light, float pTick, boolean visible, boolean ghost, boolean glowing
	) {
		var camera = Minecraft.getInstance().getCameraEntity();
		if (Minecraft.getInstance().options.getCameraType() == CameraType.FIRST_PERSON &&
				camera != null && camera.getVehicle() == entity && entity.getBbWidth() >= 2)
			ghost = true;
		var model = renderer.getModel();
		ResourceLocation tex = getTexture(entity, mat);
		RenderType rt = getRenderType(model, part, model.getTextureLocationInternal(tex), visible, ghost, glowing);
		if (rt != null) {
			renderer.renderPartModel(entity, part, pose, buffer.getBuffer(rt), light, pTick, ghost);
		}
		var etex = model.getTextureLocationInternal(tex.withSuffix("_emissive"));
		if (ModelOverrides.isValid(etex)) {
			rt = getRenderType(renderer.getModel(), part, etex, visible, ghost, glowing);
			if (rt != null) {
				renderer.renderPartModel(entity, part, pose, buffer.getBuffer(rt), LightTexture.FULL_BRIGHT, pTick, ghost);
			}
		}
		// 发光时补一遍描边。
		//
		// 原版是 LevelRenderer 在渲染发光实体时把 buffer 换成 OutlineBufferSource 来产生描边，
		// 但傀儡模型不走原版 renderType（{@link AbstractGolemRenderer#getRenderType} 返回 null），
		// 那条路不会发生。而且它可能正被当作乘客嵌套渲染（肩鞍上），那种情况下它的独立
		// 渲染被 MetalSaddleRiderRenderBlocker 取消了，更不会有描边。
		//
		// 这里自己补一遍：用 outline 类型再画一次，写进同一个 buffer。
		// 外层若已经是 OutlineBufferSource，会自动并进描边批次；若是普通 buffer，
		// 这一遍会正常绘制（原版随后仍会用自己的机制再画描边，视觉上一致）。
		if (glowing && !ghost) {
			renderer.renderPartModel(entity, part, pose, buffer.getBuffer(RenderType.outline(tex)), light, pTick, false);
		}
	}

	@Nullable
	protected <M extends EntityModel<?> & IGolemModel<?, P, M>, P extends IGolemPart<P>> RenderType getRenderType(
			M model, P part, ResourceLocation tex, boolean visible, boolean ghost, boolean glowing
	) {
		if (ghost) return RenderType.itemEntityTranslucentCull(tex);

		// 绘制残影时整个傀儡会再渲染一份半透明副本，
		// 所以每个部件都要用半透明类型而非自身的不透明类型
		if (GolemAfterimageParticle.isRendering()) return RenderType.entityTranslucent(tex);
		if (visible) return model.renderType(part, tex);
		return glowing ? RenderType.outline(tex) : null;
	}

}
