package dev.xkmc.modulargolems.compat.materials.cataclysm.armor;

import com.google.common.collect.ImmutableMultimap;
import dev.xkmc.l2damagetracker.init.L2DamageTracker;
import dev.xkmc.modulargolems.compat.materials.cataclysm.CataCompatRegistry;
import dev.xkmc.modulargolems.compat.materials.cataclysm.CataDispatch;
import dev.xkmc.modulargolems.content.item.equipments.MetalGolemArmorItem;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.init.data.MGLangData;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public class MonstrosityArmorItem extends MetalGolemArmorItem {

	public MonstrosityArmorItem(Properties properties, ArmorItem.Type type, int defense, float toughness,
			float knockbackResistance, ResourceLocation model) {
		super(properties, type, defense, toughness, knockbackResistance, model);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> list, TooltipFlag flag) {
		super.appendHoverText(stack, level, list, flag);
		// 胸甲加成所有冲锋技能，头盔与护腿仍加成地震
		switch (getSlot()) {
			case CHEST -> list.add(MGLangData.MONSTROSITY_BOOST_CHARGE
					.get(Math.round(MGConfig.COMMON.monstrosityChargeBonus.get() * 100) + "%")
					.withStyle(ChatFormatting.GOLD));
			case HEAD, LEGS -> list.add(CataArmorHelper.damageLine(MGConfig.COMMON.earthquakeArmorBonus.get(),
					CataArmorHelper.skillName(CataCompatRegistry.EARTHQUAKE.get()))
					.withStyle(ChatFormatting.GOLD));
		}
	}

	@Override
	public boolean emissive(LivingEntity user, ItemStack stack) {
		return true;
	}

	@Override
	protected String namespace(String def) {
		return CataDispatch.MODID;
	}

	@Override
	protected void addExtraModifiers(ImmutableMultimap.Builder<Attribute, AttributeModifier> builder) {
		super.addExtraModifiers(builder);
		UUID uuid = UUID.get(getSlot());
		builder.put(L2DamageTracker.REDUCTION.get(), new AttributeModifier(uuid, "Monstrosity Armor", -0.2, AttributeModifier.Operation.MULTIPLY_TOTAL));
		switch (getSlot()) {
			case HEAD -> builder.put(GolemTypes.GOLEM_REGEN.get(), new AttributeModifier(uuid,
					"Monstrosity Armor", 1, AttributeModifier.Operation.ADDITION));
			case CHEST -> {
				builder.put(GolemTypes.GOLEM_SWEEP.get(), new AttributeModifier(uuid,
						"Monstrosity Armor", 1, AttributeModifier.Operation.ADDITION));
				builder.put(GolemTypes.CHARGE_DAMAGE.get(), new AttributeModifier(uuid,
						"Monstrosity Armor", MGConfig.COMMON.monstrosityChargeBonus.get(), AttributeModifier.Operation.ADDITION));
			}
			case LEGS -> builder.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(uuid,
					"Monstrosity Armor", 0.5, AttributeModifier.Operation.MULTIPLY_BASE));
		}
	}

}
