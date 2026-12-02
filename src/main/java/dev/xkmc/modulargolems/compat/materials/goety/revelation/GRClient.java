package dev.xkmc.modulargolems.compat.materials.goety.revelation;

import dev.xkmc.modulargolems.compat.materials.common.ClientModDispatch;
import dev.xkmc.modulargolems.compat.materials.twilightforest.client.FieryArmors;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.client.event.EntityRenderersEvent;

import static dev.xkmc.modulargolems.content.client.armor.GolemEquipmentModels.regAndAdd;

public class GRClient extends ClientModDispatch {

	@Override
	public void dispatchEntityLayer(EntityRenderersEvent.RegisterLayerDefinitions event) {
		regAndAdd(event, ApollyonArmors.HELMET_LAYER, ApollyonArmors::createHelmet);
		regAndAdd(event, ApollyonArmors.CHESTPLATE_LAYER, ApollyonArmors::createChestplate);
		regAndAdd(event, ApollyonArmors.SHINGUARD_LAYER, ApollyonArmors::createLeggings);
		regAndAdd(event, ApollyonArmors.BOOTS_LAYER, ApollyonArmors::createBoots);
	}

	@Override
	public void dispatchClientSetup() {
		// 星辰之怒的三档外观由 item_properties 谓词切换：
		// 0 = 未穿戴神金傀儡装备，0.5 = 穿戴部分，1 = 穿戴全套。
		ItemProperties.register(GRCompatRegistry.STELLAR_APOCALYPSE.get(), ApollyonSword.APPEARANCE_PROPERTY,
				(stack, level, entity, seed) -> ApollyonSword.getAppearanceState(entity));
	}
}
