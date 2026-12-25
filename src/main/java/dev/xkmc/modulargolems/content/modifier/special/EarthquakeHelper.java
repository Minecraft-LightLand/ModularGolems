package dev.xkmc.modulargolems.content.modifier.special;

import dev.xkmc.l2serial.util.Wrappers;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.goals.GolemMeleeGoal;
import dev.xkmc.modulargolems.content.entity.mode.GolemModes;
import dev.xkmc.modulargolems.util.SkillSound;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import dev.xkmc.modulargolems.content.entity.common.GolemFlags;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ForgeMod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class EarthquakeHelper {

	public static final byte FLAG = 83;

	/**
	 * Whether the golem is currently airborne from a jump attack, used to gate other skills.
	 */
	public static boolean isLeaping(AbstractGolemEntity<?, ?> golem) {
		return !golem.onGround();
	}

	/**
	 * 技能互斥锁，存放在 {@link GolemMeleeGoal} 上，
	 * 这里只做转发，保留旧调用点不变。
	 */
	public static boolean isBusy(AbstractGolemEntity<?, ?> golem) {
		return golem.meleeGoal != null && golem.meleeGoal.isBusy();
	}

	public static void setBusy(AbstractGolemEntity<?, ?> golem, boolean on) {
		if (golem.meleeGoal != null) golem.meleeGoal.setBusy(on);
	}

	/** 离地技能期间保留的伤害比例，共享常量，保证 tooltip 与实际减伤不会各说各话。 */
	public static final float LEAP_DAMAGE_MULT = 0.2F;

	/** tooltip 里显示的离地减伤，如 {@code 80%}。 */
	public static MutableComponent leapReduction() {
		return Component.literal(Math.round((1 - LEAP_DAMAGE_MULT) * 100) + "%")
				.withStyle(ChatFormatting.AQUA);
	}

	/** 跳跃技能共用的彩蛋，避免每个技能各写一遍。 */
	public static void playQuakeEasterEgg(AbstractGolemEntity<?, ?> golem) {
		SkillSound.playQuakeEasterEgg(golem, 1.0F, 1.0F);
	}

	/**
	 * 把落点投影到脚下第一个可站立方块的顶面，找不到实心面时返回 {@code null}。
	 * <p>
	 * 落地类技能的**特效与结算中心都必须用它**，不能用 {@code entity.getY()}：客户端位置是插值的，
	 * 落地那一帧往往还在半空；直接取实体 Y 会把碎屑/环画在「撞到目标的高度」，
	 * 而 {@code blockPosition().below()} 这时还是空气，方块碎屑干脆看不见。
	 * <p>
	 * 不要用 {@code getHeight(MOTION_BLOCKING_NO_LEAVES)} 替代：它在室内/屋檐下取到的是最高方块顶
	 * （屋顶），会把特效推到头顶去。
	 */
	@Nullable
	public static Vec3 findFloor(Level level, Vec3 pos, int maxDrop) {
		double x = pos.x, z = pos.z;
		double minY = pos.y - maxDrop;
		BlockPos block = BlockPos.containing(x, pos.y + 0.5, z);
		double dy = 0.0;
		do {
			BlockPos below = block.below();
			if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
				if (!level.isEmptyBlock(block)) {
					VoxelShape shape = level.getBlockState(block).getCollisionShape(level, block);
					if (!shape.isEmpty()) dy = shape.max(Direction.Axis.Y);
				}
				return new Vec3(x, block.getY() + dy, z);
			}
			block = block.below();
		} while (block.getY() >= minY);
		return null;
	}

	public static void makeParticles(LivingEntity le, float vec, float math) {
		if (le.level().isClientSide) {
			// 落地类特效锚到地面：客户端实体位置是插值的，落地帧可能还在半空，
			// 直接用 getY() 会把整片碎屑画在空中，且脚下那格还是空气（碎屑直接不可见）
			Vec3 ground = findFloor(le.level(), le.position(), 8);
			double baseY = ground == null ? le.getY() : ground.y;
			BlockState below = le.level().getBlockState(BlockPos.containing(le.getX(), baseY - 0.5, le.getZ()));
			for (int i1 = 0; i1 < 80 + le.getRandom().nextInt(12); ++i1) {
				double DeltaMovementX = le.getRandom().nextGaussian() * 0.07;
				double DeltaMovementY = le.getRandom().nextGaussian() * 0.07;
				double DeltaMovementZ = le.getRandom().nextGaussian() * 0.07;
				float f = Mth.cos(le.yBodyRot * 0.017453292F);
				float f1 = Mth.sin(le.yBodyRot * 0.017453292F);
				float angle = 0.017453292F * le.yBodyRot + i1;
				double extraX = 2.0F * Mth.sin((float) (Math.PI + angle));
				double extraY = 0.30000001192092896;
				double extraZ = 2.0F * Mth.cos(angle);
				double theta = le.yBodyRot * 0.017453292519943295;
				++theta;
				double vecX = Math.cos(theta);
				double vecZ = Math.sin(theta);
				le.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, below), le.getX() + (double) vec * vecX + extraX + (double) (f * math), baseY + extraY, le.getZ() + (double) vec * vecZ + extraZ + (double) (f1 * math), DeltaMovementX, DeltaMovementY, DeltaMovementZ);
			}
		}

	}

	public static void launch(LivingEntity le, Entity e, float f) {
		double d0 = e.getX() - le.getX();
		double d1 = e.getZ() - le.getZ();
		double d2 = Math.max(d0 * d0 + d1 * d1, 0.001);
		e.push(d0 / d2 * f, 0.375 * f, d1 / d2 * f);
	}


	@Nullable
	public static Instance findMountInstance(AbstractGolemEntity<?, ?> golem) {
		if (golem.hasFlag(GolemFlags.PASSIVE)) return null;
		List<Instance> list = new ArrayList<>();
		long time = golem.level().getGameTime();
		for (var e : golem.getModifiersExtended().entrySet()) {
			if (e.getKey() instanceof Modifier m) {
				long last = golem.getPersistentData().getLong(e.getKey().getID() + ":timestamp");
				if ((last + m.getCoolDown(golem, e.getValue()) < time || last > time) && m.canUse(golem)) {
					list.add(new Instance(golem, m, e.getValue()));
				}
			}
		}
		if (!list.isEmpty()) {
			return list.get(golem.getRandom().nextInt(list.size()));
		}
		return null;
	}

	/**
	 * 是否存在可用的跳跃技能（只判断存在性，不挑是哪一个）。
	 * <p>
	 * 给「客户端要不要走技能路径」用：{@code getPersistentData()} 的冷却时间戳不会同步到客户端，
	 * 客户端自己判定会永远认为可用，于是本地起跳、服务端却因真实冷却拒绝结算 ——
	 * 表现为「跳得很高但落地没有技能效果」。
	 */
	public static boolean hasAvailableJump(AbstractGolemEntity<?, ?> golem) {
		if (hasAvailableJumpOwn(golem)) return true;
		// 必须递归：大型傀儡可以驮大型傀儡，人形又坐在上面。
		// 只遍历一层的话，「乘客的乘客」的大跳永远判定为不可用 ——
		// 客户端不起跳、服务端也不结算，表现为玩家根本放不出这个技能。
		for (var e : golem.getIndirectPassengers()) {
			if (e instanceof AbstractGolemEntity<?, ?> p && hasAvailableJumpOwn(p)) return true;
		}
		return false;
	}

	/**
	 * 现在能不能立刻对目标放一次大跳（有 EARTH_QUAKE 技能、冷却好、目标在跳跃射程内）。
	 * <p>
	 * {@code GolemJumpAttackGoal#canUse} 用本判据：条件与 {@code JumpAttackHelper#tryJumpAttack}
	 * 的起跳分支一致，只是把「射程」按 melee 命中距离（{@code getAttackReachSqr}）折算。
	 */
	public static boolean canJumpNow(AbstractGolemEntity<?, ?> golem, LivingEntity target) {
		AbstractGolemEntity<?, ?> mover = golem.getVehicle() instanceof AbstractGolemEntity<?, ?> dog ? dog : golem;
		if (!golem.hasFlag(GolemFlags.EARTH_QUAKE) && !mover.hasFlag(GolemFlags.EARTH_QUAKE)) return false;
		// 纯远程模式（或手持纯远程武器）不放大跳：和冲锋共用同一条闸门（上一次修复 shouldAvoidMelee 时漏了这里）。
		if (golem.shouldAvoidMelee()) return false;
		if (mover.isInFluidType() || !mover.onGround()) return false;
		if (golem.hasPlayerPassenger()) return false;
		if (golem.getVehicle() instanceof AbstractGolemEntity<?, ?> mv && mv.hasPlayerPassenger()) return false;
		double reach = golem.getAttributeValue(ForgeMod.ENTITY_REACH.get());
		double reachSqr = reach * reach + target.getBbWidth();
		double distSqr = golem.getPerceivedTargetDistanceSquareForMeleeAttack(target);
		return findInstance(golem, target, distSqr - reachSqr) != null;
	}

	private static boolean hasAvailableJumpOwn(AbstractGolemEntity<?, ?> golem) {
		if (golem.hasFlag(GolemFlags.PASSIVE)) return false;
		long time = golem.level().getGameTime();
		for (var e : golem.getModifiersExtended().entrySet()) {
			if (e.getKey() instanceof Modifier m) {
				long last = golem.getPersistentData().getLong(e.getKey().getID() + ":timestamp");
				if ((last + m.getCoolDown(golem, e.getValue()) < time || last > time) && m.canUse(golem)) {
					return true;
				}
			}
		}
		return false;
	}

	@Nullable
	public static Instance findInstance(AbstractGolemEntity<?, ?> golem, LivingEntity target, double distSqr) {
		if (golem.getVehicle() != null && !(golem.getVehicle() instanceof AbstractGolemEntity<?, ?> dog
				&& dog.getPassengers().contains(golem)))
			return null;
		if (!golem.getPassengers().isEmpty()) return null;
		if (golem.getMode() == GolemModes.STAND) return null;
		// 空中已有冲锋或跳跃时傀儡归它所有，此时再选跳跃会叠加
		if (isBusy(golem) || golem.getVehicle() instanceof AbstractGolemEntity<?, ?> dog && isBusy(dog)) return null;
		List<Instance> list = new ArrayList<>();
		long time = golem.level().getGameTime();
		for (var e : golem.getModifiersExtended().entrySet()) {
			if (e.getKey() instanceof Modifier m) {
				long last = golem.getPersistentData().getLong(e.getKey().getID() + ":timestamp");
				if ((last + m.getCoolDown(golem, e.getValue()) < time || last > time) && m.canUse(golem)) {
					if (m.getEarthquakeRangeSqr(golem, target, e.getValue()) > distSqr) {
						list.add(new Instance(golem, m, e.getValue()));
					}
				}
			}
		}
		if (golem.getVehicle() instanceof AbstractGolemEntity<?, ?> dog && !dog.hasFlag(GolemFlags.PASSIVE)) {
			for (var e : dog.getModifiersExtended().entrySet()) {
				if (e.getKey() instanceof Modifier m) {
					long last = dog.getPersistentData().getLong(e.getKey().getID() + ":timestamp");
					if ((last + m.getCoolDown(dog, e.getValue()) < time || last > time) && m.canUse(dog)) {
						if (m.getEarthquakeRangeSqr(dog, target, e.getValue()) > distSqr) {
							list.add(new Instance(dog, m, e.getValue()));
						}
					}
				}
			}
		}
		if (!list.isEmpty()) {
			return list.get(golem.getRandom().nextInt(list.size()));
		}
		return null;
	}

	/**
	 * @param owner 技能的<b>拥有者</b>：冷却、护甲加成、攻击力都取自它。
	 * @param mover 实际执行这次跳跃的实体；{@code null} 表示就是 {@code owner} 自己。
	 *              <p>
	 *              玩家骑着没有该技能的坐骑、由背上的乘客释放时，两者不同：
	 *              拥有者是乘客，但真正跳起来的是坐骑。伤害范围必须以坐骑的落点为
	 *              中心（{@link #anchor()}），否则整圈震地会画在乘客身上。
	 */
	public record Instance(AbstractGolemEntity<?, ?> owner, Modifier modifier, int lv,
					   @Nullable AbstractGolemEntity<?, ?> mover) {

		public Instance(AbstractGolemEntity<?, ?> owner, Modifier modifier, int lv) {
			this(owner, modifier, lv, null);
		}

		/** 位置锚点：结算震地时取坐标用的实体。 */
		public AbstractGolemEntity<?, ?> anchor() {
			return mover != null ? mover : owner;
		}

		/** 带上「实际执行跳跃的实体」，用于让落点跟着它走。 */
		public Instance withMover(AbstractGolemEntity<?, ?> mover) {
			return new Instance(owner, modifier, lv, mover);
		}

		public void performJump(AbstractGolemEntity<?, ?> mover) {
			modifier().performJump(mover, lv());
		}

		public void addCD() {
			owner().getPersistentData().putLong(modifier().self().getID() + ":timestamp", owner().level().getGameTime());
		}

		public boolean isValid() {
			var time = owner().level().getGameTime();
			long last = owner().getPersistentData().getLong(modifier().self().getID() + ":timestamp");
			return last + modifier().getCoolDown(owner(), lv()) < time || last > time;
		}

	}

	/**
	 * 大多数大跳技能的默认起跳：玩家骑乘或无目标时垂直起跳，否则朝目标斜跳。
	 * 覆写的技能也应优先复用本方法，保证与其它大跳/灾变联动犬形跳跃行为一致。
	 */
	public static void performDefaultJump(AbstractGolemEntity<?, ?> golem) {
		var target = golem.getTarget();
		if (target == null || golem.getControllingPassenger() instanceof Player)
			golem.addDeltaMovement(new Vec3(0, 1.3, 0));
		else golem.setDeltaMovement(
				(target.getX() - golem.getX()) * 0.15,
				1.3,
				(target.getZ() - golem.getZ()) * 0.15
		);
	}

	public interface Modifier {

		/**
		 * 结算震地时该用哪个实体取坐标。
		 * <p>
		 * 玩家骑着没有该技能的坐骑、由背上的乘客释放时，「拥有者」是乘客、「执行者」是坐骑。
		 * 伤害范围/粒子/落点必须跟着<b>执行者</b>走，否则整圈震地会画在乘客身上。
		 * 属性（攻击力、护甲加成）仍用传入的 {@code golem}。
		 * <p>
		 * 实现里所有「取坐标」的地方都用它的返回值，取属性继续用 {@code golem}。
		 */
		static AbstractGolemEntity<?, ?> anchorOf(AbstractGolemEntity<?, ?> golem) {
			// 乘客释放技能时，实际落点在它骑着的坐骑上：沿 getVehicle 一路找到最底层。
			AbstractGolemEntity<?, ?> ans = golem;
			while (ans.getVehicle() instanceof AbstractGolemEntity<?, ?> up) ans = up;
			return ans;
		}

		void performEarthQuake(AbstractGolemEntity<?, ?> golem, int level);

		default double getEarthquakeRangeSqr(AbstractGolemEntity<?, ?> golem, LivingEntity target, int lv) {
			return 25;
		}

		/**
		 * 技能当前是否允许使用。默认始终允许；需要形态/血量门槛的技能覆写它。
		 */
		default boolean canUse(AbstractGolemEntity<?, ?> golem) {
			return true;
		}

		/** 技能落地时调用，让共用彩蛋每次只播一次。技能只在非标准落点覆写。 */
		default void onEarthQuakeLanded(AbstractGolemEntity<?, ?> golem, int level) {
			playQuakeEasterEgg(golem);
		}

		/** 玩家骑乘时垂直起跳；AI 骑乘则朝目标斜跳，避免落空后还需重选目标。 */
		default void performJump(AbstractGolemEntity<?, ?> golem, int lv) {
			performDefaultJump(golem);
		}

		/** 技能自行处理起跳（服务端执行），默认由客户端本地预测负责。 */
		default boolean useServerJump() {
			return false;
		}

		default int getCoolDown(AbstractGolemEntity<?, ?> golem, int lv) {
			return 100;
		}

		/**
		 * 大跳落地之后的余波段（落地那一击之后还在结算的二段伤害等）是否仍算「正在施放」。
		 * <p>
		 * 落地时 {@code GolemJumpAttackGoal} 已结束（{@code ins == null}），HUD 会直接显示冷却。
		 * 需要「二段伤害放完才算完」的技能覆写本方法，那段时间 HUD 继续显示「施放中」。
		 * 默认 false。
		 */
		default boolean isCasting(AbstractGolemEntity<?, ?> golem) {
			return false;
		}

		default GolemModifier self() {
			return Wrappers.cast(this);
		}

	}

}