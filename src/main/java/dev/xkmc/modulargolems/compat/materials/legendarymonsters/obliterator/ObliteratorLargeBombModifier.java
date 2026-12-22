package dev.xkmc.modulargolems.compat.materials.legendarymonsters.obliterator;

import dev.xkmc.modulargolems.compat.materials.legendarymonsters.armor.LMArmorEffects;
import dev.xkmc.modulargolems.compat.materials.legendarymonsters.armor.LMArmorHelper;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.item.golem.GolemPart;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.miauczel.legendary_monsters.entity.AnimatedMonster.Projectile.AnnihilationBombEntity;
import net.miauczel.legendary_monsters.entity.AnimatedMonster.Projectile.SmallAnnihilationBombEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Single-target large bomb modifier (Obliterator).
 * Proxy spawns AnnihilationBombEntity once per attack.
 * Reference: TheObliteratorEntity state 6 / 55 shootAnnihilationBomb
 */
public class ObliteratorLargeBombModifier extends GolemModifier {

	/** 冷却（tick）。 */
	public static final int COOLDOWN = 200;
	/** 施放距离上限（格），对应 Boss 的 attackrange 24。 */
	public static final int MAX_RANGE = 24;
	/** 施放的最小距离（格）；0 表示不限制。 */
	public static final int MIN_RANGE = 0;

	/** 每级减半冷却（与湮灭炸弹一致）。 */
	public static int cooldownFor(int lv) {
		return Math.max(1, COOLDOWN >> (lv - 1));
	}

	private static final String KEY_BOMB_GROUPS = "LMObliteratorBombGroups";

	/** 炸弹实体上记录的批次 id（写在 {@code getPersistentData()} 里）。 */
	private static final String TAG_BOMB_GROUP = "LMObliteratorBombGroup";

	/** 扫描半径（格）。大弹最多飞 24 格，留足余量。 */
	private static final int BOMB_SCAN_RADIUS = 64;

	/**
	 * 分裂小弹的归属半径（格）。
	 * <p>
	 * 小弹是母弹爆炸那一刻在母弹位置上生成的，所以按「母弹最后一次存活位置」就近归属。
	 */
	private static final double BOMB_SPLIT_BIND_RADIUS = 8.0D;

	/** 母弹消失后，多久内冒出来的小弹仍算它的（tick）。 */
	private static final int BOMB_SPLIT_BIND_WINDOW = 20;

	/** 命中时找回来源批次用的查找半径（格）。炸弹命中必定贴着目标。 */
	private static final double BOMB_HIT_LOOKUP_RADIUS = 8.0D;

	/** 成员全部消失后的宽限（tick）。 */
	private static final int BOMB_WAVE_EMPTY_GRACE = 10;

	/** 单个批次的安全上限（tick）：只兜住「某枚炸弹卡住不消失」这种异常。 */
	private static final int BOMB_WAVE_SAFETY_TICKS = 200;

	/** LM 湮灭系伤害类型：{@code ModDamageTypes.ANNIHILATION} 实际注册为 {@code legendary_monsters:void}。 */
	private static final ResourceKey<DamageType> ANNIHILATION_DAMAGE =
			ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("legendary_monsters", "void"));

	/**
	 * 一次湮灭炸弹技能放出的那一批炸弹。
	 * <p>
	 * <b>每次施放都新开一批</b>：大弹在 {@link #startBombWave} 里打上批次 id，它爆炸分裂出的小弹由
	 * {@link #tickBombWaves} 按「母弹最后存活位置」认领到同一批。两次施放各自记账，互不影响。
	 */
	private static final class BombWaveGroup {
		private final int id;
		private final long start;
		/** 本批炸弹的实体 id。 */
		private final Set<Integer> members = new HashSet<>();
		/** 本批里已经命中过的目标 id（第二次起伤害降到 15%）。 */
		private final Set<Integer> hit = new HashSet<>();
		/** 最后一次「成员非空」的时间。 */
		private long lastSeen;
		/** 母弹最后一次存活时的位置（分裂小弹靠它认领）。 */
		@Nullable
		private Vec3 lastLargePos;
		/** 母弹最后一次存活的时间。 */
		private long lastLargeSeen = Long.MIN_VALUE;

		private BombWaveGroup(int id, long now) {
			this.id = id;
			this.start = now;
			this.lastSeen = now;
		}

		private boolean seen(int entityId) {
			return !hit.add(entityId);
		}
	}

	/** 一个傀儡身上所有还没打完的炸弹批次，最新的在末尾。 */
	private static final class BombWaveGroups {
		private final List<BombWaveGroup> groups = new ArrayList<>();
		private int nextId = 1;

		private BombWaveGroup start(long now) {
			BombWaveGroup group = new BombWaveGroup(nextId++, now);
			groups.add(group);
			return group;
		}

		@Nullable
		private BombWaveGroup get(int id) {
			for (BombWaveGroup group : groups) {
				if (group.id == id) return group;
			}
			return null;
		}

		@Nullable
		private BombWaveGroup newest() {
			return groups.isEmpty() ? null : groups.get(groups.size() - 1);
		}

		private boolean hasMember(int entityId) {
			for (BombWaveGroup group : groups) {
				if (group.members.contains(entityId)) return true;
			}
			return false;
		}
	}

	private static BombWaveGroups groupsOf(AbstractGolemEntity<?, ?> golem) {
		BombWaveGroups groups = golem.getTransientState(KEY_BOMB_GROUPS);
		if (groups == null) {
			groups = new BombWaveGroups();
			golem.setTransientState(KEY_BOMB_GROUPS, groups);
		}
		return groups;
	}

	/**
	 * 一次湮灭巨弹技能起手：新开一批，并把大弹本身绑进去。
	 * <p>
	 * 大弹在这里就带上批次 id，它之后分裂出的小弹落在同一批；上一批的残留不会被吸进来。
	 */
	public static void startBombWave(AbstractGolemEntity<?, ?> golem, Entity bomb) {
		BombWaveGroup group = groupsOf(golem).start(golem.level().getGameTime());
		bomb.getPersistentData().putInt(TAG_BOMB_GROUP, group.id);
		group.members.add(bomb.getId());
		group.lastLargePos = bomb.position();
		group.lastLargeSeen = golem.level().getGameTime();
	}

	/**
	 * 每 tick 维护本傀儡的所有炸弹批次：刷新母弹位置、认领分裂小弹、剔除已消失的成员；
	 * 成员全部消失（并过了宽限）就整批移除。
	 */
	public static void tickBombWaves(AbstractGolemEntity<?, ?> golem) {
		BombWaveGroups groups = golem.getTransientState(KEY_BOMB_GROUPS);
		if (groups == null) return;
		Level level = golem.level();
		long now = level.getGameTime();
		for (BombWaveGroup group : new ArrayList<>(groups.groups)) {
			if (now - group.start > BOMB_WAVE_SAFETY_TICKS) {
				groups.groups.remove(group);
				continue;
			}
			refreshLargePosition(level, group, now);
			bindSplitBombs(golem, group, now);
			group.members.removeIf(id -> !entityAlive(level, id));
			if (!group.members.isEmpty()) {
				group.lastSeen = now;
			} else if (now - group.lastSeen > BOMB_WAVE_EMPTY_GRACE) {
				groups.groups.remove(group);
			}
		}
		if (groups.groups.isEmpty()) golem.setTransientState(KEY_BOMB_GROUPS, null);
	}

	/** 记录本批母弹最后的位置，供分裂小弹归属。 */
	private static void refreshLargePosition(Level level, BombWaveGroup group, long now) {
		for (int id : group.members) {
			Entity e = level.getEntity(id);
			if (!(e instanceof AnnihilationBombEntity) || e.isRemoved()) continue;
			group.lastLargePos = e.position();
			group.lastLargeSeen = now;
		}
	}

	/**
	 * 把本批母弹爆炸分裂出的小弹认领进来。
	 * <p>
	 * 只认领<b>还没被任何批次认领</b>、且落在母弹最后位置附近的小弹，所以两次施放不会被互相吸走。
	 */
	private static void bindSplitBombs(AbstractGolemEntity<?, ?> golem, BombWaveGroup group, long now) {
		Vec3 origin = group.lastLargePos;
		if (origin == null || now - group.lastLargeSeen > BOMB_SPLIT_BIND_WINDOW) return;
		Level level = golem.level();
		var box = golem.getBoundingBox().inflate(BOMB_SCAN_RADIUS);
		double r2 = BOMB_SPLIT_BIND_RADIUS * BOMB_SPLIT_BIND_RADIUS;
		for (SmallAnnihilationBombEntity bomb : level.getEntitiesOfClass(SmallAnnihilationBombEntity.class, box, e -> e.getOwner() == golem)) {
			if (bomb.getPersistentData().contains(TAG_BOMB_GROUP)) continue;
			if (bomb.position().distanceToSqr(origin) > r2) continue;
			bomb.getPersistentData().putInt(TAG_BOMB_GROUP, group.id);
			group.members.add(bomb.getId());
		}
	}

	/** 该 id 的实体是否还在场上。区块卸载或已结算都会让它变成 false。 */
	private static boolean entityAlive(Level level, int id) {
		Entity e = level.getEntity(id);
		return e != null && !e.isRemoved();
	}

	/**
	 * 湮灭炸弹的伤害来源判定。
	 * <p>
	 * <b>不能用 {@code directEntity instanceof 炸弹} 判断</b>：LM 的 {@code causeAnnihilationDamage}
	 * 把 directEntity 与 causingEntity 都设成传入的 LivingEntity（字节码里两次 {@code aload_1}），
	 * 而调用方传的是<b>炸弹的主人</b>，所以伤害来源上的实体永远是傀儡本身，炸弹实体不在里面。
	 * <p>
	 * 因此改为「湮灭伤害类型 + 施法者是该傀儡 + 还有没打完的批次」。
	 */
	private static boolean isBombDamage(AbstractGolemEntity<?, ?> golem, DamageSource source) {
		if (!source.is(ANNIHILATION_DAMAGE)) return false;
		if (source.getEntity() != golem && source.getDirectEntity() != golem) return false;
		return golem.getTransientState(KEY_BOMB_GROUPS) != null;
	}

	/**
	 * 按「目标附近本批炸弹」找回这次命中属于哪一批。
	 * <p>
	 * 伤害来源上没有炸弹实体（见 {@link #isBombDamage}），所以只能靠位置就近认：炸弹命中必定贴着目标。
	 * 附近找不到已认领的炸弹时退回最新一批。
	 */
	@Nullable
	private static BombWaveGroup groupForHit(AbstractGolemEntity<?, ?> golem, LivingEntity target) {
		BombWaveGroups groups = golem.getTransientState(KEY_BOMB_GROUPS);
		if (groups == null) return null;
		Level level = golem.level();
		var box = target.getBoundingBox().inflate(BOMB_HIT_LOOKUP_RADIUS);
		Entity nearest = null;
		double best = Double.MAX_VALUE;
		for (Entity e : level.getEntitiesOfClass(Entity.class, box, e -> groups.hasMember(e.getId()))) {
			double d = e.distanceToSqr(target);
			if (d >= best) continue;
			best = d;
			nearest = e;
		}
		if (nearest != null) {
			BombWaveGroup group = groups.get(nearest.getPersistentData().getInt(TAG_BOMB_GROUP));
			if (group != null) return group;
		}
		return groups.newest();
	}

	/** 同批次：该目标是否已经被本批湮灭炸弹命中过（第一次返回 false 并记下）。 */
	public static boolean isRepeatBombHit(AbstractGolemEntity<?, ?> golem, LivingEntity target) {
		BombWaveGroup group = groupForHit(golem, target);
		if (group == null) return false;
		return group.seen(target.getId());
	}

	public ObliteratorLargeBombModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(20, new ObliteratorLargeBombAttackGoal(entity, lv).withName(this.getDescriptionId()));
	}

	/**
	 * 湮灭头盔：湮灭炸弹造成的伤害无视目标无敌帧（与尾骨震击同一套路：在 onAttackTarget 里清 invulnerableTime）。
	 */
	@Override
	public void onAttackTarget(AbstractGolemEntity<?, ?> entity, LivingAttackEvent event, int level) {
		if (!LMArmorHelper.obliteratorHelmet(entity)) return;
		if (!isBombDamage(entity, event.getSource())) return;
		event.getEntity().invulnerableTime = 0;
	}

	/**
	 * 湮灭头盔：同批次的后续炸弹命中同一目标时，伤害降到 15%。
	 */
	@Override
	public void onHurtTarget(AbstractGolemEntity<?, ?> entity, LivingHurtEvent event, int level) {
		if (!LMArmorHelper.obliteratorHelmet(entity)) return;
		if (!isBombDamage(entity, event.getSource())) return;
		if (isRepeatBombHit(entity, event.getEntity())) {
			event.setAmount(event.getAmount() * LMArmorEffects.OBLITERATOR_REPEAT_MULT);
		}
	}

	@Override
	public void onAiStep(AbstractGolemEntity<?, ?> golem, int level) {
		if (golem.level().isClientSide()) return;
		// 先维护所有批次（与头盔、目标无关）：批次何时结束只看这批炸弹还在不在场上。
		tickBombWaves(golem);
		// 湮灭头盔：发射出去的湮灭炸弹持续追踪目标（按目标轮转均摊，照尾骨震击）。
		if (!LMArmorHelper.obliteratorHelmet(golem)) return;
		LivingEntity target = golem.getTarget();
		if (target == null || !target.isAlive()) return;
		LMArmorEffects.steer(golem, SmallAnnihilationBombEntity.class, true, e -> e.getOwner() == golem);
		LMArmorEffects.steer(golem, AnnihilationBombEntity.class, true, e -> e.getOwner() == golem);
	}
//  目前用不到，留作备份
//	@Override
//	public boolean canExistOn(GolemPart<?, ?> part) {
//		return part.getEntityType() == GolemTypes.TYPE_GOLEM.get() && super.canExistOn(part);
//	}

}
