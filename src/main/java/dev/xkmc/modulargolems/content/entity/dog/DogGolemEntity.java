package dev.xkmc.modulargolems.content.entity.dog;

import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.mob_weapon_api.api.ai.ItemWrapper;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.IShoulderWeaponSupportEntity;
import dev.xkmc.modulargolems.content.entity.common.SweepGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.TargetingAnimState;
import dev.xkmc.modulargolems.content.entity.goals.GolemRiddenMeleeGoal;
import dev.xkmc.modulargolems.content.entity.impl.DogSeatImpl;
import dev.xkmc.modulargolems.content.entity.impl.GolemBeamSource;
import dev.xkmc.modulargolems.content.entity.impl.GolemInvManager.ExtraSlot;
import dev.xkmc.modulargolems.content.item.equipments.IGolemEquipmentItem;
import dev.xkmc.modulargolems.content.item.ranged.CannonPoseUtil;
import dev.xkmc.modulargolems.content.item.ranged.IDogBackWeapon;
import dev.xkmc.modulargolems.content.item.ranged.IGenericShoulderWeapon;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import dev.xkmc.modulargolems.content.modifier.special.RideSkillPick;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

@SerialClass
public class DogGolemEntity extends AbstractGolemEntity<DogGolemEntity, DogGolemPartType>
		implements MountChargeManager.View, IShoulderWeaponSupportEntity, DogSeatImpl {

	private static final EntityDataAccessor<Vector3f> SHOULDER_TARGET = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.VECTOR3);
	private static final EntityDataAccessor<ItemStack> SHOULDER_ITEM = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.ITEM_STACK);

	public static final EntityDataAccessor<Byte> DATA_FLAGS_ID = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.BYTE);
	public static final EntityDataAccessor<Integer> DATA_JUMP_CD = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.INT);
	// 同步冲锋方向：骑乘端在本地预测位移，首帧视线还没压平时可以退回用它
	public static final EntityDataAccessor<Boolean> DATA_CHARGE_ACTIVE = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.BOOLEAN);
	public static final EntityDataAccessor<Float> DATA_CHARGE_DIR_X = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.FLOAT);
	public static final EntityDataAccessor<Float> DATA_CHARGE_DIR_Z = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.FLOAT);
	// 剩余冲锋冷却，只用于给骑乘端显示倒计时
	public static final EntityDataAccessor<Integer> DATA_CHARGE_CD = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.INT);
	/**
	 * 「坐骑 + 背上乘客」里是否存在可用的跳跃技能，由服务端每 tick 计算后同步。
	 * <p>
	 * 客户端不能自己看 {@code getPersistentData()} 判断冷却：那份时间戳不会同步给客户端，
	 * 客户端会永远认为可用，于是本地起跳、服务端却因真实冷却拒绝结算。
	 */
	public static final EntityDataAccessor<Boolean> DATA_JUMP_READY = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.BOOLEAN);

	@SerialClass.SerialField(toClient = true)
	private ItemStack shoulderSlot = ItemStack.EMPTY;
	private final ExtraSlot shoulderSlotHandler = registerExtraSlot(SHOULDER_ITEM, () -> this.shoulderSlot, e -> this.shoulderSlot = e);

	private final MountChargeManager chargeManager = new MountChargeManager(this);
	public final TargetingAnimState shoulderAnimState = new TargetingAnimState();
	private EarthquakeHelper.Instance jumpAttack;
	private int jumpAttackDelay = 0;

	public DogGolemEntity(EntityType<DogGolemEntity> type, Level level) {
		super(type, level);
		registerArrowSlot(true);
		setMaxUpStep(1);
	}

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
		return jumpAttack;
	}

	@Override
	public void setJumpAttack(EarthquakeHelper.Instance ins) {
		jumpAttack = ins;
	}

	@Override
	public int getJumpDelay() {
		return jumpAttackDelay;
	}

	@Override
	public void setJumpDelay(int delay) {
		jumpAttackDelay = delay;
	}

	@Override
	public boolean isJumpReady() {
		return entityData.get(DATA_JUMP_READY);
	}

	@Override
	public void setJumpReady(boolean ready) {
		entityData.set(DATA_JUMP_READY, ready);
	}

	public float getTailAngle() {
		if (this.isAngry()) {
			return 1.5393804F;
		} else {
			float percentage = 1 - this.getGuardedDataImpl() / this.getMaxHealth();
			return (0.55F - percentage * 0.16F) * (float) Math.PI;
		}
	}

	public ItemWrapper getShoulderSlot() {
		return shoulderSlotHandler.wrapper();
	}

	// ride

	public float getJumpStrength() {
		float ans = (float) getAttributeValue(GolemTypes.GOLEM_JUMP.get());
		ans *= getScale();
		MobEffectInstance ins = getEffect(MobEffects.JUMP);
		if (ins != null) {
			int lv = ins.getAmplifier() + 1;
			ans *= (1 + lv * 0.625f);
		}
		return ans;
	}

	protected void tickRidden(Player player, Vec3 vec3) {
		super.tickRidden(player, vec3);
		Vec2 vec2 = this.getRiddenRotation(player);
		this.setRot(vec2.y, vec2.x);
		this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();
		if (this.isControlledByLocalInstance()) {
			controlledChargeTick(player);
			if (this.onGround() || this.isInFluidType()) {
				if (player.jumping) {
					this.executeRidersJump(vec3);
				}
			}
		}

	}

	protected Vec2 getRiddenRotation(LivingEntity rider) {
		return new Vec2(rider.getXRot() * 0.5F, rider.getYRot());
	}

	protected Vec3 getRiddenInput(Player player, Vec3 input) {
		// 冲刺期间位移归冲锋所有，转向只会把它的路线带偏
		if (this.entityData.get(DATA_CHARGE_ACTIVE)) return Vec3.ZERO;
		float f = player.xxa * 0.5F;
		float f1 = player.zza;
		if (f1 <= 0.0F) {
			f1 *= 0.25F;
		}
		var ans = new Vec3(f, 0.0D, f1);
		if (player.isShiftKeyDown()) {
			ans = ans.add(0, -1, 0);
		}
		return ans;
	}

	public LivingEntity getControllingPassenger() {
		// 只要车上有玩家就由玩家控制；否则交给骑上来的傀儡（组合骑乘）
		Player player = getPlayerPassenger();
		if (player != null) return player;
		Entity entity = this.getFirstPassenger();
		if (entity instanceof AbstractGolemEntity<?, ?> pl) {
			return pl;
		}
		return null;
	}

	protected float getRiddenSpeed(Player rider) {
		return (float) (this.getAttributeValue(Attributes.MOVEMENT_SPEED) *
				MGConfig.COMMON.riddenSpeedFactor.get());
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		var target = getTarget();
		if (target == null) this.entityData.set(SHOULDER_TARGET, new Vector3f(0, 0, 0));
		else
			this.entityData.set(SHOULDER_TARGET, target.position().add(0, target.getBbHeight() / 2, 0).subtract(position()).toVector3f());
		tickShoulderWeapon();
		dismountRidersWithShoulderWeapon();
		chargeManager.tickCharge();
	}

	/**
	 * Runs on both sides, so the client mirrors the deploy state the server drives. The aim point
	 * itself comes from synced data, since the client cannot see the server side target.
	 */
	@Override
	public void aiStep() {
		super.aiStep();
		shoulderAnimState.tick(this);
	}

	/**
	 * The aim point is kept in synced data rather than read from the target directly, because the
	 * client has no access to the server side target and the shoulder pose has to run over there.
	 */
	@Override
	public Vec3 getTargetAimPos() {
		return new Vec3(this.entityData.get(SHOULDER_TARGET));
	}

	@Override
	public int getShoulderAnimStarting() {
		return shoulderAnimState.getStartingAnim();
	}

	@Override
	public int getShoulderAnimEnding() {
		return shoulderAnimState.getEndingAnim();
	}

	@Override
	public int[] shoulderSlotIndexes() {
		return new int[]{0};
	}

	@Override
	public CannonPoseUtil getCannonPose(CannonPoseUtil base) {
		if (base == CannonPoseUtil.FLAME_THROWER || base == CannonPoseUtil.BEACON)
			return CannonPoseUtil.DOG_FLAME_THROWER;
		return CannonPoseUtil.DOG_BEACON_CANNON;
	}

	/**
	 * Shoulder weapons fire on their own, independently of the melee goal. The dog uses the generic
	 * shoulder weapon view so that weapons written against {@code IShoulderWeapon} alone keep working
	 * on the two legged golems without having to change.
	 */
	private void tickShoulderWeapon() {
		var stack = getShoulderSlot().getItem();
		if (!stack.isEmpty() && stack.getItem() instanceof IGenericShoulderWeapon weapon) {
			IDogBackWeapon.of(weapon).onTick(this, stack);
		}
	}

	/**
	 * A shoulder mounted weapon blocks riding, so anyone already on board is dropped off.
	 */
	private void dismountRidersWithShoulderWeapon() {
		if (getShoulderSlot().getItem().isEmpty()) return;
		for (var rider : List.copyOf(getPassengers())) {
			rider.stopRiding();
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
		ForgeHooks.onLivingJump(this);
		if (action.z <= 0.0D) return;
		float x0 = Mth.sin(this.getYRot() * ((float) Math.PI / 180F));
		float z0 = Mth.cos(this.getYRot() * ((float) Math.PI / 180F));
		this.setDeltaMovement(this.getDeltaMovement().add(-0.4F * x0 * jump, 0.0D, 0.4F * z0 * jump));
	}

	public double getPassengersRidingOffset() {
		return ridingOffset();
	}

	protected void positionRider(Entity rider, Entity.MoveFunction setPos) {
		int index = this.getPassengers().indexOf(rider);
		if (index < 0) return;
		positionRiderBySeat(rider, setPos);
		if (index > 0) {
			this.clampRotation(rider);
		}
	}

	public void onPassengerTurned(Entity rider) {
		if (this.getControllingPassenger() != rider) {
			this.clampRotation(rider);
		}
	}

	/**
	 * 把乘客的身体朝向限制在坐骑朝向附近，头部则保留乘客自己的 look 目标。
	 * <p>
	 * 头必须相对<b>身体</b>限幅（原版坐骑也是 ±85°）：乘客的 {@code yHeadRot} 是世界绝对朝向，
	 * 而渲染时算的是 {@code yHeadRot - yBodyRot}。身体被强制对齐坐骑后，如果头还留着原来的
	 * 绝对朝向不变，差值可能接近 180°，模型就会把头拧到背后（表现为背对目标俯仰）。
	 */
	private void clampRotation(Entity rider) {
		float body = this.getYRot();
		rider.setYBodyRot(body);
		float yr0 = rider.getYRot();
		float dyr = Mth.wrapDegrees(yr0 - body);
		float yr1 = Mth.clamp(dyr, -160.0F, 160.0F);
		rider.yRotO += yr1 - dyr;
		rider.setYRot(yr0 + yr1 - dyr);
		// 头部跟着身体一起校正，但保留乘客自己看哪儿的方向。
		if (rider instanceof LivingEntity le) {
			float head = Mth.wrapDegrees(le.yHeadRot - body);
			le.yHeadRotO += Mth.clamp(head, -85.0F, 85.0F) - head;
			le.setYHeadRot(body + Mth.clamp(head, -85.0F, 85.0F));
		}
	}

	protected boolean canAddPassenger(Entity entity) {
		// a shoulder mounted weapon takes up the back, so it cannot be ridden
		if (!getShoulderSlot().getItem().isEmpty()) return false;
		return allocate(entity) != null;
	}

	@Override
	protected void addPassenger(Entity rider) {
		setInSittingPose(false);
		super.addPassenger(rider);
	}

	// sit

	protected void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_FLAGS_ID, (byte) 0);
		this.entityData.define(DATA_JUMP_CD, -1);
		this.entityData.define(DATA_CHARGE_ACTIVE, false);
		this.entityData.define(DATA_CHARGE_DIR_X, 0.0F);
		this.entityData.define(DATA_CHARGE_DIR_Z, 0.0F);
		this.entityData.define(DATA_CHARGE_CD, -1);
		this.entityData.define(DATA_JUMP_READY, false);
		this.entityData.define(SHOULDER_TARGET, new Vector3f(0, 0, 0));
		this.entityData.define(SHOULDER_ITEM, ItemStack.EMPTY);
	}

	public void addAdditionalSaveData(CompoundTag p_21819_) {
		super.addAdditionalSaveData(p_21819_);
		p_21819_.putBoolean("Sitting", isInSittingPose());
	}

	public void readAdditionalSaveData(CompoundTag p_21815_) {
		super.readAdditionalSaveData(p_21815_);
		this.setInSittingPose(p_21815_.getBoolean("Sitting"));
	}

	public boolean isInSittingPose() {
		return (this.entityData.get(DATA_FLAGS_ID) & 1) != 0;
	}

	public void setInSittingPose(boolean sit) {
		if (isInSittingPose() == sit) return;
		byte b0 = this.entityData.get(DATA_FLAGS_ID);
		this.getNavigation().stop();
		this.setTarget(null);
		if (sit) {
			this.entityData.set(DATA_FLAGS_ID, (byte) (b0 | 1));
		} else {
			this.entityData.set(DATA_FLAGS_ID, (byte) (b0 & -2));
		}

	}

	// ------ vanilla golem behavior

	protected void registerGoals() {
		super.registerGoals();
		this.goalSelector.addGoal(2, meleeGoal);
		this.goalSelector.addGoal(2, new GolemRiddenMeleeGoal(this));
	}

	@Override
	public boolean canAttackType(EntityType<?> type) {
		return super.canAttackType(type) && !isInSittingPose();
	}

	public boolean hurt(DamageSource source, float amount) {
		if (!this.level().isClientSide) {
			this.setInSittingPose(false);
		}
		return super.hurt(source, amount);
	}

	protected SoundEvent getHurtSound(DamageSource p_28872_) {
		return SoundEvents.IRON_GOLEM_HURT;
	}

	protected SoundEvent getDeathSound() {
		return SoundEvents.IRON_GOLEM_DEATH;
	}

	@Override
	protected float getSoundVolume() {
		return 0.4f * super.getSoundVolume();
	}

	@Override
	public float getVoicePitch() {
		return super.getVoicePitch() * 1.5f;
	}

	protected void playStepSound(BlockPos p_28864_, BlockState p_28865_) {
		this.playSound(SoundEvents.WOLF_STEP, 1.0F, 1.0F);
	}

	public Vec3 getLeashOffset() {
		return new Vec3(0.0D, 0.6F * this.getEyeHeight(), this.getBbWidth() * 0.4F);
	}

	protected InteractionResult mobInteractImpl(Player player, InteractionHand hand) {
		if (getMaterials().size() == DogGolemPartType.values().length) {
			var result = tryRepairWithBodyMaterial(player, hand, getMaterials().get(DogGolemPartType.BODY.ordinal()));
			if (result != null) return result;
		}
		ItemStack itemstack = player.getItemInHand(hand);
		if (MGConfig.COMMON.strictInteract.get() && !itemstack.isEmpty())
			return InteractionResult.PASS;
		if (!player.isShiftKeyDown() && (itemstack.isEmpty() || itemstack.getItem() instanceof IGolemEquipmentItem))
			return super.mobInteractImpl(player, hand);
		else {
			if (!this.level().isClientSide() && canModify(player)) {
				this.setInSittingPose(!this.isInSittingPose());
			}
			return InteractionResult.SUCCESS;
		}
	}

	@Override
	public boolean setTargetRaw(@Nullable LivingEntity target) {
		if (target != null && isInSittingPose()) {
			return false;
		}
		return super.setTargetRaw(target);
	}

	@Override
	public boolean isInRangedMode() {
		for (var e : getPassengers()) {
			if (e instanceof SweepGolemEntity<?, ?> h) {
				return h.isInRangedMode();
			}
		}
		return super.isInRangedMode() || isInSittingPose();
	}

	@Override
	public boolean hasRangeAttack() {
		for (var e : getPassengers()) {
			if (e instanceof SweepGolemEntity<?, ?> h) {
				return h.hasRangeAttack();
			}
		}
		return super.hasRangeAttack();
	}
	@Override
	public boolean hasPureRangedWeapon() {
		for (var e : getPassengers()) {
			if (e instanceof SweepGolemEntity<?, ?> h) {
				return h.hasPureRangedWeapon();
			}
		}
		return super.hasPureRangedWeapon();
	}

	@Override
	public int getPreviewScale() {
		return 32;
	}

	public GolemBeamSource.HeadMount getHeadMount() {
		return HeadMount.DOG;
	}

}
