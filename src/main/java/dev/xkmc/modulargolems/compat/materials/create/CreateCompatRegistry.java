package dev.xkmc.modulargolems.compat.materials.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import dev.xkmc.l2complements.init.L2Complements;
import dev.xkmc.l2complements.init.data.LCTagGen;
import dev.xkmc.l2core.init.reg.registrate.SimpleEntry;
import dev.xkmc.l2core.init.reg.simple.Val;
import dev.xkmc.modulargolems.compat.materials.create.arm.ArmAttachmentItem;
import dev.xkmc.modulargolems.compat.materials.create.automation.DummyFurnace;
import dev.xkmc.modulargolems.compat.materials.create.item.BrassCrossbowItem;
import dev.xkmc.modulargolems.compat.materials.create.modifier.*;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.item.upgrade.SimpleUpgradeItem;
import dev.xkmc.modulargolems.content.modifier.base.AttributeGolemModifier;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.Item;
import net.minecraft.tags.ItemTags;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.fml.ModList;

import static dev.xkmc.modulargolems.init.registrate.GolemItems.regModUpgrade;
import static dev.xkmc.modulargolems.init.registrate.GolemModifiers.reg;

public class CreateCompatRegistry {

	public static final Val<CoatingModifier> COATING;
	public static final Val<AttributeGolemModifier> PUSH;
	public static final Val<MechBodyModifier> BODY;
	public static final Val<MechMobileModifier> MOBILE;
	public static final Val<MechForceModifier> FORCE;
	public static final Val<ChocoModifier> CHOCO;
	public static final Val<BigRigChargeModifier> BIG_RIG_CHARGE;

	public static final SimpleEntry<MobEffect> EFF_MOBILE;
	public static final SimpleEntry<MobEffect> EFF_FORCE;

	public static final ItemEntry<SimpleUpgradeItem> UP_COATING, UP_PUSH;
	public static final ItemEntry<DummyFurnace> DUMMY;
	public static final ItemEntry<ArmAttachmentItem> ARM;
	public static final ItemEntry<BrassCrossbowItem> BRASS_CROSSBOW;

	static {
		COATING = reg("coating", CoatingModifier::new, "Reduce damage taken by %s");
		PUSH = reg("push", () -> new AttributeGolemModifier(1,
				new AttributeGolemModifier.AttrEntry(GolemTypes.STAT_ATKKB, () -> 2)
		));
		CHOCO = reg("choco_body", ChocoModifier::new, "Reforge: Consumes body material to repair itself at the cost of max health. Consumption be restored with ingot.");
		BODY = reg("mechanical_engine", MechBodyModifier::new, "Consumes fuels to power the golem up.");
		MOBILE = reg("mechanical_mobility", MechMobileModifier::new, "When burning fuels, increase speed by %s%%");
		FORCE = reg("mechanical_force", MechForceModifier::new, "When burning fuels, increase attack damage by %s%%");
		BIG_RIG_CHARGE = reg("big_rig_charge", () -> new BigRigChargeModifier(StatFilterType.HEAD, 1),
				"Big Rig Rider", "Charge toward a distant target, damaging all targets in the path. Damage taken is reduced by %s while charging. Damage scales with the golem's attack, size and speed. When burning fuels, skill cooldown is halved.");
		UP_COATING = regModUpgrade("coating", () -> COATING, CreateDispatch.MODID).lang("Zinc Upgrade").register();
		UP_PUSH = regModUpgrade("push", () -> PUSH, CreateDispatch.MODID).lang("Extendo Upgrade").register();

		EFF_MOBILE = genEffect("mechanical_mobility", () -> new MechMobileEffect(MobEffectCategory.BENEFICIAL, 0xffffffff),
				"Increase golem movement speed");
		EFF_FORCE = genEffect("mechanical_force", () -> new MechForceEffect(MobEffectCategory.BENEFICIAL, 0xffffffff),
				"Increase golem attack damage");

		DUMMY = ModularGolems.REGISTRATE.item("dummy_furnace", p -> new DummyFurnace())
				.model((ctx, pvd) -> pvd.withExistingParent("item/" + ctx.getName(), "block/air"))
				.removeTab(GolemItems.ITEMS.key())
				.register();

		ARM = ModularGolems.REGISTRATE.item("mechanical_arm", ArmAttachmentItem::new)
				.model((ctx, pvd) -> pvd.generated(ctx, loc("item/equipments/" + ctx.getName())))
				.lang("Mechanic Repair Arm").register();

		BRASS_CROSSBOW = ModularGolems.REGISTRATE.item("brass_mechanical_crossbow", p -> new BrassCrossbowItem(p, 20, 3))
				.model((ctx, pvd) -> pvd.getBuilder(ctx.getName()).parent(new ModelFile.UncheckedModelFile("builtin/entity")))
				.lang("Brass Mechanical Crossbow").register();
	}

	private static <T extends MobEffect> SimpleEntry<MobEffect> genEffect(String name, NonNullSupplier<T> sup, String desc) {
		return new SimpleEntry<>(ModularGolems.REGISTRATE.effect(name, sup, desc).lang(MobEffect::getDescriptionId).register());
	}

	public static void register() {
		// 黄铜机械弩进 enchantable/bow 必须用 optional：它只在 Create 存在时注册，
		// 硬引用会让缺少 Create 的环境整条 enchantable/bow 标签被丢弃，
		// 连带两把机械弓也失去附魔适用性（JEI 里弓类附魔全部消失）。
		MGTagGen.OPTIONAL_ITEM.add(e -> e.addTag(ItemTags.BOW_ENCHANTABLE)
				.addOptional(ModularGolems.loc("brass_mechanical_crossbow")));
		MGTagGen.OPTIONAL_ITEM.add(e -> e.addTag(MGTagGen.SPECIAL_CRAFT)
				.addOptional(AllItems.CARDBOARD.getId())
				.addOptional(AllItems.ANDESITE_ALLOY.getId())
				.addOptional(AllItems.BAR_OF_CHOCOLATE.getId())
				.addOptionalTag(ResourceLocation.fromNamespaceAndPath("c", "ingots/brass"))
				.addOptional(AllBlocks.RAILWAY_CASING.getId()));
		if (ModList.get().isLoaded(L2Complements.MODID)) {
			MGTagGen.OPTIONAL_EFF.add(e -> e.addTag(LCTagGen.SKILL_EFFECT)
					.addOptional(EFF_MOBILE.val().getId())
					.addOptional(EFF_FORCE.val().getId()));
		}
		MGTagGen.OPTIONAL_ITEM.add(e -> e.addTag(MGTagGen.RED_UPGRADES)
				.addOptional(UP_PUSH.getId()));
		MGTagGen.OPTIONAL_ITEM.add(e -> e.addTag(MGTagGen.GREEN_UPGRADES)
				.addOptional(UP_COATING.getId()));
	}

	public static ResourceLocation loc(String id) {
		return ResourceLocation.fromNamespaceAndPath("create", id);
	}

}
