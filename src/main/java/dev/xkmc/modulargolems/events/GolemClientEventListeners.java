package dev.xkmc.modulargolems.events;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.xkmc.modulargolems.content.client.outline.BlockOutliner;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.humanoid.skin.ClientProfileManager;
import dev.xkmc.modulargolems.content.entity.humanoid.skin.SpecialRenderProfile;
import dev.xkmc.modulargolems.content.entity.humanoid.skin.mob.MobSkinDispatch;
import dev.xkmc.modulargolems.content.menu.table.TableTab;
import dev.xkmc.modulargolems.content.menu.wheel.GolemWheelHandler;
import dev.xkmc.modulargolems.content.menu.tabs.GolemTabBase;
import dev.xkmc.modulargolems.events.event.HumanoidSkinEvent;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.Set;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;


@EventBusSubscriber(value = Dist.CLIENT, modid = ModularGolems.MODID, bus = EventBusSubscriber.Bus.GAME)
public class GolemClientEventListeners {

	/**
	 * 三种模组的震屏都是「世界里的实体 + 客户端按距离叠加」。玩家骑乘傀儡时，
	 * 只在本玩家客户端把这些震屏实体丢掉，于是骑乘者不受震屏、其他玩家照常。
	 */
	/** 最多拉远到原版距离的多少倍，避免超大体型把镜头甩得太远。 */
	private static final double MAX_ZOOM_FACTOR = 2.5D;

	private static final Set<String> SHAKE_ENTITY_IDS = Set.of(
			"legendary_monsters:camera_shake",
			"cataclysm:screen_shake",
			"eeeabsmobs:camera_shake");

	@SubscribeEvent
	public static void onClientTick(ClientTickEvent.Post event) {
		var mc = Minecraft.getInstance();
		var player = mc.player;
		var level = mc.level;
		if (player == null || level == null) return;
		GolemWheelHandler.tickPending(player);
		if (!(player.getVehicle() instanceof AbstractGolemEntity<?, ?>)) return;
		for (var e : level.getEntitiesOfClass(Entity.class, player.getBoundingBox().inflate(24))) {
			var id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
			if (id != null && SHAKE_ENTITY_IDS.contains(id.toString())) e.discard();
		}
	}

	@SubscribeEvent
	public static void renderStageEvent(RenderLevelStageEvent event) {
		if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
			BlockOutliner.renderOutline(event.getPoseStack(), event.getCamera().getPosition());
		}
	}

	@SubscribeEvent
	public static void onHumanoidSkin(HumanoidSkinEvent event) {
		if (event.getStack().isComponentsPatchEmpty()) {
			if (event.getStack().is(Items.ZOMBIE_HEAD)) {
				event.setSkin(MobSkinDispatch.of(EntityType.ZOMBIE));
			}
			if (event.getStack().is(Items.SKELETON_SKULL)) {
				event.setSkin(MobSkinDispatch.of(EntityType.SKELETON));
			}
			if (event.getStack().is(Items.WITHER_SKELETON_SKULL)) {
				event.setSkin(MobSkinDispatch.of(EntityType.WITHER_SKELETON));
			}
			if (event.getStack().is(Items.PIGLIN_HEAD)) {
				event.setSkin(MobSkinDispatch.of(EntityType.PIGLIN));
			}
			return;
		}
		if (event.getStack().is(Items.PLAYER_HEAD)) {
			String name = event.getStack().getHoverName().getString();
			var rl = ResourceLocation.tryParse(name);
			if (rl != null)
				event.setSkin(new SpecialRenderProfile(true, rl));
		}
		if (event.getStack().is(Items.PIGLIN_HEAD)) {
			String name = event.getStack().getHoverName().getString();
			var rl = ResourceLocation.tryParse(name);
			if (rl != null)
				event.setSkin(new SpecialRenderProfile(false, rl));
		}
		if (event.getStack().is(MGTagGen.PLAYER_SKIN)) {
			event.setSkin(ClientProfileManager.get(event.getStack().getHoverName().getString()));
		}
	}

	@SubscribeEvent
	public static void onInitScreen(ScreenEvent.Init.Post event) {
		if (TableTab.lastOpened != null && TableTab.level != null) {
			long time = TableTab.level.getGameTime();
			if (TableTab.level == Minecraft.getInstance().level &&
					TableTab.time + 60 >= time &&
					TableTab.time <= time &&
					event.getScreen() instanceof AbstractContainerScreen<?> acs &&
					acs.getMenu().getType() == TableTab.lastOpened.menu) {
				TableTab.initScreen(TableTab.lastOpened, acs, event::addListener, TableTab.lastOpenedSimple);
			}
			TableTab.lastOpened = null;
		}
	}

	@SubscribeEvent
	public static void onLayerRender(RenderGuiLayerEvent.Pre event) {
		if (event.getName().equals(VanillaGuiLayers.HOTBAR)) {
			clearDepth(event.getGuiGraphics());
		}
	}

	private static void clearDepth(GuiGraphics g) {
		g.pose().popPose();
		g.pose().pushPose();
		g.pose().translate(0, 0, -1000);
		g.fill(LayerRenderType.GUI, 0, 0, g.guiWidth(), g.guiHeight(), -1);
		g.pose().translate(0, 0, 1000);
	}

	private static class LayerRenderType extends RenderType {
		public static final RenderType GUI = create(
				"reverse_gui",
				DefaultVertexFormat.POSITION_COLOR,
				VertexFormat.Mode.QUADS,
				786432,
				RenderType.CompositeState.builder()
						.setShaderState(RENDERTYPE_GUI_SHADER)
						.setWriteMaskState(RenderStateShard.DEPTH_WRITE)
						.setDepthTestState(GREATER_DEPTH_TEST)
						.createCompositeState(false));

		public LayerRenderType(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, Runnable setupState, Runnable clearState) {
			super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
		}
	}

	/**
	 * 骑乘体型很大的傀儡时，把第三人称的相机按坐骑体型拉远，否则镜头会被巨大的傀儡糊满屏幕。
	 * <p>
	 * 走 NeoForge 的 {@link CalculateDetachedCameraDistanceEvent}：{@code Camera.setup} 里
	 * {@code ClientHooks.getDetachedCameraDistance(...)} 会发这个事件，返回的距离再乘上实体体型系数
	 * 交给 {@code getMaxZoom}。直接改事件里的「缩放前距离」即可，不需要碰 {@code Camera} 的
	 * protected 方法（也不需要 mixin / AT），原版撞墙拉近的 getMaxZoom 仍然照常生效。
	 * <p>
	 * 原版第三人称距离是 4.0；这里乘上 min(体型, MAX_ZOOM_FACTOR)，与旧的「改 4.0 常量」等价。
	 * 第一人称不会走到这里（只有 detached 时才会调 getDetachedCameraDistance）。
	 */
	@SubscribeEvent
	public static void onCameraDistance(CalculateDetachedCameraDistanceEvent event) {
		if (!(event.getCamera().getEntity() instanceof Player player)) return;
		if (!(player.getVehicle() instanceof AbstractGolemEntity<?, ?> golem)) return;
		double scale = golem.getScale();
		if (scale <= 1.0D) return;
		event.setDistance((float) (event.getDistance() * Math.min(scale, MAX_ZOOM_FACTOR)));
	}

}
