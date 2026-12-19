package dev.xkmc.modulargolems.init;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import dev.xkmc.modulargolems.compat.curio.CurioCompatRegistry;
import dev.xkmc.modulargolems.compat.maid.MaidSkinCompat;
import dev.xkmc.modulargolems.compat.materials.common.ClientCompatManager;
import dev.xkmc.modulargolems.content.client.armor.GolemEquipmentModels;
import dev.xkmc.modulargolems.content.client.overlay.GolemStatusOverlay;
import dev.xkmc.modulargolems.content.client.overlay.RideSkillHud;
import dev.xkmc.modulargolems.content.client.tracker.GolemInvTab;
import dev.xkmc.modulargolems.content.entity.humanoid.skin.PlayerSkinRenderer;
import dev.xkmc.modulargolems.content.item.golem.GolemBEWLR;
import dev.xkmc.modulargolems.content.item.upgrade.UpgradeItem;
import dev.xkmc.modulargolems.content.menu.registry.GolemTabRegistry;
import dev.xkmc.modulargolems.content.menu.table.ItemListClientTooltip;
import dev.xkmc.modulargolems.content.menu.table.ItemListTooltip;
import dev.xkmc.modulargolems.content.entity.humanoid.skin.mob.MobSkinDispatch;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.init.data.MGLangData;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import dev.xkmc.modulargolems.util.EsterEggUtil;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import dev.xkmc.modulargolems.content.client.particle.GolemAfterimageParticle;
import dev.xkmc.modulargolems.content.client.particle.GolemAfterimageOptions;
import net.minecraft.core.particles.ParticleType;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

@EventBusSubscriber(value = Dist.CLIENT, modid = ModularGolems.MODID, bus = EventBusSubscriber.Bus.MOD)
public class GolemClient {

	private static final boolean ENABLE_TLM = true;

	@SubscribeEvent
	public static void clientSetup(FMLClientSetupEvent event) {

		if (ENABLE_TLM && ModList.get().isLoaded(TouhouLittleMaid.MOD_ID)) {
			NeoForge.EVENT_BUS.register(MaidSkinCompat.class);
		}

		event.enqueueWork(() -> {
			ClampedItemPropertyFunction func = (stack, level, entity, layer) ->
					entity != null && entity.isBlocking() && entity.getUseItem() == stack ? 1.0F : 0.0F;
			ItemProperties.register(Items.SHIELD, ResourceLocation.withDefaultNamespace("blocking"), func);
			ClampedItemPropertyFunction arrow = (stack, level, entity, layer) ->
					stack.is(MGTagGen.BLUE_UPGRADES) ? 1 : stack.is(MGTagGen.POTION_UPGRADES) ? 0.5f : 0;
			for (var item : UpgradeItem.LIST)
				ItemProperties.register(item, ModularGolems.loc("blue_arrow"), arrow);
			ClientCompatManager.dispatchClientSetup();

			GolemTabRegistry.register();
			CurioCompatRegistry.clientRegister();
			EsterEggUtil.registerEsterEggTextures();
		});
	}

	@SubscribeEvent
	public static void registerOverlays(RegisterGuiLayersEvent event) {
		event.registerAbove(VanillaGuiLayers.CROSSHAIR, ModularGolems.loc("golem_stats"), new GolemStatusOverlay());
		event.registerAbove(VanillaGuiLayers.HOTBAR, ModularGolems.loc("golem_ride_skill"), new RideSkillHud());
	}

	@SubscribeEvent
	public static void registerArmorLayer(EntityRenderersEvent.RegisterLayerDefinitions event) {
		GolemEquipmentModels.registerArmorLayer(event);
		ClientCompatManager.dispatchEntityLayer(event);
	}

	@SubscribeEvent
	public static void onResourceReload(RegisterClientReloadListenersEvent event) {
		event.registerReloadListener(GolemBEWLR.INSTANCE.get());
	}

	@SubscribeEvent
	public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
		MobSkinDispatch.setup(event.getContext());
		PlayerSkinRenderer.SLIM = new PlayerSkinRenderer(event.getContext(), true);
		PlayerSkinRenderer.REGULAR = new PlayerSkinRenderer(event.getContext(), false);
		if (ENABLE_TLM && ModList.get().isLoaded(TouhouLittleMaid.MOD_ID)) {
			MaidSkinCompat.addLayers(event);
		}
	}

	@SubscribeEvent
	public static void registerClientTooltip(RegisterClientTooltipComponentFactoriesEvent event) {
		event.register(ItemListTooltip.class, ItemListClientTooltip::new);
	}

	@SubscribeEvent
	public static void registerParticles(RegisterParticleProvidersEvent event) {
		event.registerSpecial(GolemParticles.AFTERIMAGE.get(), new GolemAfterimageParticle.Factory());
		// 联动模组专属的粒子由各自 ClientModDispatch 注册（只有模组加载时才会走到）。
		ClientCompatManager.dispatchParticleProviders(event);
	}
}
