package dev.xkmc.modulargolems.compat.materials.cataclysm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.modulargolems.compat.materials.cataclysm.CataCompatRegistry;
import dev.xkmc.modulargolems.compat.materials.cataclysm.modifiers.HarbingerForceFieldModifier;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemRenderer;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EnergySwirlLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * 凋灵力场激活时的红色凋灵护甲。
 * <p>
 * 对齐原 boss 的 {@code The_Harbinger_Shield_Layer}：二阶段（{@code isPowered()}）时
 * 用 {@code RenderType.energySwirl} 在原模型上叠一层，缩放 1.02。
 * 贴图用灾变自己的 {@code the_harbinger_shield_layer.png}（橙红星纹）。
 * <p>
 * 傀儡侧没有「二阶段」概念，改用 {@link HarbingerForceFieldModifier#active}：
 * 生命值低于一半，或穿先行者胸甲。
 * <p>
 * 鼻子（{@code head} 的 {@code nose} 子 part）在渲染期间临时隐藏：
 * 大量材质的贴图根本没画那块（等于隐藏），而力场是整模型叠加、不区分贴图，
 * 不隐藏就会露出一个红鼻子。
 */
@OnlyIn(Dist.CLIENT)
public class HarbingerForceFieldLayer<T extends AbstractGolemEntity<T, ?>, M extends EntityModel<T>> extends EnergySwirlLayer<T, M> {

	/**
	 * 原 boss {@code The_Harbinger_Shield_Layer} 用的那张橙红色星纹贴图。
	 * <p>
	 * 不用 vanilla 的 {@code wither_armor.png}：那是黑/白星纹，配同一个
	 * {@code 0.5, 0.5, 0.5} 颜色乘数出来是白色力场，和 boss 的红色对不上。
	 * 染色参数本身两边一致（都是 0.5f），差别只在贴图。
	 */
	private static final ResourceLocation SHIELD_LAYER = ResourceLocation.fromNamespaceAndPath(
			"cataclysm", "textures/entity/harbinger/the_harbinger_shield_layer.png");

	public static void registerLayer() {
		AbstractGolemRenderer.LIST.add(HarbingerForceFieldLayer::new);
	}

	private final M model;

	public HarbingerForceFieldLayer(RenderLayerParent<T, M> parent) {
		super(parent);
		this.model = parent.getModel();
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffer, int light, T e, float limbSwing,
					   float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
		// 这个技能由材质自带（CataConfigGen 里 addModifier），不是升级件，
		// 所以查 getModifiers() 而不是 getUpgrades()（后者只含玩家装的升级物品）。
		if (!e.getModifiers().containsKey(CataCompatRegistry.HARBINGER_FORCE_FIELD.get())) return;
		if (!HarbingerForceFieldModifier.active(e)) return;
		// 临时藏起鼻子，渲染完必须还原 —— ModelPart 是共享实例，漏还原会让本体也缺鼻子。
		ModelPart nose = noseOf(this.model);
		boolean wasVisible = nose != null && nose.visible;
		if (nose != null) nose.visible = false;
		try {
			super.render(pose, buffer, light, e, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);
		} finally {
			if (nose != null) nose.visible = wasVisible;
		}
	}

	/** 取 {@code head/nose}；模型不是金属傀儡时返回 {@code null}。 */
	private static ModelPart noseOf(EntityModel<?> model) {
		if (!(model instanceof MetalGolemModel metal)) return null;
		ModelPart head = metal.root().getChild("head");
		return head.hasChild("nose") ? head.getChild("nose") : null;
	}

	@Override
	protected float xOffset(float t) {
		return Mth.cos(t * 0.02F) * 3.0F;
	}

	@Override
	protected ResourceLocation getTextureLocation() {
		return SHIELD_LAYER;
	}

	@Override
	protected M model() {
		return this.model;
	}

}
