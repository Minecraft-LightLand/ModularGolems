package dev.xkmc.modulargolems.compat.materials.goety;

import com.Polarice3.Goety.common.effects.GoetyEffects;
import com.tterrag.registrate.util.entry.RegistryEntry;
import dev.xkmc.modulargolems.compat.materials.goety.modifier.*;
import dev.xkmc.modulargolems.compat.materials.goety.multi.*;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.item.upgrade.SimpleUpgradeItem;
import dev.xkmc.modulargolems.content.modifier.base.PotionAttackModifier;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import static dev.xkmc.modulargolems.init.registrate.GolemItems.regModUpgrade;
import static dev.xkmc.modulargolems.init.registrate.GolemModifiers.reg;

public class GoetyCompatRegistry {

	public static final RegistryEntry<PotionAttackModifier> BUSTED;
	public static final RegistryEntry<SoulCollectionModifier> SOUL;
	public static final RegistryEntry<HauntedModifier> HAUNTED;
	public static final RegistryEntry<SoulRepairModifier> SOUL_REPAIR;
	public static final RegistryEntry<FireBlastModifier> FIRE_BLAST;
	public static final RegistryEntry<FireTornadoModifier> FIRE_TORNADO;
	public static final RegistryEntry<HellCloudModifier> HELL_CLOUD;
	public static final RegistryEntry<HellBoltModifier> HELL_BOLT;
	public static final RegistryEntry<HellBlastModifier> HELL_BLAST;
	public static final RegistryEntry<ApostleModifier> APOSTLE;


	public static final RegistryEntry<SimpleUpgradeItem> UPGRADE_SOUL,
			UPGRADE_BLAST, UPGRADE_TORNADO, UPGRADE_CLOUD,
			UPGRADE_BOLT, UPGRADE_BALL, UPGRADE_APOSTLE;

	public static final TagKey<Item> REV_RING = ItemTags.create(ModularGolems.loc("revelation_ring"));
	public static final TagKey<Item> REV_DOOM = ItemTags.create(ModularGolems.loc("revelation_doom"));
	public static final TagKey<Item> REV_INGOT = ItemTags.create(ModularGolems.loc("revelation_ingot"));
	public static final TagKey<Item> REV_TEMPLATE = ItemTags.create(ModularGolems.loc("revelation_template"));
	public static final TagKey<Item> REV_BOW = ItemTags.create(ModularGolems.loc("revelation_bow"));
	public static final TagKey<Item> REV_ARMOR = ItemTags.create(ModularGolems.loc("apocalyptium_armor"));

	static {
		BUSTED = reg("fallen_attack", () -> new PotionAttackModifier(StatFilterType.ATTACK, 2,
				i -> new MobEffectInstance(GoetyEffects.BUSTED.get(), 100 * i, 0)), null);
		HAUNTED = reg("haunted", () -> new HauntedModifier(StatFilterType.ATTACK, 4),
				"Might summon haunted armor servant when killing enemies. " +
						"Higher chance to summon when killed target is armored");
		SOUL = reg("soul_collection", () -> new SoulCollectionModifier(StatFilterType.ATTACK, 4), "Collect soul from entities killed and give it to owner");
		SOUL_REPAIR = reg("soul_repair", () -> new SoulRepairModifier(StatFilterType.MASS, 10),
				"Repair golem equipments with player's soul energy. " +
						"Also heal golem with soul energy when health is low");
		FIRE_BLAST = reg("fire_blast", () -> new FireBlastModifier(StatFilterType.MASS, 3),
				"Summon Fire Blast Trap in the front");
		FIRE_TORNADO = reg("fire_tornado", () -> new FireTornadoModifier(StatFilterType.MASS, 5),
				"Summon Fire Tornado Trap toward target position");
		HELL_CLOUD = reg("hell_cloud", () -> new HellCloudModifier(StatFilterType.MASS, 5),
				"Summon Hell cloud on target position");
		HELL_BOLT = reg("hell_bolt", () -> new HellBoltModifier(StatFilterType.MASS, 3),
				"Shoot Hell bolt toward targets");
		HELL_BLAST = reg("hell_blast", () -> new HellBlastModifier(StatFilterType.MASS, 3),
				"Shoot Hell blast toward targets");
		APOSTLE = reg("apostle", () -> new ApostleModifier(StatFilterType.HEAD, 1), "Apostle Upgrades will not consume slot");

		UPGRADE_SOUL = regModUpgrade("soul_collection", () -> SOUL, GoetyDispatch.MODID)
				.lang("Soul Collection Upgrade").register();
		UPGRADE_BLAST = regModUpgrade("fire_blast", () -> FIRE_BLAST, GoetyDispatch.MODID)
				.lang("Apostle Upgrade: Fire Blast").register();
		UPGRADE_TORNADO = regModUpgrade("fire_tornado", () -> FIRE_TORNADO, GoetyDispatch.MODID)
				.lang("Apostle Upgrade: Fire Tornado").register();
		UPGRADE_CLOUD = regModUpgrade("hell_cloud", () -> HELL_CLOUD, GoetyDispatch.MODID)
				.lang("Apostle Upgrade: Hell Cloud").register();
		UPGRADE_BOLT = regModUpgrade("hell_bolt", () -> HELL_BOLT, GoetyDispatch.MODID)
				.lang("Apostle Upgrade: Hell Bolt").register();
		UPGRADE_BALL = regModUpgrade("hell_blast", () -> HELL_BLAST, GoetyDispatch.MODID)
				.lang("Apostle Upgrade: Hell Blast").register();
		UPGRADE_APOSTLE = regModUpgrade("apostle", () -> APOSTLE, GoetyDispatch.MODID)
				.lang("Apostle Ascension Upgrade").register();

	}

	public static void register() {
		MGTagGen.OPTIONAL_ITEM.add(pvd -> {
			pvd.addTag(MGTagGen.BLUE_UPGRADES).addOptional(UPGRADE_SOUL.getId());
			pvd.addTag(REV_RING).addOptional(new ResourceLocation("goety_revelation", "ascension_halo"));
			pvd.addTag(REV_DOOM).addOptional(new ResourceLocation("goety_revelation", "doom_medal"));
			pvd.addTag(REV_INGOT).addOptional(new ResourceLocation("goety_revelation", "apocalyptium_ingot"));
			pvd.addTag(REV_TEMPLATE).addOptional(new ResourceLocation("goety_revelation", "apocalyptium_upgrade_smithing_template"));
			pvd.addTag(REV_BOW).add(Items.BOW).addOptional(new ResourceLocation("goety_revelation", "bow_of_revelation"));
			pvd.addTag(REV_ARMOR);
		});

	}

}
