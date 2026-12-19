package dev.xkmc.modulargolems.content.entity.metalgolem;

import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import dev.xkmc.mob_weapon_api.api.ai.ItemWrapper;
import dev.xkmc.modulargolems.content.config.GolemMaterialConfig;
import dev.xkmc.modulargolems.content.entity.common.IShoulderWeaponSupportEntity;
import dev.xkmc.modulargolems.content.entity.common.SweepGolemEntity;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.dog.DogSkillToServer;
import dev.xkmc.modulargolems.content.entity.dog.MountChargeManager;
import dev.xkmc.modulargolems.content.entity.impl.GolemInvManager.ExtraSlot;
import dev.xkmc.modulargolems.content.entity.impl.MetalSeatImpl;
import dev.xkmc.modulargolems.content.entity.humanoid.weapon.GolemWeaponRegistry;
import dev.xkmc.modulargolems.content.entity.impl.GolemInvManager.ExtraSlot;
import dev.xkmc.modulargolems.content.item.equipments.CustomSweepBoxWeapon;
import dev.xkmc.modulargolems.content.item.equipments.ExtraAttackGolemWeapon;
import dev.xkmc.modulargolems.content.item.ranged.IShoulderWeapon;
import dev.xkmc.modulargolems.events.event.GolemRidingOffsetEvent;
import dev.xkmc.modulargolems.init.advancement.GolemTriggers;
import dev.xkmc.modulargolems.content.item.ranged.GolemSaddleItem;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import dev.xkmc.modulargolems.content.modifier.special.RideSkillPick;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Crackiness;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;import org.joml.Vector3f;


@SerialClass
public class MetalGolemEntity extends SweepGolemEntity<MetalGolemEntity, MetalGolemPartType>
		implements IShoulderWeaponSupportEntity, MountChargeManager.View, MetalSeatImpl {

	private static final EntityDataAccessor<Vector3f> TARGET = SynchedEntityData.defineId(MetalGolemEntity.class, EntityDataSerializers.VECTOR3);
	// 骑乘冲锋/大跳的同步状态：位移由客户端本地预测（与犬形同一套做法），
	// 服务端只负责伤害、冷却和结束判定，通过这几个字段广播状态。
	public static final EntityDataAccessor<Boolean> DATA_CHARGE_ACTIVE = SynchedEntityData.defineId(MetalGolemEntity.class, EntityDataSerializers.BOOLEAN);
	public static final EntityDataAccessor<Float> DATA_CHARGE_DIR_X = SynchedEntityData.defineId(MetalGolemEntity.class, EntityDataSerializers.FLOAT);
	public static final EntityDataAccessor<Float> DATA_CHARGE_DIR_Z = SynchedEntityData.defineId(MetalGolemEntity.class, EntityDataSerializers.FLOAT);
	public static final EntityDataAccessor<Integer> DATA_CHARGE_CD = SynchedEntityData.defineId(MetalGolemEntity.class, EntityDataSerializers.INT);
	public static final EntityDataAccessor<Integer> DATA_JUMP_CD = SynchedEntityData.defineId(MetalGolemEntity.class, EntityDataSerializers.INT);
	/**
	 * 「坐骑 + 背上乘客」里是否存在可用的跳跃技能，由服务端每 tick 计算后同步。
	 * <p>
	 * 客户端不能自己看 {@code getPersistentData()} 判断冷却：那份时间戳不会同步给客户端，
	 * 客户端会永远认为可用，于是本地起跳、服务端却因真实冷却拒绝结算。
	 */
	public static final EntityDataAccessor<Boolean> DATA_JUMP_READY = SynchedEntityData.defineId(MetalGolemEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<ItemStack> LEFT_SHOULDER = SynchedEntityData.defineId(MetalGolemEntity.class, EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<ItemStack> RIGHT_SHOULDER = SynchedEntityData.defineId(MetalGolemEntity.class, EntityDataSerializers.ITEM_STACK);

	@SerialField
	private ItemStack leftShoulder = ItemStack.EMPTY;
	private final ExtraSlot leftShoulderHandler = registerExtraSlot(LEFT_SHOULDER, () -> leftShoulder, e -> leftShoulder = e);
	@SerialField
	private ItemStack rightShoulder = ItemStack.EMPTY;
	private final ExtraSlot rightShoulderHandler = registerExtraSlot(RIGHT_SHOULDER, () -> rightShoulder, e -> rightShoulder = e);

	@SerialField
	public final TargetingAnimState animState = new TargetingAnimState();

	/** 与犬形共用同一份骑乘冲锋/大跳状态机。 */
	private final MountChargeManager<MetalGolemEntity> chargeManager = new MountChargeManager<>(this);
	private EarthquakeHelper.Instance rideJump;
	private int rideJumpDelay;
	/** 客户端按键的边沿检测：按住不放不应该每 tick 重放技能。 */
	private boolean rideJumpHeld, rideChargeHeld;
	private int rideJumpClientCd;
	/** 上一 tick 左右肩鞍的座位数，用于检测肩鞍被取下时把对应乘客放下来。 */
	private double prevLeftSeats = -1, prevRightSeats = -1;

	public MetalGolemEntity(EntityType<MetalGolemEntity> type, Level level) {
		super(GolemWeaponRegistry.LARGE, type, level);
		registerArrowSlot(true);
	}

	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TARGET, new Vector3f(0, 0, 0));
		builder.define(LEFT_SHOULDER, ItemStack.EMPTY);
		builder.define(RIGHT_SHOULDER, ItemStack.EMPTY);
		builder.define(DATA_CHARGE_ACTIVE, false);
		builder.define(DATA_CHARGE_DIR_X, 0.0F);
		builder.define(DATA_CHARGE_DIR_Z, 0.0F);
		builder.define(DATA_CHARGE_CD, -1);
		builder.define(DATA_JUMP_CD, -1);
		builder.define(DATA_JUMP_READY, false);
	}

	protected AABB getAttackBoundingBox(Entity target, double range) {
		if (getMainHandItem().getItem() instanceof CustomSweepBoxWeapon weapon) {
			return weapon.getAttackBoundingBox(this, target, range, getMainHandItem());
		}
		return target.getBoundingBox().inflate(range);
	}

	/**
	 * 大型傀儡的击退是"掀起来"：{@code ATTACK_KNOCKBACK} 里超过 1 的部分才转成水平推力，
	 * 其余全部转成上抛（默认 1.0 → 纯上抛 0.8 格/tick）。冲锋撞击复用同一份算法。
	 */
	@Override
	public void applyAttackKnockback(LivingEntity target) {
		launchKnockback(target, getAttributeValue(Attributes.ATTACK_KNOCKBACK));
	}

	private void launchKnockback(Entity target, double dokb) {
		dokb = Math.max(0, dokb);
		if (dokb <= 0) return;
		var hor = Math.max(0, dokb - 1) * 0.4;
		var ver = Math.sqrt(dokb);
		ver = Math.min(ver * 2, ver + 1) * 0.4;
		Vec3 kbVec = target.position().subtract(position()).normalize()
				.multiply(1, 0, 1)
				.scale(hor)
				.add(0, ver, 0);
		Vec3 vec = target.getDeltaMovement();
		target.hasImpulse = true;
		target.setDeltaMovement(new Vec3(vec.x / 2 + kbVec.x, Math.max(kbVec.y, vec.y), vec.z / 2 + kbVec.z));
	}

	protected boolean performDamageTarget(Entity target, float damage, double kbres) {
		if (!(level() instanceof ServerLevel sl)) return false;
		double dokb = getAttributeValue(Attributes.ATTACK_KNOCKBACK);
		var source = level().damageSources().mobAttack(this);
		if (target instanceof LivingEntity le) {
			le.setLastHurtByPlayer(getOwner());
			damage = EnchantmentHelper.modifyDamage(sl, this.getWeaponItem(), target, source, damage);
			float kbench = getKnockback(target, source);
			if (kbench > dokb) dokb += Math.sqrt(kbench - dokb);
		}
		boolean succeed = target.hurt(source, damage);
		if (getMainHandItem().getItem() instanceof ExtraAttackGolemWeapon item) {
			succeed |= item.repeatAttack(this, target, damage, succeed);
		}
		if (succeed) {
			launchKnockback(target, dokb - kbres);
			EnchantmentHelper.doPostAttackEffects(sl, target, source);
		}
		return succeed;
	}

	// ------ vanilla golem behavior

	private int attackAnimationTick;

	public void aiStep() {
		super.aiStep();
		if (!level().isClientSide()) tickSaddleSeats();
		animState.tick(this);
		var right = getRightShoulder().getItem();
		if (!right.isEmpty() && right.getItem() instanceof IShoulderWeapon weapon)
			weapon.onTick(this, right, InteractionHand.MAIN_HAND);
		var left = getLeftShoulder().getItem();
		if (!left.isEmpty() && left.getItem() instanceof IShoulderWeapon weapon)
			weapon.onTick(this, left, InteractionHand.OFF_HAND);

		if (this.attackAnimationTick > 0) {
			--this.attackAnimationTick;
		}
		if (this.getDeltaMovement().horizontalDistanceSqr() > (double) 2.5000003E-7F && this.random.nextInt(5) == 0) {
			int i = Mth.floor(this.getX());
			int j = Mth.floor(this.getY() - (double) 0.2F);
			int k = Mth.floor(this.getZ());
			BlockPos pos = new BlockPos(i, j, k);
			BlockState blockstate = this.level().getBlockState(pos);
			if (!blockstate.isAir()) {
				this.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, blockstate).setPos(pos), this.getX() + ((double) this.random.nextFloat() - 0.5D) * (double) this.getBbWidth(), this.getY() + 0.1D, this.getZ() + ((double) this.random.nextFloat() - 0.5D) * (double) this.getBbWidth(), 4.0D * ((double) this.random.nextFloat() - 0.5D), 0.5D, ((double) this.random.nextFloat() - 0.5D) * 4.0D);
			}
		}
	}

	public boolean doHurtTarget(Entity target) {
		this.attackAnimationTick = 10;
		this.level().broadcastEntityEvent(this, (byte) 4);
		float damage = this.getAttackDamage();
		double kb;
		if (target instanceof LivingEntity le) {
			kb = le.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
		} else {
			kb = 0;
		}
		// 标记为「挥击」：伤害是同步结算的，武器命中音效（戍卫战斧 / 歼灭刃锯）据此
		// 区分「挥击命中」与技能 / 爆炸 / 反伤 —— 后者不该播武器命中声。
		boolean flag = runAsMeleeSwing(() -> performRangedDamage(target, damage, kb));
		this.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 1.0F);
		if (flag && shouldHurtWeapon(getMainHandItem())) {
			getMainHandItem().hurtAndBreak(1, this, EquipmentSlot.MAINHAND);
		}
		return flag;
	}

	public boolean hurt(DamageSource source, float amount) {
		Crackiness.Level crack = this.getCrackiness();
		boolean flag = super.hurt(source, amount);
		if (flag && this.getCrackiness() != crack) {
			this.playSound(SoundEvents.IRON_GOLEM_DAMAGE, 1.0F, 1.0F);
		}
		return flag;
	}

	public Crackiness.Level getCrackiness() {
		return Crackiness.GOLEM.byFraction(this.getGuardedDataImpl() / this.getMaxHealth());
	}

	public void handleEntityEvent(byte event) {
		if (event == 4) {
			this.attackAnimationTick = 10;
			this.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 1.0F);
		} else {
			super.handleEntityEvent(event);
		}

	}

	public int getAttackAnimationTick() {
		return this.attackAnimationTick;
	}

	protected SoundEvent getHurtSound(DamageSource p_28872_) {
		return SoundEvents.IRON_GOLEM_HURT;
	}

	protected SoundEvent getDeathSound() {
		return SoundEvents.IRON_GOLEM_DEATH;
	}

	protected void playStepSound(BlockPos p_28864_, BlockState p_28865_) {
		this.playSound(SoundEvents.IRON_GOLEM_STEP, 1.0F, 1.0F);
	}

	public boolean checkSpawnObstruction(LevelReader p_28853_) {
		BlockPos blockpos = this.blockPosition();
		BlockPos blockpos1 = blockpos.below();
		BlockState blockstate = p_28853_.getBlockState(blockpos1);
		if (!blockstate.entityCanStandOn(p_28853_, blockpos1, this)) {
			return false;
		} else {
			for (int i = 1; i < 3; ++i) {
				BlockPos blockpos2 = blockpos.above(i);
				BlockState blockstate1 = p_28853_.getBlockState(blockpos2);
				if (!NaturalSpawner.isValidEmptySpawnBlock(p_28853_, blockpos2, blockstate1, blockstate1.getFluidState(), EntityType.IRON_GOLEM)) {
					return false;
				}
			}

			return NaturalSpawner.isValidEmptySpawnBlock(p_28853_, blockpos, p_28853_.getBlockState(blockpos), Fluids.EMPTY.defaultFluidState(), EntityType.IRON_GOLEM) && p_28853_.isUnobstructed(this);
		}
	}

	public Vec3 getLeashOffset() {
		return new Vec3(0.0D, 0.875F * this.getEyeHeight(), this.getBbWidth() * 0.4F);
	}

	protected InteractionResult mobInteractImpl(Player player, InteractionHand hand) {
		ItemStack itemstack = player.getItemInHand(hand);
		if (getMaterials().size() != MetalGolemPartType.values().length)
			return super.mobInteractImpl(player, hand);
		var mat = getMaterials().get(MetalGolemPartType.BODY.ordinal());
		Ingredient ing = GolemMaterialConfig.get().getRepairIngredient(mat.id());
		if (!ing.test(itemstack)) {
			if (MGConfig.COMMON.strictInteract.get() && !itemstack.isEmpty())
				return InteractionResult.PASS;
			return super.mobInteractImpl(player, hand);
		}
		if (!player.getAbilities().instabuild && isHostile()) return InteractionResult.PASS;
		if (getGuardedDataImpl() >= getMaxHealth() && !isReforged()) {
			return InteractionResult.PASS;
		}
		repairWithItem();
		if (!player.getAbilities().instabuild) {
			itemstack.shrink(1);
		}
		if (!this.level().isClientSide()) {
			GolemTriggers.HOT_FIX.get().trigger((ServerPlayer) player);
		}
		return InteractionResult.sidedSuccess(this.level().isClientSide);
	}

	@Override
	public Vec3 getVehicleAttachmentPoint(Entity vehicle) {
		var event = new GolemRidingOffsetEvent(this);
		event.setOffset(new Vec3(0, getBbHeight() * 0.265, 0));
		NeoForge.EVENT_BUS.post(event);
		return event.getOffset();
	}

	@Override
	public double getRidingSink() {
		return -getBbHeight() * 0.26 + 0.27;
	}

	public boolean hasGolemSaddle() {
		return getLeftShoulder().getItem().getItem() instanceof GolemSaddleItem
				|| getRightShoulder().getItem().getItem() instanceof GolemSaddleItem;
	}

	/** 大型傀儡作为乘客基础占 3 座，体型每 +0.5 倍多占 1 座。 */
	@Override
	public double seatWeight() {
		return 3.0 + sizeScale() * 2.0;
	}

	public double getPassengersRidingOffset() {
		return ridingOffset();
	}

	@Override
	public boolean canAddPassenger(Entity rider) {
		return canSeat(rider);
	}

	@Override
	protected void positionRider(Entity rider, Entity.MoveFunction setPos) {
		if (!getPassengers().contains(rider)) return;
		positionRiderBySeat(rider, setPos);
		// 与犬形同一套：乘客身体对齐坐骑，头部相对身体限幅。
		// 不校正的话，乘客的 yHeadRot 是世界绝对朝向，而身体被固定在坐骑上，
		// 渲染时算 yHeadRot - yBodyRot 可能接近 180° —— 模型把头拧到背后，
		// 表现为「玩家上下移动时乘客背对着玩家俯仰」。
		// <p>
		// <b>控制乘客排除</b>（与 {@link #onPassengerTurned} 一致）：他的身体朝向应当由自己的
		// 视角决定，不该被坐骑按着头摆。非控制乘客（肩上的同伴傀儡）才需要跟着坐骑身体转。
		if (!isCenterSeat(rider) && getControllingPassenger() != rider) clampRotation(rider);
	}

	public void onPassengerTurned(Entity rider) {
		if (this.getControllingPassenger() != rider) {
			clampRotation(rider);
		}
	}

	/**
	 * 让乘客的<b>身体</b>对齐坐骑身体，不限制乘客自己的朝向。
	 * <p>
	 * 只改 {@code yBodyRot}：它是「躯干朝向」，被强制对齐坐骑后，渲染时算的是
	 * {@code yHeadRot - yBodyRot}，乘客往哪儿看都不会让模型把头拧到背后 —— 这正是要的效果。
	 * <p>
	 * 不再动 {@code yRot} / {@code yHeadRot}：那两个是乘客自己的朝向与视线，
	 * 对玩家乘客来说就是他的视角。以前在这里 clamp 到坐骑朝向 ±160°，
	 * 相当于强行扭玩家的视角，超出阈值还会与坐骑朝向构成正反馈（疯狂旋转）。
	 */
	private void clampRotation(Entity rider) {
		rider.setYBodyRot(this.getYRot());
	}

	/** 中间站立位渲染期间临时置 true，让它的模型不进入"骑坐"姿势。仅客户端渲染使用。 */
	private boolean centerRiderStanding = false;

	public void setCenterRiderStanding(boolean standing) {
		this.centerRiderStanding = standing;
	}

	@Override
	public boolean shouldRiderSit() {
		return !centerRiderStanding;
	}

	/**
	 * 肩鞍被取下（座位数变少）时，把装不下的乘客放下来。
	 * <p>
	 * {@code prevLeftSeats} / {@code prevRightSeats} 只用来检测「这一 tick 座位是否变少」，
	 * 具体踢谁由 {@link #allocateSeats()} 的重算结果决定 —— 每个乘客占的座位数不同，
	 * 按固定索引区间猜会踢错人。
	 */
	private void tickSaddleSeats() {
		double left = saddleSeats(getLeftShoulder().getItem());
		double right = saddleSeats(getRightShoulder().getItem());
		boolean shrunk = prevLeftSeats >= 0 && (left < prevLeftSeats || right < prevRightSeats);
		prevLeftSeats = left;
		prevRightSeats = right;
		// 座位变少要踢人；另外每 tick 都兜底检查一次「现有乘客还装得下吗」——
		// 乘客自己的体型也会变（升级/降级），装不下的必须下车，否则会飘在空中。
		var assigned = allocateSeats();
		if (!shrunk && assigned.size() == getPassengers().size()) return;
		List<Entity> eject = new ArrayList<>();
		for (Entity p : getPassengers()) {
			if (!assigned.containsKey(p)) eject.add(p);
		}
		// 先收集再下车：stopRiding 会改 getPassengers()。
		for (var e : eject) e.stopRiding();
	}

	/**
	 * 走路时身体左右摆动的角度（度）。渲染乘客时用它跟随摆动，和 {@code MetalGolemRenderer#setupRotations}
	 * 用的是同一份算法，两边不会漂移。
	 */
	public float getRideSwayRoll(float partialTick) {
		if (walkAnimation.speed() < 0.01F) return 0;
		float period = 13.0F;
		float f1 = walkAnimation.position() - walkAnimation.speed() * (1.0F - partialTick) + 6.0F;
		float f2 = (Math.abs(f1 % period - 6.5F) - 3.25F) / 3.25F;
		return 6.5F * f2;
	}

	/**
	 * 背着 Mob 乘客时，原版会让坐骑的身体完全不转。
	 * <p>
	 * {@code BodyRotationControl.clientTick()} 在静止时只有 {@code notCarryingMobPassengers()}
	 * 为真才调 {@code rotateBodyIfNecessary()}：
	 * <pre>
	 *   private boolean notCarryingMobPassengers() {
	 *       return !(this.mob.getFirstPassenger() instanceof Mob);
	 *   }
	 * </pre>
	 * 那条规则是给原版坐骑（马/猪）准备的 —— 背着怪时不该自己扭身甩动乘客。
	 * 但傀儡的乘客是<b>坐在肩鞍上的同伴傀儡</b>，身体不转会表现为「头转了 180°，身子纹丝不动」。
	 * <p>
	 * 这里在傀儡自己身上补一次静止转向：沿 {@code tickHeadTurn} 的原有语义，
	 * 让 {@code yBodyRot} 以 0.3 的系数追随 {@code yHeadRot}，并把偏差限制在 ±50°。
	 * 移动时原版那条分支已经正常处理，不用管。
	 */
	@Override
	protected float tickHeadTurn(float yBodyRot, float yHeadRot) {
		// 原版 BodyRotationControl 在 getFirstPassenger() instanceof Mob 时不调
		// rotateBodyIfNecessary()，于是 aiStep 传给 tickHeadTurn 的第一个参数就是
		// yBodyRot 自己 —— 原版那行 yBodyRot += wrapDegrees(参数1 - yBodyRot) * 0.3
		// 恒为 0，身体永远不动。这正是「头转了、身子纹丝不动」的成因。
		//
		// 所以载着傀儡乘客且静止时，这里<b>完整接管</b>原版逻辑，用自己的推进量：
		// 先按 0.3 系数把身体转向 yHeadRot，再限幅到 ±50°，最后按原版规则返回头朝向。
		//
		// 不能调 super() 再补一次：super 内部已经推进过一次（用的是过期参数），
		// 外面再推进一次就是同 tick 两次、两个基准互相拉扯 → 高频抖动（已踩过）。
		if (getFirstPassenger() instanceof Mob && !isMovingHorizontally()) {
			// 与原版同一套算法，只是把「参数1」换成 yHeadRot（身体该追随的目标）。
			// 原版用 0.3 插值 + ±50° 限幅，两段是先后关系：先插值靠近，再强制拉进 50° 内。
			float d = Mth.wrapDegrees(this.yHeadRot - this.yBodyRot);
			this.yBodyRot += d * 0.3F;
			float diff = Mth.wrapDegrees(this.yHeadRot - this.yBodyRot);
			if (Math.abs(diff) > 50.0F) {
				this.yBodyRot += diff - Mth.sign(diff) * 50.0F;
			}
			// 与原版一致：头相对身体偏转超过 ±90° 时把返回值取反。
			if (diff < -90.0F || diff >= 90.0F) return -yHeadRot;
			return yHeadRot;
		}
		return super.tickHeadTurn(yBodyRot, yHeadRot);
	}

	/** 本 tick 是否有水平位移（与原版 {@code BodyRotationControl.isMoving()} 同一判据）。 */
	private boolean isMovingHorizontally() {
		double dx = getX() - xo;
		double dz = getZ() - zo;
		return dx * dx + dz * dz > 2.5E-7D;
	}

	@Override
	public LivingEntity getControllingPassenger() {
		// 只有玩家能真正操控坐骑。若把另一个傀儡当成 controlling passenger，
		// 原版 Mob#updateControlFlags 会以为坐骑被 Mob 控制，直接关掉 MOVE/JUMP/LOOK 标志
		// → 傀儡只会被推着走，所有 AI 技能和目标攻击全部失效。
		return getPlayerPassenger();
	}

	protected Vec2 getRiddenRotation(LivingEntity rider) {
		return new Vec2(rider.getXRot() * 0.5F, rider.getYRot());
	}

	@Override
	protected Vec3 getRiddenInput(Player player, Vec3 input) {
		float forward = player.zza;
		if (forward <= 0) forward *= 0.25F;
		Vec3 ans = new Vec3(player.xxa * 0.5F, 0, forward);
		if (player.isShiftKeyDown()) ans = ans.add(0, -1, 0);
		return ans;
	}

	@Override
	protected float getRiddenSpeed(Player rider) {
		return (float) (getAttributeValue(Attributes.MOVEMENT_SPEED) * MGConfig.COMMON.riddenSpeedFactor.get());
	}

	public float getJumpStrength() {
		var attr = getAttribute(GolemTypes.GOLEM_JUMP.holder());
		float ans = attr == null ? 0.5F : (float) attr.getValue();
		ans *= getScale();
		var ins = getEffect(MobEffects.JUMP);
		if (ins != null) ans *= 1 + (ins.getAmplifier() + 1) * 0.625F;
		return ans;
	}

	// ------ 骑乘（与犬形共用 MountChargeManager）

	@Override
	public MountChargeManager<?> chargeManager() {
		return chargeManager;
	}

	@Override
	public void setChargeActive(boolean active) {
		entityData.set(DATA_CHARGE_ACTIVE, active);
	}

	@Override
	public boolean isChargeActive() {
		return entityData.get(DATA_CHARGE_ACTIVE);
	}

	@Override
	public void setChargeDir(float x, float z) {
		entityData.set(DATA_CHARGE_DIR_X, x);
		entityData.set(DATA_CHARGE_DIR_Z, z);
	}

	@Override
	public float getChargeDirX() {
		return entityData.get(DATA_CHARGE_DIR_X);
	}

	@Override
	public float getChargeDirZ() {
		return entityData.get(DATA_CHARGE_DIR_Z);
	}

	@Override
	public int getJumpCd() {
		return entityData.get(DATA_JUMP_CD);
	}

	@Override
	public void setJumpCd(int cd) {
		entityData.set(DATA_JUMP_CD, cd);
	}

	@Override
	public int getChargeCd() {
		return entityData.get(DATA_CHARGE_CD);
	}

	@Override
	public void setChargeCd(int cd) {
		entityData.set(DATA_CHARGE_CD, cd);
	}

	@Override
	public EarthquakeHelper.Instance getJumpAttack() {
		return rideJump;
	}

	@Override
	public void setJumpAttack(EarthquakeHelper.Instance ins) {
		rideJump = ins;
	}

	@Override
	public int getJumpDelay() {
		return rideJumpDelay;
	}

	@Override
	public void setJumpDelay(int delay) {
		rideJumpDelay = delay;
	}

	@Override
	public boolean isJumpReady() {
		return entityData.get(DATA_JUMP_READY);
	}

	@Override
	public void setJumpReady(boolean ready) {
		entityData.set(DATA_JUMP_READY, ready);
	}

	@Override
	public SoundEvent rideCooldownPing() {
		return SoundEvents.VILLAGER_CELEBRATE;
	}

	@Override
	protected void tickRidden(Player player, Vec3 vec3) {
		super.tickRidden(player, vec3);
		Vec2 rot = getRiddenRotation(player);
		setRot(rot.y, rot.x);
		yRotO = yBodyRot = yHeadRot = getYRot();
		if (isControlledByLocalInstance()) {
			controlledChargeTick(player);
			if (this.onGround() || this.isInFluidType()) {
				if (player.jumping) {
					this.executeRidersJump(vec3);
				}
			}
		}
	}

	protected void executeRidersJump(Vec3 action) {
		Vec3 vec3 = this.getDeltaMovement();
		float jump = getJumpStrength();
		this.hasImpulse = true;
		// 只在服务端确认过「存在可用技能」时才走技能路径：客户端判断不了真实冷却，
		// 否则会出现本地起跳很高、服务端却因冷却拒绝结算的错位。
		var ins = isJumpReady() ? RideSkillPick.jump(this) : null;
		if (ins != null) {
			ins.modifier().performJump(this, ins.lv());
			ins.addCD();
			ModularGolems.HANDLER.toServer(DogSkillToServer.of(ins));
			return;
		}
		this.setDeltaMovement(vec3.x, jump, vec3.z);
		CommonHooks.onLivingJump(this);
		if (action.z <= 0.0D) return;
		float x0 = Mth.sin(this.getYRot() * ((float) Math.PI / 180F));
		float z0 = Mth.cos(this.getYRot() * ((float) Math.PI / 180F));
		this.setDeltaMovement(this.getDeltaMovement().add(-0.4F * x0 * jump, 0.0D, 0.4F * z0 * jump));
	}

	@Override
	public void checkRide(LivingEntity target) {
		// 交给坐骑自己的 canAddPassenger 判断能否承载（按体型/座位数校验）；
		// 这里不做"犬形必须严格比大型傀儡宽"之类的预筛，否则体型刚好够时会被挡住、直接掉到地上。
		// 装了肩鞍的大型傀儡也能驮大型傀儡：单边座位数够（ceil(scale) ≥ 3）就坐得下。
		if (target instanceof DogGolemEntity
				|| target instanceof MetalGolemEntity metal && metal != this && metal.hasGolemSaddle()) {
			startRiding(target);
		}
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		chargeManager.tickCharge();
		var target = getTarget();
		if (target == null) entityData.set(TARGET, new Vector3f(0, 0, 0));
		else {
			var center = target.position().add(0, target.getBbHeight() / 2, 0);
			entityData.set(TARGET, center.subtract(position()).toVector3f());
		}
	}

	public Vec3 getTargetAimPos() {
		return new Vec3(entityData.get(TARGET));
	}

	@Override
	public int getShoulderAnimStarting() {
		return animState.getStartingAnim();
	}

	@Override
	public int getShoulderAnimEnding() {
		return animState.getEndingAnim();
	}

	@Override
	public int[] shoulderSlotIndexes() {
		return new int[]{-1, 1};
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		// Legacy
		if (tag.contains("left_shoulder", Tag.TAG_COMPOUND)) {
			leftShoulder = ItemStack.parseOptional(registryAccess(), tag.getCompound("left_shoulder"));
		}
		if (tag.contains("right_shoulder", Tag.TAG_COMPOUND)) {
			rightShoulder = ItemStack.parseOptional(registryAccess(), tag.getCompound("right_shoulder"));
		}
	}

	public ItemWrapper getLeftShoulder() {
		return leftShoulderHandler.wrapper();
	}

	public ItemWrapper getRightShoulder() {
		return rightShoulderHandler.wrapper();
	}

	public boolean shouldHurtWeapon(ItemStack stack) {
		return stack.isDamageableItem() && stack.is(MGTagGen.GOLEM_DAMAGEABLE);
	}

	@Override
	public int getPreviewScale() {
		return 20;
	}


	public boolean hasShoulderSaddle() {
		return false; // no saddle implementation as of now
	}
}