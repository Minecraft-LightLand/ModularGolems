package dev.xkmc.modulargolems.compat.maid;

import com.github.tartaricacid.touhoulittlemaid.client.sound.CustomSoundLoader;
import com.github.tartaricacid.touhoulittlemaid.client.sound.data.SoundCache;
import com.mojang.blaze3d.audio.SoundBuffer;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 人形傀儡的女仆音效实例：照抄 TLM 的 MaidSoundInstance，但挂在 HumanoidGolemEntity 上。
 * <p>
 * TLM 的 PlayMaidSoundMessage 客户端处理要求 entity instanceof EntityMaid，傀儡不是，
 * 所以音效必须用我们自己的客户端播放链路。
 */
public class GolemMaidSoundInstance extends AbstractTickableSoundInstance {

	private final String id;
	private final AbstractGolemEntity<?, ?> golem;

	public GolemMaidSoundInstance(SoundEvent soundEvent, String id, AbstractGolemEntity<?, ?> golem) {
		super(soundEvent, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
		this.id = id;
		this.golem = golem;
		this.x = golem.getX();
		this.y = golem.getY();
		this.z = golem.getZ();
	}

	@Override
	public boolean canPlaySound() {
		return !golem.isSilent();
	}

	@Override
	public void tick() {
		if (golem.isRemoved()) {
			this.stop();
		} else {
			this.x = golem.getX();
			this.y = golem.getY();
			this.z = golem.getZ();
		}
	}

	public SoundBuffer getSoundBuffer() {
		SoundCache cache = CustomSoundLoader.getSoundCache(id);
		if (cache == null) return null;
		return cache.getBuffer(this.getLocation());
	}

	public static void play(MaidSoundToClient msg) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		if (!(mc.level.getEntity(msg.entityId) instanceof AbstractGolemEntity<?, ?> golem)) return;
		SoundEvent event = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(msg.soundEvent));
		if (event == null) return;
		mc.getSoundManager().play(new GolemMaidSoundInstance(event, msg.soundPackId, golem));
	}

}
