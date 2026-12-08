package dev.xkmc.modulargolems.compat.materials.eeeab;

import dev.xkmc.modulargolems.compat.materials.common.ClientModDispatch;
import dev.xkmc.modulargolems.compat.materials.eeeab.realm.armor.RealmArmors;
import net.minecraftforge.client.event.EntityRenderersEvent;

import static dev.xkmc.modulargolems.content.client.armor.GolemEquipmentModels.regAndAdd;

public class EEEABClient extends ClientModDispatch {

	@Override
	public void dispatchClientSetup() {
	}

	/**
	 * 界域盔甲模型。必须在 {@code RegisterLayerDefinitions} 里真正注册，
	 * 光靠加载 {@link RealmArmors} 类只填了 {@code GolemModelPath.MAP}，
	 * layer 本身没注册，渲染时会因 {@code GolemModelPath.get()} 拿到 null 而 NPE。
	 */
	@Override
	public void dispatchEntityLayer(EntityRenderersEvent.RegisterLayerDefinitions event) {
		regAndAdd(event, RealmArmors.HELMET_LAYER, RealmArmors::createHelmet);
		regAndAdd(event, RealmArmors.CHESTPLATE_LAYER, RealmArmors::createChestplate);
		regAndAdd(event, RealmArmors.SHINGUARD_LAYER, RealmArmors::createLeggings);
	}

}
