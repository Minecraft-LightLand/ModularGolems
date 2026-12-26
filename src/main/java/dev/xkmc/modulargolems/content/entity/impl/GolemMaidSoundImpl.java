package dev.xkmc.modulargolems.content.entity.impl;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import dev.xkmc.mob_weapon_api.api.simple.IWeaponWithCD;
import dev.xkmc.modulargolems.compat.maid.MaidSoundManager;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.humanoid.sound.SoundManager;
import net.minecraftforge.fml.ModList;

/**
 * 女仆音效包（以及行为音效）的通用状态与分派。
 * <p>
 * 三种傀儡都共用这一份：音效包 id 存在 {@link AbstractGolemEntity#DATA_SOUND_PACK_ID}，
 * 这里只提供读取 / 路由 / 节流等默认实现；Base 类里只留覆写原版声音方法的最小胶水。
 */
public interface GolemMaidSoundImpl extends TransientStateContainer.View {

	String MAID_SOUND_LAST = "maid_sound_last";
	String MAID_COMBAT_TIME = "maid_combat_time";
	String MAID_WEAPON_CD = "maid_weapon_cd";

	/** 脱战静默窗口（tick）：最后一次战斗活动后 5 秒内不播空闲 / 环境语音。 */
	int COMBAT_SILENCE_TICKS = 100;

	default String getSoundPackId() {
		return entityData().get(AbstractGolemEntity.DATA_SOUND_PACK_ID);
	}

	default void setSoundPackId(String id) {
		entityData().set(AbstractGolemEntity.DATA_SOUND_PACK_ID, id);
	}

	/** 是否启用了女仆音效（选了音效包，或人形傀儡用了女仆模型）。 */
	default boolean useMaidSounds() {
		return !getSoundPackId().isEmpty();
	}

	default SoundManager getSoundManager() {
		if (ModList.get().isLoaded(TouhouLittleMaid.MOD_ID) && useMaidSounds()) {
			return MaidSoundManager.INS;
		}
		return SoundManager.INS;
	}

	/**
	 * 女仆行为音效的节流：距上次播放不足 {@code interval} tick 时返回 false。
	 * <p>
	 * 女仆本体的攻击 / 弹幕语音实际走的是原版环境音通道（{@code Mob#baseTick} 里
	 * {@code getAmbientSoundInterval()} 默认 80 tick 静默 + 概率触发，平均约 100~120 tick 一次），
	 * 而傀儡是按命中 / 发箭触发，频率高得多。这里给所有行为音效共用同一个节流窗口对齐女仆。
	 */
	default boolean tryPlayMaidSound(int interval) {
		long now = asGolem().level().getGameTime();
		Long last = getTransientState(MAID_SOUND_LAST);
		if (last != null && now - last < interval) return false;
		setTransientState(MAID_SOUND_LAST, now);
		return true;
	}

	/** 记录一次战斗活动，用于脱战判定。 */
	default void markCombatActivity() {
		setTransientState(MAID_COMBAT_TIME, asGolem().level().getGameTime());
	}

	/**
	 * 是否处于战斗：仍有存活目标，或距最后一次战斗活动不足 {@link #COMBAT_SILENCE_TICKS}。
	 * <p>
	 * 空闲 / 环境语音必须等脱战后才能播，否则傀儡一边砍怪一边喊「今天天气不错」。
	 */
	default boolean isInCombat() {
		var self = asGolem();
		var target = self.getTarget();
		if (target != null && target.isAlive()) return true;
		Long last = getTransientState(MAID_COMBAT_TIME);
		return last != null && self.level().getGameTime() - last < COMBAT_SILENCE_TICKS;
	}

	/**
	 * 远程攻击语音：检测手里的远程武器是否真的开了一发，而不是按攻击模式轮询。
	 * <p>
	 * mob_weapon_api 的远程 / 投掷武器在真正出手时都会调用 {@code IWeaponWithCD.setCD}
	 * 把冷却时间戳写进物品 NBT，所以时间戳变化就等于「打出去了一发」。
	 * <p>
	 * 弓 / 弩不写冷却时间戳，改在 {@code GolemUser#createArrow} 里播；两边都走
	 * {@link MaidSoundManager#playMaidSound} 的同一个节流窗口，不会叠加。
	 */
	default void tickRangedAttackSound() {
		var self = asGolem();
		var stack = self.getMainHandItem();
		long cd = stack.isEmpty() || stack.getTag() == null ? 0L : stack.getTag().getLong(IWeaponWithCD.TIMESTAMP);
		Long prev = getTransientState(MAID_WEAPON_CD);
		setTransientState(MAID_WEAPON_CD, cd);
		// 首次观察只记录基线：刚放置的傀儡可能还带着上次的冷却时间戳，不该立刻叫一声
		if (prev == null || cd == prev) return;
		var target = self.getTarget();
		if (target == null || !target.isAlive()) return;
		markCombatActivity();
		MaidSoundManager.playMaidSound(self, MaidSoundManager.MaidSound.RANGE_ATTACK);
	}

}
