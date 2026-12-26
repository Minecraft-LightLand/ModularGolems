package dev.xkmc.modulargolems.content.entity.common;

import dev.xkmc.l2core.init.reg.ench.EnchHelper;
import dev.xkmc.l2serial.serialization.marker.SerialClass;
import dev.xkmc.l2serial.serialization.marker.SerialField;
import dev.xkmc.mob_weapon_api.api.ai.ISmartUser;
import dev.xkmc.mob_weapon_api.api.ai.IWeaponHolder;
import dev.xkmc.mob_weapon_api.api.ai.ItemWrapper;
import dev.xkmc.modulargolems.content.core.IGolemPart;
import dev.xkmc.modulargolems.content.entity.humanoid.SlotWrapper;
import dev.xkmc.modulargolems.content.entity.humanoid.weapon.GolemUser;
import dev.xkmc.modulargolems.content.entity.humanoid.weapon.GolemWeaponManager;
import dev.xkmc.modulargolems.content.entity.humanoid.weapon.GolemWeaponRegistry;
import dev.xkmc.modulargolems.init.registrate.GolemTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import dev.xkmc.modulargolems.content.entity.impl.GolemInvManager.ExtraSlot;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

@SerialClass
public abstract class SweepGolemEntity<T extends SweepGolemEntity<T, P>, P extends IGolemPart<P>> extends AbstractGolemEntity<T, P>
		implements RangedAttackMob, IWeaponHolder, CrossbowAttackMob {

	private static final EntityDataAccessor<Boolean> IS_CHARGING_CROSSBOW = SynchedEntityData.defineId(SweepGolemEntity.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<ItemStack> BACKUP_SLOT = SynchedEntityData.defineId(SweepGolemEntity.class, EntityDataSerializers.ITEM_STACK);

	private final GolemWeaponManager<T> weaponManager;

	@SerialField
	private ItemStack backupHand = ItemStack.EMPTY;
	private final ExtraSlot backupSlotHandler = registerExtraSlot(BACKUP_SLOT, () -> backupHand, e -> backupHand = e);

	protected SweepGolemEntity(GolemWeaponRegistry<T> reg, EntityType<T> type, Level level) {
		super(type, level);
		weaponManager = new GolemWeaponManager<>(reg, getThis(), meleeGoal);
		if (!this.level().isClientSide) {
			weaponManager.reassessWeaponGoal();
		}
	}

	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(IS_CHARGING_CROSSBOW, false);
		builder.define(BACKUP_SLOT, ItemStack.EMPTY);
	}


	protected boolean performRangedDamage(Entity target, float damage, double kb) {
		boolean flag = performDamageTarget(target, damage, kb);
		double range = getAttributeValue(GolemTypes.GOLEM_SWEEP.holder());
		if (range > 0 && canSweep()) {
			var list = level().getEntities(target, getAttackBoundingBox(target, range),
					e -> e instanceof LivingEntity le && predicateTarget(le) && this.canAttack(le));
			for (Entity t : list) {
				flag |= performDamageTarget(t, damage, kb);
			}
		}
		return flag;
	}

	@Override
	public boolean canSweep() {
		return true;
	}

	protected AABB getAttackBoundingBox(Entity target, double range) {
		return target.getBoundingBox().inflate(range);
	}

	/**
	 * please be aware of lastHurtByPlayer
	 */
	protected abstract boolean performDamageTarget(Entity target, float damage, double kb);


	public void readAdditionalSaveData(CompoundTag pCompound) {
		super.readAdditionalSaveData(pCompound);
		weaponManager.reassessWeaponGoal();
	}

	public void setItemSlot(EquipmentSlot pSlot, ItemStack pStack) {
		super.setItemSlot(pSlot, pStack);
		if (!this.level().isClientSide) {
			doReassessGoal = true;
		}
	}

	@Override
	public InteractionHand getWeaponHand() {
		return InteractionHand.MAIN_HAND;
	}

	public boolean canFireProjectileWeapon(ProjectileWeaponItem pProjectileWeapon) {
		return true;
	}

	@Override
	public void performRangedAttack(LivingEntity pTarget, float dist) {
		weaponManager.performRangedAttack(pTarget, dist);
	}


	private boolean doReassessGoal = false;

	@Override
	public void aiStep() {
		if (doReassessGoal || tickCount % 100 == 0) {
			weaponManager.reassessWeaponGoal();
			doReassessGoal = false;
		}
		super.aiStep();
		attackStep();
	}

	public void triggerReassess() {
		doReassessGoal = true;
	}

	@Override
	public ISmartUser toUser() {
		return new GolemUser(this, getTarget());
	}


	public void attackStep() {
		if (level().isClientSide()) return;
		if (inventoryTick > 0) return;
		inventoryTick = 4;
		switchWeapon(
				getWrapperOfHand(EquipmentSlot.MAINHAND),
				getAltWeaponHand()
		);
	}

	private void switchWeapon(ItemWrapper mainhand, ItemWrapper offhand) {
		LivingEntity target = getTarget();
		ItemStack main = mainhand.getItem();
		ItemStack off = offhand.getItem();
		if (weaponManager.checkSwitch(target, mainhand, offhand)) {
			mainhand.setItem(off);
			offhand.setItem(main);
			doReassessGoal = true;
			inventoryTick = 10;
		}
	}

	@Override
	public boolean hasRangeAttack() {
		return weaponManager.isRangedModeAvailable(getMainHandItem()) ||
				weaponManager.isRangedModeAvailable(getAltWeaponHand().getItem());
	}
	/**
	 * 手里是否握着<b>纯远程</b>且当前可用的武器（射线枪、恐惧之弓、潮汐法杖…）。
	 * <p>
	 * 与 {@link #hasRangeAttack()} 的区别是排除 {@code OFFENSIVE} 武器：那些武器既能挥砍又能远程，
	 * 傀儡应当继续贴身与冲锋，不能因此把冲锋技能锁死。
	 * <p>
	 * 冲锋 / 后撤这类「必须贴身」的行为用本方法判断；{@link #hasRangeAttack()} 仍然只表示
	 * 「有远程能力」，供需要远程补刀的地方使用。
	 */
	public boolean hasPureRangedWeapon() {
		// 只看「持械手当前那把」，不看副手 / 备用槽。
		// 同时带近战 + 纯远程时，目标近身会被 {@code checkSwitch} 换成近战武器；若仍按
		// 「任意一只手（含备用槽）里有纯远程」判定，换完之后判定依然为真 —— 大跳 / 冲锋这些
		// 「纯远程状态下禁用」的技能就永远放不出来，表现为「切到近战武器后依然不放大跳和冲锋」。
		return weaponManager.isPureRangedModeAvailable(getItemInHand(getWeaponHand()));
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
	}

	public boolean isChargingCrossbow() {
		return this.entityData.get(IS_CHARGING_CROSSBOW);
	}

	public void setChargingCrossbow(boolean pIsCharging) {
		this.entityData.set(IS_CHARGING_CROSSBOW, pIsCharging);
	}

	@Override
	public void onCrossbowAttackPerformed() {
		noActionTime = 0;
	}

	public void performCrossbowAttack(LivingEntity pUser, float pVelocity) {
		InteractionHand interactionhand = ProjectileUtil.getWeaponHoldingHand(pUser, item -> item instanceof CrossbowItem);
		ItemStack itemstack = pUser.getItemInHand(interactionhand);
		if (itemstack.getItem() instanceof CrossbowItem cross) {
			cross.performShooting(pUser.level(), pUser, interactionhand, itemstack, pVelocity, 0, getTarget());
		}
		this.onCrossbowAttackPerformed();
	}

	protected ItemWrapper getAltWeaponHand() {
		return !backupHand.isEmpty() ? getBackupHand() : getWrapperOfHand(EquipmentSlot.OFFHAND);
	}

	public ItemWrapper getBackupHand() {
		return backupSlotHandler.wrapper();
	}


	@Override
	protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean player) {
		super.dropCustomDeathLoot(level, source, player);
	}

}
