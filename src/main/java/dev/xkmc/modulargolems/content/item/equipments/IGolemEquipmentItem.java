package dev.xkmc.modulargolems.content.item.equipments;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;

public interface IGolemEquipmentItem {

	boolean isFor(EntityType<?> type);

	EquipmentSlot getSlot();

	void forEachModifier(ItemStack stack, Entity user, EquipmentSlot slot, BiConsumer<Holder<Attribute>, AttributeModifier> action);

	/**
	 * 穿上这件装备时的音效（对齐玩家穿护甲）。返回 {@code null} 表示回退到通用音效。
	 */
	@Nullable
	default SoundEvent getEquipSound() {
		return null;
	}

}
