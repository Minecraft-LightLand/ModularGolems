package dev.xkmc.modulargolems.init;

import com.tterrag.registrate.providers.ProviderType;
import dev.xkmc.l2complements.init.L2Complements;
import dev.xkmc.l2complements.init.registrate.LCEnchantments;
import dev.xkmc.l2core.compat.patchouli.PatchouliHelper;
import dev.xkmc.l2core.init.L2TagGen;
import dev.xkmc.l2core.init.reg.registrate.L2Registrate;
import dev.xkmc.l2core.init.reg.simple.Reg;
import dev.xkmc.l2core.serial.config.ConfigTypeEntry;
import dev.xkmc.l2core.serial.config.PacketHandlerWithConfig;
import dev.xkmc.l2damagetracker.contents.attack.AttackEventHandler;
import dev.xkmc.l2menustacker.click.quickaccess.DefaultQuickAccessActions;
import dev.xkmc.l2serial.network.PacketHandler;
import dev.xkmc.modulargolems.compat.curio.CurioCompatRegistry;
import dev.xkmc.modulargolems.compat.curio.OpenItemCurioMenuToServer;
import dev.xkmc.modulargolems.compat.maid.SetMaidModelToServer;
import dev.xkmc.modulargolems.compat.materials.common.CompatManager;
import dev.xkmc.modulargolems.compat.misc.CEICompat;
import dev.xkmc.modulargolems.content.capability.*;
import dev.xkmc.modulargolems.content.client.overlay.GolemSkillCDRequest;
import dev.xkmc.modulargolems.content.client.overlay.GolemSkillCDToClient;
import dev.xkmc.modulargolems.content.item.wand.OmniWandKeyToServer;
import dev.xkmc.modulargolems.content.menu.table.SetGolemNameToServer;
import dev.xkmc.modulargolems.content.config.GolemMaterialConfig;
import dev.xkmc.modulargolems.content.config.GolemPartConfig;
import dev.xkmc.modulargolems.content.entity.common.GuardedEntity;
import dev.xkmc.modulargolems.content.entity.common.ReforgeUpdatePacket;
import dev.xkmc.modulargolems.content.entity.common.SetFormAppearanceToServer;
import dev.xkmc.modulargolems.content.network.DropPartDataToClient;
import dev.xkmc.modulargolems.content.entity.dog.DogSkillToServer;
import dev.xkmc.modulargolems.content.entity.humanoid.skin.SetPlayerSkinToServer;
import dev.xkmc.modulargolems.content.entity.humanoid.weapon.GolemWeaponRegistry;
import dev.xkmc.modulargolems.content.entity.mode.GolemModes;
import dev.xkmc.modulargolems.content.entity.targeting.TargetManager;
import dev.xkmc.modulargolems.content.menu.ghost.SetItemFilterToServer;
import dev.xkmc.modulargolems.content.menu.registry.GolemTabRegistry;
import dev.xkmc.modulargolems.content.menu.registry.OpenConfigMenuToServer;
import dev.xkmc.modulargolems.content.menu.equipment.OpenItemEquipmentMenuToServer;
import dev.xkmc.modulargolems.content.menu.registry.OpenEquipmentMenuToServer;
import dev.xkmc.modulargolems.content.menu.table.GolemUpgradeMenu;
import dev.xkmc.modulargolems.content.menu.table.OpenTableMenuToServer;
import dev.xkmc.modulargolems.content.menu.table.SimpleUpgradeMenu;
import dev.xkmc.modulargolems.content.menu.wheel.GolemSetModeToServer;
import dev.xkmc.modulargolems.compat.materials.create.automation.GolemPartAssemblyInjector;
import dev.xkmc.modulargolems.content.recipe.GolemPartRecipeInjector;
import dev.xkmc.modulargolems.editor.base.EditorText;
import dev.xkmc.modulargolems.editor.util.GolemEditorLang;
import dev.xkmc.modulargolems.events.GolemAttackListener;
import dev.xkmc.modulargolems.events.GolemDispenserBehaviors;
import dev.xkmc.modulargolems.events.GolemSlotClickListener;
import dev.xkmc.modulargolems.events.WeaponAttackListener;
import dev.xkmc.modulargolems.init.advancement.GolemTriggers;
import dev.xkmc.modulargolems.init.data.*;
import dev.xkmc.modulargolems.init.loot.MGGLMGen;
import dev.xkmc.modulargolems.init.registrate.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import plus.dragons.createenchantmentindustry.common.CEICommon;
import vazkii.patchouli.api.PatchouliAPI;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(ModularGolems.MODID)
@EventBusSubscriber(modid = ModularGolems.MODID, bus = EventBusSubscriber.Bus.MOD)
public class ModularGolems {

	public static final String MODID = "modulargolems";
	public static final Logger LOGGER = LogManager.getLogger();
	public static final Reg REG = new Reg(MODID);
	public static final L2Registrate REGISTRATE = new L2Registrate(MODID);
	public static final GolemSlotClickListener SLOT_CLICK = new GolemSlotClickListener();

	public static final PacketHandlerWithConfig HANDLER = new PacketHandlerWithConfig(
			MODID, 1,
			e -> e.create(ConfigSyncToClient.class, PacketHandler.NetDir.PLAY_TO_CLIENT),
			e -> e.create(ConfigUpdateToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(ConfigHeartBeatToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(SetItemFilterToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(OpenConfigMenuToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(OpenEquipmentMenuToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(OpenTableMenuToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(TrackerSyncToClient.class, PacketHandler.NetDir.PLAY_TO_CLIENT),
			e -> e.create(TrackerHeartBeatToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(TrackerDeleteToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(ReforgeUpdatePacket.class, PacketHandler.NetDir.PLAY_TO_CLIENT),
			e -> e.create(GuardedEntity.GuardedDataToClient.class, PacketHandler.NetDir.PLAY_TO_CLIENT),
			e -> e.create(DogSkillToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(GolemSetModeToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(SetMaidModelToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(SetFormAppearanceToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(SetPlayerSkinToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(GolemSkillCDRequest.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(GolemSkillCDToClient.class, PacketHandler.NetDir.PLAY_TO_CLIENT),
			e -> e.create(TrackerRecallToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(OmniWandKeyToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(SetGolemNameToServer.class, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(OpenItemEquipmentMenuToServer.class, OpenItemEquipmentMenuToServer.STREAM_CODEC, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(OpenItemCurioMenuToServer.class, OpenItemCurioMenuToServer.STREAM_CODEC, PacketHandler.NetDir.PLAY_TO_SERVER),
			e -> e.create(DropPartDataToClient.class, PacketHandler.NetDir.PLAY_TO_CLIENT)

	);

	public static final ConfigTypeEntry<GolemPartConfig> PARTS =
			new ConfigTypeEntry<>(HANDLER, "parts", GolemPartConfig.class);
	public static final ConfigTypeEntry<GolemMaterialConfig> MATERIALS =
			new ConfigTypeEntry<>(HANDLER, "materials", GolemMaterialConfig.class);

	public static IEventBus MOD_BUS;

	public ModularGolems(IEventBus modBus) {
		MOD_BUS = modBus;
		GolemParticles.register(modBus);
		GolemItems.register();
		GolemTypes.register();
		GolemMiscs.register();
		GolemMiscEntities.register();
		GolemModifiers.register();
		GolemTabRegistry.register();
		MGConfig.init();
		GolemTriggers.register();
		GolemModes.register();
		CurioCompatRegistry.register();
		AttackEventHandler.register(3500, new GolemAttackListener());
		AttackEventHandler.register(7900, new WeaponAttackListener());
		if (ModList.get().isLoaded(PatchouliAPI.MOD_ID)) {
			new PatchouliHelper(REGISTRATE, "golem_guide")
					.buildModel().buildShapelessRecipe(e -> e
									.requires(Items.BOOK).requires(GolemItems.GOLEM_TEMPLATE),
							() -> Items.BOOK)
					.buildBook("Modular Golem Guide",
							"Welcome to Tinker-like golem assembly and upgrade mod",
							1, GolemItems.ITEMS.key());
		}
		if (ModList.get().isLoaded(CEICommon.ID)) {
			CEICompat.register();
		}

		// 材质配置加载完成后按材质生成部件熔炼配方。必须挂在这里：
		// addAfterReloadListener 在 l2library 合并完所有材质配置之后执行，
		// 用 AddReloadListenerEvent 会读到上一次 reload 的旧配置。
		HANDLER.addAfterReloadListener(GolemPartRecipeInjector::inject);
		HANDLER.addAfterReloadListener(GolemPartAssemblyInjector::inject);

	}

	public static ResourceLocation loc(String id) {
		return ResourceLocation.fromNamespaceAndPath(MODID, id);
	}

	@SubscribeEvent
	public static void modifyAttributes(EntityAttributeModificationEvent event) {
	}

	@SubscribeEvent
	public static void setup(final FMLCommonSetupEvent event) {
		event.enqueueWork(() -> {
			GolemWeaponRegistry.init();
			GolemDispenserBehaviors.registerDispenseBehaviors();
			CompatManager.commonSetup();
			DefaultQuickAccessActions.quickAccess(GolemMiscs.DISINTEGRATE.get(),
					GolemItems.TABLE.asItem(),
					GolemUpgradeMenu::createFloating, MGLangData.TAB_UPGRADES.key());
			DefaultQuickAccessActions.quickAccess(GolemMiscs.SIMPLE_UPGRADE.get(),
					GolemItems.SIMPLE_TABLE.asItem(),
					(wid, inv, access) -> new SimpleUpgradeMenu(GolemMiscs.SIMPLE_UPGRADE.get(), wid, inv),
					MGLangData.TAB_UPGRADES.key());
		});
	}

	@SubscribeEvent
	public static void leaveLevel(ServerStoppedEvent event) {
		TargetManager.clear();
	}

	@SubscribeEvent
	public static void tickLevel(ServerTickEvent.Post event) {
		var server = event.getServer();
		if (server.overworld().getGameTime() % 100 == 0)
			TargetManager.prune();
	}

	@SubscribeEvent
	public static void attachCap(RegisterCapabilitiesEvent event) {
		event.registerEntity(Capabilities.ItemHandler.ENTITY, GolemTypes.ENTITY_GOLEM.get(), (e, c) -> e.getItemHandler());
		event.registerEntity(Capabilities.ItemHandler.ENTITY, GolemTypes.ENTITY_HUMANOID.get(), (e, c) -> e.getItemHandler());
		event.registerEntity(Capabilities.ItemHandler.ENTITY, GolemTypes.ENTITY_DOG.get(), (e, c) -> e.getItemHandler());
	}

	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void gatherData(GatherDataEvent event) {

		REGISTRATE.addDataGenerator(ProviderType.LANG, MGLangData::genLang);
		REGISTRATE.addDataGenerator(ProviderType.RECIPE, RecipeGen::genRecipe);
		REGISTRATE.addDataGenerator(ProviderType.BLOCK_TAGS, MGTagGen::onBlockTagGen);
		REGISTRATE.addDataGenerator(ProviderType.ITEM_TAGS, MGTagGen::onItemTagGen);
		REGISTRATE.addDataGenerator(ProviderType.ENTITY_TAGS, MGTagGen::onEntityTagGen);
		REGISTRATE.addDataGenerator(ProviderType.ADVANCEMENT, MGAdvGen::genAdvancements);
		REGISTRATE.addDataGenerator(ProviderType.DATA_MAP, MGDataMapGen::genDataMap);


		var gen = event.getGenerator();
		var pvd = event.getLookupProvider();
		new MGDamageTypes(REGISTRATE).generate();
		gen.addProvider(event.includeServer(), new MGConfigGen(gen, pvd));
		CompatManager.gatherData(event);
		gen.addProvider(event.includeServer(), new SlotGen(gen.getPackOutput(), event.getExistingFileHelper(), pvd));
		gen.addProvider(event.includeServer(), new MGGLMGen(gen.getPackOutput(), pvd, MODID));
		var init = REGISTRATE.getDataGenInitializer();
		if (ModList.get().isLoaded(L2Complements.MODID)) {
			REGISTRATE.addDataGenerator(L2TagGen.EFF_TAGS, MGTagGen::onEffTagGen);
			init.add(Registries.ENCHANTMENT, LCEnchantments.REG::build);// fill registry
		}
		init.addDependency(L2TagGen.ENCH_TAGS, ProviderType.DYNAMIC);
		init.addDependency(ProviderType.RECIPE, L2TagGen.ENCH_TAGS);
	}

}
