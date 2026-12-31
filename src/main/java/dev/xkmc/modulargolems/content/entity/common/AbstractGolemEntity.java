package dev.xkmc.modulargolems.content.entity.common;

import dev.xkmc.l2library.util.annotation.ServerOnly;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.l2serial.serialization.codec.PacketCodec;
import dev.xkmc.l2serial.serialization.codec.TagCodec;
import dev.xkmc.l2serial.util.Wrappers;
import dev.xkmc.mob_weapon_api.api.ai.ItemWrapper;
import dev.xkmc.modulargolems.compat.maid.MaidSoundManager;
import dev.xkmc.modulargolems.compat.maid.MaidSound;
import dev.xkmc.modulargolems.content.capability.GolemConfigEntry;
import dev.xkmc.modulargolems.content.capability.GolemConfigStorage;
import dev.xkmc.modulargolems.content.capability.GolemOwnConfigEditor;
import dev.xkmc.modulargolems.content.capability.GolemTargetingMode;
import dev.xkmc.modulargolems.content.capability.GolemTracker;
import dev.xkmc.modulargolems.content.config.GolemMaterial;
import dev.xkmc.modulargolems.content.core.GolemType;
import dev.xkmc.modulargolems.content.core.IGolemPart;
import dev.xkmc.modulargolems.content.entity.goals.*;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemEntity;
import dev.xkmc.modulargolems.content.entity.impl.GolemImpls;
import dev.xkmc.modulargolems.content.entity.impl.GolemInvManager;
import dev.xkmc.modulargolems.content.entity.impl.GolemSuperBodyImpl;
import dev.xkmc.modulargolems.content.entity.impl.GolemUseItemImpl;
import dev.xkmc.modulargolems.content.entity.impl.TransientStateContainer;
import dev.xkmc.modulargolems.content.entity.targeting.Golem3DTargetGoal;
import dev.xkmc.modulargolems.content.item.equipments.IGolemEquipmentItem;
import dev.xkmc.modulargolems.content.item.equipments.IGolemModifierItem;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.content.item.golem.GolemPart;
import dev.xkmc.modulargolems.content.item.upgrade.IUpgradeItem;
import dev.xkmc.modulargolems.content.item.wand.GolemTransportHandler;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.content.modifier.special.GolemJumpAttackGoal;
import dev.xkmc.modulargolems.init.advancement.GolemTriggers;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.init.data.MGLangData;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import dev.xkmc.modulargolems.init.registrate.GolemMiscs;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import dev.xkmc.modulargolems.util.EsterEggUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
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
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.ResetUniversalAngerTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Team;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.*;

@SerialClass
public class AbstractGolemEntity<T extends AbstractGolemEntity<T, P>, P extends IGolemPart<P>> extends GuardedEntity
		implements IEntityAdditionalSpawnData, GolemImpls {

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
	/** 自身配置在世界级存储中的 UUID；实体 NBT 只保存这个引用，不再保存整份配置。 */
	public static final EntityDataAccessor<Optional<UUID>> OWN_CONFIG_ID = GOLEM_DATA.define(SyncedData.UUID, Optional.empty(), "own_config_id");
	/** 是否有傀儡自身配置（同步给客户端，用于 HUD 显示「独立配置」）。 */
	public static final EntityDataAccessor<Boolean> HAS_OWN_CONFIG = GOLEM_DATA.define(SyncedData.BOOL, false, "has_own_config");
	public static final EntityDataAccessor<Integer> DATA_REMAINING_ANGER_TIME = GOLEM_DATA.define(SyncedData.INT, 0, null);
	public static final EntityDataAccessor<Boolean> IS_IN_RANGE_ATTACK = GOLEM_DATA.define(SyncedData.BOOL, false, null);
	public static final EntityDataAccessor<Boolean> BREATH_ATTACK = GOLEM_DATA.define(SyncedData.BOOL, false, null);
	/**
	 * 冰火龙息状态（服务端维护、同步给客户端）：{@code -1} = 未吐息，{@code 0/1/2} = 火/冰/雷。
	 * <p>
	 * 必须和 {@link #BREATH_ATTACK} 分开：那个标志会触发原子吐息的光束渲染器
	 * （{@code AtomicBeamRenderer}），共用就会让龙息画成原子吐息的光束。
	 * <p>
	 * 存龙种而不是布尔值，是因为客户端渲染要按龙种选贴图（火 / 冰）和画法（雷用闪电束）。
	 */
	public static final EntityDataAccessor<Integer> DRAGON_BREATH = GOLEM_DATA.define(SyncedData.INT, -1, null);
	public static final EntityDataAccessor<Float> DASH_YAW = GOLEM_DATA.define(SyncedData.FLOAT, Float.NaN, null);
	/**
	 * 是否处于"大跳砸地"技能期间（服务端维护、同步给客户端）。
	 * <p>
	 * 不能用 {@code !onGround()} 代替：被击飞、从方块边缘走空、坐船等任何滞空状态都会命中，
	 * 于是滞空粒子变成常驻。这里只在大跳起手到落地之间为 true。
	 */
	public static final EntityDataAccessor<Boolean> LEAP_ACTIVE = GOLEM_DATA.define(SyncedData.BOOL, false, null);
	public static final EntityDataAccessor<ItemStack> ARROW_SLOT = SynchedEntityData.defineId(AbstractGolemEntity.class, EntityDataSerializers.ITEM_STACK);
	public static final EntityDataAccessor<ItemStack> ARROW_SLOT_2 = SynchedEntityData.defineId(AbstractGolemEntity.class, EntityDataSerializers.ITEM_STACK);
	/** 形态外观：0 默认 / 1 始终初始 / 2 始终最终 / 3 跟随生命值。仅影响渲染，不影响实际效果。 */
	public static final EntityDataAccessor<Integer> FORM_APPEARANCE = GOLEM_DATA.define(SyncedData.INT, 0, "form_appearance");
	/**
	 * 服务端把"正在使用哪只手"同步给客户端（0 = 未使用，1 = 主手，2 = 副手）。
	 * <p>
	 * vanilla 的 {@code DATA_LIVING_ENTITY_FLAGS} 在客户端还会通过 {@code onSyncedDataUpdated}
	 * 填充私有 {@code useItem}，让 {@code updatingUsingItem} 自行派发 {@code onUseTick}；
	 * 傀儡需要独立同步使用手，并在客户端屏蔽这条分支，否则 {@code onUseTick} 会被原版和
	 * {@code tickClientUseItem} 各调用一次。
	 * 这里用独立字段接管客户端的"使用中"状态，不再依赖 vanilla 那套。
	 */
	public static final EntityDataAccessor<Byte> DATA_USING_HAND = GOLEM_DATA.define(SyncedData.BYTE, (byte) 0, "using_hand");
	/** 女仆音效包 id（TLM 音效包）；空字符串表示未选用。 */
	public static final EntityDataAccessor<String> DATA_SOUND_PACK_ID = GOLEM_DATA.define(SyncedData.STRING, "", "soundPackId");

	protected MoveControl waterMoveControl;

	protected AbstractGolemEntity(EntityType<T> type, Level level) {
		super(type, level);
		registerBannerSlot(() -> bannerSlot, e -> bannerSlot = e);
		this.moveControl = new GolemMoveControl(this);
		waterMoveControl = new GolemSwimMoveControl(this);
		this.waterNavigation = new AmphibiousPathNavigation(this, level);
		this.groundNavigation = new FastGroundPathNavigation(this, level);
		navigation = groundNavigation;
	}

	// ------ materials

	@SerialClass.SerialField(toClient = true)
	private ArrayList<GolemMaterial> materials = new ArrayList<>();
	@SerialClass.SerialField(toClient = true)
	private ArrayList<Item> upgrades = new ArrayList<>();
	@SerialClass.SerialField(toClient = true)
	@Nullable
	private UUID owner, leader;
	@SerialClass.SerialField(toClient = true)
	private HashMap<GolemModifier, Integer> modifiers = new LinkedHashMap<>();
	@SerialClass.SerialField(toClient = true)
	private final HashSet<GolemFlags> golemFlags = new HashSet<>();
	@SerialClass.SerialField
	private Vec3 recordedPosition = Vec3.ZERO;
	@SerialClass.SerialField
	private BlockPos recordedGuardPos = BlockPos.ZERO;
	@SerialClass.SerialField(toClient = true)
	private ItemStack bannerSlot = ItemStack.EMPTY,
			arrowSlot = ItemStack.EMPTY,
			arrowSlot2 = ItemStack.EMPTY;
	protected final PathNavigation waterNavigation;
	protected final GroundPathNavigation groundNavigation;
	public final Set<MobEffect> effectImmunity = new HashSet<>();
	private final List<Goal> modifierGoals = new ArrayList<>();
	private Golem3DTargetGoal targeter;
	private long nextRiddenTargetSearch;
	private long lastTargetRefreshTick = Long.MIN_VALUE;
	public LivingEntity forcedTarget;
	public GolemMeleeGoal meleeGoal;
	public final GolemInvManager invManager = new GolemInvManager(this);
	public final TransientStateContainer transientManager = new TransientStateContainer();

	// marks opened inventory
	public int inventoryTick = 0;
	public int specialAttackCoolDown = 0;
	private double lastSize = 0;
	private boolean sizeDirty = false;
	private @Nullable Component autoName;

	@Override
	public SynchedEntityData entityData() {
		return entityData;
	}

	@SerialClass.OnInject
	public void cleanInvalidEntries() {
		GolemType<?, ?> type = GolemType.getGolemType(getType());
		if (materials != null) {
			IGolemPart<?>[] parts = type == null ? null : type.values();
			for (int i = 0; i < materials.size(); i++) {
				GolemMaterial mat = materials.get(i);
				if (mat != null && mat.part() instanceof GolemPart<?, ?>) continue;
				if (parts == null || i >= parts.length) {
					materials.remove(i--);
					continue;
				}
				materials.set(i, parts[i].toItem().parseMaterial(type.defaultMaterial()));
			}
		}
		if (upgrades != null) upgrades.removeIf(Objects::isNull);
		if (modifiers != null) modifiers.keySet().removeIf(Objects::isNull);
	}

	public void onCreate(ArrayList<GolemMaterial> materials, ArrayList<IUpgradeItem> upgrades, @Nullable UUID owner) {
		updateAttributes(materials, upgrades, owner);
		if (!level().isClientSide()) {
			applyData(GuardedData.start(this, getMaxHealth()));
		}
	}

	public void updateAttributes(ArrayList<GolemMaterial> materials, ArrayList<IUpgradeItem> upgrades, @Nullable UUID owner) {
		this.materials = materials;
		this.upgrades = Wrappers.cast(upgrades);
		setOwnerUUID(owner);
		this.modifiers = GolemMaterial.collectModifiers(materials, upgrades);
		this.golemFlags.clear();
		this.setMaxUpStep(1);
		getModifiers().forEach((m, i) -> m.onRegisterFlag(golemFlags::add));
		if (canSwim()) {
			this.moveControl = waterMoveControl;
			this.navigation = waterNavigation;
			this.setPathfindingMalus(BlockPathTypes.WATER, 0.0F);
			this.setPathfindingMalus(BlockPathTypes.WATER_BORDER, 0.0F);
		}
		if (!level().isClientSide()) {
			modifierGoals.forEach(goalSelector::removeGoal);
			modifierGoals.clear();
			getModifiers().forEach((m, i) ->
					m.onRegisterGoals(this, i, (priority, goal) -> {
						modifierGoals.add(goal);
						goalSelector.addGoal(priority, goal);
					}));
			sortGoalsByPriority();
		}
		var sup = DefaultAttributes.getSupplier(getType());
		for (var e : ForgeRegistries.ATTRIBUTES) {
			var ins = getAttribute(e);
			if (ins == null | !sup.hasAttribute(e)) continue;
			ins.setBaseValue(sup.getBaseValue(e));
		}
		GolemMaterial.addAttributes(materials, upgrades, getThis());
		refreshDimensions();
	}

	/**
	 * 按 priority 重排 {@code goalSelector} 的迭代顺序。
	 * <p>
	 * 原版 {@code GoalSelector} 的 goalUpdate / tickRunningGoals 都按 {@code availableGoals}
	 * （{@code LinkedHashSet}）的<b>插入顺序</b>迭代，priority 只在「有 Flag 的 Goal 通过
	 * {@code canBeReplacedBy} 抢占」时才被比较。MG 的技能 Goal 都不设 Flag，靠共享的
	 * {@code specialAttackCoolDown} 串行 —— 谁先出手其实由插入顺序决定，而插入顺序来自
	 * {@code getModifiers()}（HashMap）的迭代序，与 {@code addGoal(priority, ...)} 的数字无关。
	 * <p>
	 * 所以这里按 priority 稳定排序一次（同 priority 保持原顺序），让 addGoal 的优先级真正生效。
	 */
	private void sortGoalsByPriority() {
		var ordered = new ArrayList<>(goalSelector.getAvailableGoals());
		ordered.sort(Comparator.comparingInt(WrappedGoal::getPriority));
		goalSelector.getAvailableGoals().clear();
		goalSelector.getAvailableGoals().addAll(ordered);
	}

	public EntityType<T> getType() {
		return Wrappers.cast(super.getType());
	}

	public ArrayList<GolemMaterial> getMaterials() {
		return materials;
	}

	@Override
	public Component getName() {
		if (getCustomName() != null) return super.getName();
		if (autoName == null) {
			var type = GolemType.getGolemType(getType());
			autoName = type.describeByMaterial(materials);
		}
		return autoName != null ? autoName : super.getName();
	}

	public ArrayList<Item> getUpgrades() {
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

	/**
	 * 空闲音效。默认走 SoundManager（golem_idle）；启用了女仆音效的傀儡
	 * 改由 {@link MaidSoundManager} 提供女仆音效包里的语音。
	 */
	@Override
	protected SoundEvent getAmbientSound() {
		return getSoundManager().getAmbientSound(this);
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return getSoundManager().getHurtSound(source);
	}

	@Override
	protected SoundEvent getDeathSound() {
		return getSoundManager().getDeathSound();
	}

	@Override
	public void playSound(SoundEvent soundEvent, float volume, float pitch) {
		if (getSoundManager().playSound(this, soundEvent, volume, pitch)) return;
		super.playSound(soundEvent, volume, pitch);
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
		if (!level().isClientSide && !stack.isEmpty() && !ItemStack.isSameItemSameTags(old, stack))
			playItemEquipSound(stack, slot);
	}

	@ServerOnly
	public SoundEvent getSummonSound() {
		return getSoundManager().getSummonSound();
	}

	public ItemStack toItem(LivingEntity player) {
		// 收回傀儡（空手右键 / 手杖 / 紧急逃生等）时给个吹气音；女仆模型只播女仆的音。
		if (!level().isClientSide) {
			if (this instanceof HumanoidGolemEntity human && !human.getMaidModelId().isEmpty()) {
				playSound(SoundEvents.PLAYER_SPLASH, 1.0F, 0.9F + level().getRandom().nextFloat() * 0.1F);
			} else {
				playSound(SoundEvents.PUFFER_FISH_BLOW_OUT, 1.0F, 1.0F);
			}
		}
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

	/**
	 * Registers arrow slots as extra slots. Dog, metal and humanoid golems have two. Golems that
	 * never call this expose empty wrappers instead.
	 */
	protected final void registerArrowSlot(boolean two) {
		invManager.registerArrowSlot(() -> arrowSlot, e -> arrowSlot = e);
		if (two) {
			invManager.registerArrowSlot2(() -> arrowSlot2, e -> arrowSlot2 = e);
		}
	}

	public ItemStack getProjectile(ItemStack pShootable) {
		return invManager.getProjectile(pShootable);
	}

	@Override
	public boolean fireImmune() {
		return hasFlag(GolemFlags.FIRE_IMMUNE);
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (level().isClientSide()) return false;
		if (source.getEntity() == this) return false;
		if (source.is(DamageTypes.FELL_OUT_OF_WORLD) && source.getEntity() == null && getY() < level().getMinBuildHeight() - 64) {
			markDead();
			return true;
		}
		return super.hurt(source, amount);
	}

	protected void postHurt(DamageSource source) {
		if (getGuardedDataImpl() <= 0 && hasFlag(GolemFlags.RECYCLE)) {
			markDead();
		}
		if (source.getEntity() instanceof LivingEntity le) {
			setTargetOnHurt(le);
		}
		// 受击同样算战斗活动
		markCombatActivity();
	}

	public void setTargetOnHurt(LivingEntity le) {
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

	public double getMeleeAttackRangeSqr(LivingEntity e) {
		double val = getAttributeValue(ForgeMod.ENTITY_REACH.get());
		return val * val + e.getBbWidth();
	}

	@Override
	protected void dropCustomDeathLoot(DamageSource source, int i, boolean b) {
		dropGolemLoot(source);
		super.dropCustomDeathLoot(source, i, b);
	}

	public void markSizeDirty() {
		sizeDirty = true;
	}

	private double getScaleImpl() {
		int reforge = getReforgeBase();
		double rate = Math.pow(1d * (reforge - getReforgeCount()) / reforge, 1d / 3);
		return getAttributeValue(GolemTypes.GOLEM_SIZE.get()) * rate;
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
		if (materials == null || materials.isEmpty() || level().isClientSide() && !isAddedToWorld() || getTags().contains("ClientOnly")) {
			return 1;
		}
		var def = DefaultAttributes.getSupplier(getType()).getValue(GolemTypes.GOLEM_SIZE.get());
		return (float) (getScaleImpl() / def);
	}

	public void calculateEntityAnimation(boolean hasY) {
		float f = (float) Mth.length(this.getX() - this.xo, hasY ? this.getY() - this.yo : 0.0D, this.getZ() - this.zo);
		this.updateWalkAnimation(f / getScale());
	}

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
			// 游泳傀儡只有在水里才用两栖（水路）寻路，陆地必须切回普通地面寻路：
			// AmphibiousPathNavigation 会抬高 WALKABLE 代价、优先水路，一直在陆地上用它会导致
			// 跟随/巡逻时绕圈、寻路异常（表现成走路时突然转向）。
			if (this.canSwim()) {
				this.navigation = swim ? this.waterNavigation : this.groundNavigation;
			}
		}

	}

	@Override
	public boolean isPushable() {
		return isMovable();
	}

	@Deprecated
	public boolean isPushedByFluid() {
		return !this.isSwimming() && isMovable();
	}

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
	public UUID getLeaderUUID() {
		return leader;
	}

	public void setLeader(LivingEntity le) {
		leader = le.getUUID();
	}

	@Nullable
	public UUID getOwnConfigId() {
		return entityData.get(OWN_CONFIG_ID).orElse(null);
	}

	/** 只记录引用；是否真的有自身配置由存储中是否存在对应条目决定。 */
	public void setOwnConfigId(@Nullable UUID id) {
		entityData.set(OWN_CONFIG_ID, Optional.ofNullable(id));
		if (level().isClientSide() && id != null) {
			entityData.set(HAS_OWN_CONFIG, true);
		}
	}

	@Nullable
	public GolemConfigEntry getOwnConfig() {
		UUID id = getOwnConfigId();
		if (id == null) return null;
		return GolemConfigStorage.get(level()).getOwnConfig(id);
	}

	public void setOwnConfig(@Nullable GolemConfigEntry config) {
		if (config == null) {
			UUID id = getOwnConfigId();
			if (id != null) GolemConfigStorage.get(level()).removeOwnConfig(id);
			entityData.set(HAS_OWN_CONFIG, false);
			return;
		}
		UUID id = getOwnConfigId();
		if (id == null) id = config.getID();
		if (id == null) id = getUUID();
		entityData.set(OWN_CONFIG_ID, Optional.of(id));
		config.init(id, 0);
		var storage = GolemConfigStorage.get(level());
		var stored = storage.getOrCreateOwnConfig(id, config.getRawDisplayName());
		GolemOwnConfigEditor.copyInto(config, stored);
		stored.init(id, 0);
		if (!level().isClientSide()) {
			entityData.set(HAS_OWN_CONFIG, true);
		}
	}

	/** 是否有自身配置（客户端也能读）。 */
	public boolean hasOwnConfig() {
		if (!level().isClientSide()) return getOwnConfig() != null;
		return entityData.get(HAS_OWN_CONFIG);
	}

	/** 玩家开始追踪该实体时，把自身配置同步给该客户端（不再随实体 NBT 一起发送）。 */
	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		GolemConfigEntry own = getOwnConfig();
		if (own != null) {
			own.sync.heartBeat((ServerLevel) level(), player.getUUID());
			own.sendToPlayer(player, true);
		}
	}

	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		this.addPersistentAngerSaveData(tag);
		tag.put("auto-serial", Objects.requireNonNull(TagCodec.toTag(new CompoundTag(), this)));
		GOLEM_DATA.write(tag, entityData);
	}

	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		this.readPersistentAngerSaveData(this.level(), tag);
		CompoundTag auto = tag.contains("auto-serial") ? tag.getCompound("auto-serial") : null;
		if (auto != null) {
			Wrappers.run(() -> TagCodec.fromTag(auto, this.getClass(), this, (f) -> true));
		}
		updateAttributes(materials, Wrappers.cast(getUpgrades()), owner);
		GOLEM_DATA.read(tag, entityData);
		if (auto != null && auto.contains("ownConfig", Tag.TAG_COMPOUND)) {
			GolemConfigEntry legacy = GolemOwnConfigEditor.readTag(auto.getCompound("ownConfig"));
			UUID id = getOwnConfigId();
			if (id == null) id = getUUID();
			legacy.init(id, 0);
			GolemConfigStorage.get(level()).replaceOwnConfig(legacy);
			entityData.set(OWN_CONFIG_ID, Optional.of(id));
			entityData.set(HAS_OWN_CONFIG, true);
			if (!level().isClientSide()) {
				auto.remove("ownConfig");
			}
		}
	}

	public Packet<ClientGamePacketListener> getAddEntityPacket() {
		return NetworkHooks.getEntitySpawningPacket(this);
	}

	public void writeSpawnData(FriendlyByteBuf buffer) {
		PacketCodec.to(buffer, this);
		buffer.writeInt(getReforgeCount());
	}

	public void readSpawnData(FriendlyByteBuf data) {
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

	// ------ common golem behavior

	@Override
	public boolean hasLineOfSight(Entity target) {
		if (target.level() == this.level() && hasFlag(GolemFlags.SEE_THROUGH) && validSeeThroughTarget(target))
			return true;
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
		postSetTarget(prev, target);
	}

	@Override
	public boolean canAttackType(EntityType<?> type) {
		return !hasFlag(GolemFlags.PASSIVE);
	}

	@Override
	public boolean canAttack(LivingEntity target) {
		return canAttackImpl(target, super.canAttack(target));
	}

	@Override
	public void tick() {
		beginOwnTick();
		stripActiveControlModifiers();
		super.tick();
		tickTransientStates();
		if (this.inventoryTick > 0) {
			this.inventoryTick--;
		}
		if (this.specialAttackCoolDown > 0) {
			this.specialAttackCoolDown--;
		}
		checkSize();
		// Some extra slots change while in use (e.g. ammo), but their serialized fields only reach
		// the client once at spawn. Push synced slots back every tick so previews stay current.
		tickExtraSlots();
		// 使用中把视线对准目标：射线枪用 getViewVector() 定光束方向，傀儡的视线未必朝向目标，
		// 会出现"打不中天上的敌人"。
		if (this.level().isClientSide) {
			for (var entry : getModifiers().entrySet()) {
				entry.getKey().onClientTick(this, entry.getValue());
			}
			tickClientUseItem();
		} else {
			tickServerUsingItem();
			syncUsingHand();
		}
		tickInventory();
		tickTracker();
		if (!this.level().isClientSide) tickRangedAttackSound();
		endOwnTick();
	}

	@Override
	public void aiStep() {
		this.updateSwingTime();
		super.aiStep();
		if (!this.level().isClientSide && getGuardedDataImpl() > 0) {
			if (this.tickCount % 20 == 0) {
				double heal = this.getAttributeValue(GolemTypes.GOLEM_REGEN.get());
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
			tickTarget();
			tickRiddenTargeting();
		}
	}

	private void tickRiddenTargeting() {
		if (getControllingPassenger() == null) return;
		if (getTargetingMode() != GolemTargetingMode.SELF) return;
		if (forcedTarget != null && forcedTarget.isAlive()) return;
		long now = level().getGameTime();
		if (now < nextRiddenTargetSearch) return;
		nextRiddenTargetSearch = now + 20;
		if (targeter == null || !targeter.hasTargetInReach()) return;
		targeter.findTarget();
		setTarget(targeter.getTarget());
	}

	/** 傀儡主动命中目标后重新评估索敌；命令手杖指定的目标不会被覆盖。 */
	public void refreshTargetAfterAttack() {
		if (level().isClientSide || !isAlive()) return;
		if (forcedTarget != null && forcedTarget.isAlive()) return;
		long now = level().getGameTime();
		if (now == lastTargetRefreshTick) return;
		lastTargetRefreshTick = now;
		if (targeter == null) return;
		targeter.findTarget();
		setTarget(targeter.getTarget());
	}

	protected int decreaseAirSupply(int air) {
		return air;
	}

	@Override
	public boolean killedEntity(ServerLevel level, LivingEntity target) {
		Player player = getOwner();
		if (player != null) GolemTriggers.KILL.trigger((ServerPlayer) player, target);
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
	public boolean canChangeDimensions() {
		return getMode().canChangeDimensions() && super.canChangeDimensions();
	}


	// ------ persistent anger

	protected void defineSynchedData() {
		super.defineSynchedData();
		GOLEM_DATA.register(this.entityData);
		entityData.define(ARROW_SLOT, ItemStack.EMPTY);
		entityData.define(ARROW_SLOT_2, ItemStack.EMPTY);

	}

	// ------ tamable

	@Nullable
	public Team getTeam() {
		LivingEntity owner = this.getOwner();
		if (owner != null) {
			return owner.getTeam();
		}
		return super.getTeam();
	}

	public boolean isAlliedTo(Entity other) {
		return isAlliedToImpl(other, super.isAlliedTo(other));
	}

	@Override
	public boolean doHurtTarget(Entity target) {
		if (target instanceof LivingEntity le) {
			le.setLastHurtByPlayer(getOwner());
		}
		boolean ans = super.doHurtTarget(target);
		if (ans) {
			// 近战（含横扫）→ 近战攻击音效；节流窗口与 HumanoidGolemEntity#onMeleeHit 共用
			markCombatActivity();
			MaidSound.ATTACK.play(this);
			refreshTargetAfterAttack();
		}
		return ans;
	}

	public int aiHurtTarget(Entity target) {
		boolean ans = doHurtTarget(target);
		return ans ? -1 : 0;
	}

	protected void registerGoals() {
		meleeGoal = new GolemMeleeGoal(this);
		this.goalSelector.addGoal(0, new GolemFloatGoal(this));
		this.goalSelector.addGoal(1, new TeleportToOwnerGoal(this));
		// 大跳是独立 Goal：优先级 1（与冲锋类同档），占 MOVE+LOOK。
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

	@Override
	public boolean isInvulnerable() {
		return hasFlag(GolemFlags.IMMUNITY);
	}

	public double getPerceivedTargetDistanceSquareForMeleeAttack(LivingEntity target) {
		return GolemMeleeGoal.calculateDistSqr(this, target);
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
	public Entity changeDimension(ServerLevel level, ITeleporter teleporter) {
		if (!MGConfig.COMMON.allowDimensionChange.get()) {
			return null;
		}
		return super.changeDimension(level, teleporter);
	}

	// ------ 使用中物品（onUseTick / inventoryTick）

	@Override
	public boolean isUsingItem() {
		return level().isClientSide ? getUsingHandFlag() != 0 : super.isUsingItem();
	}

	/**
	 * 客户端不能沿用原版的 {@code useItem} 同步：{@code LivingEntity} 在
	 * {@code DATA_LIVING_ENTITY_FLAGS} 更新时会把 {@code useItem} 填成当前物品，随后
	 * {@code updatingUsingItem()} 会自行调用一次 {@code onUseTick}。傀儡已经由
	 * {@code GolemUseItemImpl#tickClientUseItem()} 单独派发，两边同时调用会让绞肉锯在起手同一 tick
	 * 把同一个循环音效入队两次；第二次播放覆盖声道引用后，第一次的声道会固定在原地播放到退出世界。
	 * 这里阻断这条原版同步分支，客户端只保留傀儡自己的派发。
	 */
	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		if (level().isClientSide && DATA_LIVING_ENTITY_FLAGS.equals(accessor) && getUsingHandFlag() != 0) {
			return;
		}
		super.onSyncedDataUpdated(accessor);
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

	/**
	 * 客户端补上原版的「已使用 tick 数」。
	 * <p>
	 * vanilla 这两个方法读的是 {@code useItem} / {@code useItemRemaining} 字段，而傀儡这两项不在客户端同步，
	 * 于是恒为 0。依赖它们计算蓄力进度的物品模型动画（拉弓、蓄力等）会永远停在第 0 帧，表现成「只播前几帧、
	 * 来回抽搐」。客户端改用 {@link GolemUseItemImpl#getClientUseTick()}
	 * 自算，语义与玩家一致。
	 */
	@Override
	public int getTicksUsingItem() {
		if (level().isClientSide) return isUsingItem() ? getClientUseTick() : 0;
		return super.getTicksUsingItem();
	}

	@Override
	public int getUseItemRemainingTicks() {
		if (level().isClientSide) {
			ItemStack stack = getUseItem();
			return stack.isEmpty() ? 0 : Math.max(0, stack.getUseDuration() - getClientUseTick());
		}
		return super.getUseItemRemainingTicks();
	}

	public void setInRangeAttack(boolean flag) {
		entityData().set(AbstractGolemEntity.IS_IN_RANGE_ATTACK, flag);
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
	protected void tickEffects() {
		beginEffectTick();
		super.tickEffects();
		endEffectTick();
	}

	@Override
	public boolean hasEffect(MobEffect effect) {
		if (hidesControlEffect(effect)) return false;
		return super.hasEffect(effect);
	}

	@Override
	@Nullable
	public MobEffectInstance getEffect(MobEffect effect) {
		if (hidesControlEffect(effect)) return null;
		return super.getEffect(effect);
	}

	@Override
	protected boolean isEffectImmune() {
		return hasFlag(GolemFlags.EFFECT_IMMUNE);
	}

	@Override
	public void makeStuckInBlock(BlockState state, Vec3 vec) {
		if (hasFlag(GolemFlags.FREE_MOVE)) return;
		super.makeStuckInBlock(state, vec);
	}

	/**
	 * 霸体：自身 tick 之外对速度的改动一律无视，判定见 {@link GolemSuperBodyImpl}。
	 * 灾变 boss 的击飞/挑飞/拉拽、爆炸击退、{@code push} 等最终都走这里，
	 * 按「是否处于自身 tick」区分内外。
	 */
	@Override
	public void setDeltaMovement(Vec3 vec) {
		if (ignoresExternalMotion(vec)) return;
		super.setDeltaMovement(vec);
	}

	@Override
	public void onRemove(RemovalReason reason) {
		clearKitingScan();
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
	protected void tickDeath() {
		if (getGuardedDataImpl() > 0) return;
		if (untrackRemoved(null)) {
			discard();
		}
		super.tickDeath();
	}

	public void speedUpUseItem(int tick) {
		if (useItemRemaining > 0) {
			useItemRemaining -= tick;
		}
	}

	@Override
	public void setPosRaw(double x, double y, double z) {
		trackPos(x, y, z);
		super.setPosRaw(x, y, z);
	}

	@Override
	public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction facing) {
		if (capability == ForgeCapabilities.ITEM_HANDLER) {
			return LazyOptional.of(() -> new CombinedInvWrapper(aggregateInventories().toArray(new IItemHandlerModifiable[0]))).cast();
		}
		return super.getCapability(capability, facing);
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

	@Override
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
	protected float getSoundVolume() {
		return super.getSoundVolume() * (isHostile() ?
				MGConfig.COMMON.hostileGolemSoundVolumeFactor.get().floatValue() :
				MGConfig.COMMON.golemSoundVolumeFactor.get().floatValue()
		);
	}

	@Override
	protected float dynamicReductionRate() {
		if (!hasFlag(GolemFlags.DYNAMIC_REDUCTION)) return 0;
		return (float) getAttributeValue(GolemTypes.DYNAMIC_REDUCTION.get()) * 20;
	}

	/** 进入/退出原版三叉戟激流旋身姿态（SPIN_ATTACK），供海神激流冲锋使用。 */
	public void setRiptideSpin(boolean spinning) {
		this.setLivingEntityFlag(LIVING_ENTITY_FLAG_SPIN_ATTACK, spinning);
	}

	@Override
	protected void hurtArmor(DamageSource source, float damage) {
		hurtArmorImpl(source, damage);
	}

	@Override
	public void playDeathSound() {
		EsterEggUtil.playDeathSound(this);
	}

}
