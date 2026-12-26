package dev.xkmc.modulargolems.compat.maid;

import com.github.tartaricacid.touhoulittlemaid.init.InitSounds;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.humanoid.sound.SoundManager;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;

import javax.annotation.Nullable;

public class MaidSoundManager extends SoundManager {

	public static final MaidSoundManager INS = new MaidSoundManager();

	@Nullable
	public SoundEvent getAmbientSound() {
		return InitSounds.MAID_IDLE.get();

	}

	@Override
	@Nullable
	public SoundEvent getAmbientSound(AbstractGolemEntity<?, ?> e) {
		// 空闲 / 环境语音只在脱战后播：战斗中喊「今天天气不错」很出戏。
		// 战斗中的语音由攻击 / 弹幕 / 发现目标音负责，这里返回 null 表示静默。
		// 客户端直接返回 null：声音统一由服务端经 MaidSoundToClient 广播给客户端播放，
		// 客户端自己播只会是音效包里的空音。
		if (e.level().isClientSide || e.isInCombat()) return null;
		return environmentSound(e, InitSounds.MAID_IDLE.get());
	}

	/** 照搬 TLM TaskIdle 的环境音逻辑：按时间 / 天气 / 生物群系随机给一句环境语音。 */
	private static SoundEvent environmentSound(AbstractGolemEntity<?, ?> e, SoundEvent def) {
		var level = e.level();
		var random = e.getRandom();
		var pos = e.blockPosition();
		long time = level.getDayTime();
		var biome = level.getBiome(pos).value();
		if (random.nextFloat() < 0.5F && time >= 0 && time < 3000) return InitSounds.MAID_MORNING.get();
		if (random.nextFloat() < 0.5F && time >= 12000 && time < 15000) return InitSounds.MAID_NIGHT.get();
		if (random.nextFloat() < 0.5F && level.isRaining() && biome.getPrecipitationAt(pos) == Biome.Precipitation.RAIN)
			return InitSounds.MAID_RAIN.get();
		if (random.nextFloat() < 0.5F && level.isRaining() && biome.getPrecipitationAt(pos) == Biome.Precipitation.SNOW)
			return InitSounds.MAID_SNOW.get();
		if (random.nextFloat() < 0.5F && biome.coldEnoughToSnow(pos)) return InitSounds.MAID_COLD.get();
		if (random.nextFloat() < 0.5F && biome.getBaseTemperature() > 1.0F) return InitSounds.MAID_HOT.get();
		return def;
	}

	public SoundEvent getHurtSound(DamageSource source) {
		if (source.is(DamageTypeTags.IS_FIRE)) {
			return InitSounds.MAID_HURT_FIRE.get();
		}
		return InitSounds.MAID_HURT.get();
	}

	public SoundEvent getDeathSound() {
		return InitSounds.MAID_DEATH.get();
	}

	public float getSoundVolume() {
		return 1;
	}

	public float getVoicePitch() {
		return 1;
	}

	public boolean playSound(AbstractGolemEntity<?, ?> e, SoundEvent soundEvent, float volume, float pitch) {
		if (soundEvent.getLocation().getPath().startsWith("maid") && !e.level().isClientSide) {
			// TLM 的 PlayMaidSoundMessage 客户端处理要求 entity instanceof EntityMaid，傀儡不满足，
			// 所以改用自己的报文 + GolemMaidSoundInstance 来播（同样经过音效包缓冲）。
			ModularGolems.HANDLER.toTrackingPlayers(
					new MaidSoundToClient(e.getId(), soundEvent.getLocation(), e.getSoundPackId()), e);
			return true;
		}
		return false;
	}

}
