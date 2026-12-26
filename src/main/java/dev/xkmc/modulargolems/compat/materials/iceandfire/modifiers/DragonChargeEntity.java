package dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers;

import dev.xkmc.modulargolems.compat.materials.iceandfire.proxy.IAFProxy;
import dev.xkmc.modulargolems.compat.materials.iceandfire.proxy.IAFProxy.DragonKind;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.util.GolemTargetUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;

/**
 * 龙炎弹（火 / 冰 / 雷）。
 * <p>
 * <b>为什么不用冰火原版的 {@code EntityDragonFireCharge}：</b>
 * 它的 {@code onHit} 里唯一那条伤害结算被 {@code owner instanceof EntityDragonBase} 严格包裹，
 * 傀儡当 owner 时命中<b>完全不掉血</b>（反编译确认整份 onHit 只有一个 hurt 调用）。
 * 所以这里自建弹体，把原版的视觉、飞行、命中结算整套照搬过来，只把「谁是龙」换成「谁是傀儡」。
 * <p>
 * 复刻自 {@code EntityDragonCharge.onHit} + {@code IafDragonDestructionManager.destroyAreaCharge}：
 * <ul>
 *   <li>伤害 {@code max(1, stage - 1) * 2}；</li>
 *   <li>范围 stage ≤ 3 时 2×2×2，stage ≥ 4 时 {@code size + random(2)}（size 为 2 或 3）；</li>
 *   <li>附加效果时长 火 15 / 冰 400 / 雷 9；</li>
 *   <li>命中判定 {@code !isAlliedTo && !is(self) && hasLineOfSight}；</li>
 *   <li>飞行拖尾粒子同原版（火 FLAME）。</li>
 * </ul>
 * 与原版不同：不破坏方块、不产生爆炸（{@code explosiveDragonBreath} 那套会炸地形）。
 */
public class DragonChargeEntity extends Fireball {

	/** 龙种，必须同步：客户端 tick 里要用它决定拖尾粒子（否则冰/雷弹会喷火焰）。 */
	private static final EntityDataAccessor<Byte> DATA_KIND =
			SynchedEntityData.defineId(DragonChargeEntity.class, EntityDataSerializers.BYTE);
	/** 该弹体属于哪种龙。 */
	private DragonKind kind = DragonKind.FIRE;
	/** 傀儡的成长阶段 1~5，决定伤害与范围。 */
	private int stage = 1;
	/**
	 * 直接命中的伤害系数（火 2.0 / 冰 2.5 / 雷 3.5），对应原版
	 * {@code IafConfig.dragonAttackDamageFire/Ice/Lightning}。
	 */
	private double directFactor = 2.0D;
	/** 原版 {@code EntityDragonCharge} 的初速系数。 */
	private static final double CHARGE_SPEED = 0.07D;

	public DragonChargeEntity(EntityType<? extends Fireball> type, Level level) {
		super(type, level);
	}

	public DragonChargeEntity(EntityType<? extends Fireball> type, Level level, LivingEntity owner,
			DragonKind kind, int stage, double directFactor,
			double x, double y, double z, double dx, double dy, double dz) {
		super(type, level);
		this.setPos(x, y, z);
		this.kind = kind;
		this.stage = stage;
		this.directFactor = directFactor;
		this.entityData.set(DATA_KIND, (byte) kind.ordinal());
		this.setOwner(owner);
		// 原版 EntityDragonCharge 把「方向归一化 × 0.07」存进 xPower/yPower/zPower。
		// 这三个字段是<b>加速度</b>不是初速：AbstractHurtingProjectile.tick 每 tick 做
		//   delta = (delta + power) * inertia   （inertia 默认 0.95）
		// 于是速度逐渐收敛到 power / (1 - 0.95) ≈ 1.4 格/tick。
		// 之前误用 setDeltaMovement(0.07) 设初速、power 留 0，导致每 tick 衰减到 0 ——
		// 表现就是「飞不到一格就停下」。
		double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (len > 0.0D) {
			this.setDeltaMovement(dx / len * CHARGE_SPEED, dy / len * CHARGE_SPEED, dz / len * CHARGE_SPEED);
			this.accelerationPower = CHARGE_SPEED;
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_KIND, (byte) 0);
	}

	public DragonKind kind() {
		DragonKind[] all = DragonKind.values();
		int id = entityData.get(DATA_KIND);
		return id >= 0 && id < all.length ? all[id] : kind;
	}

	public int stage() {
		return stage;
	}


	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putString("DragonKind", kind.name());
		tag.putInt("Stage", stage);
		tag.putDouble("DirectFactor", directFactor);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		if (tag.contains("DragonKind")) {
			try {
				kind = DragonKind.valueOf(tag.getString("DragonKind"));
				entityData.set(DATA_KIND, (byte) kind.ordinal());
			} catch (IllegalArgumentException ignored) {
			}
		}
		stage = Math.max(1, tag.getInt("Stage"));
		if (tag.contains("DirectFactor")) directFactor = tag.getDouble("DirectFactor");
	}

	/**
	 * 复刻三种原版弹体的 tick，<b>三者行为不同</b>：
	 * <ul>
	 *   <li><b>火弹</b>（{@code EntityDragonFireCharge}）：每 tick 4 颗 FLAME，入水即毁，自燃；</li>
	 *   <li><b>冰弹</b>（{@code EntityDragonIceCharge}）：<b>仅客户端</b>每 tick 10 颗 DragonIce 粒子；</li>
	 *   <li><b>雷弹</b>（{@code EntityDragonLightningCharge}）：<b>没有任何 tick 覆写</b>，
	 *       连专属粒子都没有 —— 它的视觉全靠渲染器的三层骷髅模型。</li>
	 * </ul>
	 * 三者<b>共同</b>还有每 tick 一颗 {@code ParticleTypes.SMOKE}：
	 * 冰火 {@code EntityDragonCharge.tick()} 重写了整个飞行逻辑（只调 {@code baseTick()}），
	 * 但在末尾自己调 {@code getTrailParticle()} 撒了这颗烟；
	 * 而四个弹体类都没覆写 {@code getTrailParticle()}，继承的默认值就是 {@code SMOKE}。
	 * 所以三种飞弹都带一条烟雾尾迹是原版行为。
	 * <p>
	 * 这里用 {@code super.tick()}（{@code AbstractHurtingProjectile.tick()}）达成同样效果：
	 * 它内部同样会撒 {@code getTrailParticle()}、处理入水气泡、命中检测与飞行更新。
	 */
	@Override
	public void tick() {
		switch (kind()) {
			case FIRE -> {
				// 火弹：客户端撒 4 颗 FLAME（原版 EntityDragonFireCharge.tick）。
				if (level().isClientSide) {
					for (int i = 0; i < 4; ++i) IAFProxy.get().chargeTrailParticle(this, DragonKind.FIRE);
				}
				if (this.isInWater()) this.remove(RemovalReason.DISCARDED);
			}
			case ICE -> {
				// 冰弹：客户端撒 10 颗（原版 EntityDragonIceCharge.tick）。
				// 注意原版冰弹没有入水自毁（只有火弹有），这里不能加。
				if (level().isClientSide) {
					for (int i = 0; i < 10; ++i) IAFProxy.get().chargeTrailParticle(this, DragonKind.ICE);
				}
			}
			// 雷弹：原版 EntityDragonLightningCharge 完全没有覆写 tick，没有专属粒子。
			// 它和另外两种一样，只有 EntityDragonCharge 每 tick 那颗 SMOKE。
			case LIGHTNING -> {
			}
		}
		super.tick();
	}

	/**
	 * 只有火弹自燃。
	 * <p>
	 * 不需要在 {@code tick()} 里手动 {@code setSecondsOnFire}：
	 * {@code AbstractHurtingProjectile.tick} 本身就会在 {@code shouldBurn()} 为 true 时
	 * 调 {@code setSecondsOnFire(1)}，这正是原版火弹着火的方式。
	 */
	@Override
	protected boolean shouldBurn() {
		return kind() == DragonKind.FIRE;
	}

	@Override
	protected void onHitEntity(EntityHitResult result) {
		Entity target = result.getEntity();
		if (!(target instanceof LivingEntity living)) return;
		if (!level().isClientSide) hit(living);
	}

	@Override
	protected void onHitBlock(BlockHitResult result) {
		if (!level().isClientSide) {
			// 撞方块：在落点结算一次范围伤害（原版 destroyAreaCharge 也是按命中点算的）。
			hit(null);
		}
	}

	@Override
	protected void onHit(HitResult result) {
		super.onHit(result);
		if (!level().isClientSide) discard();
	}

	/**
	 * 命中爆开的视觉与听觉反馈。
	 * <p>
	 * 原版 {@code destroyAreaCharge} 本身不播特效（它的「力量感」来自真龙那套爆炸音 + 地形破坏），
	 * 傀儡这边不破坏地形，若也不补特效，弹体命中就是「噗」地凭空消失。
	 * 这里按龙种给一组原版粒子 + 音效，让命中读得出来。
	 */
	private void impactFx() {
		if (!level().isClientSide) {
			// 音效在服务端播，由 level 广播给附近玩家。
			SoundEvent sound = switch (kind()) {
				case FIRE -> SoundEvents.GENERIC_EXPLODE.value();
				case ICE -> SoundEvents.GLASS_BREAK;
				case LIGHTNING -> SoundEvents.LIGHTNING_BOLT_IMPACT;
			};
			level().playSound(null, getX(), getY(), getZ(), sound,
					SoundSource.HOSTILE, 1.2F, 1.0F);
			return;
		}
		// 客户端粒子：按龙种炸一团。
		var r = level().random;
		int count = 18 + r.nextInt(10);
		for (int i = 0; i < count; i++) {
			double dx = (r.nextDouble() - 0.5D) * 2.0D;
			double dy = (r.nextDouble() - 0.5D) * 2.0D;
			double dz = (r.nextDouble() - 0.5D) * 2.0D;
			switch (kind()) {
				case FIRE -> level().addParticle(dev.xkmc.modulargolems.compat.materials.iceandfire.IAFParticles.DRAGON_BREATH_FIRE.get(), getX() + dx, getY() + dy, getZ() + dz,
						dx * 0.15D, dy * 0.15D + 0.05D, dz * 0.15D);
				case ICE -> level().addParticle(dev.xkmc.modulargolems.compat.materials.iceandfire.IAFParticles.DRAGON_BREATH_ICE.get(), getX() + dx, getY() + dy, getZ() + dz,
						dx * 0.15D, dy * 0.15D + 0.05D, dz * 0.15D);
				case LIGHTNING -> level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX() + dx, getY() + dy, getZ() + dz,
						dx * 0.15D, dy * 0.15D + 0.05D, dz * 0.15D);
			}
		}
	}

	/**
	 * 命中结算：复刻 {@code EntityDragonCharge#onHit} + {@code destroyAreaCharge}。
	 * <p>
	 * 原版是<b>两段伤害</b>，顺序固定：
	 * <ol>
	 *   <li>直接命中的那个实体先吃 {@code getDamage() * getDragonStage()}
	 *       （即 {@code dragonAttackDamageFire/Ice/Lightning × stage}）；</li>
	 *   <li>然后 {@code destroyArea} 在命中点按 AABB 再结算一次
	 *       {@code max(1, stage - 1) * 2}，这一圈里<b>包含</b>刚被打中的目标。</li>
	 * </ol>
	 * 所以直接命中的目标总共吃两段，周围目标只吃第二段。之前只实现了第二段，
	 * 直接命中因此偏软。
	 */
	private void hit(LivingEntity direct) {
		if (!(getOwner() instanceof AbstractGolemEntity<?, ?> golem)) return;
		impactFx();
		DamageSource source = IAFProxy.get().breathDamage(golem, kind());
		// 第一段：直接命中伤害，对应原版 onHit 里 getDamage() * getDragonStage()。
		// 系数由发射方（DragonChargeAttackGoal）按龙种传进来，避免在这里反查 modifier。
		if (direct != null) {
			float directDamage = (float) (directFactor * stage);
			if (direct.hurt(source, directDamage)) {
				IAFProxy.get().breathEffect(direct, golem, kind(), stage);
			}
		}
		// 第二段：范围伤害，对应 destroyAreaCharge。
		float damage = Math.max(1, stage - 1) * 2.0F;
		int half = stage >= 4 ? (stage == 4 ? 2 : 3) + random.nextInt(2) : 2;
		AABB aabb = new AABB(getX() - half, getY() - half, getZ() - half,
				getX() + half, getY() + half, getZ() + half);
		for (LivingEntity living : level().getEntitiesOfClass(LivingEntity.class, aabb)) {
			if (living == golem) continue;
			if (living instanceof Player player && (player.isCreative() || player.isSpectator())) continue;
			if (living.isAlliedTo(golem)) continue;
			if (!GolemTargetUtil.canTarget(golem, living)) continue;
			if (!golem.hasLineOfSight(living)) continue;
			if (!living.hurt(source, damage)) continue;
			IAFProxy.get().breathEffect(living, golem, kind(), stage);
		}
	}

}