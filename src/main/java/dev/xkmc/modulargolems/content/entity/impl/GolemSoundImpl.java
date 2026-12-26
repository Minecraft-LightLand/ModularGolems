package dev.xkmc.modulargolems.content.entity.impl;

import dev.xkmc.modulargolems.content.item.equipments.IGolemEquipmentItem;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;

public interface GolemSoundImpl extends GolemImplBase {

	default void playItemEquipSound(ItemStack stack, EquipmentSlot slot) {
		if (!asGolem().isAddedToWorld()) return;
		SoundEvent sound = null;
		// 傀儡专属护甲（IGolemEquipmentItem）按各自材质给音效（铁/金/钻石/下界合金）。
		if (stack.getItem() instanceof IGolemEquipmentItem equip) {
			sound = equip.getEquipSound();
		}
		// Equipable 覆盖原版所有「穿上会出声」的物品：盔甲（ArmorItem）、盾牌（ShieldItem）、鞘翅等。
		// 原版玩家就是 LivingEntity.setItemSlot 里调 Equipable.getEquipSound()，盾牌用的是 ARMOR_EQUIP_GENERIC。
		if (sound == null && stack.getItem() instanceof Equipable equipable) {
			sound = equipable.getEquipSound();
		}
		// 1.20.1 没有按部位命名的 ARMOR_EQUIP_*（原版按材质给：iron/diamond/netherite…）。
		// 普通盔甲 / 盾牌等 Equipable 走上面的 getEquipSound()；傀儡专属护甲等取不到时用通用的兜底音。
		if (sound == null) {
			sound = switch (slot) {
				case HEAD, CHEST, LEGS, FEET -> SoundEvents.ARMOR_EQUIP_GENERIC;
				default -> null;
			};
		}
		if (sound != null) asGolem().playSound(sound, 1.0F, 1.0F);
	}

}
