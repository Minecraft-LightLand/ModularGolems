package dev.xkmc.modulargolems.content.item.equipments;

import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.function.Consumer;

public class MetalGolemArmorItem extends GolemEquipmentItem implements GolemModelItem {

	private final ResourceLocation model;

	public MetalGolemArmorItem(Properties properties, ArmorItem.Type type, int defense, float toughness, float knockbackResistance, ResourceLocation model) {
		this(properties, type, defense, toughness, model, e -> addKnockback(e, type, knockbackResistance));
	}

	public static void addKnockback(ItemAttributeModifiers.Builder builder, ArmorItem.Type type, float knockbackResistance) {
		if (knockbackResistance <= 0) return;
		builder.add(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(ModularGolems.loc(type.getName() + "_armor_knockback"), knockbackResistance, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.bySlot(type.getSlot()));
	}

	public MetalGolemArmorItem(Properties properties, ArmorItem.Type type, int defense, float toughness, ResourceLocation model) {
		this(properties, type, defense, toughness, model, e -> {
		});
	}

	public MetalGolemArmorItem(Properties properties, ArmorItem.Type type, int defense, float toughness, ResourceLocation model, Consumer<ItemAttributeModifiers.Builder> attr) {
		super(properties, type.getSlot(), GolemTypes.ENTITY_GOLEM::get, builder -> {
			ResourceLocation rl = ModularGolems.loc(type.getName() + "_armor");
			builder.add(Attributes.ARMOR, new AttributeModifier(rl, defense,
					AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.bySlot(type.getSlot()));
			builder.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(rl.withSuffix("_toughness"), toughness,
					AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.bySlot(type.getSlot()));
			attr.accept(builder);
		});
		this.model = model;
	}

	/**
	 * 穿装备音效按材质：1.20.1 没有按部位命名的 ARMOR_EQUIP_*，只有按材质的，
	 * 所以这里按 item id 前缀把各套装映射到 铁 / 金 / 钻石 / 下界合金。
	 * 所有护甲 item 都在 {@code modulargolems} 命名空间下，靠路径前缀区分。
	 */
	@Override
	public SoundEvent getEquipSound() {
		return soundMaterial().value().equipSound().value();
	}

	private Holder<ArmorMaterial> soundMaterial() {
		ResourceLocation id = BuiltInRegistries.ITEM.getKey(this);
		String p = id == null ? "" : id.getPath();
		if (p.startsWith("wind_spirit") || p.startsWith("beacon")) return ArmorMaterials.DIAMOND;
		if (p.startsWith("barbaric") || p.startsWith("ancient_metal") || p.startsWith("apocalyptium")
				|| p.startsWith("cloud") || p.startsWith("ender_guardian") || p.startsWith("harbinger")
				|| p.startsWith("ignis") || p.startsWith("maledictus") || p.startsWith("monstrosity")
				|| p.startsWith("obliterator") || p.startsWith("paladin") || p.startsWith("realm")
				|| p.startsWith("storm") || p.startsWith("netherite")) return ArmorMaterials.NETHERITE;
		// roman_guard / ironwood / naga / knightmetal / fiery 及默认
		return ArmorMaterials.IRON;
	}

	protected String namespace(String def) {
		return def;
	}

	public ResourceLocation getModelTexture(LivingEntity user) {
		ResourceLocation rl = BuiltInRegistries.ITEM.getKey(this);
		return ResourceLocation.fromNamespaceAndPath(namespace(rl.getNamespace()), "textures/equipments/" + rl.getPath() + ".png");
	}

	public ResourceLocation getEmissiveModelTexture(LivingEntity user) {
		ResourceLocation rl = BuiltInRegistries.ITEM.getKey(this);
		return ResourceLocation.fromNamespaceAndPath(namespace(rl.getNamespace()), "textures/equipments/" + rl.getPath() + "_emissive.png");
	}

	@Override
	public boolean isEnchantable(ItemStack stack) {
		return true;
	}

	@Override
	public int getEnchantmentValue(ItemStack stack) {
		return 15;
	}

	public ResourceLocation getModelPath() {
		return model;
	}

}