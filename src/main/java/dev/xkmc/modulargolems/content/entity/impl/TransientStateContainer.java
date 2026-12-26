package dev.xkmc.modulargolems.content.entity.impl;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;

import javax.annotation.Nullable;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class TransientStateContainer {

	/**
	 * Lightweight boolean flags shared by skills that need a global busy lock across golem types
	 * (for example the leap / breath skills). Not serialised, so never saved or synced.
	 */
	private final Set<String> transientFlags = ConcurrentHashMap.newKeySet();

	private final ConcurrentHashMap<String, Object> transientState = new ConcurrentHashMap<>();

	@Nullable
	UUID persistentAngerTarget;

	private boolean suppressEquipSound;
	private boolean meleeSwingActive;
	private float beamProgress, prevBeamProgress;

	/** 照原版 {@code TremorzillaEntity} 推演光束渐入进度：开火时 0→5，停火时 5→0，每 tick 一步。 */
	private void tickBeamProgress(boolean active) {
		prevBeamProgress = beamProgress;
		if (active) {
			if (beamProgress < 5.0F) beamProgress += 1.0F;
		} else if (beamProgress > 0.0F) {
			beamProgress -= 1.0F;
		}
	}

	public interface View extends GolemImplBase {

		default TransientStateContainer container() {
			return asGolem().transientManager;
		}

		default boolean isTransientFlag(String key) {
			return asGolem().transientManager.transientFlags.contains(key);
		}

		default void setTransientFlag(String key, boolean on) {
			if (on) {
				container().transientFlags.add(key);
			} else {
				container().transientFlags.remove(key);
			}
		}

		@SuppressWarnings("unchecked")
		default <T> T getTransientState(String key) {
			return (T) container().transientState.get(key);
		}

		default void setTransientState(String key, @Nullable Object value) {
			if (value == null) {
				container().transientState.remove(key);
			} else {
				container().transientState.put(key, value);
			}
		}

		default boolean isMeleeSwingActive() {
			return container().meleeSwingActive;
		}

		/**
		 * 在「挥击」期间执行，期间的伤害都算武器挥击。
		 * <p>
		 * 用 {@code try/finally} 保证即使中途抛异常也会复位，不会把后续所有伤害都误判成挥击。
		 */
		default boolean runAsMeleeSwing(Supplier<Boolean> action) {
			boolean prev = container().meleeSwingActive;
			container().meleeSwingActive = true;
			try {
				return action.get();
			} finally {
				container().meleeSwingActive = prev;
			}
		}

		default boolean isEquipSoundSuppressed() {
			return container().suppressEquipSound;
		}

		default void runSuppressingEquipSound(Runnable action) {
			boolean prev = container().suppressEquipSound;
			container().suppressEquipSound = true;
			try {
				action.run();
			} finally {
				container().suppressEquipSound = prev;
			}
		}

		default void tickBeamProgress() {
			boolean active = entityData().get(AbstractGolemEntity.BREATH_ATTACK);
			container().tickBeamProgress(active);
		}

		/** 上一 tick 的光束进度（供渲染做 partialTicks 插值）。 */
		default float getPrevBeamProgress() {
			return container().prevBeamProgress;
		}

		/** 当前光束进度（0~5）。 */
		default float getCurrentBeamProgress() {
			return container().beamProgress;
		}

	}

}
