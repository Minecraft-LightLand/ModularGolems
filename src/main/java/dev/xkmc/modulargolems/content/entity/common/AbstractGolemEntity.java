package dev.xkmc.modulargolems.content.entity.common;

import dev.xkmc.modulargolems.util.EsterEggUtil;
import dev.xkmc.l2core.base.entity.SyncedData;
import dev.xkmc.l2core.util.ServerOnly;
import dev.xkmc.l2serial.serialization.codec.PacketCodec;
import dev.xkmc.l2serial.serialization.codec.TagCodec;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import dev.xkmc.l2serial.util.Wrappers;
import dev.xkmc.mob_weapon_api.api.ai.ItemWrapper;
import dev.xkmc.modulargolems.content.capability.GolemConfigEntry;
import dev.xkmc.modulargolems.content.capability.GolemConfigStorage;
import dev.xkmc.modulargolems.content.capability.GolemTracker;
import dev.xkmc.modulargolems.content.capability.PathConfig;
import dev.xkmc.modulargolems.content.config.GolemMaterial;
import dev.xkmc.modulargolems.content.config.GolemMaterialConfig;
import dev.xkmc.modulargolems.content.core.GolemType;
import dev.xkmc.modulargolems.content.core.IGolemPart;
import dev.xkmc.modulargolems.content.entity.goals.*;
import dev.xkmc.modulargolems.content.entity.impl.GolemImpls;
import dev.xkmc.modulargolems.content.entity.impl.GolemInvManager;
import dev.xkmc.modulargolems.content.entity.impl.TransientStateContainer;
import dev.xkmc.modulargolems.content.entity.hostile.HostileGolemRegistry;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.content.entity.mode.GolemMode;
import dev.xkmc.modulargolems.content.entity.mode.GolemModes;
import dev.xkmc.modulargolems.content.entity.targeting.Golem3DTargetGoal;
import dev.xkmc.modulargolems.content.entity.targeting.TargetManager;
import dev.xkmc.modulargolems.content.item.card.ConfigCard;
import dev.xkmc.modulargolems.content.item.data.GolemUpgrade;
import dev.xkmc.modulargolems.content.item.equipments.CustomDropGolemWeapon;
import dev.xkmc.modulargolems.content.item.equipments.IGolemEquipmentItem;
import dev.xkmc.modulargolems.content.item.equipments.IGolemModifierItem;
import dev.xkmc.modulargolems.content.item.equipments.TickEquipmentItem;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.content.item.ranged.CannonPoseUtil;
import dev.xkmc.modulargolems.content.item.upgrade.IUpgradeItem;
import dev.xkmc.modulargolems.content.item.wand.GolemTransportHandler;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.events.event.GolemToOwnerEvent;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.content.modifier.special.GolemJumpAttackGoal;
import dev.xkmc.modulargolems.init.advancement.GolemTriggers;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.init.data.MGLangData;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import dev.xkmc.modulargolems.init.registrate.GolemMiscs;
import dev.xkmc.modulargolems.util.EsterEggUtil;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.TimeUtil;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.ResetUniversalAngerTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Supplier;

@SerialClass
public class AbstractGolemEntity<T extends AbstractGolemEntity<T, P>, P extends IGolemPart<P>> extends GuardedEntity
		implements IEntityWithComplexSpawn, NeutralMob, OwnableEntity, PowerableMob, GolemImpls, TransientStateContainer.View {

	private static <T> EntityDataAccessor<T> defineId(EntityDataSerializer<T> ser) {
		return SynchedEntityData.defineId(AbstractGolemEntity.class, ser);
	}

	private static final SyncedData GOLEM_DATA = new SyncedData(AbstractGolemEntity::defineId);
	private static final EntityDataAccessor<Optional<UUID>> OWNER_ID = GOLEM_DATA.define(SyncedData.UUID, Optional.empty(), null);
	public static final EntityDataAccessor<Integer> DATA_MODE = GOLEM_DATA.define(SyncedData.INT, 0, "follow_mode");
	public static final EntityDataAccessor<BlockPos> GUARD_POS = GOLEM_DATA.define(SyncedData.BLOCK_POS, BlockPos.ZERO, "guard_pos");
	public static final EntityDataAccessor<Optional<UUID>> CONFIG_ID = GOLEM_DATA.define(SyncedData.UUID, Optional.empty(), "config_owner");
	public static final EntityDataAccessor<Integer> CONFIG_COLOR = GOLEM_DATA.define(SyncedData.INT, 0, "config_color");
	public static final EntityDataAccessor<Integer> PATROL_STAGE = GOLEM_DATA.define(SyncedData.INT, 0, "patrol_stage");
	public static final EntityDataAccessor<Integer> DATA_REMAINING_ANGER_TIME = GOLEM_DATA.define(SyncedData.INT, 0, null);
	public static final EntityDataAccessor<Boolean> IS_IN_RANGE_ATTACK = SynchedEntityData.defineId(AbstractGolemEntity.class, EntityDataSerializers.BOOLEAN);
	public static final EntityDataAccessor<Boolean> BREATH_ATTACK = SynchedEntityData.defineId(AbstractGolemEntity.class, EntityDataSerializers.BOOLEAN);
	/**
	 * 冰火龙息状态（服务端维护、同步给客户端）：{@code -1} = 未吐息，{@code 0/1/2} = 火/冰/雷。
	 * <p>
	 * 必须和 {@link #BREATH_ATTACK} 分开：那个标志会触发原子吐息的光束渲染器
	 * （{@code AtomicBeamRenderer}），共用就会让龙息画成原子吐息的光束。
	 * <p>
	 * 存龙种而不是布尔值，是因为客户端渲染要按龙种选贴图（火 / 冰）和画法（雷用闪电束）。
	 */
	public static final EntityDataAccessor<Integer> DRAGON_BREATH = SynchedEntityData.defineId(AbstractGolemEntity.class, EntityDataSerializers.INT);
	public static final EntityDataAccessor<Float> DASH_YAW = SynchedEntityData.defineId(AbstractGolemEntity.class, EntityDataSerializers.FLOAT);
	/**
	 * 是否处于"大跳砸地"技能期间（服务端维护、同步给客户端）。
	 * <p>
	 * 不能用 {@code !onGround()} 代替：被击飞、从方块边缘走空、坐船等任何滞空状态都会命中，
	 * 于是滞空粒子变成常驻。这里只在大跳起手到落地之间为 true。
	 */
	public static final EntityDataAccessor<Boolean> LEAP_ACTIVE = SynchedEntityData.defineId(AbstractGolemEntity.class, EntityDataSerializers.BOOLEAN);
	public static final EntityDataAccessor<ItemStack> ARROW_SLOT = SynchedEntityData.defineId(AbstractGolemEntity.class, EntityDataSerializers.ITEM_STACK);
	public static final EntityDataAccessor<ItemStack> ARROW_SLOT_2 = SynchedEntityData.defineId(AbstractGolemEntity.class, EntityDataSerializers.ITEM_STACK);
	/** 形态外观：0 默认 / 1 始终初始 / 2 始终最终 / 3 跟随生命值。仅影响渲染，不影响实际效果。 */
	public static final EntityDataAccessor<Integer> FORM_APPEARANCE = GOLEM_DATA.define(SyncedData.INT, 0, "form_appearance");
	public static final EntityDataAccessor<Integer> DATA_USING_HAND = GOLEM_DATA.define(SyncedData.INT, 0, "using_hand");
	public static final EntityDataAccessor<ItemStack> BANNER_SLOT = SynchedEntityData.defineId(AbstractGolemEntity.class, EntityDataSerializers.ITEM_STACK);

	protected MoveControl waterMoveControl;

	protected AbstractGolemEntity(EntityType<T> type, Level level) {
		super(type, level);
		waterMoveControl = new GolemSwimMoveControl(this);
		this.waterNavigation = new AmphibiousPathNavigation(this, level);
		this.groundNavigation = new FastGroundPathNavigation(this, level);
		navigation = groundNavigation;
		registerBannerSlot(BANNER_SLOT, () -> bannerSlot, e -> bannerSlot = e);
	}

	protected final void registerArrowSlot(boolean two) {
		invManager.registerArrowSlot(() -> arrowSlot, e -> arrowSlot = e);
		if (two) {
			invManager.registerArrowSlot2(() -> arrowSlot2, e -> arrowSlot2 = e);
		}
	}

	// ------ materials

	@SerialField
	private ArrayList<GolemMaterial> materials = new ArrayList<>();
	@SerialField
	private GolemUpgrade upgrades = new GolemUpgrade(0, new ArrayList<>());
	@SerialField
	@Nullable
	private UUID owner, leader;
	@SerialField
	private HashMap<GolemModifier, Integer> modifiers = new LinkedHashMap<>();
	private final java.util.List<net.minecraft.world.entity.ai.goal.Goal> modifierGoals = new java.util.ArrayList<>();
	@SerialField
	private final HashSet<GolemFlags> golemFlags = new HashSet<>();
	@SerialField(toClient = false)
	private Vec3 recordedPosition = Vec3.ZERO;
	@SerialField(toClient = false)
	private BlockPos recordedGuardPos = BlockPos.ZERO;
	@SerialField
	private ItemStack bannerSlot = ItemStack.EMPTY, arrowSlot = ItemStack.EMPTY, arrowSlot2 = ItemStack.EMPTY;

	// marks opened inventory
	public int inventoryTick = 0;
	public int specialAttackCoolDown = 0;

	protected final PathNavigation waterNavigation;
	protected final GroundPathNavigation groundNavigation;

	public final Set<MobEffect> effectImmunity = new HashSet<>();

	public final TransientStateContainer transientManager = new TransientStateContainer();
	public final GolemInvManager invManager = new GolemInvManager(this);

	@Override
	public net.minecraft.network.syncher.SynchedEntityData entityData() {
		return getEntityData();
	}

	private transient Component autoName;
	private transient int autoNameTick = -1;

	/**
	 * 光束「渐入 / 渐出」进度，0~5 每 tick ±1，渲染时换算成宽度（× 0.2 × 1.5）。
	 * <p>
	 * 复刻原版 Tremorzilla 的 {@code beamProgress}：它是纯客户端推演的普通字段，不是同步数据 ——
	 * 开火状态 {@code BREATH_ATTACK} 本身是同步的，两侧各自按它推演即可，无需再同步进度。
	 * 之前这里固定返回 1.0，光束一出现就是满粗；补上这段才有 5 tick 的生长/收缩动画。
	 */
	private float beamProgress, prevBeamProgress;

	@Override
	public Component getName() {
		if (getCustomName() != null) return super.getName();
		if (autoNameTick != tickCount) {
			autoName = null;
			var type = GolemType.getGolemType(getType());
			if (type != null) autoName = type.describeByMaterial(getMaterials());
			autoNameTick = tickCount;
		}
		return autoName != null ? autoName : super.getName();
	}

	private Golem3DTargetGoal targeter;
	public LivingEntity forcedTarget;
	public GolemMeleeGoal meleeGoal;

	public void onCreate(ArrayList<GolemMaterial> materials, GolemUpgrade upgrades, @Nullable UUID owner) {
		updateAttributes(materials, upgrades, owner);
		if (!level().isClientSide()) {
			applyData(GuardedData.start(this, getMaxHealth()));
		}
	}

	public void updateAttributes(ArrayList<GolemMaterial> materials, GolemUpgrade upgrades, @Nullable UUID owner) {
		this.materials = materials;
		this.upgrades = upgrades;
		setOwnerUUID(owner);
		this.modifiers = GolemMaterial.collectModifiers(materials, upgrades);
		this.golemFlags.clear();
		getModifiers().forEach((m, i) -> m.onRegisterFlag(golemFlags::add));
		if (canSwim()) {
			this.moveControl = waterMoveControl;
			this.navigation = waterNavigation;
			this.setPathfindingMalus(PathType.WATER, 0.0F);
			this.setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
		}
		if (!level().isClientSide()) {
			modifierGoals.forEach(goalSelector::removeGoal);
			modifierGoals.clear();
			getModifiers().forEach((m, i) ->
					m.onRegisterGoals(this, i, (priority, goal) -> {
						modifierGoals.add(goal);
						goalSelector.addGoal(priority, goal);
					}));
		}
		var sup = DefaultAttributes.getSupplier(getType());
		for (var e : BuiltInRegistries.ATTRIBUTE.holders().toList()) {
			var ins = getAttribute(e);
			if (ins == null | !sup.hasAttribute(e)) continue;
			ins.setBaseValue(sup.getBaseValue(e));
		}
		GolemMaterial.addAttributes(materials, upgrades, getThis());
		refreshDimensions();
	}

	public EntityType<T> getType() {
		return Wrappers.cast(super.getType());
	}

	public ArrayList<GolemMaterial> getMaterials() {
		return materials;
	}

	public GolemUpgrade getUpgrades() {
		return upgrades;
	}

	public HashMap<GolemModifier, Integer> getModifiers() {
		return modifiers;
	}

	public HashMap<GolemModifier, Integer> getModifiersExtended() {
		HashMap<GolemModifier, Integer> ans = new HashMap<>(modifiers);
		for (var e : EquipmentSlot.values()) {
			ItemStack stack = getItemBySlot(e);
			if (stack.getItem() instanceof IGolemModifierItem item) {
				for (var ins : item.getModifier(stack, this)) {
					ans.compute(ins.mod(), (k, v) -> (v == null ? 0 : v) + ins.level());
				}
			}
		}
		return ans;
	}

	public boolean hasFlag(GolemFlags flag) {
		if (golemFlags == null) return false;
		return golemFlags.contains(flag);
	}

	@Override
	protected final InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (player.getItemInHand(hand).is(MGTagGen.GOLEM_INTERACT)) return InteractionResult.PASS;
		for (var ent : modifiers.entrySet()) {
			var result = ent.getKey().interact(player, this, hand, ent.getValue());
			if (result != InteractionResult.PASS) {
				return result;
			}
		}
		return mobInteractImpl(player, hand);
	}

	protected InteractionResult mobInteractImpl(Player player, InteractionHand hand) {
		if (!MGConfig.COMMON.barehandRetrieve.get() || !this.canModify(player)) return InteractionResult.FAIL;
		if (player.getMainHandItem().isEmpty()) {
			if (!level().isClientSide()) {
				if (player instanceof ServerPlayer sp
						&& GolemTransportHandler.retrieveRiddenGroup(sp, sp, this, true)) {
					return InteractionResult.SUCCESS;
				}
				this.unRide();
				player.setItemSlot(EquipmentSlot.MAINHAND, toItem(player));
				setRetrivedTo(GolemTracker.RetrieveTarget.INVENTORY);
			}
			return InteractionResult.SUCCESS;
		} else {
			ItemStack stack = player.getItemInHand(hand);
			if (stack.getItem() instanceof IGolemEquipmentItem item) {
				if (item.isFor(getType()) && getItemBySlot(item.getSlot()).isEmpty()) {
					if (!level().isClientSide()) {
						setItemSlot(item.getSlot(), stack.split(1));
					}
					return InteractionResult.CONSUME;
				}
			}
		}
		return InteractionResult.PASS;
	}

	/** 召唤时批量还原已装备物品会逐件触发 setItemSlot，用它把那一批装备音压掉。 */
	private boolean suppressEquipSound = false;

	public void runSuppressingEquipSound(Runnable action) {
		boolean prev = suppressEquipSound;
		suppressEquipSound = true;
		try {
			action.run();
		} finally {
			suppressEquipSound = prev;
		}
	}

	/**
	 * 空闲音效：金属 / 犬形傀儡用 golem_idle（音高由各自的 getVoicePitch 决定），
	 * 人形傀儡覆写为 SoundManager 的音效，这里只是给没覆写的类型兜底。
	 */
	@Override
	protected SoundEvent getAmbientSound() {
		return GolemMiscs.GOLEM_IDLE.get();
	}

	/**
	 * 穿上装备时播放对应装备的音效。玩家穿装备有 ARMOR_EQUIP_* 音效，傀儡此前是静音的。
	 * <p>
	 * 只在实际换上一件新物品时播：{@code stack.isEmpty()}（卸下）与内容相同（同步回写）都跳过。
	 * 客户端侧也收到同步，靠 {@code level().isClientSide} 挡掉，避免播两遍。
	 */
	@Override
	public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
		ItemStack old = getItemBySlot(slot);
		super.setItemSlot(slot, stack);
		if (suppressEquipSound || level().isClientSide() || stack.isEmpty() || ItemStack.matches(old, stack)) return;
		SoundEvent sound = null;
		// 傀儡专属护甲（IGolemEquipmentItem）按各自材质给音效（铁/金/钻石/下界合金）。
		if (stack.getItem() instanceof IGolemEquipmentItem equip) {
			sound = equip.getEquipSound();
		}
		if (sound == null && stack.getItem() instanceof ArmorItem armor) {
			sound = armor.getEquipSound().value();
		}
		// 1.21 的 ARMOR_EQUIP_* 都是 Holder，取值要 .value()。
		// 普通 ArmorItem 走上面的 getEquipSound()；傀儡专属护甲等取不到时用通用的兜底音。
		if (sound == null) {
			sound = switch (slot) {
				case HEAD, CHEST, LEGS, FEET -> SoundEvents.ARMOR_EQUIP_GENERIC.value();
				default -> null;
			};
		}
		if (sound != null) playSound(sound, 1.0F, 1.0F);
	}

	@ServerOnly
	public ItemStack toItem(LivingEntity player) {
		// 收回傀儡（空手右键 / 手杖 / 紧急逃生等）时给个吹气音。
		if (!level().isClientSide) playSound(SoundEvents.PUFFER_FISH_BLOW_OUT, 1.0F, 1.0F);
		recordedPosition = position();
		recordedGuardPos = getGuardPos();
		leader = null;
		untrack(player == getOwner() ? GolemTracker.Status.RETRIEVED : GolemTracker.Status.OTHER_RETRIEVED, player);
		unRide();
		var ans = GolemHolder.setEntity(getThis());
		// 回收时把还在冷却的技能剩余时间写进物品，放置时再恢复，避免收起再放就白跑冷却
		GolemHolder.setCooldowns(ans, buildCooldownTag());
		level().broadcastEntityEvent(this, EntityEvent.POOF);
		this.discard();
		return ans;
	}

	public ItemStack asItemForDisplay() {
		return GolemHolder.setEntity(getThis());
	}

	@Override
	public boolean fireImmune() {
		return hasFlag(GolemFlags.FIRE_IMMUNE);
	}

	@Override
	protected void postHurt(DamageSource source) {
		if (getGuardedDataImpl() <= 0 && hasFlag(GolemFlags.RECYCLE)) {
			markDead();
		}
		if (source.getEntity() instanceof LivingEntity le) {
			setTargetOnHurt(le);
		}
	}

	protected void setTargetOnHurt(LivingEntity le) {
		if (isAlive() && predicateTarget(le)) {
			if (isWithinMeleeAttackRange(le)) {
				targeter.findTarget();
				setTarget(targeter.getTarget());
			}
		}
		if (getControllingPassenger() instanceof AbstractGolemEntity<?, ?> golem) {
			golem.setTargetOnHurt(le);
		}
		meleeGoal.clearDelay();
	}

	@Override
	protected AABB getAttackBoundingBox() {
		var r = getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
		return getBoundingBox().inflate(r);
	}

	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean player) {
		boolean skip = false;
		if (source.getDirectEntity() instanceof MetalGolemEntity golem &&
				golem.getMainHandItem().getItem() instanceof CustomDropGolemWeapon item) {
			skip = item.dropCustomDeathLoot(this, golem, golem.getMainHandItem(), source);
		}
		if (!skip) {
			Map<Item, Integer> drop = new HashMap<>();
			for (GolemMaterial mat : getMaterials()) {
				Item item = GolemMaterialConfig.get().getCraftIngredient(mat.id()).getItems()[0].getItem();
				drop.compute(item, (e, old) -> (old == null ? 0 : old) + 1);
			}
			drop.forEach((k, v) -> spawnAtLocation(new ItemStack(k, v)));
		}
		if (!isHostile()) {
			for (EquipmentSlot slot : EquipmentSlot.values()) {
				dropSlot(slot, true);
			}
		}
		dropExtraSlot();
		super.dropCustomDeathLoot(level, source, player);
	}

	public void dropSlot(EquipmentSlot slot, boolean isDeath) {
		ItemStack itemstack = this.getItemBySlot(slot);
		if (itemstack.isEmpty()) return;
		var bind = EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE;
		var vanish = EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP;
		if (!isDeath && EnchantmentHelper.has(itemstack, bind)) return;
		if (isDeath && EnchantmentHelper.has(itemstack, vanish)) return;
		this.spawnAtLocation(itemstack);
		this.setItemSlot(slot, ItemStack.EMPTY);
	}

	private double lastSize = 0;
	private boolean sizeDirty = false;

	public double getScaleImpl() {
		int reforge = getReforgeBase();
		double rate = Math.pow(1d * (reforge - getReforgeCount()) / reforge, 1d / 3);
		return getAttributeValue(GolemTypes.GOLEM_SIZE) * rate;
	}

	public void markSizeDirty() {
		sizeDirty = true;
	}

	public void checkSize() {
		if (!sizeDirty && tickCount > 5 && tickCount % 10 != 0) return;
		sizeDirty = false;
		double cur = getScaleImpl();
		if (lastSize != cur) {
			refreshDimensions();
		}
	}

	@Override
	public void refreshDimensions() {
		lastSize = getScaleImpl();
		super.refreshDimensions();
	}

	@Override
	public float maxUpStep() {
		return super.maxUpStep() * getScale();
	}

	public float getScale() {
		if (materials == null || materials.isEmpty() || level().isClientSide() && !isAddedToLevel() || getTags().contains("ClientOnly")) {
			return 1;
		}
		var def = DefaultAttributes.getSupplier(getType()).getValue(GolemTypes.GOLEM_SIZE);
		return (float) (getScaleImpl() / def);
	}

	/**
	 * 作为乘客（坐在别的傀儡肩上/背上）时的下沉量，等价于 1.20 的 getMyRidingOffset()：
	 * 加到座位表面高度上，负值表示往下沉。默认 0；人形/大型傀儡覆写出各自的值。
	 * <p>
	 * 不要用 getVehicleAttachmentPoint() 代替：它是原版「乘客附着点」语义（会被原版 positionRider 相减），
	 * 且玩家固定为 (0,0.6,0)，对座位定位不适用。
	 */
	public double getRidingSink() {
		return 0;
	}

	public void calculateEntityAnimation(boolean hasY) {
		float f = (float) Mth.length(this.getX() - this.xo, hasY ? this.getY() - this.yo : 0.0D, this.getZ() - this.zo);
		this.updateWalkAnimation(f / getScale());
	}

	// ------ swim

	public boolean canSwim() {
		return hasFlag(GolemFlags.SWIM);
	}

	public boolean isMovable() {
		return getMode().isMovable() && !isInSittingPose();
	}

	public void travel(Vec3 pTravelVector) {
		if (!isMovable()) {
			pTravelVector = Vec3.ZERO;
		}
		if ((this.isControlledByLocalInstance() || this.isEffectiveAi()) && this.isInWater() && canSwim()) {
			this.moveRelative(0.08F, pTravelVector);
			this.move(MoverType.SELF, this.getDeltaMovement());
			this.setDeltaMovement(this.getDeltaMovement().scale(0.9D));
			if (this.isControlledByLocalInstance()) {
				super.travel(pTravelVector);
			}
		} else {
			super.travel(pTravelVector);
		}
	}

	public void updateSwimming() {
		if (!this.level().isClientSide) {
			boolean swim = this.isEffectiveAi() && this.isInWater() && this.canSwim();
			this.setSwimming(swim);
			// 游泳傀儡只有在水里才用两栖（水路）寻路，陆地必须切回普通地面寻路
			if (this.canSwim()) {
				this.navigation = swim ? this.waterNavigation : this.groundNavigation;
			}
		}
	}

	@Override
	public boolean isPushable() {
		return isMovable();
	}

	public boolean isPushedByFluid() {
		return !this.isSwimming() && isMovable();
	}

	// ------ ownable entity

	public void setOwnerUUID(@Nullable UUID id) {
		owner = id;
		entityData.set(OWNER_ID, Optional.ofNullable(owner));
	}

	@Nullable
	public final UUID getOwnerUUID() {
		if (level().isClientSide()) {
			return entityData.get(OWNER_ID).orElse(null);
		}
		return owner;
	}

	@Nullable
	public Player getOwner() {
		try {
			UUID uuid = this.getOwnerUUID();
			return uuid == null ? null : this.level().getPlayerByUUID(uuid);
		} catch (IllegalArgumentException illegalargumentexception) {
			return null;
		}
	}

	@Nullable
	public LivingEntity getLeader() {
		try {
			UUID uuid = this.getLeaderUUID();
			if (uuid == null) return null;
			if (!(level() instanceof ServerLevel sl)) return null;
			var e = sl.getEntity(uuid);
			if (!(e instanceof LivingEntity le)) return null;
			return le;
		} catch (IllegalArgumentException ignored) {
			return null;
		}
	}

	@Nullable
	public UUID getLeaderUUID() {
		return leader;
	}

	public void setLeader(LivingEntity le) {
		leader = le.getUUID();
	}

	public final boolean isHostile() {
		return HostileGolemRegistry.isHostile(getOwnerUUID());
	}

	// ------ addition golem behavior

	public int getFormAppearance() {
		return this.entityData.get(FORM_APPEARANCE);
	}

	public void setFormAppearance(int mode) {
		this.entityData.set(FORM_APPEARANCE, Math.floorMod(mode, 4));
	}

	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		this.addPersistentAngerSaveData(tag);
		var pvd = level().registryAccess();
		tag.put("auto-serial", Objects.requireNonNull(new TagCodec(pvd).toTag(new CompoundTag(), this)));
		GOLEM_DATA.write(pvd, tag, entityData);
	}

	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		this.readPersistentAngerSaveData(this.level(), tag);
		var pvd = level().registryAccess();
		if (tag.contains("auto-serial")) {
			Wrappers.run(() -> new TagCodec(pvd).fromTag(tag.getCompound("auto-serial"), this.getClass(), this));
		}
		updateAttributes(materials, Wrappers.cast(getUpgrades()), owner);
		GOLEM_DATA.read(pvd, tag, entityData);

	}

	public void writeSpawnData(RegistryFriendlyByteBuf buffer) {
		PacketCodec.to(buffer, this);
		buffer.writeInt(getReforgeCount());
	}

	public void readSpawnData(RegistryFriendlyByteBuf data) {
		PacketCodec.from(data, Wrappers.cast(this.getClass()), getThis());
		updateAttributes(materials, Wrappers.cast(upgrades), owner);
		int reforge = data.readInt();
		if (reforge > 0)
			updateReforge(reforge);
	}

	public T getThis() {
		return Wrappers.cast(this);
	}

	public ItemStack getAsStack() {
		return GolemHolder.setEntity(getThis());
	}

	@Override

	public void playDeathSound() {

		EsterEggUtil.playDeathSound(this);
	}

	// ------ common golem behavior

	@Override
	public boolean hasLineOfSight(Entity target) {
		if (target.level() == this.level() && hasFlag(GolemFlags.SEE_THROUGH)) {
			Vec3 self = new Vec3(this.getX(), this.getEyeY(), this.getZ());
			Vec3 tarp = new Vec3(target.getX(), target.getEyeY(), target.getZ());
			double dist = tarp.distanceTo(self);
			if (dist <= 128.0D) {
				if (target.level().canSeeSky(target.blockPosition()))
					return true;
				if (dist < 5)
					return true;
				if (self.y() < tarp.y())
					return true;
			}
		}
		return super.hasLineOfSight(target);
	}

	@Override
	public boolean canFreeze() {
		return !hasFlag(GolemFlags.FREEZE_IMMUNE);
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return !hasFlag(GolemFlags.PASSIVE) && super.canBeSeenAsEnemy();
	}

	protected boolean setTargetRaw(@Nullable LivingEntity target) {
		if (target != null && !canAttack(target)) {
			return false;
		}
		super.setTarget(target);
		return true;
	}

	@Override
	public void setTarget(@Nullable LivingEntity target) {
		var prev = getTarget();
		if (!setTargetRaw(target)) return;
		// 只有「驾驶位乘客」设目标才传染给坐骑。
		// 肩鞍上可以坐多个傀儡，它们各有独立的配置卡与目标；无条件传染会让
		// 任意一个乘客设目标都把坐骑一起拽过去 —— 表现为「命令肩上的傀儡攻击，
		// 大型傀儡也跟着打」，且坐骑自己的命令反而被覆盖。
		if (getVehicle() instanceof AbstractGolemEntity<?, ?> veh && veh.getControllingPassenger() == this) {
			veh.setTargetRaw(target);
		}
		if (getControllingPassenger() != null) return;
		if (target != null) {
			TargetManager.get(this).onSetTarget(this, target);
		}
		if (target != prev && target instanceof Mob mob) {
			if (mob.getTarget() == null && mob.canAttack(this)) {
				mob.setTarget(this);
			}
			for (var entry : getModifiers().entrySet()) {
				entry.getKey().onSetTarget(this, mob, entry.getValue());
			}

		}
	}

	@Override
	public boolean canAttackType(EntityType<?> type) {
		return !hasFlag(GolemFlags.PASSIVE);
	}

	@Override
	public boolean canAttack(LivingEntity target) {
		var owner = getOwner();
		var leader = getLeader();
		if (target == owner || target == leader)
			return false;
		if (target instanceof OwnableEntity own) {
			var parent = own.getOwner();
			if (parent != null && (owner == parent || leader == parent)) {
				return false;
			}
		}
		if (!target.canBeSeenAsEnemy()) return false;
		if (!target.isAlive()) return false;
		if (target instanceof AbstractGolemEntity<?, ?> other) {
			if (isHostile() != other.isHostile()) return true;
			if (isHostile() && other.isHostile() && getOwnerUUID() == other.getOwnerUUID()) {
				return false;
			}
		}
		var faction = HostileGolemRegistry.tryGetFaction(this);
		if (faction.isPresent() && faction.get().hostileGolemAttacks(this, target)) {
			return true;
		}
		var config = getConfigEntry(null);
		if (config == null) {
			if (target.getType().is(MGTagGen.GOLEM_FRIENDLY)) {
				return false;
			}
		} else {
			if (config.targetFilter.friendlyToward(target)) {
				return false;
			}
		}
		return !this.isAlliedTo(target) && canAttackType(target.getType()) && super.canAttack(target);
	}

	@Override
	public float getAttackDamage() {
		return (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
	}

	@Override
	public void tick() {
		super.tick();
		tickBeamProgress();
		if (this.inventoryTick > 0) {
			this.inventoryTick--;
		}
		if (this.specialAttackCoolDown > 0) {
			this.specialAttackCoolDown--;
		}
		checkSize();
		tickExtraSlots();
		// 使用中把视线对准目标：射线枪用 getViewVector() 定光束方向，傀儡的视线未必朝向目标，
		// 会出现“打不中天上的敌人”。
		if (!this.level().isClientSide && isUsingItem()) {
			var aimTarget = getTarget();
			if (aimTarget != null && aimTarget.isAlive()) {
				var eye = getEyePosition();
				var to = aimTarget.position().add(0, aimTarget.getBbHeight() * 0.5, 0).subtract(eye);
				float wantYaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
				float wantPitch = (float) -(Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG);
				setYRot(wantYaw);
				yBodyRot = wantYaw;
				yHeadRot = wantYaw;
				setXRot(Mth.clamp(wantPitch, -90.0F, 90.0F));
			}
		}
		if (this.level().isClientSide) {
			for (var entry : getModifiers().entrySet()) {
				entry.getKey().onClientTick(this, entry.getValue());
			}
			tickClientUseItem();
		} else {
			syncUsingHand();
		}
		for (var slot : EquipmentSlot.values()) {
			var stack = this.getItemBySlot(slot);
			if (stack.getItem() instanceof TickEquipmentItem tickItem) {
				tickItem.tick(stack, this.level(), this);
			}
		}
		tickTracker();
	}

	public void repair(float amount) {
		setGuardedDataImpl(Math.min(getMaxHealth(), getGuardedDataImpl() + amount), true, true);
	}

	// ------ 使用中物品（onUseTick / inventoryTick）

	@Override
	public boolean isUsingItem() {
		return level().isClientSide ? getUsingHandFlag() != 0 : super.isUsingItem();
	}

	@Override
	public InteractionHand getUsedItemHand() {
		if (level().isClientSide) {
			return getUsingHandFlag() == 2 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
		}
		return super.getUsedItemHand();
	}

	@Override
	public ItemStack getUseItem() {
		if (level().isClientSide) {
			return isUsingItem() ? getItemInHand(getUsedItemHand()) : ItemStack.EMPTY;
		}
		return super.getUseItem();
	}

	public void speedUpUseItem(int tick) {
		if (useItemRemaining > 0) {
			useItemRemaining -= tick;
		}
	}

	public static final ResourceLocation REFORGE_ID = ModularGolems.loc("golem_reforge");

	protected int getMaxReforge() {
		return GolemType.getGolemType(getType()).getBodyPart().toItem().count - 1;
	}

	protected int getReforgeBase() {
		int total = 0;
		for (var e : GolemType.getGolemType(getType()).values()) {
			total += e.toItem().count;
		}
		return total;
	}

	public void updateReforge(int reforge) {
		getPersistentData().putInt("GolemReforge", reforge);
		if (!level().isClientSide()) {
			var ins = getAttribute(Attributes.MAX_HEALTH);
			assert ins != null;
			ins.removeModifier(REFORGE_ID);
			ins.addPermanentModifier(new AttributeModifier(
					REFORGE_ID, -1d * reforge / getReforgeBase(),
					AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
			));
		}
		sizeDirty = true;
		checkSize();
		if (!level().isClientSide()) {
			ModularGolems.HANDLER.toTrackingPlayers(ReforgeUpdatePacket.of(this, reforge), this);
		}
	}

	public void checkReforge() {
		if (isAlive() && getGuardedDataImpl() <= getMaxHealth() / 2) {
			int reforge = getPersistentData().getInt("GolemReforge");
			if (reforge < getMaxReforge()) {
				reforge++;
				updateReforge(reforge);
				repair(getMaxHealth() / 4);
			}
		}
	}

	public boolean isReforged() {
		return getPersistentData().getInt("GolemReforge") > 0;
	}

	public int getReforgeCount() {
		return getPersistentData().getInt("GolemReforge");
	}

	@dev.xkmc.l2serial.serialization.marker.OnInject
	public void cleanInvalidEntries() {
		var type = dev.xkmc.modulargolems.content.core.GolemType.getGolemType(getType());
		if (materials != null) {
			dev.xkmc.modulargolems.content.core.IGolemPart<?>[] parts = type == null ? null : type.values();
			for (int i = 0; i < materials.size(); i++) {
				GolemMaterial mat = materials.get(i);
				if (mat != null && mat.part() instanceof dev.xkmc.modulargolems.content.item.golem.GolemPart<?, ?>) continue;
				if (parts == null || i >= parts.length) {
					materials.remove(i--);
					continue;
				}
				materials.set(i, parts[i].toItem().parseMaterial(type.defaultMaterial()));
			}
		}
		if (modifiers != null) modifiers.keySet().removeIf(java.util.Objects::isNull);
	}

	public void repairWithItem() {
		int reforge = getPersistentData().getInt("GolemReforge");
		if (getGuardedDataImpl() > 0.75 * getMaxHealth() && reforge > 0)
			updateReforge(reforge - 1);
		else repair(getMaxHealth() / 4);
		float f1 = 1 + (getRandom().nextFloat() - getRandom().nextFloat()) * 0.2F;
		playSound(SoundEvents.IRON_GOLEM_REPAIR, 1, f1);
	}

	@Nullable
	public InteractionResult tryRepairWithBodyMaterial(Player player, InteractionHand hand, @Nullable GolemMaterial mat) {
		if (mat == null) return null;
		ItemStack itemstack = player.getItemInHand(hand);
		if (itemstack.isEmpty()) return null;
		Ingredient ing = GolemMaterialConfig.get().getRepairIngredient(mat.id());
		if (!ing.test(itemstack)) return null;
		if (!player.getAbilities().instabuild && isHostile()) return InteractionResult.PASS;
		if (getGuardedDataImpl() >= getMaxHealth() && !isReforged()) {
			return InteractionResult.PASS;
		}
		repairWithItem();
		if (!player.getAbilities().instabuild) {
			itemstack.shrink(1);
		}
		if (!level().isClientSide()) {
			GolemTriggers.HOT_FIX.get().trigger((ServerPlayer) player);
		}
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	/**  照原版 {@code TremorzillaEntity} 推演光束渐入进度：开火时 0→5，停火时 5→0，每 tick 一步。 */
	private void tickBeamProgress() {
		prevBeamProgress = beamProgress;
		boolean active = entityData().get(BREATH_ATTACK);
		if (active) {
			if (beamProgress < 5.0F) beamProgress += 1.0F;
		} else if (beamProgress > 0.0F) {
			beamProgress -= 1.0F;
		}
	}

	/** 上一 tick 的光束进度（供渲染做 partialTicks 插值）。 */
	public float getPrevBeamProgress() {
		return prevBeamProgress;
	}

	/** 当前光束进度（0~5）。 */
	public float getCurrentBeamProgress() {
		return beamProgress;
	}

	@Override
	public void aiStep() {
		this.updateSwingTime();
		super.aiStep();
		if (!this.level().isClientSide && isAlive()) {
			if (this.tickCount % 20 == 0) {
				double heal = this.getAttributeValue(GolemTypes.GOLEM_REGEN.holder());
				for (var entry : getModifiersExtended().entrySet()) {
					heal = entry.getKey().onHealTick(heal, this, entry.getValue());
				}
				if (heal > 0) {
					this.heal((float) heal);
				}
				if (hasFlag(GolemFlags.REFORGE)) {
					checkReforge();
				}
			}
			for (var entry : getModifiersExtended().entrySet()) {
				entry.getKey().onAiStep(this, entry.getValue());
			}
			this.updatePersistentAnger((ServerLevel) this.level(), true);
			if (getControllingPassenger() == null) {
				var target = getTarget();
				if (target != null && target.isAlive()) {
					TargetManager.get(this).tickTarget(this, target);
				}
			}
		}
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			ItemStack stack = getItemBySlot(slot);
			if (!stack.isEmpty()) {
				try {
					stack.inventoryTick(level(), this, slot.ordinal(), slot == EquipmentSlot.MAINHAND);
				} catch (Exception e) {
					ModularGolems.LOGGER.warn("Golem cannot use item " + stack, e);
					spawnAtLocation(stack);
					setItemSlot(slot, ItemStack.EMPTY);
				}
			}
		}
	}

	protected int decreaseAirSupply(int air) {
		return air;
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity target) {
		Player player = getOwner();
		if (player != null) GolemTriggers.KILL.get().trigger((ServerPlayer) player, target);
		if (target == getTarget()) {
			targeter.findTarget();
			setTarget(targeter.getTarget());
		}
		return super.killedEntity(level, target);
	}

	@Override
	public void handleEntityEvent(byte event) {
		for (var e : modifiers.entrySet()) {
			e.getKey().handleEvent(this, e.getValue(), event);
		}
		super.handleEntityEvent(event);
	}

	// mode

	public GolemMode getMode() {
		return GolemModes.get(this.entityData.get(DATA_MODE));
	}

	public BlockPos getGuardPos() {
		return this.entityData.get(GUARD_POS);
	}

	public void setMode(int mode, BlockPos pos) {
		this.entityData.set(DATA_MODE, mode);
		this.entityData.set(GUARD_POS, pos);
	}

	public boolean initMode(@Nullable Player player) {
		var config = getConfigEntry(null);
		int mode = config == null ? 0 : config.defaultMode;
		boolean far = config != null && config.summonToPosition && mode != 0 && recordedPosition.lengthSqr() > 0;
		BlockPos guard = far && !recordedGuardPos.equals(BlockPos.ZERO) ? recordedGuardPos : blockPosition();
		Vec3 pos = far ? recordedPosition : position();
		boolean succeed = level().isLoaded(BlockPos.containing(pos)) &&
				pos.distanceTo(position()) < MGConfig.COMMON.summonDistance.get();
		if (!succeed) {
			if (player instanceof ServerPlayer sp) {
				sp.sendSystemMessage(MGLangData.SUMMON_FAILED.get(getDisplayName()));
			}
			return false;
		} else {
			if (far && player instanceof ServerPlayer sp) {
				sp.sendSystemMessage(MGLangData.SUMMON_FAR.get(getDisplayName(), (int) pos.x(), (int) pos.y(), (int) pos.z()));
			}
		}
		setMode(mode, mode == 0 ? BlockPos.ZERO : guard);
		moveTo(pos);
		setTarget(null);
		setPersistentAngerTarget(null);
		return true;
	}

	@Override
	public boolean canChangeDimensions(Level from, Level to) {
		return getMode().canChangeDimensions() && super.canChangeDimensions(from, to);
	}

	public int getConfigColor() {
		return entityData.get(CONFIG_COLOR);
	}

	@Nullable
	public GolemConfigEntry getConfigEntry(@Nullable Component dummy) {
		int configColor = getConfigColor();
		var opt = HostileGolemRegistry.tryGetFaction(this);
		if (opt.isPresent()) {
			return opt.get().getConfig(this, configColor);
		}
		UUID configOwner = entityData.get(CONFIG_ID).orElse(null);
		if (configColor < 0 || configOwner == null) return null;
		var storage = GolemConfigStorage.get(level());
		if (dummy == null) {
			return storage.getStorage(configOwner, configColor);
		} else {
			return storage.getOrCreateStorage(configOwner, configColor, dummy);
		}
	}

	public void setConfigCard(@Nullable UUID owner, int color) {
		entityData.set(CONFIG_ID, Optional.ofNullable(owner));
		entityData.set(CONFIG_COLOR, color);
	}

	public void setPatrolStage(int stage) {
		entityData.set(PATROL_STAGE, stage);
	}

	public int getPatrolStage() {
		return entityData.get(PATROL_STAGE);
	}

	public void advancePatrolStage() {
		var list = PathConfig.getPath(this);
		if (list == null || !list.match(level())) return;
		int stage = getPatrolStage();
		stage++;

		if (stage >= list.pos().size()) {
			stage = 0;
		}
		setPatrolStage(stage);
	}

	public List<BlockPos> getPatrolList() {
		var list = PathConfig.getPath(this);
		if (list == null || !list.match(level())) return List.of();
		int stage = getPatrolStage();
		if (stage > 0 && stage < list.pos().size()) {
			var first = list.pos().subList(stage, list.pos().size());
			var second = list.pos().subList(0, stage);
			var ans = new ArrayList<>(first);
			ans.addAll(second);
			return ans;
		}
		return list.pos();
	}


	// ------ persistent anger

	private static final UniformInt PERSISTENT_ANGER_TIME = TimeUtil.rangeOfSeconds(20, 39);

	@Nullable
	private UUID persistentAngerTarget;
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		GOLEM_DATA.register(builder);
		builder.define(IS_IN_RANGE_ATTACK, false);
		builder.define(BREATH_ATTACK, false);
		builder.define(DRAGON_BREATH, -1);
		builder.define(DASH_YAW, Float.NaN);
		builder.define(ARROW_SLOT, ItemStack.EMPTY);
		builder.define(ARROW_SLOT_2, ItemStack.EMPTY);
		builder.define(BANNER_SLOT, ItemStack.EMPTY);
		builder.define(LEAP_ACTIVE, false);
	}

	public void startPersistentAngerTimer() {
		this.setRemainingPersistentAngerTime(PERSISTENT_ANGER_TIME.sample(this.random));
	}

	public int getRemainingPersistentAngerTime() {
		return this.entityData.get(DATA_REMAINING_ANGER_TIME);
	}

	public void setRemainingPersistentAngerTime(int pTime) {
		this.entityData.set(DATA_REMAINING_ANGER_TIME, pTime);
	}

	public void setPersistentAngerTarget(@Nullable UUID target) {
		this.persistentAngerTarget = target;
	}

	@Nullable
	public UUID getPersistentAngerTarget() {
		return this.persistentAngerTarget;
	}

	// ------ tamable

	public PlayerTeam getTeam() {
		LivingEntity owner = this.getOwner();
		if (owner != null) {
			return owner.getTeam();
		}
		return super.getTeam();
	}

	public boolean canModify(Player player) {
		return canModify(player, true);
	}

	public boolean canWandModify(Player player) {
		boolean bypass = MGConfig.COMMON.wandBypassConfig.get() || ConfigCard.filterMatch(player, this);
		return canModify(player, !bypass);
	}

	public boolean canModify(Player player, boolean checkLock) {
		var entry = getConfigEntry(null);
		if (checkLock && entry != null && entry.locked)
			return false;
		LivingEntity owner = this.getOwner();
		if (player == owner) {
			return true;
		}
		if (player.getAbilities().instabuild || getOwnerUUID() == null && !predicateTarget(player))
			return true;
		if (MGConfig.COMMON.ownerPickupOnly.get()) {
			return false;
		}
		return isAlliedTo(player);
	}

	public boolean isAlliedTo(Entity other) {
		if (other == this) return true;
		LivingEntity owner = this.getOwner();
		if (other == owner) {
			return true;
		}
		if (owner != null) {
			return owner.isAlliedTo(other) || other.isAlliedTo(owner);
		}
		var opt = HostileGolemRegistry.tryGetFaction(this);
		if (opt.isPresent() && opt.get().isAlliedTo(this, other)) {
			return true;
		}
		return super.isAlliedTo(other);
	}

	/**
	 * 当前这次伤害是否来自<b>武器挥击</b>（{@code doHurtTarget}）。
	 * <p>
	 * 武器命中音效（戍卫战斧、歼灭刃锯）只应在挥击命中时播放。但
	 * {@code ModifierEventListeners#onWeaponMeleeHit} 挂在原生 {@code LivingHurtEvent} 上，
	 * 只能看到「攻击者是傀儡 + 主手持这把武器」，分不清这一下是挥击还是技能/爆炸/反伤 ——
	 * 于是拿着战斧放任何技能都会响战斧的命中声。
	 * <p>
	 * 由 {@code MetalGolemEntity#doHurtTarget} 在造成伤害的<b>前后</b>置位/复位（伤害是同步结算的），
	 * 音效回调据此判断。
	 */
	private boolean meleeSwingActive = false;

	public boolean isMeleeSwingActive() {
		return meleeSwingActive;
	}

	/**
	 * 在「挥击」期间执行，期间的伤害都算武器挥击。
	 * <p>
	 * 用 {@code try/finally} 保证即使中途抛异常也会复位，不会把后续所有伤害都误判成挥击。
	 */
	public boolean runAsMeleeSwing(Supplier<Boolean> action) {
		boolean prev = meleeSwingActive;
		meleeSwingActive = true;
		try {
			return action.get();
		} finally {
			meleeSwingActive = prev;
		}
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		return super.doHurtTarget(target);
	}

	public int aiHurtTarget(Entity target) {
		boolean ans = doHurtTarget(target);
		return ans ? -1 : 0;
	}

	protected void registerGoals() {
		meleeGoal = new GolemMeleeGoal(this);
		this.goalSelector.addGoal(0, new GolemFloatGoal(this));
		this.goalSelector.addGoal(1, new TeleportToOwnerGoal(this));
		// 大跳是独立 Goal：优先级 1（要能压过 hold(2) / melee(3) / instant(2)），占 MOVE+LOOK。
		// 以前它挂在 GolemMeleeGoal.doRealAttack 里，melee goal 被让位就永远放不出。
		this.goalSelector.addGoal(1, new GolemJumpAttackGoal(this));
		this.goalSelector.addGoal(4, new FollowOwnerGoal(this));
		this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
		this.goalSelector.addGoal(8, new GolemRandomStrollGoal(this));
		this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(3, targeter = new Golem3DTargetGoal(this, 5));
		this.targetSelector.addGoal(6, new ResetUniversalAngerTargetGoal<>(this, false));
	}

	public boolean predicateTarget(LivingEntity e) {
		return TargetManager.predicateTarget(this, e) != null;
	}

	public boolean isInSittingPose() {
		return false;
	}

	@Nullable
	public LivingEntity getFollowTarget() {
		if (getMode() == GolemModes.SQUAD) {
			return getCaptain();
		}
		var leader = getLeader();
		if (leader != null) return leader;
		return getOwner();
	}

	@Nullable
	public LivingEntity getCaptain() {
		if (level() instanceof ServerLevel sl) {
			var config = getConfigEntry(null);
			if (config == null) return null;
			var uuid = config.squadConfig.getCaptainId();
			if (uuid == null) return null;
			var captain = sl.getEntity(uuid);
			if (captain == null) return null;
			if (!captain.isAlive() || captain.level() != sl) return null;
			if (captain instanceof LivingEntity le) {
				return le;
			} else return null;
		} else return null;
	}

	public Vec3 getTargetPos() {
		if (getMode() == GolemModes.ROUTE) {
			var list = PathConfig.getPath(this);
			if (list != null && list.match(level())) {
				int target = getPatrolStage();
				if (!list.pos().isEmpty()) {
					return Vec3.atCenterOf(list.pos().get(Math.min(target, list.pos().size() - 1)));
				}
			}
			return position();
		}
		if (getMode().hasPos()) {
			BlockPos pos = getGuardPos();
			return new Vec3(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		}
		LivingEntity owner = getFollowTarget();
		if (owner == null) return getPosition(1);
		return owner.getPosition(1);
	}

	@Override
	public boolean isPowered() {
		return true;
	}

	@Override
	public boolean isInvulnerable() {
		return hasFlag(GolemFlags.IMMUNITY);
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (level().isClientSide()) return false;
		if (source.is(DamageTypes.FELL_OUT_OF_WORLD) && source.getEntity() == null && getY() < level().getMinBuildHeight() - 64) {
			markDead();
			return true;
		}
		return super.hurt(source, amount);
	}

	public double getPerceivedTargetDistanceSquareForMeleeAttack(LivingEntity target) {
		return GolemMeleeGoal.calculateDistSqr(this, target);
	}

	public void checkRide(LivingEntity target) {
	}

	public void resetTarget(@Nullable LivingEntity le) {
		for (var e : targetSelector.getAvailableGoals()) {
			if (e.getGoal() instanceof TargetGoal t) {
				t.stop();
			}
		}
		if (le != null) {
			setLastHurtByMob(le);
			forcedTarget = le;
		}
	}

	public ItemWrapper getWrapperOfHand(EquipmentSlot slot) {
		// 必须走 this.setItemSlot（覆写），否则绕过穿装备音效。
		return ItemWrapper.simple(() -> this.getItemBySlot(slot), e -> this.setItemSlot(slot, e));
	}

	/**
	 * 任何实体坐上来时，把它的行动模式对齐到坐骑。
	 * <p>
	 * 覆写 {@code addPassenger} 而不是在各处 {@code startRiding} 前手动同步：
	 * 坐骑是唯一的入口 —— 放置傀儡组、右键召唤到坐骑上、其它模组把傀儡放上来，
	 * 全部会走到这里，不会漏。
	 * <p>
	 * 坐骑的模式保持不变，乘客跟随它；否则「往跟随的犬形上放一个停留的人形」
	 * 会把整条链改成停留，和玩家的操作意图相反。
	 */
	@Override
	protected void addPassenger(Entity passenger) {
		super.addPassenger(passenger);
		if (level().isClientSide()) return;
		if (!(passenger instanceof AbstractGolemEntity<?, ?> p)) return;
		// 乘客自己的位置语义模式（停留/守卫/游荡）同样要覆盖成坐骑的模式：
		// 它是被「放到」坐骑上的，本来就该跟着坐骑走。
		var mode = getMode();
		// 有坐标语义的模式连坐标一起继承：坐骑停在哪、在哪游荡，乘客就跟着在哪，
		// 否则乘客会带着自己原来的固定点跑掉。
		BlockPos pos = mode.hasPos() ? getGuardPos() : BlockPos.ZERO;
		if (p.getMode() == mode && p.getGuardPos().equals(pos)) return;
		p.setMode(mode.getID(), pos);
	}

	@Nullable
	@Override
	public Entity changeDimension(DimensionTransition dim) {
		if (!MGConfig.COMMON.allowDimensionChange.get()) {
			return null;
		}
		return super.changeDimension(dim);
	}

	public boolean isInRangedMode() {
		return getMode() == GolemModes.STAND || getEntityData().get(IS_IN_RANGE_ATTACK);
	}

	public void setInRangeAttack(boolean flag) {
		getEntityData().set(IS_IN_RANGE_ATTACK, flag);
	}

	@Override
	public boolean canBeAffected(MobEffectInstance ins) {
		if (effectImmunity.contains(ins.getEffect()))
			return false;
		for (var ent : modifiers.entrySet()) {
			if (ent.getKey().isImmuneTo(this, ins, ent.getValue())) {
				return false;
			}
		}
		return super.canBeAffected(ins);
	}

	@Override
	public void makeStuckInBlock(BlockState state, Vec3 vec) {
		if (hasFlag(GolemFlags.FREE_MOVE)) return;
		super.makeStuckInBlock(state, vec);
	}

	@Override
	public void onRemove(RemovalReason reason) {
		if (reason.shouldDestroy())
			untrackRemoved(null);
	}

	@Override
	public boolean specialDeath(DamageSource source) {
		if (untrackRemoved(source)) {
			// 回收升级触发、变回物品时给个不死的反馈音。
			playSound(SoundEvents.TOTEM_USE, 1.0F, 1.0F);
			playDeathSound();
			dead = true;
			discard();
			return true;
		}
		return false;
	}
	@Override
	public void setPosRaw(double x, double y, double z) {
		trackPos(x, y, z);
		super.setPosRaw(x, y, z);
	}

	public IItemHandler getItemHandler() {
		return new CombinedInvWrapper(aggregateInventories().toArray(new IItemHandlerModifiable[0]));
	}

	public ItemStack getProjectile(ItemStack pShootable) {
		return invManager.getProjectile(pShootable);
	}

	public boolean hasRangeAttack() {
		return false;
	}

	@Override
	public void onHeal(float heal) {
		for (var entry : getModifiers().entrySet()) {
			entry.getKey().onHealPost(heal, this, entry.getValue());
		}
	}

	@Override
	public void heal(float heal) {
		for (var entry : getModifiers().entrySet()) {
			heal = entry.getKey().onHealPre(heal, this, entry.getValue());
		}
		super.heal(heal);
	}

	public void lookAt(Entity e, float x, float y) {
		if (!getMode().isMovable())
			getLookControl().setLookAt(e, x, y);
		else super.lookAt(e, x, y);
	}

	public void saveToItem(CompoundTag tag) {
		super.save(tag);
		tag.remove("AngryAt");
	}


	@Override
	protected void tickDeath() {
		if (getGuardedDataImpl() > 0) return;
		if (untrackRemoved(null)) {
			discard();
		}
		super.tickDeath();
	}

	@Override
	protected float getSoundVolume() {
		return super.getSoundVolume() * (isHostile() ?
				MGConfig.COMMON.hostileGolemSoundVolumeFactor.get().floatValue() :
				MGConfig.COMMON.golemSoundVolumeFactor.get().floatValue()
		);
	}

	@Override
	protected float dynamicReductionRate() {
		if (!hasFlag(GolemFlags.DYNAMIC_REDUCTION)) return 0;
		return (float) getAttributeValue(GolemTypes.DYNAMIC_REDUCTION) * 20;
	}

	public int getPreviewScale() {
		return 18;
	}

	@Override
	protected void hurtArmor(DamageSource source, float damage) {
		if (damage <= 0.0F) return;
		damage /= 4.0F;
		if (damage < 1.0F) {
			damage = 1.0F;
		}
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			if (slot.getType() == EquipmentSlot.Type.HAND) continue;
			ItemStack stack = this.getItemBySlot(slot);
			if (!shouldHurtArmor(source, stack)) continue;
			stack.hurtAndBreak((int) damage, this, slot);
		}
	}

	public boolean shouldHurtArmor(DamageSource source, ItemStack stack) {
		if (!stack.isDamageableItem()) return false;
		if (source.is(DamageTypeTags.IS_FIRE) && !stack.getItem().canBeHurtBy(stack, source)) return false;
		return stack.getItem() instanceof ArmorItem || stack.is(MGTagGen.GOLEM_DAMAGEABLE);
	}

	/** 海神激流冲锋用的旋身姿态标记。 */
	private boolean riptideSpin;

	public void setRiptideSpin(boolean spinning) {
		this.riptideSpin = spinning;
		this.setLivingEntityFlag(4, spinning);
	}

	public boolean isRiptideSpin() {
		return this.riptideSpin;
	}

	/** 是否正骑乘在另一个傀儡上（组合骑乘）。 */
	public boolean isRidingGolemCombo() {
		return getVehicle() instanceof AbstractGolemEntity;
	}

	/** Where a shoulder mounted weapon should aim at, as an offset from this entity. */
	public Vec3 getTargetAimPos() {
		LivingEntity target = getTarget();
		if (target == null) return Vec3.ZERO;
		return target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(position());
	}

	/** Tick count of the shoulder weapon deploy animation, or negative when not deploying. */
	public int getShoulderAnimStarting() {
		return -1;
	}

	/** Tick count of the shoulder weapon retract animation, or negative when not retracting. */
	public int getShoulderAnimEnding() {
		return -1;
	}

	/** Aim pose for a shoulder cannon using the given base pose. */
	public CannonPoseUtil getCannonPose(CannonPoseUtil base) {
		return base;
	}

}
