package dev.xkmc.modulargolems.init.registrate;

import com.tterrag.registrate.util.entry.MenuEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import dev.xkmc.l2library.serial.recipe.AbstractShapedRecipe;
import dev.xkmc.l2library.serial.recipe.AbstractSmithingRecipe;
import dev.xkmc.modulargolems.content.menu.config.ParamConfigScreen;
import dev.xkmc.modulargolems.content.menu.config.ToggleGolemConfigMenu;
import dev.xkmc.modulargolems.content.menu.config.ToggleGolemConfigScreen;
import dev.xkmc.modulargolems.content.menu.equipment.EquipmentsMenu;
import dev.xkmc.modulargolems.content.menu.equipment.EquipmentsScreen;
import dev.xkmc.modulargolems.content.menu.filter.ItemConfigMenu;
import dev.xkmc.modulargolems.content.menu.filter.ItemConfigScreen;
import dev.xkmc.modulargolems.content.menu.path.PathConfigMenu;
import dev.xkmc.modulargolems.content.menu.path.PathConfigScreen;
import dev.xkmc.modulargolems.content.menu.table.SimpleAssembleMenu;
import dev.xkmc.modulargolems.content.menu.table.SimpleDisintegrateMenu;
import dev.xkmc.modulargolems.content.menu.table.SimpleUpgradeMenu;
import dev.xkmc.modulargolems.content.menu.table.GolemAssembleMenu;
import dev.xkmc.modulargolems.content.menu.table.GolemAssembleScreen;
import dev.xkmc.modulargolems.content.menu.table.GolemDisinegrateScreen;
import dev.xkmc.modulargolems.content.menu.table.GolemDisintegrateMenu;
import dev.xkmc.modulargolems.content.menu.table.GolemUpgradeMenu;
import dev.xkmc.modulargolems.content.menu.table.GolemUpgradeScreen;
import dev.xkmc.modulargolems.content.menu.target.TargetConfigMenu;
import dev.xkmc.modulargolems.content.menu.target.TargetConfigScreen;
import dev.xkmc.modulargolems.content.recipe.GolemAssembleRecipe;
import dev.xkmc.modulargolems.content.recipe.GolemPartSmeltingRecipe;
import dev.xkmc.modulargolems.content.recipe.GolemReplaceRecipe;
import dev.xkmc.modulargolems.content.recipe.GolemSmithAddSlotRecipe;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.loot.DropPartModifier;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.ForgeRegistries;

import static dev.xkmc.modulargolems.init.ModularGolems.REGISTRATE;

public class GolemMiscs {

	public static final RegistryEntry<SoundEvent> MAN = regSound("man");
	public static final RegistryEntry<SoundEvent> MANBA = regSound("manba");
	public static final RegistryEntry<SoundEvent> WHATCANISAY = regSound("whatcanisay");
	public static final RegistryEntry<SoundEvent> CRASH = regSound("crash");
	public static final RegistryEntry<SoundEvent> GOLEM_SUMMON = regSound("golem_summon");
	public static final RegistryEntry<SoundEvent> GOLEM_IDLE = regSound("golem_idle");

	private static RegistryEntry<SoundEvent> regSound(String id) {
		return REGISTRATE.simple(id, ForgeRegistries.SOUND_EVENTS.getRegistryKey(),
				() -> SoundEvent.createVariableRangeEvent(ModularGolems.loc(id)));
	}

	public static final RegistryEntry<AbstractShapedRecipe.Serializer<GolemAssembleRecipe>> ASSEMBLE =
			reg("golem_assemble", () -> new AbstractShapedRecipe.Serializer<>(GolemAssembleRecipe::new));
	public static final RegistryEntry<AbstractShapedRecipe.Serializer<GolemReplaceRecipe>> REPLACE =
			reg("golem_replace_part", () -> new AbstractShapedRecipe.Serializer<>(GolemReplaceRecipe::new));
	public static final RegistryEntry<RecipeSerializer<GolemPartSmeltingRecipe>> PART_SMELTING =
			reg("golem_part_smelting", GolemPartSmeltingRecipe.Serializer::new);
	public static final RegistryEntry<RecipeSerializer<GolemPartSmeltingRecipe.Blasting>> PART_BLASTING =
			reg("golem_part_blasting", GolemPartSmeltingRecipe.BlastingSerializer::new);
	public static final RegistryEntry<AbstractSmithingRecipe.Serializer<GolemSmithAddSlotRecipe>> SMITH_ADD_SLOT =
			reg("golem_add_slot", () -> new AbstractSmithingRecipe.Serializer<>(GolemSmithAddSlotRecipe::new));


	public static final MenuEntry<EquipmentsMenu> EQUIPMENTS =
			REGISTRATE.menu("equipments", EquipmentsMenu::fromNetwork, () -> EquipmentsScreen::new)
					.register();

	public static final MenuEntry<EquipmentsMenu> ITEM_EQUIPMENTS =
			REGISTRATE.menu("item_equipments", EquipmentsMenu::fromNetworkItem, () -> EquipmentsScreen::new)
					.register();

	public static final MenuEntry<ToggleGolemConfigMenu> CONFIG_TOGGLE =
			REGISTRATE.menu("config_toggle", ToggleGolemConfigMenu::fromNetwork, () -> ToggleGolemConfigScreen::new)
					.register();

	public static final MenuEntry<ToggleGolemConfigMenu> CONFIG_PARAM =
			REGISTRATE.menu("config_param", ToggleGolemConfigMenu::fromNetwork, () -> ParamConfigScreen::new)
					.register();

	public static final MenuEntry<ItemConfigMenu> CONFIG_PICKUP =
			REGISTRATE.menu("config_pickup", ItemConfigMenu::fromNetwork, () -> ItemConfigScreen::new)
					.register();

	public static final MenuEntry<TargetConfigMenu> CONFIG_TARGET =
			REGISTRATE.menu("config_target", TargetConfigMenu::fromNetwork, () -> TargetConfigScreen::new)
					.register();

	public static final MenuEntry<PathConfigMenu> CONFIG_PATH =
			REGISTRATE.menu("config_path", PathConfigMenu::fromNetwork, () -> PathConfigScreen::new)
					.register();

	// 装备界面右侧：傀儡自身配置的五个标签页
	public static final MenuEntry<ToggleGolemConfigMenu> GOLEM_CONFIG_TOGGLE =
			REGISTRATE.menu("golem_config_toggle", ToggleGolemConfigMenu::fromNetworkGolem, () -> ToggleGolemConfigScreen::new)
					.register();
	public static final MenuEntry<ToggleGolemConfigMenu> GOLEM_CONFIG_PARAM =
			REGISTRATE.menu("golem_config_param", ToggleGolemConfigMenu::fromNetworkGolem, () -> ParamConfigScreen::new)
					.register();
	public static final MenuEntry<ItemConfigMenu> GOLEM_CONFIG_PICKUP =
			REGISTRATE.menu("golem_config_pickup", ItemConfigMenu::fromNetworkGolem, () -> ItemConfigScreen::new)
					.register();
	public static final MenuEntry<TargetConfigMenu> GOLEM_CONFIG_TARGET =
			REGISTRATE.menu("golem_config_target", TargetConfigMenu::fromNetworkGolem, () -> TargetConfigScreen::new)
					.register();
	public static final MenuEntry<PathConfigMenu> GOLEM_CONFIG_PATH =
			REGISTRATE.menu("golem_config_path", PathConfigMenu::fromNetworkGolem, () -> PathConfigScreen::new)
					.register();

	public static final MenuEntry<GolemUpgradeMenu> UPGRADES =
			REGISTRATE.menu("upgrades", GolemUpgradeMenu::fromNetwork, () -> GolemUpgradeScreen::new)
					.register();

	public static final MenuEntry<GolemDisintegrateMenu> DISINTEGRATE =
			REGISTRATE.menu("disintegrate", GolemDisintegrateMenu::fromNetwork, () -> GolemDisinegrateScreen::new)
					.register();

	public static final MenuEntry<GolemAssembleMenu> ASSEMBLE_MENU =
			REGISTRATE.menu("assemble", GolemAssembleMenu::fromNetwork, () -> GolemAssembleScreen::new)
					.register();

	public static final MenuEntry<GolemUpgradeMenu> SIMPLE_UPGRADE =
			REGISTRATE.menu("simple_upgrade",
					(type, wid, inv, buf) -> new SimpleUpgradeMenu(type, wid, inv),
					() -> GolemUpgradeScreen::new)
					.register();

	public static final MenuEntry<GolemDisintegrateMenu> SIMPLE_DISINTEGRATE =
			REGISTRATE.menu("simple_disintegrate",
					(type, wid, inv, buf) -> new SimpleDisintegrateMenu(type, wid, inv),
					() -> GolemDisinegrateScreen::new)
					.register();

	public static final MenuEntry<GolemAssembleMenu> SIMPLE_ASSEMBLE =
			REGISTRATE.menu("simple_assemble",
					(type, wid, inv, buf) -> new SimpleAssembleMenu(type, wid, inv),
					() -> GolemAssembleScreen::new)
					.register();

	private static <A extends RecipeSerializer<?>> RegistryEntry<A> reg(String id, NonNullSupplier<A> sup) {
		return REGISTRATE.simple(id, ForgeRegistries.Keys.RECIPE_SERIALIZERS, sup);
	}

	static {
		ModularGolems.REGISTRATE.simple("slicing",
				ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,
				() -> DropPartModifier.CODEC
		);
	}

	public static void register() {
	}

}
