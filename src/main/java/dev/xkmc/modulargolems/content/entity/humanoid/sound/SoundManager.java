package dev.xkmc.modulargolems.content.entity.humanoid.sound;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.init.registrate.GolemMiscs;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;

import javax.annotation.Nullable;

public class SoundManager {

	public static final SoundManager INS = new SoundManager();

	@Nullable
	public SoundEvent getAmbientSound() {
		// 通用人形傀儡原本空闲静音，改播 golem_idle（音高由 getVoicePitch 决定，1.25x）。
		// 僵尸/骷髅等人形皮肤由 MobSoundManager 覆写成对应怪物音效。
		return GolemMiscs.GOLEM_IDLE.get();
	}

	@Nullable
	public SoundEvent getAmbientSound(AbstractGolemEntity<?, ?> e) {
		return getAmbientSound();
	}

	public SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.IRON_GOLEM_HURT;
	}

	public SoundEvent getDeathSound() {

		return SoundEvents.IRON_GOLEM_DEATH;
	}

	public float getSoundVolume() {
		return 0.6f;
	}

	public float getVoicePitch() {
		return 1.25f;
	}

	public SoundEvent getSummonSound() {
		return GolemMiscs.GOLEM_SUMMON.get();
	}

	public boolean playSound(AbstractGolemEntity<?, ?> e, SoundEvent soundEvent, float volume, float pitch) {
		return false;
	}


}
