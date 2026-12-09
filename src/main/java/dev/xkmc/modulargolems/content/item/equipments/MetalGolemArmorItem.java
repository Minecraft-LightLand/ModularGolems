package dev.xkmc.modulargolems.content.item.equipments;

import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.UUID;

public class MetalGolemArmorItem extends GolemEquipmentItem implements GolemModelItem {

	private final ResourceLocation model;

	public MetalGolemArmorItem(Properties properties, ArmorItem.Type type, int defense, float toughness, ResourceLocation model) {
		this(properties, type, defense, toughness, 0, model);
	}

	public MetalGolemArmorItem(Properties properties, ArmorItem.Type type, int defense, float toughness,
							  float knockbackResistance, ResourceLocation model) {
		super(properties, type.getSlot(), GolemTypes.ENTITY_GOLEM::get, builder -> {
			UUID uuid = UUID.get(type.getSlot());
			builder.put(Attributes.ARMOR, new AttributeModifier(uuid, "Armor modifier", defense, AttributeModifier.Operation.ADDITION));
			builder.put(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(uuid, "Armor toughness", toughness, AttributeModifier.Operation.ADDITION));
			if (knockbackResistance > 0) builder.put(Attributes.KNOCKBACK_RESISTANCE,
					new AttributeModifier(uuid, "Armor knockback resistance", knockbackResistance, AttributeModifier.Operation.ADDITION));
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
		return soundMaterial().getEquipSound();
	}

	private ArmorMaterial soundMaterial() {
		ResourceLocation id = ForgeRegistries.ITEMS.getKey(this);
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
		ResourceLocation rl = ForgeRegistries.ITEMS.getKey(this);
		assert rl != null;
		return new ResourceLocation(namespace(rl.getNamespace()), "textures/equipments/" + rl.getPath() + ".png");
	}

	public ResourceLocation getEmissiveModelTexture(LivingEntity user) {
		ResourceLocation rl = ForgeRegistries.ITEMS.getKey(this);
		assert rl != null;
		return new ResourceLocation(namespace(rl.getNamespace()), "textures/equipments/" + rl.getPath() + "_emissive.png");
	}

	@Override
	public boolean isEnchantable(ItemStack stack) {
		return true;
	}

	@Override
	public int getEnchantmentValue() {
		return 15;
	}

	@Override
	public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
		if (enchantment.category == EnchantmentCategory.ARMOR) {
			return true;
		}
		if (enchantment.category == EnchantmentCategory.ARMOR_HEAD && getSlot() == EquipmentSlot.HEAD) {
			return true;
		}
		if (enchantment.category == EnchantmentCategory.ARMOR_CHEST && getSlot() == EquipmentSlot.CHEST) {
			return true;
		}
		if (enchantment.category == EnchantmentCategory.ARMOR_LEGS && getSlot() == EquipmentSlot.LEGS) {
			return true;
		}
		if (enchantment.category == EnchantmentCategory.ARMOR_FEET && getSlot() == EquipmentSlot.FEET) {
			return true;
		}
		return super.canApplyAtEnchantingTable(stack, enchantment);
	}

	public ResourceLocation getModelPath() {
		return model;
	}

}
