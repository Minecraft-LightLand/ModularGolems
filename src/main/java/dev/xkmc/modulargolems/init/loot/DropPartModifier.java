package dev.xkmc.modulargolems.init.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemPartType;
import dev.xkmc.modulargolems.content.item.golem.GolemPart;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

public class DropPartModifier extends LootModifier {

	public static final MapCodec<DropPartModifier> CODEC = RecordCodecBuilder.mapCodec(i ->
			LootModifier.codecStart(i)
					.and(ResourceLocation.CODEC.fieldOf("entity").forGetter(e -> e.entity))
					.and(ResourceLocation.CODEC.fieldOf("material").forGetter(e -> e.material))
					.apply(i, DropPartModifier::new));

	private final ResourceLocation entity;
	private final ResourceLocation material;

	protected DropPartModifier(LootItemCondition[] conditionsIn, ResourceLocation entity, ResourceLocation material) {
		super(conditionsIn);
		this.entity = entity;
		this.material = material;
	}

	protected DropPartModifier(ResourceLocation entity, ResourceLocation material, LootItemCondition... conditionsIn) {
		super(conditionsIn);
		this.entity = entity;
		this.material = material;
	}

	public ResourceLocation entity() {
		return entity;
	}

	public ResourceLocation material() {
		return material;
	}

	@Override
	protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext ctx) {
		if (!ctx.hasParam(LootContextParams.THIS_ENTITY)) return generatedLoot;
		var e = ctx.getParam(LootContextParams.THIS_ENTITY);
		if (!entity.equals(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()))) return generatedLoot;
		MetalGolemPartType type = MetalGolemPartType.values()[ctx.getRandom().nextInt(4)];
		generatedLoot.add(GolemPart.setMaterial(type.toItem().getDefaultInstance(), material));
		return generatedLoot;
	}

	@Override
	public MapCodec<? extends IGlobalLootModifier> codec() {
		return CODEC;
	}

}
