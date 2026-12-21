package dev.xkmc.modulargolems.content.entity.common;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.xkmc.l2core.util.Proxy;
import dev.xkmc.l2serial.util.Wrappers;
import dev.xkmc.modulargolems.compat.curio.CurioCompatRegistry;
import dev.xkmc.modulargolems.content.client.override.ModelOverride;
import dev.xkmc.modulargolems.content.client.override.ModelOverrides;
import dev.xkmc.modulargolems.content.config.GolemMaterial;
import dev.xkmc.modulargolems.content.config.GolemMaterialConfig;
import dev.xkmc.modulargolems.content.core.IGolemPart;
import dev.xkmc.modulargolems.content.item.golem.GolemFacade;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

public abstract class AbstractGolemRenderer<
		T extends AbstractGolemEntity<T, P>,
		P extends IGolemPart<P>,
		M extends EntityModel<T> & IGolemModel<T, P, M>
		> extends MobRenderer<T, M> {

	public static final List<Function<AbstractGolemRenderer<?, ?, ?>, RenderLayer<? extends AbstractGolemEntity<?, ?>, ?>>> LIST = new ArrayList<>();

	private static final ResourceLocation GOLEM_LOCATION = ResourceLocation.withDefaultNamespace("textures/entity/iron_golem/iron_golem.png");

	private final Supplier<P[]> list;

	/**
	 * 构造时传入的基础阴影半径（体型 1 时的值）。
	 * <p>
	 * {@code shadowRadius} 是 {@code EntityRenderer} 的字段，只在构造器里赋值一次，
	 * 原版不会随实体碰撞箱变化 —— 碰撞箱涨到 4 倍，阴影还是原来那么大。
	 * <p>
	 * 缩放比例取<b>实际碰撞箱宽度</b>（也就是 F3+B 画的那个框），而不是体型属性：
	 * 阴影本来就该跟着脚下的占地范围走，体型数值只是决定碰撞箱的其中一个因素。
	 */
	private final float baseShadowRadius;

	public AbstractGolemRenderer(EntityRendererProvider.Context ctx, M model, float f, Supplier<P[]> list) {
		super(ctx, model, f);
		this.baseShadowRadius = f;
		this.list = list;
		addLayer(new GolemDefaultLayer<>(this));
		addLayer(new RiptideEffectLayer<>(this, ctx));
		LIST.forEach(e -> this.addLayer(Wrappers.cast(e.apply(this))));
	}

	@Override
	protected float getShadowRadius(T entity) {
		// 注意：1.21 的 LivingEntityRenderer#getShadowRadius 已经 return super.getShadowRadius(entity) * entity.getScale()。
		// 若再把 widthRatio(=getBbWidth/注册宽=getScale) 乘进 shadowRadius 字段，就会 getScale 乘两次 → 体型越大阴影越夸张。
		// 这里直接覆写 getShadowRadius 返回 base*widthRatio(=base*getScale)，绕过 super 的 ×getScale，阴影才正确跟随碰撞箱。
		return Math.min(baseShadowRadius * widthRatio(entity), 32.0F);
	}

	/**
	 * 当前碰撞箱宽度相对注册尺寸（体型 1）的倍数。
	 * <p>
	 * 阴影本来就该跟着脚下的占地范围走，所以取<b>实际碰撞箱</b>（F3+B 画的框）而不是体型属性：
	 * 体型只是决定碰撞箱的其中一个因素，任何其它影响碰撞箱的来源都会被自动带上。
	 */
	private static float widthRatio(AbstractGolemEntity<?, ?> entity) {
		float base = entity.getType().getDimensions().width();
		if (base <= 0) return 1.0F;
		return entity.getBbWidth() / base;
	}

	public ResourceLocation getTextureLocation(T entity) {
		return GOLEM_LOCATION;
	}

	protected boolean delegated(T entity) {
		return false;
	}

	@Override
	public void render(T entity, float f1, float f2, PoseStack stack, MultiBufferSource source, int i) {
		if (model instanceof IHeadedModel headed) headed.getHead().visible = true;
		super.render(entity, f1, f2, stack, source, i);
	}

	@Nullable
	@Override
	protected RenderType getRenderType(T entity, boolean b1, boolean b2, boolean b3) {
		if (delegated(entity))
			return super.getRenderType(entity, b1, b2, b3);
		return null;
	}

	@Override
	protected void setupRotations(T e, PoseStack pose, float bob, float bodyYaw, float partialTick, float scale) {
		if (!e.isAutoSpinAttack()) {
			super.setupRotations(e, pose, bob, bodyYaw, partialTick, scale);
			return;
		}
		pose.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
		pose.translate(0.0F, e.getBbHeight() * 0.5F, 0.0F);
		if (e instanceof DogGolemEntity) {
			pose.translate(0.0F, e.getBbHeight() * 0.7F, 0.0F);
			pose.mulPose(Axis.ZP.rotationDegrees((e.tickCount + partialTick) * 75.0F));
			pose.translate(0.0F, -e.getBbHeight() * 0.7F, 0.0F);
		} else {
			pose.mulPose(Axis.XP.rotationDegrees(-90.0F - e.getXRot()));
			pose.mulPose(Axis.YP.rotationDegrees((e.tickCount + partialTick) * -75.0F));
		}
	}

	protected void renderAllParts(PoseStack pose, MultiBufferSource buffer, int light, T entity, float pTick) {
		if (delegated(entity)) return;
		var player = Proxy.getClientPlayer();
		boolean visible = isBodyVisible(entity);
		boolean ghost = !visible && player != null && !entity.isInvisibleTo(player);
		boolean glowing = Minecraft.getInstance().shouldEntityAppearGlowing(entity);
		pose.pushPose();
		ResourceLocation facade = null;
		if (ModList.get().isLoaded("curios")) {
			var opt = CurioCompatRegistry.getItem(entity, "golem_skin");
			if (opt.isPresent() && opt.get().getItem() instanceof GolemFacade)
				facade = GolemFacade.getMaterial(opt.get());
		}
		var materials = entity.getMaterials();
		for (P part : list.get()) {
			ResourceLocation rl = facade;
			if (rl != null && !GolemMaterialConfig.mayApply(part.toItem(), rl)) rl = null;
			if (rl == null) {
				int index = part.ordinal();
				rl = materials.size() > index ? materials.get(index).id() : GolemMaterial.EMPTY;
			}

			ModelOverride override = ModelOverrides.getOverride(rl);
			override.renderAll(this, entity, part, pose, buffer, rl, light, pTick, visible, ghost, glowing);
		}
		pose.popPose();
	}

	public void renderPartModel(T entity, P part, PoseStack pose, VertexConsumer vc, int light, float pTick, boolean ghost) {
		int overlay = getOverlayCoords(entity, this.getWhiteOverlayProgress(entity, pTick));
		this.model.renderToBufferInternal(part, pose, vc, light, overlay, ghost ? 0x26FFFFFF : -1);
	}

}