package dev.xkmc.modulargolems.content.entity.humanoid.skin.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemEntity;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemModel;
import dev.xkmc.modulargolems.content.entity.humanoid.skin.PlayerSkinRenderer;
import dev.xkmc.modulargolems.content.entity.humanoid.skin.SpecialRenderSkin;
import dev.xkmc.modulargolems.init.ModularGolems;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.neoforged.fml.loading.FMLEnvironment;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public record MobSkinDispatch(
		PlayerSkinRenderer renderer, ResourceLocation texture,
		List<IMobCloth> extra
) implements SpecialRenderSkin {

	public static final Map<EntityType<?>, MobSkinDispatch> MAP = new LinkedHashMap<>();

	@SafeVarargs
	public synchronized static void register(
			EntityRendererProvider.Context ctx, EntityType<?> type, ModelPart part, ResourceLocation texture,
			Function<RenderLayerParent<HumanoidGolemEntity, HumanoidGolemModel>, RenderLayer<HumanoidGolemEntity, HumanoidGolemModel>>... layers) {
		register(ctx, type, part, texture,
				ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR), ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR), layers);
	}

	@SafeVarargs
	public synchronized static void register(
			EntityRendererProvider.Context ctx, EntityType<?> type, ModelPart part, ResourceLocation texture,
			ModelPart innerArmor, ModelPart outerArmor,
			Function<RenderLayerParent<HumanoidGolemEntity, HumanoidGolemModel>, RenderLayer<HumanoidGolemEntity, HumanoidGolemModel>>... layers) {
		validatePart(part);
		PlayerSkinRenderer ans = new PlayerSkinRenderer(ctx, part, false, innerArmor, outerArmor);
		var clothes = new ArrayList<IMobCloth>();
		for (var e : layers) {
			var layer = e.apply(ans);
			ans.addLayer(layer);
			if (layer instanceof IMobCloth cloth)
				clothes.add(cloth);
		}
		MAP.put(type, new MobSkinDispatch(ans, texture, clothes));
	}

	public static final ResourceLocation ZOMBIE = ResourceLocation.withDefaultNamespace("textures/entity/zombie/zombie.png");
	public static final ResourceLocation HUSK = ResourceLocation.withDefaultNamespace("textures/entity/zombie/husk.png");
	public static final ResourceLocation DROWNED = ResourceLocation.withDefaultNamespace("textures/entity/zombie/drowned.png");
	public static final ResourceLocation SKELETON = ResourceLocation.withDefaultNamespace("textures/entity/skeleton/skeleton.png");
	public static final ResourceLocation WITHER_SKELETON = ResourceLocation.withDefaultNamespace("textures/entity/skeleton/wither_skeleton.png");
	public static final ResourceLocation STRAY = ResourceLocation.withDefaultNamespace("textures/entity/skeleton/stray.png");
	public static final ResourceLocation BOGGED = ResourceLocation.withDefaultNamespace("textures/entity/skeleton/bogged.png");
	public static final ResourceLocation PIGLIN = ResourceLocation.withDefaultNamespace("textures/entity/piglin/piglin.png");
	public static final ResourceLocation PIGLIN_BRUTE = ResourceLocation.withDefaultNamespace("textures/entity/piglin/piglin_brute.png");
	public static final ResourceLocation ZOMBIFIED_PIGLIN = ResourceLocation.withDefaultNamespace("textures/entity/piglin/zombified_piglin.png");
	public static final ResourceLocation VILLAGER = ResourceLocation.withDefaultNamespace("textures/entity/villager/villager.png");
	public static final ResourceLocation WANDERING_TRADER = ResourceLocation.withDefaultNamespace("textures/entity/wandering_trader.png");
	public static final ResourceLocation ZOMBIE_VILLAGER = ResourceLocation.withDefaultNamespace("textures/entity/zombie_villager/zombie_villager.png");
	public static final ResourceLocation WITCH = ResourceLocation.withDefaultNamespace("textures/entity/witch.png");
	public static final ResourceLocation PILLAGER = ResourceLocation.withDefaultNamespace("textures/entity/illager/pillager.png");
	public static final ResourceLocation VINDICATOR = ResourceLocation.withDefaultNamespace("textures/entity/illager/vindicator.png");
	public static final ResourceLocation EVOKER = ResourceLocation.withDefaultNamespace("textures/entity/illager/evoker.png");
	public static final ResourceLocation ILLUSIONER = ResourceLocation.withDefaultNamespace("textures/entity/illager/illusioner.png");

	private static final ResourceLocation STRAY_CLOTH = ResourceLocation.withDefaultNamespace("textures/entity/skeleton/stray_overlay.png");
	private static final ResourceLocation BOGGED_CLOTH = ResourceLocation.withDefaultNamespace("textures/entity/skeleton/bogged_overlay.png");

	public static void setup(EntityRendererProvider.Context ctx) {
		register(ctx, EntityType.ZOMBIE, ctx.bakeLayer(ModelLayers.ZOMBIE), ZOMBIE);
		register(ctx, EntityType.HUSK, ctx.bakeLayer(ModelLayers.HUSK), HUSK);
		register(ctx, EntityType.DROWNED, ctx.bakeLayer(ModelLayers.DROWNED), DROWNED, r ->
				new DrownedOuterLayer(r, make(ctx, ModelLayers.DROWNED_OUTER_LAYER)));

		register(ctx, EntityType.SKELETON, ctx.bakeLayer(ModelLayers.SKELETON), SKELETON);
		register(ctx, EntityType.BOGGED, ctx.bakeLayer(ModelLayers.BOGGED), BOGGED);
		register(ctx, EntityType.WITHER_SKELETON, ctx.bakeLayer(ModelLayers.WITHER_SKELETON), WITHER_SKELETON);
		register(ctx, EntityType.STRAY, ctx.bakeLayer(ModelLayers.STRAY), STRAY, r ->
				new SkeletonClothingLayer(r, make(ctx, ModelLayers.STRAY_OUTER_LAYER), STRAY_CLOTH));
		register(ctx, EntityType.BOGGED, ctx.bakeLayer(ModelLayers.BOGGED), BOGGED, r ->
				new SkeletonClothingLayer(r, make(ctx, ModelLayers.BOGGED_OUTER_LAYER), BOGGED_CLOTH));
		register(ctx, EntityType.PIGLIN, ctx.bakeLayer(ModelLayers.PIGLIN), PIGLIN);
		register(ctx, EntityType.PIGLIN_BRUTE, ctx.bakeLayer(ModelLayers.PIGLIN_BRUTE), PIGLIN_BRUTE);
		register(ctx, EntityType.ZOMBIFIED_PIGLIN, ctx.bakeLayer(ModelLayers.ZOMBIFIED_PIGLIN), ZOMBIFIED_PIGLIN);

		// 村民系：原版骨架的双臂是合在一起的「抱臂」部件（arms），没有 left_arm / right_arm，
		// 既摆不了臂，也没有攻击动作。这里用村民自己的手臂方块（贴图 44,22 的 4x8x4 盒子）
		// 补出玩家骨架的 left_arm / right_arm，让它们像僵尸村民、掠夺者那样双臂展开、能挥臂。
		ModelPart villagerPart = ctx.bakeLayer(ModelLayers.VILLAGER);
		addSpreadArms(villagerPart, 64);
		registerVillagerSkin(ctx, EntityType.VILLAGER, villagerPart, VILLAGER);
		ModelPart traderPart = ctx.bakeLayer(ModelLayers.WANDERING_TRADER);
		addSpreadArms(traderPart, 64);
		registerVillagerSkin(ctx, EntityType.WANDERING_TRADER, traderPart, WANDERING_TRADER);
		ModelPart witchPart = ctx.bakeLayer(ModelLayers.WITCH);
		addSpreadArms(witchPart, 128);
		registerVillagerSkin(ctx, EntityType.WITCH, witchPart, WITCH);

		// 僵尸村民与灾厄村民本来就是双臂分开的骨架，但头都是 8x10x8 的高头，
		// 盔甲要用僵尸村民那套（头顶对齐 -10），否则玩家盔甲的头盔会穿模。
		registerVillagerSkin(ctx, EntityType.ZOMBIE_VILLAGER, ctx.bakeLayer(ModelLayers.ZOMBIE_VILLAGER), ZOMBIE_VILLAGER);
		registerVillagerSkin(ctx, EntityType.PILLAGER, ctx.bakeLayer(ModelLayers.PILLAGER), PILLAGER);
		registerVillagerSkin(ctx, EntityType.VINDICATOR, ctx.bakeLayer(ModelLayers.VINDICATOR), VINDICATOR);
		registerVillagerSkin(ctx, EntityType.EVOKER, ctx.bakeLayer(ModelLayers.EVOKER), EVOKER);
		registerVillagerSkin(ctx, EntityType.ILLUSIONER, ctx.bakeLayer(ModelLayers.ILLUSIONER), ILLUSIONER);

	}

	public static @Nullable MobSkinDispatch of(EntityType<?> type) {
		return MAP.get(type);
	}

	private static ModelPart validatePart(ModelPart part) {
		validateChild(part, "hat");
		validateChild(part, "ear");
		validateChild(part, "cloak");
		validateChild(part, "left_sleeve");
		validateChild(part, "right_sleeve");
		validateChild(part, "left_pants");
		validateChild(part, "right_pants");
		validateChild(part, "jacket");
		return part;
	}

	private static void validateChild(ModelPart part, String child) {
		if (part.hasChild(child)) return;
		childrenOf(part).put(child, new ModelPart(List.of(), Map.of()));
	}

	/** 8x10x8 高头模型（村民系 / 灾厄村民）的盔甲层：借用僵尸村民那套头盒对齐的盔甲模型。 */
	private static void registerVillagerSkin(EntityRendererProvider.Context ctx, EntityType<?> type, ModelPart part, ResourceLocation texture) {
		register(ctx, type, part, texture,
				ctx.bakeLayer(ModelLayers.ZOMBIE_VILLAGER_INNER_ARMOR),
				ctx.bakeLayer(ModelLayers.ZOMBIE_VILLAGER_OUTER_ARMOR));
	}

	/**
	 * 村民系（villager / wandering trader / witch）原版的双臂合在一个 arms 部件里，没有 left_arm / right_arm，
	 * 既没有走路的摆臂也没有攻击动作。这里用村民手臂自己的贴图拼出玩家骨架的左右臂：
	 * pivot 与玩家一致（∓5, 2, 0），高度 12，这样它们和僵尸村民、掠夺者一样双臂展开、能正常挥臂。
	 * <p>
	 * 不能直接照搬僵尸村民的 4x12x4：村民贴图在 44,22 只画了 8 像素高的上臂（34..37 整行透明），
	 * 用 12 高会让下半截透明，看起来像断臂。所以拆成 4x8x4 + 4x4x4 两段：
	 * 上段用 44,22 的原版上臂贴图，下段用原版抱臂时画在身前的那块手部贴图（40,38），
	 * 4x4x4 的展开面正好落在 40..55 x 38..45 的手部像素上，六个面均不透明，
	 * 视觉上就是袖子下面接了一只手，而不是把上臂纹理重复一遍。
	 */
	private static void addSpreadArms(ModelPart root, int textureHeight) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition def = mesh.getRoot();
		def.addOrReplaceChild("right_arm", CubeListBuilder.create()
				.texOffs(44, 22).addBox(-3, -2, -2, 4, 8, 4)
				.texOffs(40, 38).addBox(-3, 6, -2, 4, 4, 4),
				PartPose.offset(-5, 2, 0));
		def.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror()
				.texOffs(44, 22).addBox(-1, -2, -2, 4, 8, 4)
				.texOffs(40, 38).addBox(-1, 6, -2, 4, 4, 4),
				PartPose.offset(5, 2, 0));
		// UV 按贴图实际高度归一化：女巫贴图是 64x128，用 64 会把手臂贴到错误的行上。
		ModelPart arms = LayerDefinition.create(mesh, 64, textureHeight).bakeRoot();
		childrenOf(root).put("left_arm", arms.getChild("left_arm"));
		childrenOf(root).put("right_arm", arms.getChild("right_arm"));
	}

	/** ModelPart 的子部件默认是不可变表，补部件前要换成可写副本。 */
	private static Map<String, ModelPart> childrenOf(ModelPart part) {
		if (!(part.children instanceof Object2ObjectArrayMap)) {
			part.children = new Object2ObjectArrayMap<>(part.children);
		}
		return part.children;
	}

	private static HumanoidGolemModel make(EntityRendererProvider.Context ctx, ModelLayerLocation layer) {
		return new HumanoidGolemModel(validatePart(ctx.getModelSet().bakeLayer(layer)), false);
	}

	@Override
	public void render(HumanoidGolemEntity entity, float f1, float f2, PoseStack stack, MultiBufferSource source, int i) {
		try {
			renderer.render(entity, f1, f2, stack, source, i);
		} catch (Throwable e) {
			if (!FMLEnvironment.production) {
				ModularGolems.LOGGER.throwing(e);
			}
		}
	}

	private static final ItemTransform SKULL = new ItemTransform(
			new Vector3f(30, 45, 0),
			new Vector3f(0, 3, 0),
			new Vector3f(1, 1, 1)
	);

	public void renderSkullIcon(Level level, GuiGraphics g, float pt) {
		var pose = g.pose();
		pose.pushPose();
		int r = 20;
		pose.translate(8f, -48F, 16);
		pose.scale(-r, r, -r);
		SKULL.apply(false, pose);
		var head = renderer().getModel().getHead();
		head.resetPose();
		var vc = g.bufferSource().getBuffer(RenderType.entityCutoutNoCull(texture()));
		head.render(g.pose(), vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
		for (var e : extra) {
			e.renderHead(g.pose(), g.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
		}
		pose.popPose();
	}

}
