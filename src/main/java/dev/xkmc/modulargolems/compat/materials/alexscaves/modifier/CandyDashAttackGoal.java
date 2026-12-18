package dev.xkmc.modulargolems.compat.materials.alexscaves.modifier;

import dev.xkmc.modulargolems.content.modifier.special.BaseChargeGoal;

import dev.xkmc.modulargolems.util.GolemCombatHelper;
import com.github.alexmodguy.alexscaves.server.misc.ACSoundRegistry;
import dev.xkmc.modulargolems.compat.materials.cataclysm.CataCompatRegistry;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.ChargeHelper;
import dev.xkmc.modulargolems.util.GolemTargetUtil;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.util.SkillSound;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class CandyDashAttackGoal extends BaseChargeGoal {

	public static final String KEY_ACTIVE = "CandyDashCharging";
	private static final String KEY_TIME = "CandyDashChargeTime";

	private final AbstractGolemEntity<?, ?> golem;
	private Vec3 start, dir;
	private double total;
	private int ticks;
	private boolean blocked;

	public CandyDashAttackGoal(AbstractGolemEntity<?, ?> golem, int lv, ChargeHelper.Modifier mod) {
		super(mod, lv);
		this.golem = golem;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	public static boolean isCharging(AbstractGolemEntity<?, ?> golem) {
		return golem.isTransientFlag(KEY_ACTIVE);
	}

	@Override
	public boolean canUse() {
		return canUseCharge(golem, ChargeHelper.findChargeTarget(golem, CandyDashModifier.MAX_RANGE), CandyDashModifier.MIN_RANGE, CandyDashModifier.MAX_RANGE);
	}

	@Override
	public void start() {
		LivingEntity target = ChargeHelper.findChargeTarget(golem, CandyDashModifier.MAX_RANGE);
		// 同 IgnisChargeAttackGoal#start：canUse 与 start 之间目标可能已死
		if (target == null) {
			this.blocked = true;
			return;
		}
		this.ticks = 0;
		this.blocked = false;
		this.golem.getNavigation().stop();
		this.golem.setTransientFlag(KEY_ACTIVE, true);
		EarthquakeHelper.setBusy(this.golem, true);
		markUsed(golem);
		if (startBackstep(golem, target)) return;
		begin(target);
	}

	private void begin(LivingEntity target) {
		markCharging(golem);   // 真正冲出去：从这里起算「施放中」
		this.start = golem.position();
		this.dir = new Vec3(target.getX() - golem.getX(), 0, target.getZ() - golem.getZ()).normalize();
		this.total = golem.distanceTo(target) + 2;
		CandyDashModifier.setDashFx(golem, dir);
		SkillSound.playCharge(golem, ACSoundRegistry.CANDICORN_CHARGE_START.get(), 1.0F, 1.0F);
	}

	@Override
	public boolean canContinueToUse() {
		return canContinueCharge(golem, start, total, ticks, CandyDashModifier.MAX_TICKS, blocked);
	}

	@Override
	public void stop() {
		finishCharge(this.golem, KEY_ACTIVE);
		CandyDashModifier.clearDashFx(golem);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (tickBackstep()) return;
		if (pendingChargeTarget != null) {
			// 后撤步刚落地：重新占锁并开始冲锋
			LivingEntity t = pendingChargeTarget;
			pendingChargeTarget = null;
			this.ticks = 0;
			EarthquakeHelper.setBusy(golem, true);
			golem.setTransientFlag(KEY_ACTIVE, true);
			begin(t);
			return;
		}
		this.ticks++;
		if (this.ticks % 12 == 0) {
			SkillSound.playChargeOnly(golem, ACSoundRegistry.CANDICORN_GALLOP.get(), 0.6F, 1.0F);
		}
		if (!ChargeHelper.moveOneTick(golem, dir)) {
			this.blocked = true;
			return;
		}
		float bonus = 1F;
		if (golem.getItemBySlot(EquipmentSlot.CHEST).is(CataCompatRegistry.MONSTROSITY_CHESTPLATE.get()))
			bonus += MGConfig.COMMON.monstrosityChargeBonus.get().floatValue();
		Vec3 focal = CandyDashModifier.focalPoint(golem, dir);
		AABB aabb = golem.getBoundingBox().inflate(3.5D);
		var src = golem.damageSources().mobAttack(golem);
		for (var e : golem.level().getEntitiesOfClass(LivingEntity.class, aabb)) {
			if (!GolemTargetUtil.canTarget(golem, e) || e.isPassengerOfSameVehicle(golem)) continue;
			float dmg = CandyDashModifier.chargeDamage(focal, e);
			if (dmg <= 0) continue;
			boolean chargeHit = GolemCombatHelper.meleeHit(golem, e, src, dmg * bonus);
			if (!chargeHit) continue;
			SkillSound.playChargeHit(golem);
			// 与其他冲锋技能同一套击退：applyAttackKnockback 走攻击击退属性，
			// 再沿冲锋方向补一份前推。之前用 target.knockback() 是相对目标自身朝向的
			// 一次性推力，强度受击退抗性削减、且大型傀儡贴上去时常常推不动。
			// 推力用糖果专属的更大值：这一招的定位就是「撞飞」。
			ChargeHelper.pushChargeTarget(golem, e, dir, CandyDashModifier.CHARGE_PUSH);
		}
	}

}
