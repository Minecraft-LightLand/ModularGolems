package dev.xkmc.modulargolems.content.entity.metalgolem;

import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.mob_weapon_api.api.ai.ItemWrapper;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.IShoulderWeaponSupportEntity;
import dev.xkmc.modulargolems.content.entity.common.SweepGolemEntity;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemEntity;
import dev.xkmc.modulargolems.content.entity.dog.MountChargeManager;
import dev.xkmc.modulargolems.content.entity.dog.RideCooldownIndicator;
import dev.xkmc.modulargolems.content.entity.impl.GolemInvManager.ExtraSlot;
import dev.xkmc.modulargolems.content.entity.humanoid.weapon.GolemWeaponRegistry;
import dev.xkmc.modulargolems.content.item.equipments.CustomSweepBoxWeapon;
import dev.xkmc.modulargolems.content.item.equipments.ExtraAttackGolemWeapon;
import dev.xkmc.modulargolems.content.item.equipments.IAttackListenerWeapon;
import dev.xkmc.modulargolems.content.item.ranged.IShoulderWeapon;
import dev.xkmc.modulargolems.content.item.ranged.GolemSaddleItem;
import dev.xkmc.modulargolems.content.modifier.special.ChargeHelper;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.init.data.MGLangData;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.joml.Vector3f;

@SerialClass
public class MetalGolemEntity extends SweepGolemEntity<MetalGolemEntity, MetalGolemPartType>
		implements IShoulderWeaponSupportEntity, MountChargeManager.View {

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

	@SerialClass.SerialField(toClient = true)
	private ItemStack leftShoulder = ItemStack.EMPTY;
	private final ExtraSlot leftShoulderHandler = registerExtraSlot(LEFT_SHOULDER, () -> leftShoulder, e -> leftShoulder = e);
	@SerialClass.SerialField(toClient = true)
	private ItemStack rightShoulder = ItemStack.EMPTY;
	private final ExtraSlot rightShoulderHandler = registerExtraSlot(RIGHT_SHOULDER, () -> rightShoulder, e -> rightShoulder = e);

	@SerialClass.SerialField(toClient = true)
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
		this.setMaxUpStep(1);
	}

	protected void defineSynchedData() {
		super.defineSynchedData();
		entityData.define(TARGET, new Vector3f(0, 0, 0));
		entityData.define(LEFT_SHOULDER, ItemStack.EMPTY);
		entityData.define(RIGHT_SHOULDER, ItemStack.EMPTY);
		entityData.define(DATA_CHARGE_ACTIVE, false);
		entityData.define(DATA_CHARGE_DIR_X, 0.0F);
		entityData.define(DATA_CHARGE_DIR_Z, 0.0F);
		entityData.define(DATA_CHARGE_CD, -1);
		entityData.define(DATA_JUMP_CD, -1);

		entityData.define(DATA_JUMP_READY, false);
	}

	protected AABB getAttackBoundingBox(Entity target, double range) {
		if (getMainHandItem().getItem() instanceof CustomSweepBoxWeapon weapon) {
			return weapon.getAttackBoundingBox(this, target, range, getMainHandItem());
		}
		return target.getBoundingBox().inflate(range);
	}

	/**
	 * 大型傀儡的击退是「掀起来」：{@code ATTACK_KNOCKBACK} 里超过 1 的部分才转成水平推力，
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
		double dokb = getAttributeValue(Attributes.ATTACK_KNOCKBACK);
		if (target instanceof LivingEntity le) {
			le.setLastHurtByPlayer(getOwner());
			damage += EnchantmentHelper.getDamageBonus(this.getMainHandItem(), le.getMobType());
			float kbench = (float) EnchantmentHelper.getKnockbackBonus(this);
			if (kbench > 0) dokb += Math.sqrt(kbench);
		}
		boolean succeed = target.hurt(level().damageSources().mobAttack(this), damage);
		if (getMainHandItem().getItem() instanceof ExtraAttackGolemWeapon item) {
			succeed |= item.repeatAttack(this, target, damage, succeed);
		}
		if (succeed) {
			launchKnockback(target, dokb - kbres);
			this.doEnchantDamageEffects(this, target);
			int i = EnchantmentHelper.getFireAspect(this);
			if (i > 0) {
				target.setSecondsOnFire(i * 4);
			}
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
		if (getMainHandItem().getItem() instanceof IAttackListenerWeapon weapon)
			weapon.onTick(this, getMainHandItem(), InteractionHand.MAIN_HAND);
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
		if (target instanceof LivingEntity livingentity) {
			kb = livingentity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
		} else {
			kb = 0;
		}
		boolean flag = performRangedDamage(target, damage, kb);
		this.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 1.0F);
		if (flag && shouldHurtWeapon(getMainHandItem())) {
			getMainHandItem().hurtAndBreak(1, this, self -> self.broadcastBreakEvent(EquipmentSlot.MAINHAND));
		}
		return flag;
	}

	public boolean hurt(DamageSource source, float amount) {
		IronGolem.Crackiness crack = this.getCrackiness();
		boolean flag = super.hurt(source, amount);
		if (flag && this.getCrackiness() != crack) {
			this.playSound(SoundEvents.IRON_GOLEM_DAMAGE, 1.0F, 1.0F);
		}
		return flag;
	}

	public IronGolem.Crackiness getCrackiness() {
		return IronGolem.Crackiness.byFraction(this.getGuardedDataImpl() / this.getMaxHealth());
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
		if (getMaterials().size() != MetalGolemPartType.values().length)
			return super.mobInteractImpl(player, hand);
		var result = tryRepairWithBodyMaterial(player, hand, getMaterials().get(MetalGolemPartType.BODY.ordinal()));
		if (result != null) return result;
		if (MGConfig.COMMON.strictInteract.get() && !player.getItemInHand(hand).isEmpty())
			return InteractionResult.PASS;
		return super.mobInteractImpl(player, hand);
	}

	@Override
	public double getMyRidingOffset() {
		return -getBbHeight() * 0.26 + 0.27;
	}

	public boolean hasGolemSaddle() {
		return getLeftShoulder().getItem().getItem() instanceof GolemSaddleItem
				|| getRightShoulder().getItem().getItem() instanceof GolemSaddleItem;
	}

	/**
	 * 每个肩鞍提供的座位数：默认 1 座，体型每过一整档 +1 座（向上取整）。
	 * 没装肩鞍返回 0。
	 */
	private double saddleSeats(ItemStack stack) {
		// ceil 而不是直接取 getScale()：体型 1.33 也要能坐 2 个占 1 座的乘客。
		// 减 1e-4 避开浮点误差，保证体型正好为 1 时仍是 1 座。
		return stack.getItem() instanceof GolemSaddleItem ? Math.max(1.0, Math.ceil(getScale() - 1e-4)) : 0;
	}

	/**
	 * 总座位数：左右肩鞍各自提供，两边都装了再加一个固定的中间站立位（不随体型增加）。
	 */
	public double getSaddleSeats() {
		double left = saddleSeats(getLeftShoulder().getItem());
		double right = saddleSeats(getRightShoulder().getItem());
		return left + right + (left > 0 && right > 0 ? 1 : 0);
	}

	/** 大型傀儡作为乘客基础占 3 座，体型每 +0.5 倍多占 1 座。 */
	@Override
	protected double seatWeight() {
		return 3.0 + sizeScale() * 2.0;
	}

	/**
	 * 座位在实体本地坐标中的横向/前后偏移。
	 * 实体朝向 +Z 时 +X 是它的左手侧，所以左侧座位取正 X。
	 */
	public record SeatOffset(float x, float y, float z) {
	}

	/**
	 * 给当前每个乘客分配座位，按 {@link #getPassengers()} 的顺序装箱。
	 * <p>
	 * 中间站立位只有 1 个位置，允许占 {@link #centerSeatMaxWeight()} 座以内的乘客（先到先得，只坐一个）；其余乘客在左右肩鞍之间
	 * 轮流挑「剩余容量还装得下」的一侧。一个占 N 座的乘客会一次占掉 N 个座位，
	 * 所以不会出现「占 2 座的乘客被塞进只有 1 座的中间位、两侧却空着」。
	 */
	/** 装箱中间结果：落在哪一侧、从第几座开始、占几座。center 为 true 时用中间站立位。 */
	private record SeatSlot(boolean center, boolean left, double start, double span) {
	}

	/**
	 * 把 {@code ps} 依次装箱到左右肩鞍与中间站立位，装不下就返回 {@code null}。
	 * <p>
	 * {@code extra} 非空时先装 {@code ps} 再把 {@code extra} 也装进去，用于判断"再加这一个行不行"。
	 * 装箱结果按 {@code ps} 的顺序返回（{@code extra} 的结果单独返回），位置留到调用方再算。
	 */
	private Packed packSeats(List<Entity> ps, @Nullable Entity extra) {
		double leftCount = saddleSeats(getLeftShoulder().getItem());
		double rightCount = saddleSeats(getRightShoulder().getItem());
		boolean hasCenter = leftCount > 0 && rightCount > 0;
		// 中间位能收多大的乘客跟着单边肩鞍走：单边 1 座收 1 座，单边 4 座收 4 座。
		double centerMax = Math.max(leftCount, rightCount);
		SeatSlot[] slots = new SeatSlot[ps.size()];
		double leftUsed = 0, rightUsed = 0;
		boolean centerUsed = false;
		for (int i = 0; i < ps.size(); i++) {
			double need = seatWeight(ps.get(i));
			if (hasCenter && !centerUsed && need <= centerMax) {
				centerUsed = true;
				slots[i] = new SeatSlot(true, false, 0, need);
				continue;
			}
			boolean canLeft = leftCount > 0 && leftUsed + need <= leftCount;
			boolean canRight = rightCount > 0 && rightUsed + need <= rightCount;
			// 两侧都装得下时优先已用较少的一侧，让两边坐得均匀。
			if (canLeft && (!canRight || leftUsed <= rightUsed)) {
				slots[i] = new SeatSlot(false, true, leftUsed, need);
				leftUsed += need;
			} else if (canRight) {
				slots[i] = new SeatSlot(false, false, rightUsed, need);
				rightUsed += need;
			} else {
				// 装不下：这一份装箱作废。
				return null;
			}
		}
		SeatSlot extraSlot = null;
		if (extra != null) {
			double need = seatWeight(extra);
			if (hasCenter && !centerUsed && need <= centerMax) {
				extraSlot = new SeatSlot(true, false, 0, need);
			} else {
				boolean canLeft = leftCount > 0 && leftUsed + need <= leftCount;
				boolean canRight = rightCount > 0 && rightUsed + need <= rightCount;
				if (canLeft && (!canRight || leftUsed <= rightUsed)) {
					extraSlot = new SeatSlot(false, true, leftUsed, need);
					leftUsed += need;
				} else if (canRight) {
					extraSlot = new SeatSlot(false, false, rightUsed, need);
					rightUsed += need;
				} else {
					return null;
				}
			}
		}
		return new Packed(slots, extraSlot, leftUsed, rightUsed);
	}

	/** {@link #packSeats} 的结果：每个乘客的槽位 + 两侧实际用量（用于居中）。 */
	private record Packed(SeatSlot[] slots, @Nullable SeatSlot extra, double leftUsed, double rightUsed) {
	}

	private Map<Entity, SeatOffset> allocateSeats() {
		List<Entity> ps = getPassengers();
		Packed packed = packSeats(ps, null);
		Map<Entity, SeatOffset> ans = new IdentityHashMap<>();
		if (packed == null) return ans;
		float width = getBbWidth();
		float sideX = Math.min(width * SIDE_SEAT_X, MAX_SIDE_X);
		for (int i = 0; i < ps.size(); i++) {
			SeatSlot s = packed.slots()[i];
			if (s == null) continue;
			ans.put(ps.get(i), seatOffsetOf(s, packed, sideX, width));
		}
		return ans;
	}

	private SeatOffset seatOffsetOf(SeatSlot s, Packed packed, float sideX, float width) {
		if (s.center()) {
			return new SeatOffset(0, CENTER_SEAT_STAND_Y, -CENTER_SEAT_Z_PER_SCALE * getScale());
		}
		double used = s.left() ? packed.leftUsed() : packed.rightUsed();
		return sideSeat(s.start(), s.span(), used, s.left() ? sideX : -sideX, width);
	}

	/**
	 * 某个乘客坐在哪个座位。座位按 {@link #allocateSeats()} 的装箱结果分配。
	 * <p>
	 * 装箱失败（座位不够）时不退回到「左侧第一格」：那会让所有装不下的人叠在同一个点上。
	 * 改为按「该乘客在列表里的序号」依次往外排，至少保证彼此不重合 —— 正常流程下
	 * {@link #canAddPassenger} 会先挡住超载，这个分支只在肩鞍刚被取下的那一 tick 用到。
	 */
	public SeatOffset getSeatOffset(Entity rider) {
		SeatOffset seat = allocateSeats().get(rider);
		if (seat != null) return seat;
		int index = Math.max(0, getPassengers().indexOf(rider));
		float width = getBbWidth();
		float sideX = Math.min(width * SIDE_SEAT_X, MAX_SIDE_X);
		// 左右交替摊开，间距取半个身位，避免重叠。
		double side = (index % 2 == 0 ? 1 : -1) * sideX;
		return new SeatOffset((float) side, 0, -index * Math.min(width * 0.45F, MAX_SEAT_PITCH) * 0.5F);
	}

	/**
	 * 一侧肩鞍上的座位位置。
	 * <p>
	 * 该侧共 {@code count} 个座位，从 {@code start} 开始占 {@code span} 个时，取这几格的
	 * <b>中心</b> 而不是起点：占 2 座的乘客应该坐在两格中间，否则视觉上会偏向一侧。
	 */
	private SeatOffset sideSeat(double start, double span, double count, float sideX, float width) {
		// 间距不再直接按体型宽度线性放大：体型很大（泰坦）时 width*0.45 会把座位拉得过开。
		float pitch = Math.min(width * 0.45F, MAX_SEAT_PITCH);
		// 占位中心 - 整边中心；写成 start + span/2 - count/2 才能容纳 count=1.5 这种半座。
		double z = count <= 1 ? 0 : (start + span / 2 - count / 2) * pitch;
		return new SeatOffset(sideX, 0, (float) z);
	}

	@Override
	public boolean canAddPassenger(Entity rider) {
		if (!hasGolemSaddle()) return false;
		if (!(rider instanceof Player) && !(rider instanceof AbstractGolemEntity<?, ?>)) return false;
		// 直接问装箱：只有「现有的所有乘客 + 新来的这一个」能全部塞进各边才算数。
		// 之前这里只看总量（Σ ≤ 总座位），和装箱的按边贪心不是同一套判断：
		// 总量够、但每一边的剩余都装不下它，就会被准入却分不到座位 → 飘在空中。
		return packSeats(getPassengers(), rider) != null;
	}

	@Override
	protected void positionRider(Entity rider, Entity.MoveFunction setPos) {
		if (!getPassengers().contains(rider)) return;
		var seat = getSeatOffset(rider);
		// 座位偏移必须跟着身体朝向一起转：否则傀儡转身时乘客留在世界里的固定方向，
		// 表现为玩家一转头视角就绕着傀儡打转。
		Vec3 local = new Vec3(seat.x(), 0, seat.z()).yRot(-yBodyRot * ((float) Math.PI / 180F));
		// 中间站立位是<b>站</b>姿，不能再叠加乘客自己的骑坐下沉量：
		// getMyRidingOffset() 是坐在鞍上时为了贴合马背而往下压的量，站姿照加就会把脚压进肩鞍里。
		double riderOffset = isCenterSeat(rider) ? 0 : rider.getMyRidingOffset();
		setPos.accept(rider, getX() + local.x, getY() + riderOffset + getPassengersRidingOffset() + seat.y(), getZ() + local.z);
		// 与犬形同一套：乘客身体对齐坐骑，头部相对身体限幅。
		// 不校正的话，乘客的 yHeadRot 是世界绝对朝向，而身体被固定在坐骑上，
		// 渲染时算 yHeadRot - yBodyRot 可能接近 180° —— 模型把头拧到背后，
		// 表现为「玩家上下移动时乘客背对着玩家俯仰」。
		if (!isCenterSeat(rider)) clampRotation(rider);
	}

	public void onPassengerTurned(Entity rider) {
		if (this.getControllingPassenger() != rider) {
			clampRotation(rider);
		}
	}

	/**
	 * 把乘客的身体朝向限制在坐骑朝向附近，头部则保留乘客自己的 look 目标。
	 * <p>
	 * 头必须相对<b>身体</b>限幅（原版坐骑也是 ±85°）：乘客的 {@code yHeadRot} 是世界绝对朝向，
	 * 而渲染时算的是 {@code yHeadRot - yBodyRot}。身体被强制对齐坐骑后，如果头还留着原来的
	 * 绝对朝向不变，差值可能接近 180°，模型就会把头拧到背后。
	 */
	private void clampRotation(Entity rider) {
		float body = this.getYRot();
		rider.setYBodyRot(body);
		float yr0 = rider.getYRot();
		float dyr = Mth.wrapDegrees(yr0 - body);
		float yr1 = Mth.clamp(dyr, -160.0F, 160.0F);
		rider.yRotO += yr1 - dyr;
		rider.setYRot(yr0 + yr1 - dyr);
		if (rider instanceof LivingEntity le) {
			float head = Mth.wrapDegrees(le.yHeadRot - body);
			le.yHeadRotO += Mth.clamp(head, -85.0F, 85.0F) - head;
			le.setYHeadRot(body + Mth.clamp(head, -85.0F, 85.0F));
		}
	}

	/** 正常体型（scale=1）的座位高度系数（相对 bbHeight）。 */
	public static final double SEAT_RATIO_BASE = 0.71D;
	/** 体型每 +1（getScale 增量）时座位高度系数的增量。 */
	public static final double SEAT_RATIO_PER_SCALE = 0.06D;
	/** 同一侧相邻座位的最大前后间距（格）。避免泰坦体型时按 width*0.45 拉得过开。 */
	public static final float MAX_SEAT_PITCH = 0.8F;
	/** 左右座位相对身体中线的横向比例（越大越往外，缓解与大型傀儡头部穿模）。 */
	public static final float SIDE_SEAT_X = 0.45F;
	/** 左右座位横向偏移的上限（格），避免大体型时被 body 宽度拉得过远。 */
	public static final float MAX_SIDE_X = 2.0F;
	/** 双肩鞍时中间"站立位"相对普通座位的高度增量（格）。 */
	public static final float CENTER_SEAT_STAND_Y = 0.2F;

	/** 双肩鞍时中间站立位的往后偏移（每点体型，格；负方向朝后）。 */
	public static final float CENTER_SEAT_Z_PER_SCALE = 0.2F;
	/** 座位高度系数上限（泰坦等超大体型不要超过这个，否则乘客偏高）。 */
	public static final double SEAT_RATIO_MAX = 0.765D;

	/**
	 * 座位高度系数随体型变化：正常 0.71，体型升级 x2≈0.73，泰坦≈0.765（按 getScale 线性插值）。
	 * 想微调就改 {@link #SEAT_RATIO_BASE} / {@link #SEAT_RATIO_PER_SCALE}。
	 */
	public double getPassengersRidingOffset() {
		double ratio = SEAT_RATIO_BASE + SEAT_RATIO_PER_SCALE * (getScale() - 1.0D);
		ratio = Mth.clamp(ratio, SEAT_RATIO_BASE, SEAT_RATIO_MAX);
		return getBbHeight() * ratio;
	}

	/**
	 * 中间站立位允许落座的最大座数：与<b>单边肩鞍</b>的座位数一致。
	 * <p>
	 * 单边 1 座时中间只收占 1 座的乘客，单边 4 座（泰坦）时中间也能收占 4 座的。
	 * 但中间位本身永远只有 1 个位置：不会因为坐了个占 N 座的乘客就变成 N 座，
	 * 也不消耗左右肩鞍的容量 —— 只是让大体型傀儡也能站上来，且只能站一个。
	 */
	public double centerSeatMaxWeight() {
		double left = saddleSeats(getLeftShoulder().getItem());
		double right = saddleSeats(getRightShoulder().getItem());
		return Math.max(left, right);
	}

	/**
	 * 是否是双肩鞍时中间的站立位。
	 * <p>
	 * 与 {@link #packSeats} 的分配一致：中间位给列表里第一个不超过
	 * {@link #centerSeatMaxWeight()} 座的乘客。超过这个座数的会跳过它去左/右肩鞍。
	 */
	public boolean isCenterSeat(Entity rider) {
		if (saddleSeats(getLeftShoulder().getItem()) <= 0) return false;
		if (saddleSeats(getRightShoulder().getItem()) <= 0) return false;
		// 与 {@link #packSeats} 保持一致：第一个不超过中间位上限的乘客占据中间位。
		for (Entity p : getPassengers()) {
			if (seatWeight(p) > centerSeatMaxWeight()) continue;
			return p == rider;
		}
		return false;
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
		float ans = super.tickHeadTurn(yBodyRot, yHeadRot);
		// 载着 Mob 乘客且静止时，原版不会更新 yBodyRot —— 这里补上。
		if (getFirstPassenger() instanceof Mob && !isMovingHorizontally()) {
			float d = Mth.wrapDegrees(this.yHeadRot - this.yBodyRot);
			this.yBodyRot += d * 0.3F;
			float diff = Mth.wrapDegrees(this.getYRot() - this.yBodyRot);
			if (Math.abs(diff) > 50.0F) {
				this.yBodyRot += diff - Mth.sign(diff) * 50.0F;
			}
		}
		return ans;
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
		var attr = getAttribute(GolemTypes.GOLEM_JUMP.get());
		float ans = attr == null ? 0.5F : (float) attr.getValue();
		ans *= getScale();
		var ins = getEffect(net.minecraft.world.effect.MobEffects.JUMP);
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
	public net.minecraft.sounds.SoundEvent rideCooldownPing() {
		return net.minecraft.sounds.SoundEvents.VILLAGER_CELEBRATE;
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
		var ins = isJumpReady() ? dev.xkmc.modulargolems.content.modifier.special.RideSkillPick.jump(this) : null;
		if (ins != null) {
			ins.modifier().performJump(this, ins.lv());
			ins.addCD();
			ModularGolems.HANDLER.toServer(dev.xkmc.modulargolems.content.entity.dog.DogSkillToServer.of(ins));
			return;
		}
		this.setDeltaMovement(vec3.x, jump, vec3.z);
		net.minecraftforge.common.ForgeHooks.onLivingJump(this);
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

	@Override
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

	@Deprecated(forRemoval = true)
	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		// Legacy
		if (tag.contains("left_shoulder", Tag.TAG_COMPOUND)) {
			leftShoulder = ItemStack.of(tag.getCompound("left_shoulder"));
		}
		if (tag.contains("right_shoulder", Tag.TAG_COMPOUND)) {
			rightShoulder = ItemStack.of(tag.getCompound("right_shoulder"));
		}
	}

	public ItemWrapper getLeftShoulder() {
		return leftShoulderHandler.wrapper();
	}

	public ItemWrapper getRightShoulder() {
		return rightShoulderHandler.wrapper();
	}

	@Override
	public int getPreviewScale() {
		return 20;
	}

	public boolean shouldHurtWeapon(ItemStack stack) {
		return stack.isDamageableItem() && stack.is(MGTagGen.GOLEM_DAMAGEABLE);
	}

	public boolean hasShoulderSaddle() {
		return false; // no saddle implementation as of now
	}

}