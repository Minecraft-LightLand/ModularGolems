package dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers;

import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 雷龙吐息的闪电束。
 * <p>
 * 原版雷龙吐息不是粒子，而是由 {@code setHasLightningTarget} + {@code setLightningTargetVec}
 * 两个同步字段驱动，在 {@code RenderLightningDragon} 里用 {@code LightningRender} 画一条闪电。
 * 那两个字段属于龙实体，傀儡没有，所以这里自建一个「闪电束实体」承载同样的信息：
 * 起点、终点、剩余寿命。渲染见 {@code DragonLightningRenderer}。
 */
public class DragonLightningEntity extends Entity {

	private static final EntityDataAccessor<Float> DATA_X =
			SynchedEntityData.defineId(DragonLightningEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> DATA_Y =
			SynchedEntityData.defineId(DragonLightningEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> DATA_Z =
			SynchedEntityData.defineId(DragonLightningEntity.class, EntityDataSerializers.FLOAT);

	/** 闪电终点（世界坐标）。 */
	private Vec3 target = Vec3.ZERO;
	/** 剩余寿命（tick）。 */
	private int remainingLife = 10;
	/** 发射者体型，决定闪电粗细。 */
	private float scale = 1.0F;
	public DragonLightningEntity(EntityType<?> type, Level level) {
		super(type, level);
		this.noCulling = true;
	}

	public DragonLightningEntity(EntityType<?> type, Level level, Vec3 from, Vec3 target, int life, float scale) {
		this(type, level);
		this.scale = scale;
		this.setPos(from.x, from.y, from.z);
		this.target = target;
		this.setTargetVec(target);
		this.setRemainingLife(life);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_X, 0.0F);
		builder.define(DATA_Y, 0.0F);
		builder.define(DATA_Z, 0.0F);
	}

	public void setTargetVec(Vec3 v) {
		entityData.set(DATA_X, (float) v.x);
		entityData.set(DATA_Y, (float) v.y);
		entityData.set(DATA_Z, (float) v.z);
	}

	/** 闪电终点（世界坐标）。客户端读同步值。 */
	public Vec3 getTargetVec() {
		return new Vec3(entityData.get(DATA_X), entityData.get(DATA_Y), entityData.get(DATA_Z));
	}

	/** 剩余寿命存在 {@code tickCount} 的反向计数里，这里用实体 tick 数简单实现。 */
	public float getScale() {
		return scale;
	}

	public int getRemainingLife() {
		return remainingLife;
	}

	public void setRemainingLife(int life) {
		this.remainingLife = life;
	}


	@Override
	public void tick() {
		super.tick();
		if (--remainingLife <= 0) discard();
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.putDouble("Tx", target.x);
		tag.putDouble("Ty", target.y);
		tag.putDouble("Tz", target.z);
		tag.putInt("Life", remainingLife);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		target = new Vec3(tag.getDouble("Tx"), tag.getDouble("Ty"), tag.getDouble("Tz"));
		remainingLife = tag.getInt("Life");
		setTargetVec(target);
	}

}