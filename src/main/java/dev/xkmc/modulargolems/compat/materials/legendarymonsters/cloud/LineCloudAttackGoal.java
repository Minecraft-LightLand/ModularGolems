package dev.xkmc.modulargolems.compat.materials.legendarymonsters.cloud;

import dev.xkmc.modulargolems.compat.materials.legendarymonsters.LMProxy;
import dev.xkmc.modulargolems.compat.materials.legendarymonsters.armor.LMArmorHelper;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.BackstepHelper;
import dev.xkmc.modulargolems.content.modifier.special.BaseChargedRangedGoal;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import dev.xkmc.modulargolems.util.GolemCombatHelper;
import dev.xkmc.modulargolems.util.GolemTargetUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 一字落云：沿傀儡到目标的方向，每隔 {@link #DROP_GAP} tick 降下一团云，云落地后炸开。
 * <p>
 * 云只做视觉，伤害由这里结算：CloudEntity 会把爆炸范围内的所有生物都打一遍、只跳过施法者，
 * 把傀儡设成 owner 就会连友军和主人的宠物一起打。所以云以无主形式生成，命中判定走
 * {@link GolemTargetUtil#canTarget}。
 */
public class LineCloudAttackGoal extends BaseChargedRangedGoal {

	/** 相邻两团云的下落间隔（tick）。 */
	private static final int DROP_GAP = 2;
	/** 云从生成到落地所需的 tick，用来把视觉与结算对上。 */
	private static final int FALL_TICKS = 15;

	private final List<PendingDrop> pending = new ArrayList<>();
	private int dropped;
	private double baseX, baseZ, dirX, dirZ, topY;

	private record PendingDrop(double x, double y, double z, int ticksLeft) {
	}

	public LineCloudAttackGoal(AbstractGolemEntity<?, ?> golem, int lv) {
		super(LineCloudModifier.cooldownFor(lv), LineCloudModifier.MIN_RANGE, LineCloudModifier.MAX_RANGE, golem, lv);
	}

	@Override
	protected int castLength() {
		return DROP_GAP * LineCloudModifier.CLOUD_COUNT;
	}

	@Override
	protected void onCastStart(LivingEntity target) {
		dropped = 0;
		pending.clear();
		// 远程发射类：云列从施法者自身发出，不锚到坐骑。
		baseX = golem.getX();
		baseZ = golem.getZ();
		topY = target.getBoundingBox().maxY;
		double ldx = target.getX() - baseX, ldz = target.getZ() - baseZ;
		double llen = Math.sqrt(ldx * ldx + ldz * ldz);
		if (llen < 1.0E-4) { dirX = 1.0; dirZ = 0.0; } else { dirX = ldx / llen; dirZ = ldz / llen; }
	}

	@Override
	protected void tickCast(LivingEntity target) {
		if (castTicks % DROP_GAP == 0) {
			dropOne();
			commitCast();
		}
	}

	@Override
	protected void tickAlways() {
		tickPending();
	}

	@Override
	public boolean canContinueToUse() {
		return super.canContinueToUse() || !pending.isEmpty();
	}

	@Override
	protected void onCastStop() {
		pending.clear();
	}

	private void dropOne() {
		LivingEntity target = golem.getTarget();
		if (target == null) return;
		double dist = LineCloudModifier.CLOUD_START + dropped * LineCloudModifier.CLOUD_STEP;
		double x = baseX + dirX * dist;
		double z = baseZ + dirZ * dist;
		double y = topY + LineCloudModifier.CLOUD_HEIGHT;
		LMProxy.spawnCloudGolemCloud(x, y, z, golem.level());
		Vec3 floor = EarthquakeHelper.findFloor(golem.level(), new Vec3(x, topY, z), 16);
		double ground = floor != null ? floor.y : topY;
		pending.add(new PendingDrop(x, ground, z, FALL_TICKS));
		dropped++;
	}

	private void tickPending() {
		if (pending.isEmpty()) return;
		Iterator<PendingDrop> it = pending.iterator();
		List<PendingDrop> keep = new ArrayList<>();
		while (it.hasNext()) {
			PendingDrop d = it.next();
			int left = d.ticksLeft() - 1;
			if (left <= 0) settle(d);
			else keep.add(new PendingDrop(d.x(), d.y(), d.z(), left));
		}
		pending.clear();
		pending.addAll(keep);
	}

	private void settle(PendingDrop d) {
		float atk = GolemCombatHelper.getAttackDamage(golem);
		var src = golem.damageSources().mobAttack(golem);
		float mult = LMArmorHelper.cloudHelmetMult(golem);
		double r = LineCloudModifier.CLOUD_RADIUS;
		AABB box = new AABB(d.x() - r, d.y() - 1, d.z() - r, d.x() + r, d.y() + 3, d.z() + r);
		for (LivingEntity e : golem.level().getEntitiesOfClass(LivingEntity.class, box)) {
			if (!GolemTargetUtil.canTarget(golem, e)) continue;
			if (e.distanceToSqr(d.x(), e.getY(), d.z()) > r * r) continue;
			GolemCombatHelper.meleeHit(golem, e, src, atk * LineCloudModifier.CLOUD_DAMAGE * mult);
		}
	}

	/** 一阶段（>65% 生命）才开放，对应 Boss state20 只在非 angry 状态使用；穿浮云胸甲时不受此限。 */
	@Override
	public boolean canUse() {
		return LMArmorHelper.cloudFirstPhaseSkill(golem) && super.canUse();
	}

	@Override
	protected BackstepHelper backstep() {
		return new BackstepHelper(golem, BackstepHelper.DEFAULT_DISTANCE, BackstepHelper.DEFAULT_HEIGHT);
	}

	@Override
	protected double getLeapRange() {
		return BackstepHelper.DEFAULT_LEAP_RANGE;
	}

}
