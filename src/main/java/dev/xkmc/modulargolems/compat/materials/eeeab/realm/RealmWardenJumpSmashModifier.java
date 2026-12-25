package dev.xkmc.modulargolems.compat.materials.eeeab.realm;

import dev.xkmc.modulargolems.compat.materials.eeeab.EEEABProxy;
import dev.xkmc.modulargolems.compat.materials.eeeab.realm.armor.RealmArmorHelper;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.GolemFlags;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import dev.xkmc.modulargolems.util.GolemTargetUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.List;
import java.util.function.Consumer;

/**
 * {@code LEAP_LANDING_ANIMATION} of {@code EntityRealmWarden}, driven by the shared
 * {@link EarthquakeHelper} jump. Landing deals shieldable damage, then an armor ignoring shockwave follows.
 * <p>
 * Below half health the slam is followed by {@code doLandingExplosionEffect}: bolts fan out of both feet
 * and three rings of surges walk outward from the landing spot.
 */
public class RealmWardenJumpSmashModifier extends GolemModifier implements EarthquakeHelper.Modifier {

	private static final String KEY_SLAM = "RealmLeapSlamTick";
	private static final String KEY_EXPLOSION = "RealmLandingExplosionTick";
	private static final String KEY_TELEGRAPH = "RealmLeapTelegraphTick";
	private static final String KEY_AIR_TELEGRAPH = "RealmLeapAirTelegraphTick";
	private static final String KEY_AIR_X = "RealmLeapAirX";
	private static final String KEY_AIR_Z = "RealmLeapAirZ";
	private static final String KEY_TELEGRAPH_ENTITY = "RealmLeapTelegraphEntity";

	/** 落地 telegraph 延迟（tick）：之前 10 偏早，稍微往后挪，贴近实际落地/触发时机。 */
	private static final int TELEGRAPH_DELAY = 16;

	/** 空中（起跳后）telegraph 延迟（tick）：起跳瞬间生成太早，稍后一点再显示。 */
	private static final int AIR_TELEGRAPH_DELAY = 8;

	private static final byte EVENT_SLAM = 86;
	private static final byte EVENT_LANDING_EXPLOSION = 89;

	private static final int SLAM_DELAY = 35;

	/**
	 * The landing explosion is fed over four ticks, matching {@code inRange(40, 43)}.
	 */
	private static final int EXPLOSION_DELAY = 4;

	private static final double TELEGRAPH_SCALE = 15.0;
	private static final double IMPACT_RANGE = 10.0;
	private static final double SUMMON_RANGE = 16.0;

	public RealmWardenJumpSmashModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterFlag(Consumer<GolemFlags> cons) {
		cons.accept(GolemFlags.EARTH_QUAKE);
	}

	@Override
	public void onHurt(AbstractGolemEntity<?, ?> entity, LivingHurtEvent event, int level) {
		if (isLeaping(entity)) event.setAmount(event.getAmount() * EarthquakeHelper.LEAP_DAMAGE_MULT);
	}

	@Override
	public List<MutableComponent> getDetail(int v) {
		var reduction = EarthquakeHelper.leapReduction();
		var thr = Component.literal(Math.round(RealmArmorHelper.HALF_HEALTH * 100) + "%")
				.withStyle(ChatFormatting.AQUA);
		return List.of(Component.translatable(getDescriptionId() + ".desc", reduction, thr)
				.withStyle(ChatFormatting.GREEN));
	}

	private static boolean isLeaping(AbstractGolemEntity<?, ?> golem) {
		// the shockwave follows a short delay, so the golem has already landed by then
		return EarthquakeHelper.isLeaping(golem) || golem.getPersistentData().getInt(KEY_SLAM) > 0;
	}

	/**
	 * 是否已进入二阶段（附带电涌）。
	 * <p>
	 * 走统一的 {@link RealmArmorHelper#finalForm}：界域胸甲「无视生命值要求」，
	 * 穿上后满血也直接附带电涌。
	 */
	private static boolean isSecondPhase(AbstractGolemEntity<?, ?> golem) {
		return RealmArmorHelper.finalForm(golem);
	}

	@Override
	public void handleEvent(AbstractGolemEntity<?, ?> golem, int value, byte event) {
		if (!golem.level().isClientSide) return;
		boolean secondPhase = isSecondPhase(golem);
		if (event == EarthquakeHelper.FLAG) {
			// boss tick 5: doLeapLandingEffect(60, 1, 1.4, {45,25})
			EEEABProxy.realmWardenLeapLandingFull(golem, 60F, 1.0F, 1.4F, new double[]{45, 25}, secondPhase);
		} else if (event == EVENT_SLAM) {
			// boss tick 40: doLeapLandingEffect(120, 1.4, 1.2, {55,25})
			EEEABProxy.realmWardenLeapLandingFull(golem, 120F, 1.4F, 1.2F, new double[]{55, 25}, secondPhase);
		} else if (event == EVENT_LANDING_EXPLOSION) {
			// boss inRange(40,43): phase one ribbon particles, phase two bolts
			EEEABProxy.realmWardenLeapExplosion(golem, secondPhase);
		}
	}

	@Override
	public void onAiStep(AbstractGolemEntity<?, ?> golem, int level) {
		if (golem.level().isClientSide()) return;
		var data = golem.getPersistentData();
		// 状态记在 owner 身上，但落点/特效必须跟着实际跳起来的坐骑走：
		// 乘客释放时 golem 是乘客，telegraph 会一直画在乘客脚下。
		var anchor = EarthquakeHelper.Modifier.anchorOf(golem);
		landingExplosion(anchor);
		airTelegraphTick(anchor, golem, data);
		telegraphTick(anchor, golem, data);
		followTelegraph(anchor, golem, data);
		int timer = data.getInt(KEY_SLAM);
		if (timer <= 0) {
			data.remove(KEY_SLAM);
			return;
		}
		pullNearby(anchor);
		timer--;
		data.putInt(KEY_SLAM, timer);
		if (timer > 0) return;
		data.remove(KEY_SLAM);
		// 砸地时移除跟随的落地 telegraph
		if (data.hasUUID(KEY_TELEGRAPH_ENTITY) && golem.level() instanceof ServerLevel sl) {
			var telegraph = sl.getEntity(data.getUUID(KEY_TELEGRAPH_ENTITY));
			if (telegraph != null) telegraph.discard();
		}
		data.remove(KEY_TELEGRAPH_ENTITY);
		boolean secondPhase = isSecondPhase(golem);
		// 砸地特效/范围都跟 anchor（实际落地的坐骑），属性判定仍用 golem。
		EEEABProxy.realmWardenLeapImpactEffect(anchor, true);
		// the ring of ground blocks goes up on the slam tick in both phases, not just the second one
		EEEABProxy.realmWardenLeapRingShockWave(golem, anchor);
		if (secondPhase) EEEABProxy.realmWardenLeapShock(anchor);
		anchor.level().broadcastEntityEvent(anchor, EVENT_SLAM);
		slamDamage(anchor, golem, secondPhase);
		if (secondPhase) {
			// the outward burst of rings, the server half of the landing explosion
			EEEABProxy.realmWardenLeapSurgeRing(anchor);
		}
		// 与 landingExplosion 读同一个实体（anchor）的数据。
		anchor.getPersistentData().putInt(KEY_EXPLOSION, EXPLOSION_DELAY);
		// 二段伤害已结算：冷却从此刻才开始 —— 落地时 addCD 写的时间戳在这里推到二段之后。
		data.putLong(self().getID() + ":timestamp", golem.level().getGameTime());
	}

	private void telegraphTick(AbstractGolemEntity<?, ?> anchor, AbstractGolemEntity<?, ?> golem, CompoundTag data) {
		int timer = data.getInt(KEY_TELEGRAPH);
		if (timer <= 0) {
			data.remove(KEY_TELEGRAPH);
			return;
		}
		timer--;
		if (timer > 0) {
			data.putInt(KEY_TELEGRAPH, timer);
			return;
		}
		data.remove(KEY_TELEGRAPH);
		var telegraph = EEEABProxy.realmWardenLeapTelegraph(anchor, landingPos(anchor), isSecondPhase(golem), 15F, (float) TELEGRAPH_SCALE);
		if (telegraph != null) data.putUUID(KEY_TELEGRAPH_ENTITY, telegraph.getUUID());
	}

	/** 让落地 telegraph 跟随傀儡（砸地范围随傀儡移动）。 */
	private void followTelegraph(AbstractGolemEntity<?, ?> anchor, AbstractGolemEntity<?, ?> golem, CompoundTag data) {
		if (!data.hasUUID(KEY_TELEGRAPH_ENTITY)) return;
		if (!(golem.level() instanceof ServerLevel sl)) return;
		var telegraph = sl.getEntity(data.getUUID(KEY_TELEGRAPH_ENTITY));
		if (telegraph == null || telegraph.isRemoved()) {
			data.remove(KEY_TELEGRAPH_ENTITY);
			return;
		}
		Vec3 pos = landingPos(anchor);
		telegraph.setPos(pos.x, pos.y, pos.z);
	}

	private void airTelegraphTick(AbstractGolemEntity<?, ?> anchor, AbstractGolemEntity<?, ?> golem, CompoundTag data) {
		int timer = data.getInt(KEY_AIR_TELEGRAPH);
		if (timer <= 0) {
			data.remove(KEY_AIR_TELEGRAPH);
			return;
		}
		timer--;
		if (timer > 0) {
			data.putInt(KEY_AIR_TELEGRAPH, timer);
			return;
		}
		data.remove(KEY_AIR_TELEGRAPH);
		double x = data.getDouble(KEY_AIR_X);
		double z = data.getDouble(KEY_AIR_Z);
		data.remove(KEY_AIR_X);
		data.remove(KEY_AIR_Z);
		EEEABProxy.realmWardenLeapTelegraph(anchor, landingPosAt(anchor, x, z), false, 10F, 10F);
	}

	/**
	 * {@code inRange(40, 43)} of the original: the client keeps drawing bolts for four ticks while the
	 * server only spawned its rings on the first one.
	 */
	private void landingExplosion(AbstractGolemEntity<?, ?> anchor) {
		// 状态与广播都落在 anchor（实际跳起来的坐骑）身上：
		// 客户端按实体 id 处理这个事件，写在乘客上会让特效画在乘客脚下。
		var data = anchor.getPersistentData();
		int timer = data.getInt(KEY_EXPLOSION);
		if (timer <= 0) return;
		data.putInt(KEY_EXPLOSION, timer - 1);
		if (timer <= 1) data.remove(KEY_EXPLOSION);
		anchor.level().broadcastEntityEvent(anchor, EVENT_LANDING_EXPLOSION);
	}

	@Override
	public void performEarthQuake(AbstractGolemEntity<?, ?> golem, int level) {
		if (golem.level().isClientSide()) return;
		boolean secondPhase = isSecondPhase(golem);
		golem.getPersistentData().putInt(KEY_SLAM, SLAM_DELAY);
		golem.getPersistentData().putInt(KEY_TELEGRAPH, TELEGRAPH_DELAY);
		// 乘客释放时落点在坐骑身上：坐标/范围/粒子跟 anchor，属性仍用 golem。
		var anchor = EarthquakeHelper.Modifier.anchorOf(golem);
		EEEABProxy.realmWardenLeapImpactEffect(anchor, false);
		impactDamage(golem, anchor, secondPhase);
	}

	/**
	 * The telegraph marks the landing spot on the ground, but this skill triggers while the golem is still
	 * hovering, so its own position is in mid air and has to be projected down onto the surface below.
	 */
	private static Vec3 landingPos(AbstractGolemEntity<?, ?> golem) {
		return landingPosAt(golem, golem.getX(), golem.getZ());
	}

	private static Vec3 landingPosAt(AbstractGolemEntity<?, ?> golem, double x, double z) {
		// 不能用 getHeight(WORLD_SURFACE)：它只判断「不是空气」，草丛、作物这些没有碰撞体积的
		// 方块也算作表面，于是傀儡走过草丛时 telegraph 会突然抬高一层、离开又落回去。
		// 改用 EarthquakeHelper.findFloor：它按碰撞形状往下找真正的可站立面，与震地结算同一套基准。
		Vec3 ground = EarthquakeHelper.findFloor(golem.level(), new Vec3(x, golem.getY() + 1.0, z), 16);
		if (ground != null) return new Vec3(x, ground.y + 0.1, z);
		// 找不到地面（悬空/虚空）时退回实体自身高度，保证 telegraph 仍然可见。
		return new Vec3(x, golem.getY() + 0.1, z);
	}

	/**
	 * boss shows a radius-10 red telegraph on the landing spot while still airborne
	 * ({@code EntityRealmWarden} leap hold, hoverTimer 20), so the target can see where it will land.
	 */
	@Override
	public void performJump(AbstractGolemEntity<?, ?> golem, int lv) {
		EarthquakeHelper.performDefaultJump(golem);
		var target = golem.getTarget();
		if (target != null) {
			// 起跳瞬间就显示空中 telegraph 太早，稍后按落点再生成
			var data = golem.getPersistentData();
			data.putDouble(KEY_AIR_X, target.getX());
			data.putDouble(KEY_AIR_Z, target.getZ());
			data.putInt(KEY_AIR_TELEGRAPH, AIR_TELEGRAPH_DELAY);
		}
	}

	private void pullNearby(AbstractGolemEntity<?, ?> golem) {
		List<LivingEntity> nearby = golem.level().getEntitiesOfClass(LivingEntity.class,
				golem.getBoundingBox().inflate(SUMMON_RANGE), e -> GolemTargetUtil.canTarget(golem, e));
		for (LivingEntity entity : nearby) {
			Vec3 diff = entity.position().subtract(golem.position()).normalize().scale(0.065);
			entity.setDeltaMovement(entity.getDeltaMovement().subtract(diff));
		}
	}

	private void impactDamage(AbstractGolemEntity<?, ?> golem, AbstractGolemEntity<?, ?> anchor, boolean secondPhase) {
		for (LivingEntity target : targetsInRange(anchor, IMPACT_RANGE)) {
			EEEABProxy.realmWardenLeapImpactDamage(golem, target, attack(golem) * 1.0F, 0, false, secondPhase);
			EarthquakeHelper.launch(anchor, target, 0.75F);
		}
	}

	private void slamDamage(AbstractGolemEntity<?, ?> anchor, AbstractGolemEntity<?, ?> golem, boolean secondPhase) {
		for (LivingEntity target : targetsInRange(anchor, TELEGRAPH_SCALE)) {
			EEEABProxy.realmWardenLeapImpactDamage(golem, target, attack(golem) * 1.2F, 100, true, secondPhase);
			EarthquakeHelper.launch(anchor, target, 1.0F);
		}
	}

	private static float attack(AbstractGolemEntity<?, ?> golem) {
		return (float) golem.getAttributeValue(Attributes.ATTACK_DAMAGE);
	}

	private static List<LivingEntity> targetsInRange(AbstractGolemEntity<?, ?> golem, double range) {
		Vec3 pos = golem.position();
		AABB area = new AABB(pos.x - range, pos.y - range, pos.z - range, pos.x + range, pos.y + range, pos.z + range);
		return golem.level().getEntitiesOfClass(LivingEntity.class, area, e -> GolemTargetUtil.canTarget(golem, e));
	}

	@Override
	public double getEarthquakeRangeSqr(AbstractGolemEntity<?, ?> golem, LivingEntity target, int lv) {
		return 25 * 25;
	}

	@Override
	public int getCoolDown(AbstractGolemEntity<?, ?> golem, int lv) {
		return 160;
	}

	/**
	 * 落地（第一段）之后、二段砸地伤害结算之前仍算「施放中」：
	 * 这段时间 {@code KEY_SLAM} 还在倒计时（{@link #SLAM_DELAY} tick），而 {@code GolemJumpAttackGoal} 已经结束。
	 * 二段结算那一 tick 会把冷却时间戳重写，冷却才开始。
	 */
	@Override
	public boolean isCasting(AbstractGolemEntity<?, ?> golem) {
		return golem.getPersistentData().getInt(KEY_SLAM) > 0;
	}

}
