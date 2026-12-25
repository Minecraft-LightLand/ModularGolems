package dev.xkmc.modulargolems.compat.maid;

import dev.xkmc.l2serial.network.SerialPacketBase;
import dev.xkmc.l2serial.serialization.SerialClass;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

/**
 * 服务端告诉客户端播放一条女仆音效（带音效包 id，供 CustomSoundLoader 解析）。
 */
@SerialClass
public class MaidSoundToClient extends SerialPacketBase {

	@SerialClass.SerialField
	public int entityId;
	@SerialClass.SerialField
	public String soundEvent;
	@SerialClass.SerialField
	public String soundPackId;

	@Deprecated
	public MaidSoundToClient() {
	}

	public MaidSoundToClient(int entityId, ResourceLocation soundEvent, String soundPackId) {
		this.entityId = entityId;
		this.soundEvent = soundEvent.toString();
		this.soundPackId = soundPackId;
	}

	@Override
	public void handle(NetworkEvent.Context context) {
		GolemMaidSoundInstance.play(this);
	}

}
