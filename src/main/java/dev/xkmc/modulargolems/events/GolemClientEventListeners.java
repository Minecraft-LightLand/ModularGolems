package dev.xkmc.modulargolems.events;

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
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Set;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = ModularGolems.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class GolemClientEventListeners {

	/**
	 * 三种模组的震屏都是「世界里的实体 + 客户端按距离叠加」。玩家骑乘傀儡时，
	 * 只在本玩家客户端把这些震屏实体丢掉，于是骑乘者不受震屏、其他玩家照常。
	 */
	/** 原版第三人称的相机距离（{@code Camera.setup} 里的 {@code getMaxZoom(4.0D)}）。 */
	private static final double BASE_THIRD_PERSON_DISTANCE = 4.0D;
	/** 最多拉远到原版距离的多少倍，避免超大体型把镜头甩得太远。 */
	private static final double MAX_ZOOM_FACTOR = 2.5D;

	private static final Set<String> SHAKE_ENTITY_IDS = Set.of(
			"legendary_monsters:camera_shake",
			"cataclysm:screen_shake",
			"eeeabsmobs:camera_shake");

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END) return;
		var mc = Minecraft.getInstance();
		var player = mc.player;
		var level = mc.level;
		if (player == null || level == null) return;
		GolemWheelHandler.tickPending(player);
		if (!(player.getVehicle() instanceof AbstractGolemEntity<?, ?>)) return;
		for (var e : level.getEntitiesOfClass(Entity.class, player.getBoundingBox().inflate(24))) {
			var id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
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
		if (!event.getStack().hasTag()) {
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
			if (ResourceLocation.isValidResourceLocation(name))
				event.setSkin(new SpecialRenderProfile(true, new ResourceLocation(name)));
		}
		if (event.getStack().is(Items.PIGLIN_HEAD)) {
			String name = event.getStack().getHoverName().getString();
			if (ResourceLocation.isValidResourceLocation(name))
				event.setSkin(new SpecialRenderProfile(false, new ResourceLocation(name)));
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

	@SubscribeEvent(priority = EventPriority.LOW)
	public static void onBGRender(ScreenEvent.Render.Post event) {
		if (event.getScreen() instanceof AbstractContainerScreen<?> cont) {
			for (var e : cont.renderables) {
				if (e instanceof GolemTabBase<?, ?> base) {
					base.reposition(cont.getGuiLeft(), cont.getGuiTop());
				}
			}
		}
	}

	/**
	 * 骑乘体型很大的傀儡时，把第三人称的相机按坐骑体型拉远，否则镜头会被巨大的傀儡糊满屏幕。
	 * <p>
	 * 走 Forge 的 {@link ViewportEvent.ComputeCameraAngles}，在 {@code Camera.setup} 已经摆好
	 * 原版第三人称位置之后把相机沿视线再推远一段 —— 不再改 {@code setup} 里的 {@code 4.0D} 常量，
	 * 因此不需要 mixin，不会和其他模组的 mixin 冲突。
	 * <p>
	 * 用 {@code move} 而不是直接写位置：它会按相机自身的前/上/右基向量换算，
	 * 且推远后仍受原版 {@code getMaxZoom} 的结果约束（这里只额外推一小段），撞墙拉近等行为不变。
	 * 第一人称不走这条分支（{@code isDetached} 为 false 时直接返回）。
	 */
	@SubscribeEvent
	public static void onCameraSetup(ViewportEvent.ComputeCameraAngles event) {
		var mc = Minecraft.getInstance();
		var cam = event.getCamera();
		// 只有第三人称才会被 setup 判定为 detached。
		if (!cam.isDetached()) return;
		if (!(mc.getCameraEntity() instanceof Player player)) return;
		if (!(player.getVehicle() instanceof AbstractGolemEntity<?, ?> golem)) return;
		double scale = golem.getScale();
		if (scale <= 1.0D) return;
		// 原版第三人称距离是 4.0，这里额外补上「(倍率 - 1) × 4.0」，与旧的乘算结果等价。
		double extra = BASE_THIRD_PERSON_DISTANCE * (Math.min(scale, MAX_ZOOM_FACTOR) - 1.0D);
		cam.move(-extra, 0.0D, 0.0D);
	}

}
