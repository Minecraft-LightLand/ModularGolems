package dev.xkmc.modulargolems.content.entity.goals;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;

/**
 * 傀儡的地面移动控制。
 * <p>
 * 原版 {@link MoveControl#strafe} 会用 {@code isWalkable} 检查当前脚部那一格的寻路类型，
 * 遇到 1 格高的台阶（当前层是实心方块）就直接把方向改成正前方；拉扯时想往后退上台阶时，
 * 表现就是突然往目标方向冲。这里给拉扯提供一个跳过该检查的入口：方向本身已经由
 * {@code GolemKitingImpl} 用 {@code canStandAt} 检查过落点，移动交给实体自身的 step 逻辑上台阶。
 */
public class GolemMoveControl extends MoveControl {

	private boolean ignoreWalkable;

	public GolemMoveControl(Mob mob) {
		super(mob);
	}

	/** 与 {@link #strafe} 相同，但不因脚部那一格不是 WALKABLE 而改成正前方。 */
	public void strafeAllowStep(float forward, float right) {
		this.ignoreWalkable = true;
		this.strafe(forward, right);
	}

	@Override
	public void tick() {
		if (this.operation == Operation.STRAFE && this.ignoreWalkable) {
			this.ignoreWalkable = false;
			float speed = (float) this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED);
			float f = (float) this.speedModifier * speed;
			this.mob.setSpeed(f);
			this.mob.setZza(this.strafeForwards);
			this.mob.setXxa(this.strafeRight);
			this.operation = Operation.WAIT;
			return;
		}
		this.ignoreWalkable = false;
		super.tick();
	}

}
