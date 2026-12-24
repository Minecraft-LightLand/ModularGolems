package dev.xkmc.modulargolems.content.entity.humanoid;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.modulargolems.content.entity.common.SweepGolemEntity;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemEntity;
import dev.xkmc.modulargolems.content.entity.humanoid.sound.MaidSoundManager;
import dev.xkmc.modulargolems.content.entity.humanoid.sound.MobSoundManager;
import dev.xkmc.modulargolems.content.entity.humanoid.sound.SoundManager;
import dev.xkmc.modulargolems.content.entity.humanoid.weapon.GolemWeaponRegistry;
import dev.xkmc.modulargolems.content.entity.impl.GolemBeamSource;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.content.item.golem.GolemHolder;
import dev.xkmc.modulargolems.events.event.*;
import dev.xkmc.modulargolems.init.advancement.GolemTriggers;
import dev.xkmc.modulargolems.init.data.MGConfig;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.Arrays;

@SerialClass
public class HumanoidGolemEntity extends SweepGolemEntity<HumanoidGolemEntity, HumanoidGolemPartType> implements CrossbowAttackMob {

	private static final EntityDataAccessor<String> DATA_MAID_MODEL_ID = SynchedEntityData.defineId(HumanoidGolemEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<String> DATA_SOUND_PACK_ID = SynchedEntityData.defineId(HumanoidGolemEntity.class, EntityDataSerializers.STRING);
	private static final EntityDataAccessor<String> DATA_PLAYER_SKIN = SynchedEntityData.defineId(HumanoidGolemEntity.class, EntityDataSerializers.STRING);

	@SerialClass.SerialField(toClient = true)
	public int shieldCooldown = 0;

	public Object renderCompatData;


	public String getMaidModelId() {
		return entityData.get(DATA_MAID_MODEL_ID);
	}

	public void setMaidModelId(String id) {
		entityData.set(DATA_MAID_MODEL_ID, id);
		if (!id.isEmpty()) {
			entityData.set(DATA_PLAYER_SKIN, "");
		}
	}

	public String getSoundPackId() {
		return entityData.get(DATA_SOUND_PACK_ID);
	}

	public void setSoundPackId(String id) {
		entityData.set(DATA_SOUND_PACK_ID, id);
	}

	public String getPlayerSkin() {
		return entityData.get(DATA_PLAYER_SKIN);
	}

	public void setPlayerSkin(String skin) {
		entityData.set(DATA_PLAYER_SKIN, skin);
		if (!skin.isEmpty()) {
			entityData.set(DATA_MAID_MODEL_ID, "");
			entityData.set(DATA_SOUND_PACK_ID, "");
		}
	}

	public HumanoidGolemEntity(EntityType<HumanoidGolemEntity> type, Level level) {
		super(GolemWeaponRegistry.HUMANOID, type, level);
		registerArrowSlot(true);
		if (!this.level().isClientSide) {
			this.groundNavigation.setCanOpenDoors(true);
		}
	}

	@Override
	protected void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_MAID_MODEL_ID, "");
		this.entityData.define(DATA_SOUND_PACK_ID, "");
		this.entityData.define(DATA_PLAYER_SKIN, "");
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putString("maidModelId", getMaidModelId());
		tag.putString("soundPackId", getSoundPackId());
		tag.putString("playerSkin", getPlayerSkin());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		if (tag.contains("maidModelId")) {
			setMaidModelId(tag.getString("maidModelId"));
		}
		if (tag.contains("soundPackId")) {
			setSoundPackId(tag.getString("soundPackId"));
		}
		if (tag.contains("playerSkin")) {
			setPlayerSkin(tag.getString("playerSkin"));
		}
	}

	public InteractionHand getWeaponHand() {
		ItemStack stack = this.getMainHandItem();
		InteractionHand hand = InteractionHand.MAIN_HAND;
		if (stack.canPerformAction(ToolActions.SHIELD_BLOCK)) {
			hand = InteractionHand.OFF_HAND;
		}
		return hand;
	}

	protected boolean rendering, render_trigger = false;

	@Override
	public boolean isBlocking() {
		boolean ans = shieldCooldown == 0 && isAggressive() && shieldSlot() != null;
		if (ans && rendering) {
			render_trigger = true;
		}
		return ans;
	}

	public ItemStack getUseItem() {
		ItemStack ans = super.getUseItem();
		if (rendering && render_trigger) {
			render_trigger = false;
			InteractionHand hand = shieldSlot();
			if (hand != null) return getItemInHand(hand);
		}
		return ans;
	}

	// ------ common golem behavior

	@Override
	public void broadcastBreakEvent(EquipmentSlot pSlot) {
		super.broadcastBreakEvent(pSlot);
		Player player = getOwner();
		if (player != null) {
			GolemTriggers.BREAK.trigger((ServerPlayer) player);
		}
	}

	public boolean doHurtTarget(Entity target) {
		// 与 MetalGolemEntity 一致：挥击期间置位标记，供武器命中音效区分
		// 「挥击命中」与技能 / 爆炸 / 反伤。
		return runAsMeleeSwing(() -> doHurtTargetInner(target));
	}

	private boolean doHurtTargetInner(Entity target) {
		boolean can_sweep = getMainHandItem().canPerformAction(ToolActions.SWORD_SWEEP);
		if (!can_sweep) {
			if (super.doHurtTarget(target)) {
				onMeleeHit(target);
				return true;
			}
		} else {
			if (performRangedDamage(target, 0, 0)) {// trigger vanilla attack code, ignore values
				onMeleeHit(target);
				return true;
			}
		}
		return false;
	}

	/**
	 * 近战命中后的收尾：调用物品自身的 {@code hurtEnemy}。
	 * <p>
	 * 关键点：{@code Item#hurtEnemy(ItemStack, LivingEntity, LivingEntity)} 的第三个参数是
	 * {@code LivingEntity} 而不是 {@code Player}（{@code ItemStack#hurtEnemy} 那个只接受
	 * {@code Player} 的重载才是玩家专用，它内部只是转发到这个版本并额外 awardStat）。
	 * 所以傀儡可以直接调用它，物品的命中特效（荒芜匕首召唤飞刀、原始大棒眩晕、灭绝长矛召唤巨龙、
	 * 螺纹长枪的海浪）都能原样生效，无需在兼容层复刻。
	 */
	private void onMeleeHit(Entity target) {
		ItemStack stack = getItemBySlot(EquipmentSlot.MAINHAND);
		stack.hurtAndBreak(1, this, self -> self.broadcastBreakEvent(EquipmentSlot.MAINHAND));
		if (target instanceof LivingEntity living) {
			stack.getItem().hurtEnemy(stack, living, this);
		}
	}

	@Override
	protected AABB getAttackBoundingBox(Entity target, double range) {
		GolemSweepEvent event = new GolemSweepEvent(this, getMainHandItem(), target, range);
		MinecraftForge.EVENT_BUS.post(event);
		return event.getBox();
	}

	@Override
	protected boolean performDamageTarget(Entity target, float damage, double kb) {
		return super.doHurtTarget(target);
	}

	@Override
	protected InteractionResult mobInteractImpl(Player player, InteractionHand hand) {
		if (getMaterials().size() == HumanoidGolemPartType.values().length) {
			var result = tryRepairWithBodyMaterial(player, hand, getMaterials().get(HumanoidGolemPartType.BODY.ordinal()));
			if (result != null) return result;
		}
		ItemStack itemstack = player.getItemInHand(hand);
		if (MGConfig.COMMON.strictInteract.get() && !itemstack.isEmpty())
			return InteractionResult.PASS;
		if (player.isShiftKeyDown()) {
			if (canModify(player)) {
				for (EquipmentSlot slot : EquipmentSlot.values()) {
					dropSlot(slot, false);
				}
			}
			if (itemstack.isEmpty()) {
				super.mobInteractImpl(player, hand);
			}
			return InteractionResult.SUCCESS;
		}
		if (itemstack.isEmpty()) {
			return super.mobInteractImpl(player, hand);
		}
		if ((itemstack.getItem() instanceof GolemHolder) ||
				!itemstack.getItem().canFitInsideContainerItems() ||
				!canModify(player)) {
			return InteractionResult.FAIL;
		}
		GolemEquipEvent event = new GolemEquipEvent(this, itemstack);
		MinecraftForge.EVENT_BUS.post(event);
		if (event.canEquip()) {
			if (level().isClientSide()) {
				return InteractionResult.SUCCESS;
			}
			if (hasItemInSlot(event.getSlot())) {
				dropSlot(event.getSlot(), false);
			}
			if (hasItemInSlot(event.getSlot())) {
				return InteractionResult.FAIL;
			}
			setItemSlot(event.getSlot(), itemstack.split(event.getAmount()));
			int count = (int) Arrays.stream(EquipmentSlot.values()).filter(e -> !getItemBySlot(e).isEmpty()).count();
			GolemTriggers.EQUIP.trigger((ServerPlayer) player, count);
			return InteractionResult.CONSUME;
		}
		return InteractionResult.FAIL;
	}

	// ride

	@Override
	public double getMyRidingOffset() {
		var event = new GolemRidingOffsetEvent(this);
		event.setOffset(-getBbHeight() * 0.34 + 0.25);
		MinecraftForge.EVENT_BUS.post(event);
		return event.getOffset();
	}

	@Override
	public void checkRide(LivingEntity target) {
		if (target instanceof DogGolemEntity || target instanceof AbstractHorse
				|| target instanceof MetalGolemEntity metal
				&& metal.hasGolemSaddle()) {
			startRiding(target);
		}
	}

	@Override
	public boolean canSweep() {
		return getMainHandItem().canPerformAction(ToolActions.SWORD_SWEEP);
	}

	// shields

	@Nullable
	public InteractionHand shieldSlot() {
		return getItemBySlot(EquipmentSlot.MAINHAND).canPerformAction(ToolActions.SHIELD_BLOCK) ? InteractionHand.MAIN_HAND :
				getItemBySlot(EquipmentSlot.OFFHAND).canPerformAction(ToolActions.SHIELD_BLOCK) ? InteractionHand.OFF_HAND :
				null;
	}

	protected void hurtCurrentlyUsedShield(float damage) {
		InteractionHand hand = shieldSlot();
		if (hand == null) return;
		ItemStack stack = getItemInHand(hand);
		int i = damage < 3f ? 0 : 1 + Mth.floor(damage);
		GolemDamageShieldEvent event = new GolemDamageShieldEvent(this, stack, hand, damage, i);
		MinecraftForge.EVENT_BUS.post(event);
		i = event.getCost();
		if (i > 0) {
			stack.hurtAndBreak(i, this, (self) -> self.broadcastBreakEvent(hand));
		}
		if (stack.isEmpty()) {
			this.setItemInHand(hand, ItemStack.EMPTY);
			this.playSound(SoundEvents.SHIELD_BREAK, 0.8F, 0.8F + level().random.nextFloat() * 0.4F);
		} else {
			this.playSound(SoundEvents.SHIELD_BLOCK, 0.8F, 0.8F + level().random.nextFloat() * 0.4F);
		}
	}

	protected void blockUsingShield(LivingEntity source) {
		super.blockUsingShield(source);
		InteractionHand hand = shieldSlot();
		if (hand == null) return;
		ItemStack stack = getItemInHand(hand);
		boolean canDisable = source.canDisableShield() || source.getMainHandItem().canDisableShield(stack, this, source);
		int cd = 100;
		if (MGConfig.COMMON.bossBreakShield.get() && source.getType().is(MGTagGen.SHIELD_BREAKER)) {
			canDisable = true;
			cd *= 2;
		}
		GolemDisableShieldEvent event = new GolemDisableShieldEvent(this, stack, hand, source, canDisable);
		MinecraftForge.EVENT_BUS.post(event);
		if (event.shouldDisable()) {
			this.shieldCooldown = cd;
			this.level().broadcastEntityEvent(this, EntityEvent.SHIELD_DISABLED);
		}
	}

	@Override
	public void handleEntityEvent(byte event) {
		if (event == EntityEvent.SHIELD_DISABLED) {
			shieldCooldown = 100;
		}
		super.handleEntityEvent(event);
	}

	@Override
	public void tick() {
		super.tick();
		shieldCooldown = Mth.clamp(shieldCooldown - 1, 0, 100);
	}

	private boolean useMaidSounds() {
		return !getSoundPackId().isEmpty() || !getMaidModelId().isEmpty();
	}

	private SoundManager getSoundManager() {
		if (ModList.get().isLoaded(TouhouLittleMaid.MOD_ID)) {
			if (useMaidSounds()) {
				return MaidSoundManager.INS;
			}
		}
		var playerSkin = getPlayerSkin();
		if (playerSkin.contains(":")) {
			if (ResourceLocation.isValidResourceLocation(playerSkin)) {
				var id = new ResourceLocation(playerSkin);
				if (ForgeRegistries.ENTITY_TYPES.containsKey(id)) {
					var type = ForgeRegistries.ENTITY_TYPES.getValue(id);
					var mob = MobSoundManager.MAP.get(type);
					if (mob != null) {
						return mob;
					}
				}
			}
		}
		return SoundManager.INS;
	}

	@Nullable
	@Override
	protected SoundEvent getAmbientSound() {
		return getSoundManager().getAmbientSound();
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
	protected float getSoundVolume() {
		return getSoundManager().getSoundVolume() * super.getSoundVolume();
	}

	@Override
	public float getVoicePitch() {
		return getSoundManager().getVoicePitch() * super.getVoicePitch();
	}

	@Override
	public SoundEvent getSummonSound() {
		return getSoundManager().getSummonSound();
	}

	@Override
	public void playSound(SoundEvent soundEvent, float volume, float pitch) {
		if (getSoundManager().playSound(this, soundEvent, volume, pitch)) return;
		super.playSound(soundEvent, volume, pitch);
	}

	@Override
	public int getPreviewScale() {
		return 24;
	}

	public GolemBeamSource.HeadMount getHeadMount() {
		return HeadMount.HUMANOID;
	}

}
