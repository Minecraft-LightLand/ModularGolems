package dev.xkmc.modulargolems.compat.materials.alexscaves.modifier;

import com.github.alexmodguy.alexscaves.client.particle.ACParticleRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.content.modifier.special.ChargeHelper;
import dev.xkmc.modulargolems.util.SkillSound;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;

import java.util.function.BiConsumer;

public class CandyDashModifier extends GolemModifier implements ChargeHelper.Modifier {

	public static final int COOLDOWN = 100;
	/** 冲刺最长持续 tick。 */
	public static final int MAX_TICKS = 60;
	/** 寻找冲锋目标的最大距离（格）。 */
	public static final double MAX_RANGE = 15;
	/** 施放的最小距离（格）；0 表示不限制。 */
	public static final int MIN_RANGE = 0;
	public static final float BASE_DAMAGE = 7.0F;
	public static final double FOCAL_OFFSET = 1.0D;
	public static final double FOCAL_RANGE_SQR = 7.0D;
	public static final float KNOCKBACK = 2.0F;
	/**
	 * 冲锋撞飞的水平推力，比 {@link ChargeHelper#CHARGE_FORWARD_PUSH}（0.5）大一倍。
	 * <p>
	 * 糖果冲刺是「一路撞飞」的定位，不像其它冲锋那样附带普攻击退，
	 * 所以靠这一份前推撑手感；用默认值会显得只是轻轻碰了一下。
	 */
	public static final double CHARGE_PUSH = 1.0D;
	private static final int RING_INTERVAL = 3;

	public CandyDashModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	public static Vec3 flatDir(Vec3 dir) {
		Vec3 flat = new Vec3(dir.x, 0, dir.z);
		return flat.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : flat.normalize();
	}

	public static float chargeYaw(Vec3 dir) {
		Vec3 flat = flatDir(dir);
		return (float) (Mth.atan2(-flat.x, flat.z) * Mth.RAD_TO_DEG);
	}

	@Override
	public List<MutableComponent> getDetail(int v) {
		return List.of(Component.translatable(getDescriptionId() + ".desc", ChargeHelper.chargeReduction()).withStyle(ChatFormatting.GREEN));
	}

	public static Vec3 focalPoint(AbstractGolemEntity<?, ?> golem, Vec3 dir) {
		return golem.position().add(flatDir(dir).scale(FOCAL_OFFSET));
	}

	/**
	 * @param focal 冲锋焦点（实体中心前方一格）
	 * @param rangeSqr 命中半径平方，由调用方按体型放大
	 */
	public static float chargeDamage(Vec3 focal, LivingEntity target, double rangeSqr) {
		float dist = (float) target.distanceToSqr(focal);
		if (dist >= rangeSqr) return 0.0F;
		return BASE_DAMAGE + (BASE_DAMAGE - dist);
	}

	public static float chargeDamage(Vec3 focal, LivingEntity target) {
		return chargeDamage(focal, target, FOCAL_RANGE_SQR);
	}

	public static void knockBack(Vec3 focal, LivingEntity target) {
		target.knockback(KNOCKBACK, focal.x - target.getX(), focal.z - target.getZ());
	}

	public static void setDashFx(AbstractGolemEntity<?, ?> golem, Vec3 dir) {
		golem.setDashYaw(chargeYaw(dir));
	}

	public static void clearDashFx(AbstractGolemEntity<?, ?> golem) {
		golem.setDashYaw(Float.NaN);
	}

	/**
	 * 冲锋环：{@code CANDICORN_CHARGE} 这个粒子<b>本身就是一个环</b>
	 * （贴图 {@code alexscaves:sonar}，用四元数旋转一个 quad，靠 {@code getQuadSize} 随时间放大），
	 * 所以每次只生成一个，不要铺点。
	 * <p>
	 * 原版 {@code CandicornEntity} 传自己的实体 id，粒子在 {@code setOnHornPos()} 里
	 * 自己算到角上。傀儡不是 {@code CandicornEntity}，那条分支进不去，
	 * 粒子会停在生成点不动 —— 所以这里传 {@code -1}（不跟随），
	 * 位置改由我们自己按体型算好。每几 tick 补一个新的，
	 * 旧的按 {@code lifetime} 自行消散，冲刺一停就不再补，环自然消失。
	 */
	public static void spawnChargeRing(AbstractGolemEntity<?, ?> golem) {
		if (!golem.level().isClientSide || !golem.isDashing()) return;
		float yaw = golem.getDashYaw();
		// 照 CandicornEntity 的原调用：位置传实体原点，粒子自己在 setOnHornPos() 里
		// 算到「角上」（front = bbWidth + 0.8，高 = eyeHeight - 0.1）。
		// 但那段只在实体是 CandicornEntity 时生效，傀儡进不去 —— 所以位置改由我们
		// 按体型算好，效果等价。
		double front = golem.getBbWidth() + 0.8D;
		double height = golem.getBbHeight() * 0.5D;
		Vec3 pos = new Vec3(0, height, front)
				.yRot((float) Math.toRadians(-yaw)).add(golem.position());
		// 传傀儡自己的实体 id：粒子的尺寸写死在类内部，靠
		// CandicornChargeSizeMixin 在 getQuadSize 里按该实体体型放大。
		golem.level().addAlwaysVisibleParticle(ACParticleRegistry.CANDICORN_CHARGE.get(), true,
				pos.x, pos.y, pos.z, golem.getId(), 0.0F, yaw);
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(1, new CandyDashAttackGoal(entity, lv, this));
	}

	@Override
	public void onDamaged(AbstractGolemEntity<?, ?> entity, LivingDamageEvent event, int level) {
		if (CandyDashAttackGoal.isCharging(entity)) {
			event.setAmount(event.getAmount() * ChargeHelper.CHARGE_DAMAGE_MULT);
		}
	}

	@Override
	public void onClientTick(AbstractGolemEntity<?, ?> golem, int level) {
		if (golem.tickCount % RING_INTERVAL != 0) return;
		// 只在「实际冲锋的实体」上画环。
		// onClientTick 是对每个实体自身调用的，乘客身上的 modifier 也会跑；
		// 而冲锋真正发生在最底层坐骑上，所以乘客这边必须跳过，
		// 否则环会画在乘客身上，且乘客的 DASH_YAW 不会像坐骑那样被清除 → 环一直留着。
		AbstractGolemEntity<?, ?> anchor = golem;
		while (anchor.getVehicle() instanceof AbstractGolemEntity<?, ?> up) anchor = up;
		if (anchor != golem) return;
		spawnChargeRing(golem);
	}

	@Override
	public void setCharging(ChargeHelper.Instance ins, boolean on) {
		ins.owner().setTransientFlag(CandyDashAttackGoal.KEY_ACTIVE, on);
		// DASH_YAW 是渲染状态，必须写在真正冲锋的实体上（坐骑），
		// 否则 spawnChargeRing 读不到、或读到乘客残留的值。
		if (on) {
			setDashFx(ins.anchor(), ins.anchor().getLookAngle());
		} else {
			clearDashFx(ins.anchor());
		}
	}

	@Override
	public void performCharge(ChargeHelper.Instance ins) {
		// 乘客释放时落点在坐骑身上：特效跟 anchor。
		SkillSound.playCharge(ins.anchor(), ACSoundRegistry.CANDICORN_CHARGE_START.get(), 1.0F, 1.0F);
	}

	@Override
	public void tickCharge(ChargeHelper.Instance ins) {
		// 拖尾/音效跟 anchor（乘客释放时在坐骑身上）。
		var anchor = ins.anchor();
		setDashFx(anchor, anchor.getLookAngle());
		if (anchor.tickCount % 12 == 0) {
			SkillSound.playChargeOnly(anchor, ACSoundRegistry.CANDICORN_GALLOP.get(), 0.6F, 1.0F);
		}
	}

	@Override
	public void endCharge(ChargeHelper.Instance ins) {
		// 清除拖尾跟 anchor（乘客释放时在坐骑身上）。
		clearDashFx(ins.anchor());
	}

	@Override
	public boolean hasChargeParticle() {
		return false;
	}

	@Override
	public int getCooldown(AbstractGolemEntity<?, ?> golem, int lv) {
		return COOLDOWN;
	}

	@Override
	public double getChargeDistance(AbstractGolemEntity<?, ?> golem, int lv) {
		return 12;
	}

	@Override
	public float chargeDamage(ChargeHelper.Instance ins, LivingEntity target) {
		// focal point 必须取实际冲锋的实体（anchor）：乘客释放时 owner 是乘客，
		// 用它的位置算距离会永远打不到人 —— 表现就是「撞上去没有击飞」。
		var anchor = ins.anchor();
		// 命中半径按体型放大：焦点固定在「中心前方一格」，
		// 大型傀儡的碰撞箱宽度远大于默认的 2.65 格，贴着打也会判定不到。
		double range = Math.max(FOCAL_RANGE_SQR, Math.pow(anchor.getBbWidth() * 0.5 + 1.5, 2));
		return chargeDamage(focalPoint(anchor, anchor.getLookAngle()), target, range);
	}

	@Override
	public double getChargePush() {
		return CHARGE_PUSH;
	}

	// 不再额外 knockBack：通用推力（getChargePush）已经负责击退，
	// 两处都做会让目标被推两次、方向和力度都不可控。

}
