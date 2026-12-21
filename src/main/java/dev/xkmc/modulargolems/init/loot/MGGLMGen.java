package dev.xkmc.modulargolems.init.loot;

import dev.xkmc.modulargolems.compat.materials.common.CompatManager;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.registrate.GolemItems;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.advancements.critereon.EntityEquipmentPredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;

import java.util.concurrent.CompletableFuture;

public class MGGLMGen extends GlobalLootModifierProvider {

	public MGGLMGen(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, String modid) {
		super(output, registries, modid);
	}

	@Override
	protected void start() {
		drop(EntityType.IRON_GOLEM, ModularGolems.loc("iron"));
		drop(EntityType.WARDEN, ModularGolems.loc("sculk"));
		CompatManager.onGLMGen(this);
	}

	public void drop(String modid, EntityType<?> type, String material) {
		drop(modid, type, ResourceLocation.fromNamespaceAndPath(modid, material));
	}

	public void drop(String modid, EntityType<?> type, ResourceLocation material) {
		drop(type, material, new ModLoadedCondition(modid));
	}


	public void drop(EntityType<?> type, ResourceLocation material, ICondition... conditions) {
		add("slicing_axe_drop_" + material.getPath(), new DropPartModifier(
				BuiltInRegistries.ENTITY_TYPE.getKey(type), material,
				LootItemEntityPropertyCondition.hasProperties(
						LootContext.EntityTarget.THIS,
						EntityPredicate.Builder.entity().of(type)).build(),
				LootItemEntityPropertyCondition.hasProperties(
						LootContext.EntityTarget.DIRECT_ATTACKER,
						EntityPredicate.Builder.entity().of(GolemTypes.ENTITY_GOLEM.get()).equipment(
								EntityEquipmentPredicate.Builder.equipment().mainhand(
										ItemPredicate.Builder.item().of(GolemItems.SLICING_AXE.get())
								).build()
						).build()
				).build()
		), conditions);
	}
}
