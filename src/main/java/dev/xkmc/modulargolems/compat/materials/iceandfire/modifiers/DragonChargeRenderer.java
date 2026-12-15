package dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.xkmc.modulargolems.compat.materials.iceandfire.proxy.IAFProxy.DragonKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 龙炎弹渲染器，逐龙种复刻冰火原版：
 * <ul>
 *   <li><b>火弹</b>：{@code RenderDragonFireCharge}，画 {@code MAGMA_BLOCK}（岩浆块）；</li>
 *   <li><b>冰弹</b>：同一个渲染器（{@code isFire = false}），画冰火的 {@code DRAGON_ICE}；</li>
 *   <li><b>雷弹</b>：{@code RenderDragonLightningCharge}，<b>完全不同</b> ——
 *       三层 {@code ModelDreadLichSkull} 骷髅叠加，用 {@code RenderType.eyes} +
 *       {@code RenderType.energySwirl} 渲染。</li>
 * </ul>
 * 之前一律用 {@code NoopRenderer}，所以三种弹体都只剩粒子、看不到本体。
 */
public class DragonChargeRenderer extends EntityRenderer<DragonChargeEntity> {

	/** 雷弹外层贴图（来自 RenderDragonLightningCharge.TEXTURE）。 */
	private static final ResourceLocation LIGHTNING_TEXTURE =
			new ResourceLocation("iceandfire", "textures/models/lightningdragon/charge.png");
	/** 雷弹内核贴图（TEXTURE_CORE）。 */
	private static final ResourceLocation LIGHTNING_CORE =
			new ResourceLocation("iceandfire", "textures/models/lightningdragon/charge_core.png");
	private static final ResourceLocation FALLBACK =
			new ResourceLocation("minecraft", "textures/block/magma.png");

	public DragonChargeRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public void render(DragonChargeEntity entity, float yaw, float partialTicks, PoseStack stack,
			MultiBufferSource source, int light) {
		if (entity.kind() == DragonKind.LIGHTNING) {
			renderLightning(entity, partialTicks, stack, source, light);
		} else {
			renderBlock(entity.kind(), stack, source, light);
		}
		super.render(entity, yaw, partialTicks, stack, source, light);
	}

	/** 火 / 冰弹：复刻 RenderDragonFireCharge，画一个方块。 */
	private void renderBlock(DragonKind kind, PoseStack stack, MultiBufferSource source, int light) {
		stack.pushPose();
		stack.translate(0.0D, 0.5D, 0.0D);
		stack.mulPose(Axis.YP.rotationDegrees(-90.0F));
		stack.translate(-0.5D, -0.5D, 0.5D);
		stack.mulPose(Axis.YP.rotationDegrees(90.0F));
		// 原版 RenderDragonFireCharge：isFire 时画 Blocks.MAGMA_BLOCK（岩浆块）。
		// mojmap 反编译确认：getstatic Blocks.MAGMA_BLOCK。
		BlockState state = kind == DragonKind.FIRE
				? Blocks.MAGMA_BLOCK.defaultBlockState()
				: iceBlock();
		Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, stack, source, light,
				OverlayTexture.NO_OVERLAY);
		stack.popPose();
	}

	/**
	 * 雷弹：复刻 {@code RenderDragonLightningCharge} 的三层骷髅。
	 * <p>
	 * 原版是：内核（{@code eyes} 渲染、1.0 倍）→ 中层（{@code energySwirl}、1.5 倍）
	 * → 外层（{@code energySwirl}、2.5 倍），每层各自旋转并向上偏移。
	 * 模型 {@code ModelDreadLichSkull} 由 Citadel 提供，这里直接实例化复用。
	 */
	private void renderLightning(DragonChargeEntity entity, float partialTicks, PoseStack stack,
			MultiBufferSource source, int light) {
		float age = entity.tickCount + partialTicks;
		float yRot = entity.yRotO + (entity.getYRot() - entity.yRotO) * partialTicks;
		VertexConsumer core = source.getBuffer(RenderType.eyes(LIGHTNING_CORE));
		VertexConsumer shell = source.getBuffer(
				RenderType.energySwirl(LIGHTNING_TEXTURE, age * 0.01F, age * 0.01F));
		var model = LightningModelHolder.get();
		if (model == null) return;
		// 三层参数严格照原版字节码：(初始上移, 支点上移, X 轴转速, 缩放, consumer)
		renderSpiritLayer(model, stack, core, light, yRot, age, 0.5F, 0.25F, 20.0F, 1.0F);
		renderSpiritLayer(model, stack, shell, light, yRot, age, 0.5F, 0.25F, 15.0F, 1.5F);
		renderSpiritLayer(model, stack, shell, light, yRot, age, 0.75F, 0.75F, 10.0F, 2.5F);
	}

	private void renderSpiritLayer(Object modelObj, PoseStack stack, VertexConsumer consumer, int light,
			float yRot, float age, float yOffset, float pivotY, float spin, float scale) {
		if (modelObj == null) return;
		// instanceof 会解析 Alex 版专属类；CE 版没有它，用 try 兜住避免 NoClassDefFoundError。
		if (!isDreadLichSkull(modelObj)) return;
		var model = (com.github.alexthe666.iceandfire.client.model.ModelDreadLichSkull) modelObj;
		stack.pushPose();
		stack.translate(0.0F, yOffset, 0.0F);
		stack.translate(0.0F, -0.25F, 0.0F);
		stack.mulPose(Axis.YP.rotationDegrees(yRot - 180.0F));
		stack.mulPose(Axis.XP.rotationDegrees(age * spin));
		stack.translate(0.0F, pivotY, 0.0F);
		stack.scale(scale, scale, scale);
		model.renderToBuffer(stack, consumer, light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
		stack.popPose();
	}

	private static boolean isDreadLichSkull(Object model) {
		try {
			return model instanceof com.github.alexthe666.iceandfire.client.model.ModelDreadLichSkull;
		} catch (Throwable ignore) {
			return false;
		}
	}

	/** 取冰火的龙冰方块；取不到退回蓝冰。 */
	private static BlockState iceBlock() {
		try {
			return com.github.alexthe666.iceandfire.block.IafBlockRegistry.DRAGON_ICE.get().defaultBlockState();
		} catch (Throwable ignore) {
			return Blocks.BLUE_ICE.defaultBlockState();
		}
	}

	@Override
	public ResourceLocation getTextureLocation(DragonChargeEntity entity) {
		return FALLBACK;
	}

	/** 懒加载骷髅模型（构造它需要 Citadel 的模型注册，放到首次渲染时再建）。 */
	private static final class LightningModelHolder {
		private static com.github.alexthe666.iceandfire.client.model.ModelDreadLichSkull CACHE;
		private static boolean tried;

		static com.github.alexthe666.iceandfire.client.model.ModelDreadLichSkull get() {
			if (!tried) {
				tried = true;
				try {
					CACHE = new com.github.alexthe666.iceandfire.client.model.ModelDreadLichSkull();
				} catch (Throwable ignore) {
					CACHE = null;
				}
			}
			return CACHE;
		}
	}

}