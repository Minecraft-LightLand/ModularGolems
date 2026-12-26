package dev.xkmc.modulargolems.compat.materials.legendarymonsters.obliterator;

import dev.xkmc.modulargolems.compat.materials.legendarymonsters.LMProxy;
import dev.xkmc.modulargolems.compat.materials.legendarymonsters.armor.LMArmorHelper;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.GolemFlags;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import dev.xkmc.modulargolems.content.modifier.special.GolemJumpAttackGoal;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.List;
import java.util.function.Consumer;

/**
 * 怒吼砸击（对应 Boss 的 state 9→10→11/12）：
 * 起手怒吼 + 推开周围实体 → 瞬移到目标上方 +10 → 砸落。
 * 落地造成 16 + 目标最大生命值 5% 的扇形伤害，并向锁定朝向的左右两侧各喷 6 颗等离子球
 * （等离子球伤害 8、无视护甲）。
 * <p>
 * <b>连跳写法照地狱浮现（{@code PyriumRaiseHellModifier}）</b>：落地后若二阶段且掷中
 * {@link #SECOND_SMASH_CHANCE}，{@link #getCoolDown} 在「连跳窗口」内返回 0，
 * 大跳 Goal 立刻可以再起跳 —— 不需要额外的状态机去「请求」下一次。
 * <ul>
 *   <li>{@link #KEY_CHAIN}：本次连跳已落地几次（0 = 未开始）；</li>
 *   <li>{@link #KEY_LAST}：上次落地的 gameTime，用于判定窗口是否还开着；</li>
 *   <li>冷却从<b>最后一次落地</b>开始计时 —— 全部放完才进冷却。</li>
 * </ul>
 * <b>不能用「把时间戳写到未来」来锁定冷却</b>：{@code EarthquakeHelper.isValid} 判据是
 * {@code last + coolDown < now || last > now}，未来时间戳本身就代表「可用」，会变成无限连跳；
 * 且 {@code GolemJumpAttackGoal} 在 {@code performEarthQuake} 之后还会调 {@code Instance#addCD()}
 * 覆盖时间戳，在 {@code performEarthQuake} 里写时间戳无效。
 * <p>
 * 湮灭浩劫已并入本技能：连跳结束后若生命值低于 {@link #NUKE_HEALTH} 比例，继续播放多段连环核爆，
 * 写法与灾变腾炎「飞跃猛击落地接烈焰轰击」一致。
 */
public class ObliteratorJumpGroundChargeModifier extends GolemModifier implements EarthquakeHelper.Modifier {

	public static final int COOLDOWN = 200;
	/** 湮灭浩劫（后半段）解锁的生命阈值（Boss 的 canUltimate 要求三阶段，即 Crackiness.HIGH = 30%）。 */
	public static final float NUKE_HEALTH = LMArmorHelper.PHASE_THREE;
	/** 坠落后再次瞬移砸落的概率（每次落地都独立掷一次）。 */
	public static final float SECOND_SMASH_CHANCE = 0.5F;
	/** 最多落地几次（首段 + 一次补段）。 */
	public static final int MAX_CHAIN = 2;
	/**
	 * 连跳窗口（tick）：距上次落地超过它就不再视为同一次连跳，立刻回到正常冷却。
	 * <p>
	 * 必须大于「一次起跳→落地」的耗时，又要在停手后尽快关窗；
	 * 否则首次砸地后目标丢失 / 收手时冷却不会开始。
	 */
	public static final int CHAIN_WINDOW = 40;
	/** 浩劫窗口长度（tick）。 */
	private static final int NUKE_WINDOW = 110;

	private static final String KEY_CAST_YAW = "ObliteratorRoarCastYaw";
	/** 本次连跳已落地几次。 */
	private static final String KEY_CHAIN = "ObliteratorRoarChain";
	/** 上次落地的 gameTime。 */
	private static final String KEY_LAST = "ObliteratorRoarLast";
	/** 本次落地是否允许继续连跳（落地时掷骰决定，供 getCoolDown 查询）。 */
	private static final String KEY_CAN_CHAIN = "ObliteratorRoarCanChain";
	private static final String KEY_NUKE_X = "ObliteratorNukeX";
	private static final String KEY_NUKE_Z = "ObliteratorNukeZ";
	/** 浩劫进行中的剩余 tick（>0 表示正在播放）；与连跳互斥。 */
	private static final String KEY_NUKE_TICKS = "ObliteratorNukeTicks";

	public ObliteratorJumpGroundChargeModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterFlag(Consumer<GolemFlags> addFlag) {
		addFlag.accept(GolemFlags.EARTH_QUAKE);
	}

	@Override
	public void onHurt(AbstractGolemEntity<?, ?> entity, LivingHurtEvent event, int level) {
		if (EarthquakeHelper.isLeaping(entity)) event.setAmount(event.getAmount() * EarthquakeHelper.LEAP_DAMAGE_MULT);
	}

	@Override
	public void performJump(AbstractGolemEntity<?, ?> golem, int lv) {
		// 起手：怒吼 + 推开周围实体 + 记录朝向
		float castYaw = LMProxy.roarSmashLeap(golem);
		golem.getPersistentData().putFloat(KEY_CAST_YAW, castYaw);
		if (golem.getControllingPassenger() instanceof Player) {
			// 照末影守卫犬形跳跃：玩家骑乘时直接瞬移到目标上方 / 朝视线前方，而不是普通起跳
			LivingEntity target = golem.getTarget();
			if (target != null && target.isAlive() && golem.predicateTarget(target)) {
				golem.teleportTo(target.getX(), target.getY() + 10, target.getZ());
			} else {
				Vec3 look = golem.getLookAngle();
				Vec3 flat = new Vec3(look.x, 0, look.z);
				if (flat.lengthSqr() < 1e-8) flat = new Vec3(0, 0, 1);
				flat = flat.normalize();
				golem.teleportTo(golem.getX() + flat.x * 8, golem.getY() + 8, golem.getZ() + flat.z * 8);
			}
			golem.setDeltaMovement(0, 0, 0);
		} else {
			EarthquakeHelper.performDefaultJump(golem);
		}
		golem.hasImpulse = true;
	}

	@Override
	public boolean useServerJump() {
		return true;
	}

	@Override
	public void performEarthQuake(AbstractGolemEntity<?, ?> golem, int level) {
		// 乘客释放时落点在坐骑身上：坐标/朝向/粒子跟 anchor，属性仍用 golem。
		var anchor = EarthquakeHelper.Modifier.anchorOf(golem);
		// castYaw 存在施法者 golem 上（performJump 里写的），读也从 golem 读。
		float castYaw = golem.getPersistentData().getFloat(KEY_CAST_YAW);
		LMProxy.spawnObliteratorRoarSmashLanding(golem, anchor, level, castYaw);
		var data = golem.getPersistentData();
		int chain = data.getInt(KEY_CHAIN) + 1;
		data.putInt(KEY_CHAIN, chain);
		data.putLong(KEY_LAST, golem.level().getGameTime());
		// 「再次释放」在湮灭浩劫之前：50% 概率再跳一次，不看生命值
		// （原 boss randomizeNextRoarTeleportSmashType(2)）。
		boolean canChain = chain < MAX_CHAIN
				&& golem.getRandom().nextFloat() < SECOND_SMASH_CHANCE;
		data.putBoolean(KEY_CAN_CHAIN, canChain);
		// 这一下已经是最后一下（不再连跳）：才按生命值（或湮灭胸甲）决定是否接「湮灭浩劫」。
		if (!canChain && LMArmorHelper.obliteratorPhaseThree(golem)) {
			startNuke(golem, anchor, level);
		}
	}

	/** 开启湮灭浩劫：记录落点与朝向，tick 由 {@link #onAiStep} 推进。 */
	private void startNuke(AbstractGolemEntity<?, ?> golem, AbstractGolemEntity<?, ?> anchor, int level) {
		var data = golem.getPersistentData();
		data.putInt(KEY_NUKE_TICKS, 1);
		data.putDouble(KEY_NUKE_X, anchor.getX());
		data.putDouble(KEY_NUKE_Z, anchor.getZ());
		data.putFloat(KEY_CAST_YAW, anchor.getYRot());
		LMProxy.spawnObliteratorUltimateQuake(golem, anchor, level);
	}

	/**
	 * 冷却：<b>连跳窗口内返回 0</b>（落地即可再跳），否则返回 {@link #COOLDOWN}。
	 * <p>
	 * 纯查询，不改状态 —— 它会被 {@code findInstance} / {@code isValid} 高频调用，
	 * 在里面写数据会把连跳计数搞乱。
	 */
	@Override
	public int getCoolDown(AbstractGolemEntity<?, ?> golem, int lv) {
		var data = golem.getPersistentData();
		// 浩劫进行中：整招还没结束，不再起跳。
		if (data.getInt(KEY_NUKE_TICKS) > 0) return COOLDOWN;
		if (!data.getBoolean(KEY_CAN_CHAIN)) return COOLDOWN;
		if (data.getInt(KEY_CHAIN) >= MAX_CHAIN) return COOLDOWN;
		// 距上次落地超过窗口 → 本次连跳已中止（目标丢失 / 收手 / 回收），立刻进入冷却。
		// <b>只在站在地上时判</b>：大跳滞空（撞墙、落水、被击飞、撞上 JUMP_MAX_TIME）可能
		// 偶发超过 CHAIN_WINDOW，那段时间不算「停手」，否则会把连跳计数清零 → 落地又从第 1 段起
		// → 偶发连跳超过 MAX_CHAIN。
		if (golem.onGround() && golem.level().getGameTime() - data.getLong(KEY_LAST) > CHAIN_WINDOW) {
			return COOLDOWN;
		}
		return 0;
	}

	/**
	 * 「施放中」：第一次落地之后、连跳结束之前（{@code getCoolDown == 0} 的连跳窗口内），
	 * 包括第二段起跳/滞空的整个过程。第一次起跳之前仍是「准备中」
	 * （由 {@link GolemJumpAttackGoal#isPreparing} 报告）。
	 */
	@Override
	public boolean isCasting(AbstractGolemEntity<?, ?> golem) {
		return getCoolDown(golem, 0) == 0;
	}

	@Override
	public double getEarthquakeRangeSqr(AbstractGolemEntity<?, ?> golem, LivingEntity target, int lv) {
		return 25 * 25;
	}

	/**
	 * 每 tick 推进：连跳状态的清理 + 湮灭浩劫的时间轴。
	 * <p>
	 * 连跳计数必须在这里归零：{@link #getCoolDown} 在 {@code chain >= MAX_CHAIN} 时返回冷却，
	 * 若计数不清，冷却结束后仍会被判为「已放满」而永远放不出来。
	 */
	@Override
	public void onAiStep(AbstractGolemEntity<?, ?> golem, int level) {
		if (golem.level().isClientSide()) return;
		var data = golem.getPersistentData();
		tickChain(golem, data);
		int nuke = data.getInt(KEY_NUKE_TICKS);
		if (nuke > 0) tickNuke(golem, level, data, nuke);
	}

	private void tickChain(AbstractGolemEntity<?, ?> golem, CompoundTag data) {
		int chain = data.getInt(KEY_CHAIN);
		if (chain <= 0) return;
		long gap = golem.level().getGameTime() - data.getLong(KEY_LAST);
		// 冷却已走完 → 计数归零，下一轮重新从首段开始。
		//
		// <b>不要在这里按 gap > CHAIN_WINDOW 清计数</b>：那样「停手窗口」在滞空期间也照样计时 ——
		// 大跳的滞空（撞墙 / 落水 / 被击飞 / 撞 JUMP_MAX_TIME）偶发会超过 CHAIN_WINDOW(40)，
		// 于是连跳计数被清零、落地又从第 1 段开始 → 偶发连跳超过 MAX_CHAIN。
		// 「停手超时」只在 getCoolDown 里、且只在 golem.onGround() 时才判。
		if (gap > COOLDOWN) {
			data.putInt(KEY_CHAIN, 0);
			data.putBoolean(KEY_CAN_CHAIN, false);
		}
	}

	private void tickNuke(AbstractGolemEntity<?, ?> golem, int level, CompoundTag data, int ticks) {
		var anchor = EarthquakeHelper.Modifier.anchorOf(golem);
		float castYaw = data.getFloat(KEY_CAST_YAW);
		if (ticks >= 2 && ticks <= 21) LMProxy.obliteratorPull(golem);
		if (ticks == 48) LMProxy.obliteratorUltimateHit1(golem, level);
		if (ticks == 80) LMProxy.obliteratorUltimateHit2(golem, level);
		double nx = data.getDouble(KEY_NUKE_X);
		double nz = data.getDouble(KEY_NUKE_Z);
		if (ticks >= 60 && ticks <= 78 && ticks % 2 == 0) {
			LMProxy.obliteratorNukeRing(golem, level, (ticks - 60) / 2 * 2 + 2, true, nx, nz, castYaw);
		}
		if (ticks >= 80 && ticks <= 98 && ticks % 2 == 0) {
			LMProxy.obliteratorNukeRing(golem, level, (ticks - 80) / 2 * 2 + 2, false, nx, nz, castYaw);
		}
		if (ticks == 105) LMProxy.obliteratorTeleportBehind(golem, -4.0);
		data.putInt(KEY_NUKE_TICKS, ticks >= NUKE_WINDOW ? 0 : ticks + 1);
	}

	@Override
	public List<MutableComponent> getDetail(int v) {
		return List.of(Component.translatable(getDescriptionId() + ".desc",
				LMArmorHelper.pct(SECOND_SMASH_CHANCE), EarthquakeHelper.leapReduction(),
				LMArmorHelper.pct(NUKE_HEALTH)).withStyle(ChatFormatting.GREEN));
	}

}
