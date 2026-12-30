package dev.xkmc.modulargolems.content.entity.impl;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import dev.xkmc.mob_weapon_api.registry.UseTimeAnimationRegistry;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * 傀儡的"正在使用物品"状态。
 * <p>
 * vanilla 的 {@code DATA_LIVING_ENTITY_FLAGS} 在客户端还会通过 {@code onSyncedDataUpdated}
 * 填充私有 {@code useItem}，让 {@code updatingUsingItem} 自行派发 {@code onUseTick}；
 * 傀儡需要独立同步使用手，并在客户端屏蔽这条分支，否则 {@code onUseTick} 会被原版和
 * {@code tickClientUseItem} 各调用一次。
 * <p>
 * 这里用独立的同步字段接管客户端的"使用中"状态，不再依赖 vanilla 那套。
 * <p>
 * 客户端侧的 tick 计数放在 {@link TransientStateContainer} 里，不往实体基类加字段。
 */
public interface GolemUseItemImpl extends TransientStateContainer.View {

	String KEY_USE_TICK = "golem_use_tick";
	String KEY_WAS_USING = "golem_was_using";
	String KEY_LAST_USE_HAND = "golem_last_use_hand";

	/** 0 = 未使用，1 = 主手，2 = 副手。 */
	default byte getUsingHandFlag() {
		return asGolem().entityData().get(AbstractGolemEntity.DATA_USING_HAND);
	}

	default void setUsingHandFlag(byte flag) {
		asGolem().entityData().set(AbstractGolemEntity.DATA_USING_HAND, flag);
	}

	/** 服务端：把"是否在使用、用哪只手"推给客户端。 */
	default void syncUsingHand() {
		AbstractGolemEntity<?, ?> golem = asGolem();
		// 兜底：武器技能只在锁定存活目标时“使用”。若已无存活目标却仍标记 using（例如目标死亡、
		// 或 HOLD goal 被 reassess removeGoal 而不走 stop()），会卡住 using 标志——灾变绞肉锯的循环音效
		// (ItemTickableSound) 就会一直跟随/残留在原地。这里强制清掉。
		if (golem.isUsingItem() && (golem.getTarget() == null || !golem.getTarget().isAlive())) {
			golem.stopUsingItem();
		}
		byte want = golem.isUsingItem()
				? (byte) (golem.getUsedItemHand() == InteractionHand.OFF_HAND ? 2 : 1)
				: 0;
		if (getUsingHandFlag() != want) {
			setUsingHandFlag(want);
		}
	}

	/** 客户端侧"已使用 tick 数"，独立于 vanilla 的 {@code useItemRemaining}（后者会被 stopUsingItem 清零）。 */
	default int getClientUseTick() {
		Integer value = getTransientState(KEY_USE_TICK);
		return value == null ? 0 : value;
	}

	default void setClientUseTick(int value) {
		setTransientState(KEY_USE_TICK, value);
	}

	default boolean getClientWasUsing() {
		Boolean value = getTransientState(KEY_WAS_USING);
		return value != null && value;
	}

	default void setClientWasUsing(boolean value) {
		setTransientState(KEY_WAS_USING, value ? Boolean.TRUE : null);
	}

	default InteractionHand getClientLastUseHand() {
		Byte value = getTransientState(KEY_LAST_USE_HAND);
		return value != null && value == 2 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
	}

	default void setClientLastUseHand(InteractionHand hand) {
		setTransientState(KEY_LAST_USE_HAND, hand == InteractionHand.OFF_HAND ? (byte) 2 : (byte) 1);
	}

	/**
	 * 客户端：原版派发分支已在 {@link AbstractGolemEntity#onSyncedDataUpdated} 屏蔽，这里按同步来的
	 * 使用状态手动推进 {@code Item#onUseTick} / {@code Item#inventoryTick}。
	 * <p>
	 * {@code timeUsing} 用 {@code getUseDuration() - clientUseTick} 还原成原版语义：物品内部普遍按
	 * {@code i = getUseDuration() - timeUsing} 算已用时长，从 0 开始递增。
	 */
	default void tickClientUseItem() {
		AbstractGolemEntity<?, ?> golem = asGolem();
		boolean using = golem.isUsingItem();
		ItemStack stack = golem.getUseItem();
		if (using && !stack.isEmpty()) {
			setClientLastUseHand(golem.getUsedItemHand());
			if (!getClientWasUsing()) {
				setClientUseTick(0);
			}
			int elapsed = getClientUseTick();
			setClientUseTick(elapsed + 1);
			// 有些物品的 onUseTick 会在客户端自己喷「固定颜色」的粒子（灾变献祭者的 masseffectParticle
			// 就是普通 FLAME），会把兼容层按形态算出来的灵魂火焰粒子盖掉。这类物品由
			// {@link GolemUseItemHook#SKIP_USE_TICK} 跳过，粒子统一由兼容层生成。
			// 注意：onUseTick 的门用的是 SKIP_USE_TICK（专门为「客户端 onUseTick 会喷自己的粒子/重复逻辑」留的 tag，当前为空），
			// 不能用 SKIP_INVENTORY_TICK —— 射线枪 / 方铅护手在那个 tag 里，会把客户端 onUseTick 一起跳过：
			// 射线枪的 setRayPosition 只在 onUseTick 客户端分支里 → RayX/Y/Z 停在旧值/0 → 光束端点被「锚定」。
			if (!stack.is(MGTagGen.SKIP_USE_TICK)) {
				stack.getItem().onUseTick(golem.level(), golem, stack, stack.getUseDuration() - elapsed);
			}
			// 由 MobWeaponAPI 的 UseTime 动画系统接管的物品（灾变弓、AC 恐惧之弓 / 射线枪 / 方铅护手）
			// 除外：它们的 {@code UseTime} 由那套系统统一推进（服务端）+ 每 tick / 渲染帧对齐（客户端），
			// 这里再 tick 一遍就是多个写入者，{@code PrevUseTime} 与 {@code UseTime} 会被反复拉开 → 模型高频抖动。
			if (!stack.is(MGTagGen.SKIP_INVENTORY_TICK) && !UseTimeAnimationRegistry.isManaged(stack)) {
				stack.getItem().inventoryTick(stack, golem.level(), golem, 0, true);
			}
		} else if (getClientWasUsing()) {
			// 服务端停止使用：触发 releaseUsing，客户端算出的充能消耗才会随 UpdateItemTagMessage 发回服务端。
			// 此时同步字段已归零，getUsedItemHand() 会退回主手，必须用停止前记录的手。
			ItemStack last = golem.getItemInHand(getClientLastUseHand());
			if (!last.isEmpty()) {
				last.getItem().releaseUsing(last, golem.level(), golem, 0);
			}
		}
		setClientWasUsing(using);
		for (GolemUseItemHook.Handler handler : GolemUseItemHook.HANDLERS) {
			handler.onItemUsePoseTick(golem);
		}
	}

	default void tickServerUsingItem() {
		var golem = asGolem();
		if (!golem.isUsingItem()) return;
		var aimTarget = golem.getTarget();
		if (aimTarget != null && aimTarget.isAlive()) {
			var eye = golem.getEyePosition();
			var to = aimTarget.position().add(0, aimTarget.getBbHeight() * 0.5, 0).subtract(eye);
			float wantYaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
			float wantPitch = (float) -(Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG);
			golem.setYRot(wantYaw);
			golem.yBodyRot = wantYaw;
			golem.yHeadRot = wantYaw;
			golem.setXRot(Mth.clamp(wantPitch, -90.0F, 90.0F));
		}
	}
}
