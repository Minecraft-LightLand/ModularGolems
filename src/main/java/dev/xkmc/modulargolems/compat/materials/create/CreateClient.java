package dev.xkmc.modulargolems.compat.materials.create;

import dev.xkmc.modulargolems.compat.materials.common.ClientModDispatch;
import dev.xkmc.modulargolems.compat.materials.create.arm.ArmAttachmentItem;
import dev.xkmc.modulargolems.compat.materials.create.arm.ArmPose;
import dev.xkmc.modulargolems.compat.materials.create.client.BrassCrossbowModel;
import dev.xkmc.modulargolems.content.client.pose.GolemShoulderPose;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import static dev.xkmc.modulargolems.content.client.armor.GolemEquipmentModels.regAndAdd;

public class CreateClient extends ClientModDispatch {

	@Override
	public void dispatchClientSetup() {
		GolemShoulderPose.register(ArmAttachmentItem.ID, new ArmPose());
	}

	@Override
	public void dispatchEntityLayer(EntityRenderersEvent.RegisterLayerDefinitions event) {
		regAndAdd(event, BrassCrossbowModel.BRASS_CROSSBOW_MAINHAND, BrassCrossbowModel::createMainHand);
		regAndAdd(event, BrassCrossbowModel.BRASS_CROSSBOW_OFFHAND, BrassCrossbowModel::createOffhand);
	}

}