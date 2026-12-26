package dev.xkmc.modulargolems.content.entity.humanoid.sound;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

public class MobSoundManager extends SoundManager {

	public static final Map<EntityType<?>, MobSoundManager> MAP = new LinkedHashMap<>();

	static {
		MAP.put(EntityType.ZOMBIE, new MobSoundManager(SoundEvents.ZOMBIE_AMBIENT, SoundEvents.ZOMBIE_HURT, SoundEvents.ZOMBIE_DEATH));
		MAP.put(EntityType.HUSK, new MobSoundManager(SoundEvents.HUSK_AMBIENT, SoundEvents.HUSK_HURT, SoundEvents.HUSK_DEATH));
		MAP.put(EntityType.DROWNED, new MobSoundManager(SoundEvents.DROWNED_AMBIENT, SoundEvents.DROWNED_HURT, SoundEvents.DROWNED_DEATH));
		MAP.put(EntityType.SKELETON, new MobSoundManager(SoundEvents.SKELETON_AMBIENT, SoundEvents.SKELETON_HURT, SoundEvents.SKELETON_DEATH));
		MAP.put(EntityType.WITHER_SKELETON, new MobSoundManager(SoundEvents.WITHER_SKELETON_AMBIENT, SoundEvents.WITHER_SKELETON_HURT, SoundEvents.WITHER_SKELETON_DEATH));
		MAP.put(EntityType.STRAY, new MobSoundManager(SoundEvents.STRAY_AMBIENT, SoundEvents.STRAY_HURT, SoundEvents.STRAY_DEATH));
		MAP.put(EntityType.BOGGED, new MobSoundManager(SoundEvents.BOGGED_AMBIENT, SoundEvents.BOGGED_HURT, SoundEvents.BOGGED_DEATH));
		MAP.put(EntityType.PIGLIN, new MobSoundManager(SoundEvents.PIGLIN_AMBIENT, SoundEvents.PIGLIN_HURT, SoundEvents.PIGLIN_DEATH));
		MAP.put(EntityType.PIGLIN_BRUTE, new MobSoundManager(SoundEvents.PIGLIN_BRUTE_AMBIENT, SoundEvents.PIGLIN_BRUTE_HURT, SoundEvents.PIGLIN_BRUTE_DEATH));
		MAP.put(EntityType.ZOMBIFIED_PIGLIN, new MobSoundManager(SoundEvents.ZOMBIFIED_PIGLIN_AMBIENT, SoundEvents.ZOMBIFIED_PIGLIN_HURT, SoundEvents.ZOMBIFIED_PIGLIN_DEATH));
		MAP.put(EntityType.VILLAGER, new MobSoundManager(SoundEvents.VILLAGER_AMBIENT, SoundEvents.VILLAGER_HURT, SoundEvents.VILLAGER_DEATH));
		MAP.put(EntityType.WANDERING_TRADER, new MobSoundManager(SoundEvents.WANDERING_TRADER_AMBIENT, SoundEvents.WANDERING_TRADER_HURT, SoundEvents.WANDERING_TRADER_DEATH, SoundEvents.WANDERING_TRADER_REAPPEARED));
		MAP.put(EntityType.ZOMBIE_VILLAGER, new MobSoundManager(SoundEvents.ZOMBIE_VILLAGER_AMBIENT, SoundEvents.ZOMBIE_VILLAGER_HURT, SoundEvents.ZOMBIE_VILLAGER_DEATH));
		MAP.put(EntityType.WITCH, new MobSoundManager(SoundEvents.WITCH_AMBIENT, SoundEvents.WITCH_HURT, SoundEvents.WITCH_DEATH));
		MAP.put(EntityType.PILLAGER, new MobSoundManager(SoundEvents.PILLAGER_AMBIENT, SoundEvents.PILLAGER_HURT, SoundEvents.PILLAGER_DEATH));
		MAP.put(EntityType.VINDICATOR, new MobSoundManager(SoundEvents.VINDICATOR_AMBIENT, SoundEvents.VINDICATOR_HURT, SoundEvents.VINDICATOR_DEATH));
		MAP.put(EntityType.EVOKER, new MobSoundManager(SoundEvents.EVOKER_AMBIENT, SoundEvents.EVOKER_HURT, SoundEvents.EVOKER_DEATH));
		MAP.put(EntityType.ILLUSIONER, new MobSoundManager(SoundEvents.ILLUSIONER_AMBIENT, SoundEvents.ILLUSIONER_HURT, SoundEvents.ILLUSIONER_DEATH));
	}

	private final SoundEvent ambient, hurt, death;
	@Nullable
	private final SoundEvent summon;

	public MobSoundManager(SoundEvent ambient, SoundEvent hurt, SoundEvent death) {
		this(ambient, hurt, death, null);
	}

	public MobSoundManager(SoundEvent ambient, SoundEvent hurt, SoundEvent death, @Nullable SoundEvent summon) {
		this.ambient = ambient;
		this.hurt = hurt;
		this.death = death;
		this.summon = summon;
	}

	@Override
	public SoundEvent getSummonSound() {
		// 没有「出现」音效的生物退回空闲音
		return summon != null ? summon : ambient;
	}

	@Override
	public @Nullable SoundEvent getAmbientSound() {
		return ambient;
	}

	@Override
	public SoundEvent getHurtSound(DamageSource source) {
		return hurt;
	}

	@Override
	public SoundEvent getDeathSound() {
		return death;
	}

	@Override
	public float getSoundVolume() {
		return 1;
	}

	@Override
	public float getVoicePitch() {
		return 1;
	}

}
