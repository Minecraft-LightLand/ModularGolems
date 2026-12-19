package dev.xkmc.modulargolems.init.data;

import com.github.L_Ender.cataclysm.Cataclysm;
import com.github.L_Ender.cataclysm.init.ModItems;
import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.tterrag.registrate.providers.RegistrateItemTagsProvider;
import com.tterrag.registrate.providers.RegistrateTagsProvider;
import dev.xkmc.l2itemselector.init.data.L2ISTagGen;
import dev.xkmc.l2weaponry.init.L2Weaponry;
import dev.xkmc.l2weaponry.init.materials.LWToolMats;
import dev.xkmc.l2weaponry.init.materials.LWToolTypes;
import dev.xkmc.l2weaponry.init.registrate.LWItems;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.Tags;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class MGTagGen {

	public static final TagKey<Item> SCULK_MATS = createItemTag("sculk_materials");
	public static final TagKey<Item> GOLEM_PARTS = createItemTag("parts"); // golem parts
	public static final TagKey<Item> GENERIC_PARTS = createItemTag("generic_parts"); // golem parts supporting default materials
	public static final TagKey<Item> ANVIL_CRAFT = createItemTag("anvil_craft"); // golem parts supporting anvil material application
	public static final TagKey<Item> GOLEM_HOLDERS = createItemTag("holders");
	public static final TagKey<Item> GOLEM_UPGRADES = createItemTag("upgrades");
	public static final TagKey<Item> RED_UPGRADES = createItemTag("red_upgrades");
	public static final TagKey<Item> YELLOW_UPGRADES = createItemTag("yellow_upgrades");
	public static final TagKey<Item> BLUE_UPGRADES = createItemTag("blue_upgrades");
	public static final TagKey<Item> GREEN_UPGRADES = createItemTag("green_upgrades");
	public static final TagKey<Item> POTION_UPGRADES = createItemTag("potion_upgrades");
	public static final TagKey<Item> CONFIG_CARD = createItemTag("config_card");
	public static final TagKey<Item> SPECIAL_CRAFT = createItemTag("special_crafting_material");
	public static final TagKey<Item> GOLEM_INTERACT = createItemTag("golem_interact");
	public static final TagKey<Item> GOLEM_OMNI_WAND = createItemTag("golem_omni_wand");
	public static final TagKey<Item> TOUGH_ITEM = createItemTag("tough_item");
	public static final TagKey<Item> MODIFYING_ITEM = createItemTag("modifying_item");
	public static final TagKey<Item> CURIO_SKIN = ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "golem_skin"));
	public static final TagKey<Item> CURIO_PATH = ItemTags.create(ResourceLocation.fromNamespaceAndPath("curios", "golem_route"));
	public static final TagKey<Item> PLAYER_SKIN = createItemTag("player_skin");
	public static final TagKey<Item> LARGE_GOLEM_WEAPONS = createItemTag("large_golem_weapons");
	public static final TagKey<Item> SHIELD_BREAKER_WEAPONS = createItemTag("shield_breaker_weapons");
	public static final TagKey<Item> GOLEM_DAMAGEABLE = createItemTag("golem_damageable");
	public static final TagKey<Item> SKIP_INVENTORY_TICK = createItemTag("skip_inventory_tick");
	public static final TagKey<Item> C_WOLF_ARMORS = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "wolf_armor"));
	public static final TagKey<Item> SKIP_USE_TICK = createItemTag("skip_use_tick");
	public static final TagKey<EntityType<?>> GOLEM = createEntityTag("golems");
	public static final TagKey<EntityType<?>> GOLEM_FRIENDLY = createEntityTag("friendly");
	public static final TagKey<Block> POTENTIAL_DST = createBlockTag("potential_destination");
	public static final TagKey<Item> EXPANSION = createItemTag("expansion_template");
	public static final TagKey<EntityType<?>> SHIELD_BREAKER = createEntityTag("shield_breaker");


	public static final List<Consumer<RegistrateItemTagsProvider>> OPTIONAL_ITEM = new ArrayList<>();
	public static final List<Consumer<RegistrateTagsProvider<Block>>> OPTIONAL_BLOCK = new ArrayList<>();
	public static final List<Consumer<RegistrateTagsProvider<MobEffect>>> OPTIONAL_EFF = new ArrayList<>();

	public static void onBlockTagGen(RegistrateTagsProvider.IntrinsicImpl<Block> pvd) {
		pvd.addTag(POTENTIAL_DST)
				.addTag(BlockTags.SHULKER_BOXES)
				.addTag(Tags.Blocks.CHESTS)
				.addTag(Tags.Blocks.BARRELS);
		OPTIONAL_BLOCK.forEach(e -> e.accept(pvd));
	}

	public static void onEffTagGen(RegistrateTagsProvider.IntrinsicImpl<MobEffect> pvd) {
		OPTIONAL_EFF.forEach(e -> e.accept(pvd));
	}

	public static void onItemTagGen(RegistrateItemTagsProvider pvd) {
		pvd.addTag(L2ISTagGen.SELECTABLE).addTag(GOLEM_OMNI_WAND);
		pvd.addTag(MGTagGen.GOLEM_INTERACT).addTag(GOLEM_OMNI_WAND);
		pvd.addTag(MODIFYING_ITEM).add(Items.LEAD, Items.NAME_TAG)
				.addOptional(ResourceLocation.fromNamespaceAndPath("nestle", "nestle_lead"));
		pvd.addTag(C_WOLF_ARMORS).add(Items.WOLF_ARMOR);
		pvd.addTag(SCULK_MATS).add(Items.ECHO_SHARD);
		pvd.addTag(SPECIAL_CRAFT);
		pvd.addTag(GOLEM_DAMAGEABLE);
		pvd.addTag(SKIP_INVENTORY_TICK);
		pvd.addTag(SKIP_USE_TICK);
		pvd.addTag(GOLEM_PARTS).addTag(GENERIC_PARTS);
		pvd.addTag(ANVIL_CRAFT).addTag(GENERIC_PARTS);
		pvd.addTag(GOLEM_INTERACT).addTag(CONFIG_CARD).addTag(GOLEM_HOLDERS);
		OPTIONAL_ITEM.forEach(e -> e.accept(pvd));
		pvd.addTag(RED_UPGRADES).add(
				GolemItems.QUARTZ.get(),
				GolemItems.EMERALD.get()
		);
		pvd.addTag(YELLOW_UPGRADES).add(
				GolemItems.SPEED.get(),
				GolemItems.TALENTED.get(),
				GolemItems.CAULDRON.get()
		);
		pvd.addTag(GREEN_UPGRADES).add(
				GolemItems.DIAMOND.get(),
				GolemItems.NETHERITE.get(),
				GolemItems.GOLD.get(),
				GolemItems.ENCHANTED_GOLD.get(),
				GolemItems.SPONGE.get()
		);
		pvd.addTag(BLUE_UPGRADES).add(
				GolemItems.BELL.get(),
				GolemItems.ENDER_SIGHT.get(),
				GolemItems.FLOAT.get(),
				GolemItems.PICKUP.get(),
				GolemItems.PICKUP_MENDING.get(),
				GolemItems.PICKUP_NO_DESTROY.get(),
				GolemItems.RECYCLE.get(),
				GolemItems.SWIM.get(),
				GolemItems.FIRE_IMMUNE.get(),
				GolemItems.THUNDER_IMMUNE.get(),
				GolemItems.PLAYER_IMMUNE.get(),
				GolemItems.MOUNT_UPGRADE.get(),
				GolemItems.SIZE_UPGRADE.get(),
				GolemItems.EMERGENCY_ESCAPE.get(),
				GolemItems.GUARDIAN_RESCUE.get()
		);
		pvd.addTag(POTION_UPGRADES).add(
				GolemItems.WEAK.get(),
				GolemItems.SLOW.get(),
				GolemItems.WITHER.get()
		);
		pvd.addTag(PLAYER_SKIN).add(Items.ZOMBIE_HEAD, Items.SKELETON_SKULL, Items.WITHER_SKELETON_SKULL);
		var skin = pvd.addTag(CURIO_SKIN);
		skin.addTag(PLAYER_SKIN).add(Items.PLAYER_HEAD, Items.PIGLIN_HEAD);

		if (ModList.get().isLoaded(TouhouLittleMaid.MOD_ID)) {
			skin.addOptional(ResourceLocation.fromNamespaceAndPath(TouhouLittleMaid.MOD_ID, "garage_kit"));
		}
		if (ModList.get().isLoaded(Cataclysm.MODID)) {
			pvd.addTag(LARGE_GOLEM_WEAPONS)
					.addOptional(ModItems.THE_ANNIHILATOR.getId())
					.addOptional(ModItems.THE_IMMOLATOR.getId())
					.addOptional(ModItems.THE_INCINERATOR.getId())
					.addOptional(ModItems.GAUNTLET_OF_GUARD.getId())
					.addOptional(ModItems.GAUNTLET_OF_BULWARK.getId())

					.addOptional(ModItems.GAUNTLET_OF_MAELSTROM.getId())
					.addOptional(ModItems.SOUL_RENDER.getId())
					.addOptional(ModItems.MEAT_SHREDDER.getId())
					.addOptional(ModItems.INFERNAL_FORGE.getId())
					.addOptional(ModItems.VOID_FORGE.getId())
					.addOptional(ModItems.WITHER_ASSULT_SHOULDER_WEAPON.getId())
					.addOptional(ModItems.VOID_ASSULT_SHOULDER_WEAPON.getId())
					.addOptional(ModItems.ASTRAPE.getId())
					.addOptional(ModItems.CERAUNUS.getId())
					.addOptional(ModItems.ANCIENT_SPEAR.getId())
					.addOptional(ModItems.BRONTES.getId());
		}
		if (ModList.get().isLoaded(L2Weaponry.MODID)) {
			var tag = pvd.addTag(LARGE_GOLEM_WEAPONS);
			for (var e : LWToolTypes.values()) {
				if (e == LWToolTypes.PLATE_SHIELD || e == LWToolTypes.ROUND_SHIELD || e == LWToolTypes.NUNCHAKU)
					continue;
				tag.addOptional(LWToolMats.ETERNIUM.getTool(e).builtInRegistryHolder().key().location());
			}
			tag.addOptional(LWItems.CHEATER_CLAW.getId()).addOptional(LWItems.CHEATER_MACHETE.getId());
		}
	}

	public static void onEntityTagGen(RegistrateTagsProvider.IntrinsicImpl<EntityType<?>> pvd) {
		pvd.addTag(GOLEM_FRIENDLY).add(EntityType.PLAYER, EntityType.SNOW_GOLEM);
		pvd.addTag(GOLEM).add(GolemTypes.ENTITY_GOLEM.get(),
				GolemTypes.ENTITY_HUMANOID.get(), GolemTypes.ENTITY_DOG.get());
		pvd.addTag(EntityTypeTags.FALL_DAMAGE_IMMUNE).addTag(GOLEM);
		pvd.addTag(SHIELD_BREAKER).addTag(Tags.EntityTypes.BOSSES);

		pvd.addTag(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "cant_root")))
				.add(GolemTypes.ENTITY_GOLEM.get(), GolemTypes.ENTITY_HUMANOID.get(), GolemTypes.ENTITY_DOG.get());

		pvd.addTag(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("carryon", "entity_blacklist")))
				.add(GolemTypes.ENTITY_GOLEM.get(), GolemTypes.ENTITY_HUMANOID.get(), GolemTypes.ENTITY_DOG.get());
	}

	private static TagKey<Item> createItemTag(String id) {
		return ItemTags.create(ModularGolems.loc(id));
	}

	private static TagKey<EntityType<?>> createEntityTag(String id) {
		return TagKey.create(Registries.ENTITY_TYPE, ModularGolems.loc(id));
	}

	private static TagKey<Block> createBlockTag(String id) {
		return TagKey.create(Registries.BLOCK, ModularGolems.loc(id));
	}

}
