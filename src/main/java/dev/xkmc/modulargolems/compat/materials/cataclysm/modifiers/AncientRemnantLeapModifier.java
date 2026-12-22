package dev.xkmc.modulargolems.compat.materials.cataclysm.modifiers;

import com.github.L_Ender.cataclysm.entity.projectile.EarthQuake_Entity;
import dev.xkmc.cataclysm_mux.GolemCataProxy;
import dev.xkmc.modulargolems.compat.materials.cataclysm.armor.CataArmorHelper;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.GolemFlags;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import dev.xkmc.modulargolems.util.GolemCombatHelper;
import java.util.Comparator;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;

import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import dev.xkmc.modulargolems.util.GolemTargetUtil;

public class AncientRemnantLeapModifier extends GolemModifier implements EarthquakeHelper.Modifier {
	public static final int COOLDOWN = 200;
	/** 起跳可及的最大水平距离（格）。 */
	public static final int MAX_RANGE = 25;

	/** 同波次后续冲击波的伤害倍率（15%）。 */
	public static final float SHOCKWAVE_REPEAT_MULT = 0.15F;

	/** 同波次后续冲击波倍率的百分比文本（供 tooltip 的 %s 占位符使用）。 */
	public static String shockwaveRepeatPct() {
		return Math.round(SHOCKWAVE_REPEAT_MULT * 100) + "%";
	}

	private static final String KEY_SHOCKWAVE_GROUPS = "AncientRemnantLeapShockwaveGroups";

	/** 冲击波实体上记录的批次 id（写在 {@code getPersistentData()} 里）。 */
	private static final String TAG_SHOCKWAVE_GROUP = "AncientRemnantLeapShockwaveGroup";

	/** 收拢本批冲击波的扫描半径（格）。冲击波寿命 60 tick、每 tick 0.55 格，最远约 33 格。 */
	private static final int SHOCKWAVE_SCAN_RADIUS = 64;

	/**
	 * 开批后收拢成员的 tick 数。
	 * <p>
	 * 冲击波是 {@code performEarthQuake} 里同步生成的，正常情况下当 tick 就能认领；留几 tick 余量，
	 * 免得新实体还没进实体索引时漏认。
	 */
	private static final int SHOCKWAVE_BIND_TICKS = 3;

	/** 成员全部消失后的宽限（tick）。 */
	private static final int SHOCKWAVE_EMPTY_GRACE = 10;

	/** 单个批次的安全上限（tick）：只兜住「某道冲击波卡住不消失」这种异常。 */
	private static final int SHOCKWAVE_SAFETY_TICKS = 200;

	/**
	 * 一次尾骨震击放出的那一批冲击波。
	 * <p>
	 * 每次施放都新开一批，成员在<b>施放当 tick</b>由 {@link #bindNewShockwaves} 绑定（批次 id 写在实体
	 * 持久化数据里）。之后命中靠实体上的 id 找回本批记账，所以两次施放互不影响。
	 */
	private static final class ShockwaveGroup {
		private final int id;
		private final long start;
		/** 本批冲击波的实体 id。 */
		private final Set<Integer> members = new HashSet<>();
		/** 本批里已经吃满伤害的目标 id（第二次起伤害降到 15%）。 */
		private final Set<Integer> damaged = new HashSet<>();
		/** 本批里已经吃满击退的目标 id（第二次起击退降到 15%）。 */
		private final Set<Integer> knocked = new HashSet<>();
		/** 认领成员的截止时间（gameTime）；之后只做存活清理。 */
		private final long bindUntil;
		/** 最后一次「成员非空」的时间。 */
		private long lastSeen;

		private ShockwaveGroup(int id, long now) {
			this.id = id;
			this.start = now;
			this.bindUntil = now + SHOCKWAVE_BIND_TICKS;
			this.lastSeen = now;
		}
	}

	/** 一个傀儡身上所有还没打完的冲击波批次，最新的在末尾。 */
	private static final class ShockwaveGroups {
		private final List<ShockwaveGroup> groups = new ArrayList<>();
		private int nextId = 1;

		private ShockwaveGroup start(long now) {
			ShockwaveGroup group = new ShockwaveGroup(nextId++, now);
			groups.add(group);
			return group;
		}

		private ShockwaveGroup get(int id) {
			for (ShockwaveGroup group : groups) {
				if (group.id == id) return group;
			}
			return null;
		}
	}

	private static ShockwaveGroups groupsOf(AbstractGolemEntity<?, ?> golem) {
		ShockwaveGroups groups = golem.getTransientState(KEY_SHOCKWAVE_GROUPS);
		if (groups == null) {
			groups = new ShockwaveGroups();
			golem.setTransientState(KEY_SHOCKWAVE_GROUPS, groups);
		}
		return groups;
	}

	/** 一次尾骨震击起手：开一批新批次。 */
	private static ShockwaveGroup startShockwaveGroup(AbstractGolemEntity<?, ?> golem) {
		return groupsOf(golem).start(golem.level().getGameTime());
	}

	/**
	 * 把这次施放刚生成的冲击波绑定到本批次。
	 * <p>
	 * 只认领<b>还没被任何批次认领</b>的那些，所以上一批的残留不会被吸进这一批。
	 */
	private static void bindNewShockwaves(AbstractGolemEntity<?, ?> golem, ShockwaveGroup group) {
		Level level = golem.level();
		var box = golem.getBoundingBox().inflate(SHOCKWAVE_SCAN_RADIUS);
		for (EarthQuake_Entity quake : level.getEntitiesOfClass(EarthQuake_Entity.class, box, e -> e.getOwner() == golem)) {
			if (quake.getPersistentData().contains(TAG_SHOCKWAVE_GROUP)) continue;
			quake.getPersistentData().putInt(TAG_SHOCKWAVE_GROUP, group.id);
			group.members.add(quake.getId());
		}
	}

	/**
	 * 每 tick 维护本傀儡的冲击波批次：开批后的几 tick 内认领成员，之后只剔除已经不在场上的成员；
	 * 成员全部消失（并过了宽限）就整批移除。
	 */
	public static void tickShockwaveGroups(AbstractGolemEntity<?, ?> golem) {
		ShockwaveGroups groups = golem.getTransientState(KEY_SHOCKWAVE_GROUPS);
		if (groups == null) return;
		Level level = golem.level();
		long now = level.getGameTime();
		groups.groups.removeIf(group -> {
			if (now - group.start > SHOCKWAVE_SAFETY_TICKS) return true;
			if (now <= group.bindUntil) bindNewShockwaves(golem, group);
			group.members.removeIf(id -> !entityAlive(level, id));
			if (!group.members.isEmpty()) {
				group.lastSeen = now;
				return false;
			}
			return now - group.lastSeen > SHOCKWAVE_EMPTY_GRACE;
		});
		if (groups.groups.isEmpty()) golem.setTransientState(KEY_SHOCKWAVE_GROUPS, null);
	}

	/** 该 id 的实体是否还在场上。区块卸载或已结算都会让它变成 false。 */
	private static boolean entityAlive(Level level, int id) {
		Entity e = level.getEntity(id);
		return e != null && !e.isRemoved();
	}

	/** 同批次：该目标是否已经被这批冲击波打满过一次伤害（第一次返回 false 并记下）。 */
	private static boolean isRepeatShockwaveHit(AbstractGolemEntity<?, ?> golem, DamageSource source, LivingEntity target) {
		ShockwaveGroup group = groupOf(golem, source == null ? null : source.getDirectEntity());
		if (group == null) return false;
		return !group.damaged.add(target.getId());
	}

	/**
	 * 同批次：该目标是否已经被这批冲击波打满过一次击退（第一次返回 false 并记下）。
	 * <p>
	 * 供 {@code EarthQuakeKnockbackMixin} 使用：无视无敌帧后同一批会有大量冲击波同时命中，
	 * 击退只让第一次吃满、后续乘 15%，避免叠加成超高击退。
	 */
	public static boolean isRepeatShockwaveKnockback(AbstractGolemEntity<?, ?> golem, Entity direct, LivingEntity target) {
		ShockwaveGroup group = groupOf(golem, direct);
		if (group == null) return false;
		return !group.knocked.add(target.getId());
	}

	/** 按冲击波实体上记录的批次 id 找回它所属的那一批。 */
	private static ShockwaveGroup groupOf(AbstractGolemEntity<?, ?> golem, Entity direct) {
		if (!(direct instanceof EarthQuake_Entity quake)) return null;
		ShockwaveGroups groups = golem.getTransientState(KEY_SHOCKWAVE_GROUPS);
		if (groups == null) return null;
		int id = quake.getPersistentData().getInt(TAG_SHOCKWAVE_GROUP);
		return id <= 0 ? null : groups.get(id);
	}

	public AncientRemnantLeapModifier(StatFilterType type, int maxLevel) {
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

	/**
	 * 远古金属护腿：尾骨震击生成的冲击波（{@code EarthQuake_Entity}）伤害也 +50%。
	 * 直接落地范围伤害（{@code mobAttack}）已在 performEarthQuake 里乘过，这里只对地震实体伤害再乘，避免重复。
	 * <p>
	 * 同一个目标被同波次（同一次尾骨震击）的后续冲击波命中时，伤害降到 15%。
	 */
	@Override
	public void onHurtTarget(AbstractGolemEntity<?, ?> entity, LivingHurtEvent event, int level) {
		if (!CataArmorHelper.ancientLegs(entity)) return;
		if (!GolemCataProxy.isEarthQuake(event.getSource())) return;
		float mult = 1f + CataArmorHelper.ANCIENT_LEGS_DAMAGE_BONUS;
		if (isRepeatShockwaveHit(entity, event.getSource(), event.getEntity())) mult *= SHOCKWAVE_REPEAT_MULT;
		event.setAmount(event.getAmount() * mult);
	}

	/**
	 * 远古金属护腿：尾骨震击的冲击波伤害无视目标的无敌帧。
	 * <p>
	 * 与其它『无视无敌帧』特性同一套路：在 {@code LivingAttackEvent}（onAttackTarget）里把
	 * {@code invulnerableTime} 清零，让本来被无敌帧挡下的后续冲击波也能结算。
	 */
	@Override
	public void onAttackTarget(AbstractGolemEntity<?, ?> entity, LivingAttackEvent event, int level) {
		if (!CataArmorHelper.ancientLegs(entity)) return;
		if (!GolemCataProxy.isEarthQuake(event.getSource())) return;
		event.getEntity().invulnerableTime = 0;
	}

	@Override
	public void onAiStep(AbstractGolemEntity<?, ?> golem, int level) {
		// 维护所有批次（与是否穿护腿无关）：批次何时结束只看成员还在不在场上，
		// 否则施放后把护腿换掉会让批次状态永远留在 transient state 里。
		tickShockwaveGroups(golem);
	}


	@Override
	public double getEarthquakeRangeSqr(AbstractGolemEntity<?, ?> golem, LivingEntity target, int lv) {
		return (double) MAX_RANGE * MAX_RANGE;
	}

	@Override
	public void performEarthQuake(AbstractGolemEntity<?, ?> golem, int lv) {
		// 乘客释放时落点在坐骑身上：坐标/范围/粒子跟 anchor，属性仍用 golem。
		var anchor = EarthquakeHelper.Modifier.anchorOf(golem);
		AncientRemnantChargeModifier.addChargeReduction(golem);
		var level = anchor.level();
		GolemCataProxy.remnantTailSlamSound(anchor);
		GolemCataProxy.screenShake(anchor, 30.0F);
		float atk = (float) golem.getAttributeValue(Attributes.ATTACK_DAMAGE);
		// 远古金属护腿：尾骨震击伤害 +50%
		float mult = CataArmorHelper.ancientLegsDamageMult(golem);
		var aabb = anchor.getBoundingBox().inflate(5, 3, 5);
		List<LivingEntity> list = new ArrayList<>();
		for (var e : level.getEntitiesOfClass(LivingEntity.class, aabb)) {
			if (!GolemTargetUtil.canTarget(golem, e)) continue;
			float dmg = (atk + Math.min(atk, e.getMaxHealth() * 0.05f)) * mult;
			GolemCombatHelper.meleeHit(golem, e, golem.damageSources().mobAttack(golem), dmg);
			EarthquakeHelper.launch(anchor, e, 0.6f);
			list.add(e);
		}
		int count = 22 + golem.getRandom().nextInt(8);
		// 远古金属护腿：冲击波按目标分配追踪——照 BurstRangedGoal#buildVolley 的 targets.get(i % n)：
		// 只有一个目标时全部追它，两个时各一半，没有目标时全部直行。
		if (CataArmorHelper.ancientLegs(golem)) {
			ShockwaveGroup group = startShockwaveGroup(golem);
			var targets = collectShockwaveTargets(golem);
			int n = targets.size();
			for (int i = 0; i < count; i++) {
				float angle = anchor.getYRot() + 90 + i * 360F / count;
				var dir = new Vec3(Math.cos(Math.toRadians(angle)), 0, Math.sin(Math.toRadians(angle)));
				LivingEntity target = n == 0 ? null : targets.get(i % n);
				GolemCataProxy.spawnEarthQuakeTracking(golem, anchor.position(), anchor.getYRot(), dir, target);
			}
			// 施放当 tick 就把这一批认下来。
			bindNewShockwaves(golem, group);
			return;
		}
		// 冲击波从 anchor 的坐标发出、朝向用显式角度（不再靠临时旋转实体）。
		for (int i = 0; i < count; i++) {
			float angle = anchor.getYRot() + 90 + i * 360F / count;
			GolemCataProxy.spawnEarthQuake(golem, anchor.position(), angle);
		}
	}

	/**
	 * 冲击波可以追踪的目标：落点附近还活着、可攻击的实体，按离傀儡由近到远排序。
	 * 主目标如果被落点砸死就不在列表里，剩下的就近目标仍会被追。
	 */
	private static List<LivingEntity> collectShockwaveTargets(AbstractGolemEntity<?, ?> golem) {
		var list = golem.level().getEntities(
				EntityTypeTest.forClass(LivingEntity.class),
				golem.getBoundingBox().inflate(32),
				e -> GolemTargetUtil.canTarget(golem, e));
		list.sort(Comparator.comparingDouble(golem::distanceToSqr));
		if (list.isEmpty()) {
			LivingEntity main = golem.getTarget();
			if (main != null && main.isAlive() && !main.isRemoved()) list.add(main);
		}
		return list;
	}

	@Override
	public int getCoolDown(AbstractGolemEntity<?, ?> golem, int lv) {
		// 远古金属胸甲：半血以下（或被胸甲钉在最终形态）时冷却减半
		return CataArmorHelper.ancientFastSkill(golem) ? COOLDOWN / 2 : COOLDOWN;
	}


	@Override
	public List<MutableComponent> getDetail(int v) {
		return List.of(Component.translatable(getDescriptionId() + ".desc",
				EarthquakeHelper.leapReduction(), CataArmorHelper.healthPct(CataArmorHelper.HALF_HEALTH)).withStyle(ChatFormatting.GREEN));
	}

}
