package dev.xkmc.modulargolems.content.entity.dog;

import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.IShoulderWeaponSupportEntity;
import dev.xkmc.modulargolems.content.entity.common.TargetingAnimState;
import dev.xkmc.mob_weapon_api.api.ai.ItemWrapper;
import dev.xkmc.modulargolems.content.entity.common.SweepGolemEntity;
import dev.xkmc.modulargolems.content.entity.goals.GolemMeleeGoal;
import dev.xkmc.modulargolems.content.entity.goals.GolemRiddenMeleeGoal;
import dev.xkmc.modulargolems.content.entity.impl.DogSeatImpl;
import dev.xkmc.modulargolems.content.entity.impl.GolemBeamSource;
import dev.xkmc.modulargolems.content.entity.impl.GolemInvManager.ExtraSlot;
import dev.xkmc.modulargolems.content.item.equipments.IGolemEquipmentItem;
import dev.xkmc.modulargolems.content.item.ranged.IGenericShoulderWeapon;
import dev.xkmc.modulargolems.content.item.ranged.CannonPoseUtil;
import dev.xkmc.modulargolems.content.item.ranged.IDogBackWeapon;
import dev.xkmc.modulargolems.content.modifier.special.ChargeHelper;
import dev.xkmc.modulargolems.content.item.ranged.IGenericShoulderWeapon;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import dev.xkmc.modulargolems.content.modifier.special.RideSkillPick;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import dev.xkmc.more_wolf_armors.content.WolfArmorItem;
import dev.xkmc.more_wolf_armors.init.MoreWolfArmors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AnimalArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.CommonHooks;
import org.jetbrains.annotations.Nullable;

import java.util.List;

@SerialClass
public class DogGolemEntity extends AbstractGolemEntity<DogGolemEntity, DogGolemPartType>
		implements MountChargeManager.View, IShoulderWeaponSupportEntity, DogSeatImpl {
	public static final EntityDataAccessor<Integer> DATA_JUMP_CD = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.INT);
	public static final EntityDataAccessor<Boolean> DATA_CHARGE_ACTIVE = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.BOOLEAN);
	public static final EntityDataAccessor<Float> DATA_CHARGE_DIR_X = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.FLOAT);
	public static final EntityDataAccessor<Float> DATA_CHARGE_DIR_Z = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.FLOAT);
	public static final EntityDataAccessor<Integer> DATA_CHARGE_CD = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.INT);
	/**
	 * 「坐骑 + 背上乘客」里是否存在可用的跳跃技能，由服务端每 tick 计算后同步。
	 * <p>
	 * 客户端不能自己看 {@code getPersistentData()} 判断冷却：那份时间戳不会同步给客户端，
	 * 客户端会永远认为可用，于是本地起跳、服务端却因真实冷却拒绝结算。
	 */
	public static final EntityDataAccessor<Boolean> DATA_JUMP_READY = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.BOOLEAN);

	private static final EntityDataAccessor<ItemStack> SHOULDER_ITEM = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<Vector3f> SHOULDER_TARGET = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.VECTOR3);
	@SerialField
	private ItemStack shoulderSlot = ItemStack.EMPTY;
	private final dev.xkmc.modulargolems.content.entity.impl.GolemInvManager.ExtraSlot shoulderSlotHandler = registerExtraSlot(SHOULDER_ITEM, () -> shoulderSlot, e -> shoulderSlot = e);

	private final MountChargeManager chargeManager = new MountChargeManager(this);
	public final TargetingAnimState shoulderAnimState = new TargetingAnimState();
	private EarthquakeHelper.Instance jumpAttack;
	private int jumpAttackDelay = 0;

	public DogGolemEntity(EntityType<DogGolemEntity> type, Level level) {
		super(type, level);
		registerArrowSlot(true);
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

	@Override
	public void tick() {
		super.tick();
		shoulderAnimState.tick(this);
		if (!level().isClientSide() && !ItemStack.matches(entityData.get(SHOULDER_ITEM), shoulderSlot)) {
			entityData.set(SHOULDER_ITEM, shoulderSlot.copy());
		}
	}


	public float getJumpStrength() {
		float ans = (float) getAttributeValue(GolemTypes.GOLEM_JUMP.holder());
		ans *= getScale();
		MobEffectInstance ins = getEffect(MobEffects.JUMP);
		if (ins != null) {
			int lv = ins.getAmplifier() + 1;
			ans *= (1 + lv * 0.625f);
		}
		return ans;
	}

	@Override
	public int[] shoulderSlotIndexes() {
		return new int[]{0};
	}

	// ride

	protected void tickRidden(Player player, Vec3 vec3) {
		super.tickRidden(player, vec3);
		Vec2 vec2 = this.getRiddenRotation(player);
		this.setRot(vec2.y, vec2.x);
		this.yRotO = this.yBodyRot = this.yHeadRot = this.getYRot();
		if (this.isControlledByLocalInstance()) {
			this.controlledChargeTick(player);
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
		var aimTarget = getTarget();
		if (aimTarget == null) this.entityData.set(SHOULDER_TARGET, new Vector3f(0, 0, 0));
		else this.entityData.set(SHOULDER_TARGET, aimTarget.position().add(0, aimTarget.getBbHeight() / 2, 0).subtract(position()).toVector3f());
		tickShoulderWeapon();
		dismountRidersWithShoulderWeapon();
		chargeManager.tickCharge();
	}

	@Override
	public CannonPoseUtil getCannonPose(CannonPoseUtil base) {
		if (base == CannonPoseUtil.FLAME_THROWER || base == CannonPoseUtil.BEACON)
			return CannonPoseUtil.DOG_FLAME_THROWER;
		return CannonPoseUtil.DOG_BEACON_CANNON;
	}

	@Override
	public Vec3 getTargetAimPos() {
		return new Vec3(this.entityData.get(SHOULDER_TARGET));
	}

	private void tickShoulderWeapon() {
		var stack = getShoulderSlot().getItem();
		if (!stack.isEmpty() && stack.getItem() instanceof IGenericShoulderWeapon weapon) {
			IDogBackWeapon.of(weapon).onTick(this, stack);
		}
	}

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
		CommonHooks.onLivingJump(this);
		if (action.z <= 0.0D) return;
		float x0 = Mth.sin(this.getYRot() * ((float) Math.PI / 180F));
		float z0 = Mth.cos(this.getYRot() * ((float) Math.PI / 180F));
		this.setDeltaMovement(this.getDeltaMovement().add(-0.4F * x0 * jump, 0.0D, 0.4F * z0 * jump));
	}

	public double getPassengersRidingOffset() {
		return ridingOffset();	}

	protected void positionRider(Entity rider, Entity.MoveFunction setPos) {
		int index = this.getPassengers().indexOf(rider);
		if (index < 0) return;
		positionRiderBySeat(rider, setPos);
		// 控制乘客排除（与 onPassengerTurned 一致）：他的身体朝向由自己的视角决定，
		// 不该被坐骑按着头摆。原来的 index > 0 只是碰巧把他排除了（控制乘客总在首位），
		// 乘客顺序一变就会失效，所以显式判断。
		if (index > 0 && this.getControllingPassenger() != rider) {
			this.clampRotation(rider);
		}
	}

	public void onPassengerTurned(Entity rider) {
		if (this.getControllingPassenger() != rider) {
			this.clampRotation(rider);
		}
	}

	/**
	 * 让乘客的<b>身体</b>对齐坐骑身体，不限制乘客自己的朝向。
	 * <p>
	 * 只改 {@code yBodyRot}：渲染时算的是 {@code yHeadRot - yBodyRot}，乘客往哪儿看
	 * 都不会让模型把头拧到背后。不再动 {@code yRot} / {@code yHeadRot}——
	 * 对玩家乘客来说那是他的视角，以前 clamp 到 ±160° 会强行扭视角。
	 */
	private void clampRotation(Entity rider) {
		rider.setYBodyRot(this.getYRot());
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

	protected static final EntityDataAccessor<Byte> DATA_FLAGS_ID = SynchedEntityData.defineId(DogGolemEntity.class, EntityDataSerializers.BYTE);

	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(DATA_FLAGS_ID, (byte) 0);
		builder.define(DATA_JUMP_CD, -1);
		builder.define(DATA_CHARGE_ACTIVE, false);
		builder.define(DATA_CHARGE_DIR_X, 0.0F);
		builder.define(DATA_CHARGE_DIR_Z, 0.0F);
		builder.define(DATA_CHARGE_CD, -1);
		builder.define(DATA_JUMP_READY, false);
		builder.define(SHOULDER_ITEM, ItemStack.EMPTY);
		builder.define(SHOULDER_TARGET, new Vector3f(0, 0, 0));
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
		if (!player.isShiftKeyDown() && itemstack.isEmpty())
			return super.mobInteractImpl(player, hand);
		else {
			if (!level().isClientSide()) {
				ItemStack armor = getBodyArmorItem();
				if (!armor.isEmpty() && armor.getItem() instanceof AnimalArmorItem ani) {
					if (ani.getMaterial().value().repairIngredient().get().test(itemstack) && armor.isDamaged()) {
						itemstack.shrink(1);
						playSound(SoundEvents.WOLF_ARMOR_REPAIR);
						int i = (int) (armor.getMaxDamage() * 0.125F);
						armor.setDamageValue(Math.max(0, armor.getDamageValue() - i));
						return InteractionResult.SUCCESS;
					}
				}
				if (canModify(player)) {
					if (itemstack.is(MGTagGen.C_WOLF_ARMORS)) {
						if (getItemBySlot(EquipmentSlot.BODY).isEmpty()) {
							if (!level().isClientSide()) {
								setItemSlot(EquipmentSlot.BODY, itemstack.split(1));
							}
							return InteractionResult.CONSUME;
						}
					}
					setInSittingPose(!isInSittingPose());
				}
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

	// armor

	protected void actuallyHurt(DamageSource source, float amount) {
		if (!this.canArmorAbsorb(source)) {
			super.actuallyHurt(source, amount);
		} else {
			ItemStack stack = getBodyArmorItem();
			int i = stack.getDamageValue();
			int j = stack.getMaxDamage();
			stack.hurtAndBreak(Mth.ceil(amount), this, EquipmentSlot.BODY);
			if (Crackiness.WOLF_ARMOR.byDamage(i, j) != Crackiness.WOLF_ARMOR.byDamage(this.getBodyArmorItem())) {
				this.playSound(SoundEvents.WOLF_ARMOR_CRACK);
				if (level() instanceof ServerLevel serverlevel) {
					ItemStack item = Items.ARMADILLO_SCUTE.getDefaultInstance();
					if (ModList.get().isLoaded(MoreWolfArmors.MODID)) {
						if (stack.getItem() instanceof WolfArmorItem armor) {
							item = armor.getBreakParticleItem(stack);
						}
					}
					serverlevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, item),
							getX(), getY() + 1.0, getZ(), 20, 0.2, 0.1, 0.2, 0.1);
				}
			}
		}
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

	private boolean canArmorAbsorb(DamageSource source) {
		if (source.is(DamageTypeTags.BYPASSES_WOLF_ARMOR) || source.is(DamageTypeTags.BYPASSES_ARMOR)) {
			return false;
		}
		return this.hasArmor();
	}

	protected void hurtArmor(DamageSource source, float amount) {
		this.doHurtEquipment(source, amount, EquipmentSlot.BODY);
	}

	public boolean hasArmor() {
		return getBodyArmorItem().is(MGTagGen.C_WOLF_ARMORS);
	}

	@Override
	public int getPreviewScale() {
		return 32;
	}

}
