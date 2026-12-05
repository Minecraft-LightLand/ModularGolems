package dev.xkmc.modulargolems.content.entity.dog;

import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.mob_weapon_api.api.ai.ItemWrapper;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.IShoulderWeaponSupportEntity;
import dev.xkmc.modulargolems.content.entity.common.SweepGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.TargetingAnimState;
import dev.xkmc.modulargolems.content.entity.goals.GolemRiddenMeleeGoal;
import dev.xkmc.modulargolems.content.entity.impl.GolemBeamSource;
import dev.xkmc.modulargolems.content.entity.impl.GolemInvManager.ExtraSlot;
import dev.xkmc.modulargolems.content.item.equipments.IGolemEquipmentItem;
import dev.xkmc.modulargolems.content.item.ranged.CannonPoseUtil;
import dev.xkmc.modulargolems.content.item.ranged.IDogBackWeapon;
import dev.xkmc.modulargolems.content.item.ranged.IGenericShoulderWeapon;
import dev.xkmc.modulargolems.content.modifier.special.ChargeHelper;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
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

import java.util.ArrayList;
import java.util.List;

@SerialClass
public class DogGolemEntity extends AbstractGolemEntity<DogGolemEntity, DogGolemPartType>
		implements MountChargeManager.View, IShoulderWeaponSupportEntity {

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
		var ins = isJumpReady() ? dev.xkmc.modulargolems.content.modifier.special.RideSkillPick.jump(this) : null;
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

	/**
	 * 背部上表面在模型里的像素高度（模型坐标 y 向下，脚底在 24 像素处）。
	 * <p>
	 * 出处：{@code GolemEquipmentModels#createDogLayer} 里 {@code upper_body} 的
	 * pivot 是 {@code (-1, 14, -3)}、box 是 {@code addBox(-3,-3,-3, 8,6,7)}、{@code xRot = 90°}。
	 * 绕 X 轴转 90° 后「模型局部 z」变成「世界 y」，所以上表面 = {@code 14 - 4 = 10} 像素。
	 * <p>
	 * 和肩炮 {@code CannonPoseUtil} 同一套思路：全部用「模型像素 / 16」定义，
	 * 每个数字都精确对应模型上的一个位置，不用按体型反复试参数。
	 */
	public static final double SEAT_BACK_PX = 11.0D;
	/** 模型脚底在模型坐标里的像素高度（原版狼模型高 24 像素）。 */
	public static final double MODEL_FOOT_PX = 24.0D;

	/** 乘客相对背部上表面的额外下沉（格，模型空间）。正值往下压，避免悬在背上方。 */
	public static final double SEAT_SINK = 0.2D;

	/**
	 * 座位基准高度：从脚底到背部上表面的模型距离，乘上体型倍数。
	 * <p>
	 * 推导（{@code LivingEntityRenderer#render} 的变换链）：
	 * <pre>
	 *   translate(0, -1.501, 0) → scale(getScale()) → scale(-1, -1, 1) → setupRotations
	 * </pre>
	 * 原版渲染链里那个 {@code translate(0, -1.501, 0)} 只是让脚底贴地的补偿量，
	 * 算「相对脚底」时它会完全抵消，所以净高度就是像素差 {@code (24 - 10) / 16 = 0.875} 格。
	 * 再乘 {@code getScale()} 才能跟上模型放大 —— 漏乘的话所有体型高度都一样，
	 * 体型越大乘客相对越低。
	 */
	public double getPassengersRidingOffset() {
		return (MODEL_FOOT_PX - SEAT_BACK_PX) / 16.0D * getScale() - SEAT_SINK;
	}


	/**
	 * 座位布局：
	 * <ul>
	 * <li>index 0 是主驾驶，坐在身体前沿（脖子/肩部那一段，比后面略高）。</li>
	 * <li>其余乘客在身后分左右两列，沿前后均匀铺开。</li>
	 * </ul>
	 * 两列是为了让泰坦体型下的乘客不挤成一长条：同排左右各一个，纵向只需一半的长度。
	 */
	public record SeatPos(double x, double y, double z) {
	}

	// ---- 座位布局参数（都在这里调，渲染层与 positionRider 共用同一份）----

	/** 前排座位数：主驾驶 1 个 + 左右两翼 2 个。 */
	public static final int FRONT_SEATS = 3;
	/** 后排座位数（非泰坦体型的上限）。 */
	public static final int BACK_SEATS = 4;
	/** 泰坦体型在后排额外增加的座位数。 */
	public static final int TITAN_BACK_BONUS = 2;

	/**
	 * 体型达到这个倍数才把后排排成两列；否则单列排开。
	 * <p>
	 * 4.0 = 泰坦升级（+300% 体型）。普通体型升级（每次 +0.5 倍）不会触发两列。
	 */
	public static final double TWO_COLUMN_SCALE = 4.0D;

	// ---- 体型放大时各类偏移的增幅（1.0 = 完全跟随体型，0.0 = 完全不跟随）----

	/**
	 * 座位<b>整体位置</b>（前后基准点、横向基准点）跟随体型的幅度。
	 * <p>
	 * 身体变大后背部整体也变大，所以基准点应该跟着移动，默认 1.0 完全跟随。
	 */
	public static final double SCALE_POSITION = 0.0D;
	/**
	 * 座位<b>之间的间距</b>（左右列间距、前后排行距）跟随体型的幅度。
	 * <p>
	 * 间距不需要和身体一样等比放大：完全跟随会让泰坦体型的乘客拉得过于分散，
	 * 默认只跟 35%。觉得挤就调大，觉得散就调小。
	 */
	public static final double SCALE_SPACING = -0.15D;
	/**
	 * 座位<b>高度偏移</b>（前后排高差、整体微调）跟随体型的幅度。
	 * <p>
	 * 基准高度由 {@link #getPassengersRidingOffset()} 精确给出（已跟随体型），
	 * 这里只管那些手调的微调量。
	 */
	public static final double SCALE_HEIGHT = 1.0D;
	/**
	 * 主驾驶前后位置跟随体型的幅度。
	 * <p>
	 * 主驾驶坐在脖子附近，那一小段随体型增长的比例和整个身体不一样：
	 * 完全跟随会让小体型太靠前、大体型太靠后。默认只跟 30%。
	 */
	public static final double SCALE_DRIVER = 0.40D;

	/** 主驾驶的前后偏移（体宽倍数，正值朝前）。 */
	public static final float DRIVER_Z = 0.2F;
	/** 前排两翼的前后偏移（体宽倍数）。 */
	public static final float FRONT_Z = 0.10F;
	/** 前排两翼的横向偏移（体宽倍数）。 */
	public static final float FRONT_SIDE = 0.30F;
	/**
	 * 所有座位的整体高度微调（格，会乘以体型倍数），负值下沉、正值抬高。
	 * <p>
	 * 基准高度来自 {@link #getPassengersRidingOffset()}（{@code bbHeight * 0.9 - 0.25}）。
	 * 穿模就调小这个值；浮空就调大。改这一处对所有体型、前后排同时生效。
	 */
	public static final float SEAT_HEIGHT_OFFSET = 0.0F;
	/** 前排相对后排的额外抬高（格），让主驾驶坐在背脊较高的一段上。 */
	public static final float FRONT_LIFT = 0.0635F;

	/** 后排第一个座位的 z 起点（体宽倍数，正值朝前）。 */
	public static final float BACK_Z = -0.6F;
	/** 后排两列的横向偏移（体宽倍数）。 */
	public static final float BACK_SIDE = 0.2F;
	/** 后排相邻两排的前后间距（体宽倍数）。 */
	public static final float BACK_PITCH = 0.6F;
	/** 后排相对前排的下沉量（格，会乘以体型倍数）。 */
	public static final float BACK_DROP = 0.0F;

	/**
	 * 某个座位槽的本地偏移。{@code slot} 由 {@link #slotOf} 算出。
	 * <p>
	 * 占多座的乘客取它所占那几格的<b>平均位置</b>，于是自然落在中间。
	 * <p>
	 * {@code backCount} 是后排<b>总座位数</b>：座位按这个数围绕 {@code BACK_Z} 对称铺开，
	 * 所以只有 1 个乘客时它会正好落在后排中心，而不是贴在起点上。
	 */
	public static SeatPos seatPos(float width, double scale, int backCount, SeatSlot slot) {
		// 位置和间距用不同的体型增幅：位置跟着身体走，间距只跟一部分，避免大体型拉得过散。
		float posW = (float) (width * lerpScale(scale, SCALE_POSITION));
		float spacingW = (float) (width * lerpScale(scale, SCALE_SPACING));
		int span = Math.max(1, slot.span());
		double x = 0, z = 0;
		for (int i = 0; i < span; i++) {
			int index = slot.start() + i;
			// 主驾驶用单独的幅度：它坐在脖子那一小段，不该和整个身体等比放大。
			float w = slot.front() && index <= 0
					? (float) (width * lerpScale(scale, SCALE_DRIVER))
					: posW;
			SeatPos one = slotPos(w, spacingW, scale, backCount, slot.front(), index);
			x += one.x();
			z += one.z();
		}
		double y = (SEAT_HEIGHT_OFFSET + (slot.front() ? FRONT_LIFT : -BACK_DROP))
				* lerpScale(scale, SCALE_HEIGHT);
		return new SeatPos(x / span, y, z / span);
	}

	/**
	 * 把体型倍数按给定幅度缩放：{@code factor = 1} 完全跟随体型，{@code 0} 完全不跟随。
	 * <p>
	 * 用线性插值而不是乘方，是为了让「幅度」这个参数直观：0.35 就是只走 35% 的增量。
	 */
	private static double lerpScale(double scale, double factor) {
		return 1.0D + (scale - 1.0D) * factor;
	}

	/** 单格的本地偏移（未取平均）。{@code posW} 管基准位置，{@code spacingW} 管格间间距。 */
	private static SeatPos slotPos(float posW, float spacingW, double scale, int backCount, boolean front, int index) {
		if (front) {
			if (index <= 0) return new SeatPos(0, 0, posW * DRIVER_Z);
			double side = (index == 1 ? -1 : 1) * posW * FRONT_SIDE;
			return new SeatPos(side, 0, posW * FRONT_Z);
		}
		if (scale < TWO_COLUMN_SCALE) {
			int n = Math.max(1, backCount);
			double base = posW * BACK_Z;
			double offset = (index - (n - 1) / 2.0D) * spacingW * BACK_PITCH;
			return new SeatPos(0, 0, base - offset);
		}
		int rows = Math.max(1, (backCount + 1) / 2);
		int row = index / 2;
		int col = index % 2;
		double side = (col == 0 ? 1 : -1) * posW * BACK_SIDE;
		double base = posW * BACK_Z;
		double offset = (row - (rows - 1) / 2.0D) * spacingW * BACK_PITCH;
		return new SeatPos(side, 0, base - offset);
	}

	protected void positionRider(Entity rider, Entity.MoveFunction setPos) {
		int index = this.getPassengers().indexOf(rider);
		if (index < 0) return;
		var seat = seatPos(getBbWidth(), getScale(), seatBackCount(), slotOf(rider));
		// 和 MetalGolemEntity#positionRider 一样：seat 的量已经是世界尺度，直接相加，不再乘 scale。
		// 模型空间 -> 世界尺度的换算只发生在渲染层（/scale），这里重复缩放会让体型越大偏得越多。
		double dy = rider.getMyRidingOffset() + getPassengersRidingOffset() + seat.y();
		Vec3 vec3 = new Vec3(seat.x(), 0, seat.z()).yRot(-this.yBodyRot * ((float) Math.PI / 180F));
		setPos.accept(rider, this.getX() + vec3.x, this.getY() + dy, this.getZ() + vec3.z);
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

	/**
	 * 总座位数：默认 1 座，体型每 +0.5 倍多 1 座。
	 * <p>
	 * 于是 0 次升级 = 1、1 次 = 2、2 次 = 3、…、泰坦（+300%，即 4 倍）= 7 座。
	 */
	public double totalCapacity() {
		return 1.0D + sizeScale() * 2.0D + titanBackBonus();
	}

	/** 泰坦体型才有的额外后排座位数，其余体型为 0。 */
	private double titanBackBonus() {
		return getScale() >= TWO_COLUMN_SCALE ? TITAN_BACK_BONUS : 0;
	}

	/**
	 * 前排容量：默认（无体型升级）0 座；有升级时先给 1 个主驾驶位，
	 * 泰坦体型才展开成「主驾驶 + 左右两翼」共 {@link #FRONT_SEATS} 座。
	 * <p>
	 * 两翼要占横向空间，体型不够时并排会互相穿模，所以只在泰坦体型下开放。
	 */
	public double frontCapacity() {
		if (getScale() >= TWO_COLUMN_SCALE) return FRONT_SEATS;
		return getScale() > 1.0D ? 1 : 0;
	}

	/** 后排容量：总容量减去前排。前排只占 1 座（泰坦 3 座），剩下的都归后排。 */
	public double backCapacity() {
		return Math.max(0.0D, totalCapacity() - frontCapacity());
	}

	/** 座位分配结果：坐哪一层、该层从第几座开始、占几座。 */
	public record SeatSlot(boolean front, int start, int span) {
	}

	/**
	 * 按「先前排、后后排」的顺序给乘客装箱，两层各自独立限容。
	 * 前排只在泰坦体型存在（3 座），其余体型全部座位都在后排。
	 * <p>
	 * 独立限容是关键：和大型傀儡左右肩鞍一样，占多座的乘客必须整块塞进某一层，
	 * 不能跨层拼凑 —— 否则它会坐在两层交界处，看上去飘在空中。
	 * <p>
	 * 传 {@code extra} 表示「如果再加这一个乘客会怎样」，用于 {@link #canAddPassenger}。
	 */
	public SeatSlot allocate(@Nullable Entity extra) {
		Packed packed = packSeats(extra);
		return packed == null ? null : packed.last();
	}

	/** {@link #packSeats} 的结果：每个乘客的槽位 + 最后一人的槽位（供 canAddPassenger 用）。 */
	private record Packed(SeatSlot[] slots, @Nullable SeatSlot last, double frontUsed, double backUsed) {
	}

	/**
	 * 把现有乘客（外加可选的 {@code extra}）依次装箱到前排 / 后排，装不下返回 {@code null}。
	 * <p>
	 * 非泰坦体型时前排只有 1 座、后排也小，像大型傀儡这种一次占 3 座的乘客会两边都塞不进。
	 * 这时走 {@link #mergesLayers} 的通道：把前排座位并进后排池，让它整块坐到后排上。
	 */
	private Packed packSeats(@Nullable Entity extra) {
		boolean merge = mergesLayers(extra);
		int frontCap = merge ? 0 : (int) frontCapacity();
		int backCap = (int) backCapacity() + (merge ? (int) frontCapacity() : 0);
		List<Entity> ps = getPassengers();
		SeatSlot[] slots = new SeatSlot[ps.size()];
		int front = 0, back = 0;
		for (int i = 0; i < ps.size(); i++) {
			int need = seatSlots(ps.get(i));
			if (front + need <= frontCap) {
				slots[i] = new SeatSlot(true, front, need);
				front += need;
			} else if (back + need <= backCap) {
				slots[i] = new SeatSlot(false, back, need);
				back += need;
			} else {
				return null;
			}
		}
		SeatSlot last = null;
		if (extra != null) {
			int need = seatSlots(extra);
			if (front + need <= frontCap) {
				last = new SeatSlot(true, front, need);
				front += need;
			} else if (back + need <= backCap) {
				last = new SeatSlot(false, back, need);
				back += need;
			} else {
				return null;
			}
		}
		return new Packed(slots, last, front, back);
	}

	/**
	 * 乘客实际占用的<b>整数</b>座位格数。
	 * <p>
	 * 容量判断和落座必须用同一个数：{@link #seatWeight} 是连续的（如 1.4），
	 * 但座位是按整格铺开的。之前容量判断用 1.4、落座用 ceil 后的 2，
	 * 于是泰坦前排 3 格能通过 2 个 1.4 座的乘客（2.8 ≤ 3），实际却占了 4 格 —— 模型重叠。
	 */
	public static int seatSlots(Entity e) {
		return (int) Math.ceil(seatWeight(e));
	}

	/**
	 * 当前实际生效的后排座位数。
	 * <p>
	 * 并层时前排的座位被并进后排池，居中铺开也必须按并层后的总数算 ——
	 * 否则占满全部座位的乘客（如 3 座的大型傀儡骑 3 座的犬形）会按较小的数字铺开，
	 * 平均位置偏向一侧，表现为坐在最后一个座位上而不是正中。
	 */
	public int seatBackCount() {
		double front = frontCapacity();
		double back = backCapacity();
		return (int) (mergesLayers(null) ? back + front : back);
	}

	private boolean mergesLayers(@Nullable Entity extra) {
		if (getScale() >= TWO_COLUMN_SCALE) return false;
		int cap = Math.max((int) frontCapacity(), (int) backCapacity());
		if (extra != null && seatSlots(extra) > cap) return true;
		for (var e : getPassengers()) {
			if (seatSlots(e) > cap) return true;
		}
		return false;
	}

	/** 某个乘客坐在哪一层、第几座、占几座。找不到时退回前排首座，避免渲染取到 null。 */
	public SeatSlot slotOf(Entity rider) {
		Packed packed = packSeats(null);
		if (packed != null) {
			int index = getPassengers().indexOf(rider);
			if (index >= 0) {
				SeatSlot slot = packed.slots()[index];
				if (slot != null) return slot;
			}
		}
		// 兜底：装不下时退回后排首座，至少不会取到 null。
		return new SeatSlot(false, 0, 1);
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
