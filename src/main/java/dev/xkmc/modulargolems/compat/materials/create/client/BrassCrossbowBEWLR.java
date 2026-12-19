package dev.xkmc.modulargolems.compat.materials.create.client;

import com.google.common.base.Suppliers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xkmc.modulargolems.compat.materials.create.item.BrassCrossbowItem;
import dev.xkmc.modulargolems.content.client.armor.GolemModelPath;
import dev.xkmc.modulargolems.content.client.armor.GolemModelPaths;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemModel;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import java.util.List;
import java.util.function.Supplier;

/**
 * 黄铜机械弩没有物品贴图，物品栏里直接用 3D 模型显示（item model 父级 builtin/entity）。
 */
public class BrassCrossbowBEWLR extends BlockEntityWithoutLevelRenderer {

	public static final Supplier<BlockEntityWithoutLevelRenderer> INSTANCE = Suppliers.memoize(() ->
			new BrassCrossbowBEWLR(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()));

	public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
		@Override
		public BlockEntityWithoutLevelRenderer getCustomRenderer() {
			return INSTANCE.get();
		}
	};

	private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(ModularGolems.MODID, "textures/equipments/brass_mechanical_crossbow.png");

	private final EntityModelSet set;

	public BrassCrossbowBEWLR(BlockEntityRenderDispatcher dispatcher, EntityModelSet set) {
		super(dispatcher, set);
		this.set = set;
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext type, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
		if (!(stack.getItem() instanceof BrassCrossbowItem)) return;
		GolemModelPath path = GolemModelPath.get(GolemModelPaths.BRASS_CROSSBOW_MAINHAND);
		if (path == null) return;
		MetalGolemModel model = new MetalGolemModel(set.bakeLayer(path.models()));
		var vc = ItemRenderer.getFoilBufferDirect(buffer, RenderType.armorCutoutNoCull(TEX), false, stack.hasFoil());
		pose.pushPose();
		transform(pose, type);
		for (List<String> ls : path.paths()) {
			ModelPart part = model.root();
			pose.pushPose();
			for (String s : ls) {
				part.translateAndRotate(pose);
				part = part.getChild(s);
			}
			part.render(pose, vc, light, overlay, -1);
			pose.popPose();
		}
		pose.popPose();
	}

	/** 与 {@code MetalGolemRenderer.transform}（part == null）一致。 */
	private static void transform(PoseStack stack, ItemDisplayContext transform) {
		switch (transform) {
			case GUI, FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND -> {
			}
			case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> {
				stack.translate(0.25, 0.4, 0.5);
				stack.scale(0.625f, 0.625f, 0.625f);
			}
			case GROUND -> {
				stack.translate(0.25, 0.25, 0.5);
				stack.scale(0.625f, 0.625f, 0.625f);
			}
			case NONE, HEAD, FIXED -> {
				stack.translate(0.5, 0.5, 0.5);
				stack.scale(0.45f, -0.45f, 0.45f);
				stack.translate(0, -0.15, 0);
				stack.translate(0.6962f, -1.2112f, 0.0571f);
				return;
			}
			default -> stack.translate(0, 0, 0.5);
		}
		stack.mulPose(Axis.ZP.rotationDegrees(45));
		stack.mulPose(Axis.YP.rotationDegrees(-180));
		stack.mulPose(Axis.XP.rotationDegrees(25));
		stack.scale(0.9f, 0.9f, 0.9f);
		// 只渲染 right_arm 下的 Mechanical_bow 子树；其包围盒中心在模型坐标 (-0.696, 1.211, -0.057) 格，
		// 平移到原点，否则物品栏里会明显左偏。
		stack.translate(-0.1f, -1.25f, 0f);
	}

}
