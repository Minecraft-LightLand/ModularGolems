package dev.xkmc.modulargolems.compat.materials.eeeab.realm.armor;

import com.google.common.collect.ImmutableMultimap;
import dev.xkmc.l2damagetracker.init.L2DamageTracker;
import dev.xkmc.modulargolems.compat.materials.eeeab.EEEABCompatRegistry;
import dev.xkmc.modulargolems.compat.materials.eeeab.EEEABDispatch;
import dev.xkmc.modulargolems.content.item.equipments.MetalGolemArmorItem;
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
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * 界域联动盔甲。贴图按部位拆开存放（{@code eeeabsmobs:textures/equipments/realm_*.png}），
 * 与灾变盔甲一致，每件只加载自己那一片。
 */
public class RealmArmorItem extends MetalGolemArmorItem {

	public RealmArmorItem(Properties properties, ArmorItem.Type type, int defense, float toughness,
			float knockbackResistance, ResourceLocation model) {
		super(properties, type, defense, toughness, knockbackResistance, model);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> list, TooltipFlag flag) {
		super.appendHoverText(stack, level, list, flag);
		String pct = Math.round(RealmArmorHelper.LEGS_DAMAGE_BONUS * 100) + "%";
		switch (getSlot()) {
			case HEAD -> list.add(MGLangData.REALM_HEAD.get(pct,
					RealmArmorHelper.skillName(EEEABCompatRegistry.ANNIHILATOR_LASER.get()),
					RealmArmorHelper.skillName(EEEABCompatRegistry.ANNIHILATION_MISSILE.get()),
					RealmArmorHelper.skillName(EEEABCompatRegistry.ANNIHILATION_MISSILE.get()))
					.withStyle(ChatFormatting.GOLD));
			case CHEST -> list.add(MGLangData.SKILL_IGNORE_HEALTH.get(RealmArmorHelper.materialName())
					.withStyle(ChatFormatting.GOLD));
			case LEGS -> list.add(MGLangData.SKILL_DAMAGE_BOOST.get(pct,
					RealmArmorHelper.skillName(EEEABCompatRegistry.REALM_WARDEN_JUMP_SMASH.get()))
					.withStyle(ChatFormatting.GOLD));
		}
	}

	@Override
	public boolean emissive(LivingEntity user, ItemStack stack) {
		return true;
	}

	@Override
	protected String namespace(String def) {
		return EEEABDispatch.MODID;
	}

	/**
	 * 额外属性，照末影守卫盔甲：受伤减免 -20%；
	 * 头盔回血 +1 / 胸甲范围攻击 +1 / 护腿移速 +50%。
	 */
	@Override
	protected void addExtraModifiers(ImmutableMultimap.Builder<Attribute, AttributeModifier> builder) {
		super.addExtraModifiers(builder);
		UUID uuid = UUID.get(getSlot());
		builder.put(L2DamageTracker.REDUCTION.get(), new AttributeModifier(uuid, "Realm Armor", -0.2, AttributeModifier.Operation.MULTIPLY_TOTAL));
		switch (getSlot()) {
			case HEAD -> builder.put(GolemTypes.GOLEM_REGEN.get(), new AttributeModifier(uuid,
					"Realm Armor", 1, AttributeModifier.Operation.ADDITION));
			case CHEST -> builder.put(GolemTypes.GOLEM_SWEEP.get(), new AttributeModifier(uuid,
					"Realm Armor", 1, AttributeModifier.Operation.ADDITION));
			case LEGS -> builder.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(uuid,
					"Realm Armor", 0.5, AttributeModifier.Operation.MULTIPLY_BASE));
		}
	}


}
