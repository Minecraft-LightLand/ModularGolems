package dev.xkmc.modulargolems.content.entity.humanoid.sound;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitSounds;
import dev.xkmc.modulargolems.compat.maid.MaidSoundToClient;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemEntity;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.fml.ModList;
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
	public SoundEvent getAmbientSound(HumanoidGolemEntity e) {
		// 空闲 / 环境语音只在脱战后播：战斗中喊「今天天气不错」很出戏。
		// 战斗中的语音由攻击 / 弹幕 / 发现目标音负责，这里返回 null 表示静默。
		// 客户端直接返回 null：声音统一由服务端经 MaidSoundToClient 广播给客户端播放，
		// 客户端自己播只会是音效包里的空音。
		if (e.level().isClientSide || e.isInCombat()) return null;
		return environmentSound(e, InitSounds.MAID_IDLE.get());
	}

	/** 照搬 TLM TaskIdle 的环境音逻辑：按时间 / 天气 / 生物群系随机给一句环境语音。 */
	private static SoundEvent environmentSound(HumanoidGolemEntity e, SoundEvent def) {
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

	public boolean playSound(HumanoidGolemEntity e, SoundEvent soundEvent, float volume, float pitch) {
		if (soundEvent.getLocation().getPath().startsWith("maid") && !e.level().isClientSide) {
			// TLM 的 PlayMaidSoundMessage 客户端处理要求 entity instanceof EntityMaid，傀儡不满足，
			// 所以改用自己的报文 + GolemMaidSoundInstance 来播（同样经过音效包缓冲）。
			ModularGolems.HANDLER.toTrackingPlayers(
					new MaidSoundToClient(e.getId(), soundEvent.getLocation(), e.getSoundPackId()), e);
			return true;
		}
		return false;
	}

	/**
	 * 行为音效（攻击 / 弹幕 / 发现目标 / 拾取）的共用节流间隔（tick）。
	 * 女仆同类语音走环境音通道，平均约 100~120 tick 一次，这里取 100 对齐。
	 */
	public static final int BEHAVIOR_SOUND_INTERVAL = 100;

	/**
	 * 行为音效的种类。{@code InitSounds} 是可选模组 TLM 的类，不能在调用处求值 ——
	 * 没装 TLM 时 {@code InitSounds.MAID_XXX.get()} 会抛 NoClassDefFoundError。
	 * 所以调用方只传枚举，真正的音效查找放在 {@link #playMaidSound} 里、isLoaded 之后。
	 */
	public enum MaidSound {
		ATTACK, RANGE_ATTACK, DANMAKU_ATTACK, FIND_TARGET, ITEM_GET
	}

	/** 行为音效：只在启用了女仆音效（女仆模型或音效包）的傀儡上播，且共用同一个节流窗口。 */
	public static void playMaidSound(HumanoidGolemEntity e, MaidSound kind) {
		if (!ModList.get().isLoaded(TouhouLittleMaid.MOD_ID)) return;
		if (e.level().isClientSide) return;
		if (e.getSoundPackId().isEmpty() && e.getMaidModelId().isEmpty()) return;
		if (!e.tryPlayMaidSound(BEHAVIOR_SOUND_INTERVAL)) return;
		e.playSound(getMaidSound(kind), 1.0F, 1.0F);
	}

	private static SoundEvent getMaidSound(MaidSound kind) {
		return switch (kind) {
			case ATTACK -> InitSounds.MAID_ATTACK.get();
			case RANGE_ATTACK -> InitSounds.MAID_RANGE_ATTACK.get();
			case DANMAKU_ATTACK -> InitSounds.MAID_DANMAKU_ATTACK.get();
			case FIND_TARGET -> InitSounds.MAID_FIND_TARGET.get();
			case ITEM_GET -> InitSounds.MAID_ITEM_GET.get();
		};
	}

}
