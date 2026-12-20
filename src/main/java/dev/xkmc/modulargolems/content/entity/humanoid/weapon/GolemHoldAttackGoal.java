package dev.xkmc.modulargolems.content.entity.humanoid.weapon;

import dev.xkmc.mob_weapon_api.api.goals.IMeleeGoal;
import dev.xkmc.mob_weapon_api.example.goal.SmartHoldRangedAttackGoal;
import dev.xkmc.mob_weapon_api.registry.WeaponStatus;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeMod;

/**
 * 「近战型 HOLD 武器」（灾变绞肉锯、歼灭刃锯等持续近战武器）的通用 Goal。
 * <p>
 * 父类（{@code SmartHoldRangedAttackGoal}）用 {@code distanceTo(target) < range} 判断是否进入「使用中」，
 * 且对近战 HOLD 强制 {@code keepDistance=false}（一直 moveTo 贴身）。这会带来两个问题：
 * <ol>
 *   <li>用<b>中心距</b>比，体积极大的目标永远进不了「使用中」→ 锯刃不转、只能 melee 拉扯/挥击；</li>
 *   <li>近战 HOLD 不保持距离 → 一进入使用就贴死目标，没有「拉扯」。</li>
 * </ol>
 * 这里对近战 HOLD：射程改用<b>melee 实际命中距离</b>（√(ENTITY_REACH² + 目标宽度)），并让它<b>保持距离</b>
 * （{@code strafing()} 太近后退、太远接近、中间停住），于是会「拉扯着切割」而不是贴脸。
 * 另外 {@code canUse()} 在滞空 / 技能互斥锁未释放时不启动，避免打断大跳、冲锋的落地结算。
 * 远程 HOLD（声波炮）不受影响，仍是中心距、保持距离。
 */
public class GolemHoldAttackGoal<E extends Mob> extends SmartHoldRangedAttackGoal<E> {

	private int meleeAttackTime = -1;
	/** 自己数「已蓄力多少 tick」。不依赖 {@code getTicksUsingItem()}：傀儡的 useItem 状态是自定义同步的，
	 *  vanilla 的计数在服务端并不可靠，会导致「一直蓄力却永远到不了 holdTime」。 */
	private int usingTicks;
	/**
	 * 蓄力被打断后保留的进度（tick）。
	 * <p>
	 * HOLD 武器（炎葬 60 tick、魂裂 20~60 tick）蓄力期间会被冲锋 / 大跳 / 反击这类技能抢占：
	 * 那些技能 {@code setBusy(true)} 或直接停掉本 Goal，{@code stop()} 一清 {@code usingTicks}，
	 * 之前蓄的时长就白费了，表现为「永远蓄不满」。
	 * <p>
	 * 这里把打断时的进度记下来，{@link #HOLD_RESUME_WINDOW} 内重新起手直接接着蓄；
	 * 超过窗口（或目标换了）才作废，避免隔了很久回来仍能续上半截蓄力。
	 */
	private int savedTicks;
	/** 记录 {@link #savedTicks} 对应的目标，换目标时作废。 */
	private LivingEntity savedTarget;
	/** 记录 {@link #savedTicks} 对应的武器，换武器时作废。 */
	private ItemStack savedStack = ItemStack.EMPTY;
	/** 保留窗口（5 秒 = 100 tick）：打断后多少 tick 内重新起手可以续上进度。 */
	private static final int HOLD_RESUME_WINDOW = 100;
	/** 上次被打断时的游戏时间，用于判定是否还在保留窗口内。 */
	private long savedTime = Long.MIN_VALUE;

	public GolemHoldAttackGoal(E mob, IMeleeGoal melee, double speed) {
		super(mob, melee, speed);
	}

	/**
	 * 是否为「纯近战型」HOLD 武器（{@code MELEE}，且<b>不是</b> {@code OFFENSIVE}）。
	 * <p>
	 * 只有这类武器（绞肉锯）才该用 melee 命中距离当射程、贴身拉扯、且必须近身才启动。
	 * {@code OFFENSIVE}（神怒长槊 / 霆浪锚戟 / 漩涡护手 / 壁垒护手 / 断魂战戟）本身带远程形态，
	 * 若也按近战处理，会出现「射程被压到 melee 距离 → 远距离 hold goal 不启动 → 近战 goal 因
	 * hasRangeAttack 一直后退 → 永远够不着也永远不放大招」的死循环。
	 */
	private boolean isMeleeOnly(ItemStack stack) {
		return getWeaponStatus(stack).map(s -> s.isMelee() && !s.isRanged()).orElse(false);
	}

	/** 近战 HOLD 的射程 = melee 实际命中距离（ENTITY_REACH² + 目标宽度）外加缓冲。
	 *  这样只要 melee 够得着，hold 也判为在射程内，消除「最边缘只挥击不开转」的夹层。 */
	@Override
	public double range(ItemStack stack) {
		double base = super.range(stack);
		if (isMeleeOnly(stack)) {
			LivingEntity target = mob.getTarget();
			if (target != null) {
				double reach = mob.getAttributeValue(ForgeMod.ENTITY_REACH.get());
				return Math.sqrt(reach * reach + target.getBbWidth()) + 0.5;
			}
		}
		return base;
	}

	/**
	 * 目标是否落在「HOLD 该开转」的范围内。
	 * <p>
	 * <b>必须与 melee 的让位判定（{@code melee.canReachTarget}）重叠</b>：
	 * {@code GolemMeleeGoal.shouldYieldToHold} 在 melee 够得着时会让位（自己不跑），
	 * 如果这时 hold goal 也判「不在范围内」而不启动，两边就都不跑 —— 傀儡站着不动、
	 * 技能却照放（技能 Goal 不依赖这两个）。之前 {@code range+0.5}（中心距）与让位阈值
	 * （包围盒距换算成中心距后）恰好重合，边界上必然掉进这个缝里；对体积更大的目标，
	 * 让位阈值还会超过 {@code range+0.5}，缝更宽。
	 * <p>
	 * 所以先按 {@code canReachTarget} 放行（与让位同尺），再用中心距兜住拉扯距离。
	 */
	private boolean inHoldRange(ItemStack stack, LivingEntity target) {
		if (melee.canReachTarget(target)) return true;
		double r = range(stack) + 0.5;
		return mob.distanceToSqr(target) < r * r;
	}

	/** 近战 HOLD 也保持距离（range() 已是边缘距，能保证 withInRange），否则会贴脸而不是拉扯。 */
	@Override
	protected boolean keepDistance(ItemStack stack) {
		if (isMeleeOnly(stack)) return true;
		return super.keepDistance(stack);
	}

	@Override
	public boolean canUse() {
		if (!super.canUse()) return false;
		// 大跳 / 冲锋 / 后撤进行中（技能占用锁）绝不能启动 hold goal，
		// 否则会在半空抢占 melee goal，导致 tryJumpAttack 的落地结算永远跑不到（大跳卡死）。
		// <p>
		// 判据用技能占用锁 {@code isBusy()}，<b>不要</b>用 {@code !onGround()}：后者会把
		// 「被坐骑驮着 / 被击飞 / 走空 / 游泳」这些真滞空也挡掉 —— 骑乘时乘客 onGround 恒为 false，
		// 会让傀儡骑上去就永久哑火（表现为「骑上去就只能用弓」）。
		if (mob instanceof AbstractGolemEntity<?, ?> g && EarthquakeHelper.isBusy(g)) return false;
		ItemStack stack = mob.getItemInHand(holder.getWeaponHand());
		if (isMeleeOnly(stack)) {
			LivingEntity target = mob.getTarget();
			if (target == null) return false;
			return inHoldRange(stack, target);
		}
		// 贴身就该出手的武器（守卫者护手）：进了近战射程就<b>不要启动</b>。
		// 只在 canContinueToUse 里拦会变成「启动→立刻停→再启动」的高频抖动，
		// 且抖动期间 melee goal 一直被同优先级的 hold goal 挤掉，表现为「贴身也不攻击」。
		var weapon = get(stack);
		LivingEntity target = mob.getTarget();
		if (weapon.isPresent() && weapon.get().preferMeleeWhenClose() && target != null
				&& melee.canReachTarget(target)) return false;
		return true;
	}

	/**
	 * 贴身就该出手的武器（守卫者护手）：进入近战射程后<b>整个 goal 退出</b>。
	 * 只调 {@code stopUsingItem()} 不够 —— hold goal 与 melee goal 同占 MOVE+LOOK，
	 * hold goal 只要还活着，melee goal 就不会 tick，表现为「贴脸了也不攻击」。
	 */
	@Override
	public boolean canContinueToUse() {
		ItemStack stack = mob.getItemInHand(holder.getWeaponHand());
		var weapon = get(stack);
		LivingEntity target = mob.getTarget();
		if (weapon.isPresent() && weapon.get().preferMeleeWhenClose() && target != null && target.isAlive()
				&& melee.canReachTarget(target)) {
			return false;
		}
		return super.canContinueToUse();
	}

	@Override
	public void stop() {
		meleeAttackTime = -1;
		// 蓄力被打断时保留进度：冲锋 / 大跳 / 反击等技能会抢占本 Goal（或 setBusy 让其 canContinueToUse 失败），
		// 直接清零会让 60 tick 的蓄力永远蓄不满。这里先存起来，下次起手在保留窗口内就接着蓄。
		if (usingTicks > 0) {
			savedTicks = usingTicks;
			savedTarget = mob.getTarget();
			savedStack = mob.getItemInHand(holder.getWeaponHand());
			savedTime = mob.level().getGameTime();
		}
		usingTicks = 0;
		super.stop();
	}

	/** 近战 HOLD 的「拉扯」与普通武器完全一致（见 GolemMeleeGoal.tickMove）：
	 *  进入近战距离后 moveControl.strafe(-0.5F / -1F, 0) 向后拉，离远则导航靠近。 */
	@Override
	protected void strafing() {
		ItemStack stack = mob.getItemInHand(holder.getWeaponHand());
		if (!isMeleeOnly(stack)) {
			super.strafing();
			return;
		}
		LivingEntity target = mob.getTarget();
		if (target == null) return;
		boolean sight = mob.getSensing().hasLineOfSight(target);
		if (sight != seeTime > 0) seeTime = 0;
		if (sight) ++seeTime; else --seeTime;
		double dist = Math.sqrt(mob.distanceToSqr(target));
		double end = range(stack) - 0.5;   // melee 实际命中距离
		double far = end - 0.5;
		boolean hasRange = mob instanceof AbstractGolemEntity<?, ?> ag && ag.shouldAvoidMelee();
		// 只有「已经进入拉扯距离」才后退。原条件是 `dist < far && end > 2.4 || hasRange`，
		// 只要 hasRangeAttack 为真（傀儡带远程能力时常驻为真）就无条件后退 —— 距离再远也后退，
		// 表现为手持近战 HOLD 武器（绞肉锯 / 歼灭战锤 / 守卫者护手等）的傀儡无限后撤、永远不贴脸。
		// end 约等于攻击触及距离；仅在 > 1 格时后撤拉扯（原阈值 2.4，会让短射程武器永不拉扯）。
		if (dist < far && end > 1.0) {
			if (!mob.getNavigation().isDone()) mob.getNavigation().stop();
			float fw = hasRange || dist < far - 1 ? -1F : -0.5F;
			mob.getMoveControl().strafe(fw, 0);
		} else if (dist > far) {
			mob.getNavigation().moveTo(target, speedModifier);
		} else {
			// 兜底：既不后退也不靠近的夹层（dist 落在 far 附近、或 moveTo 因目标贴边而失败）会让傀儡
			// 原地站着不动 —— 表现为「拿着 HOLD 武器不攻击、推一下就好」。这里强制靠近，
			// 保证每个 tick 至少有一种移动意图。
			mob.getNavigation().moveTo(target, speedModifier);
		}
		mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
	}

	/**
	 * 与 {@code SmartHoldRangedAttackGoal#tick()} 一致，唯一差别是 {@code withInRange} 用 {@link #range(ItemStack)}（近战为边缘距）。
	 */
	@Override
	public void tick() {
		ItemStack stack = mob.getItemInHand(holder.getWeaponHand());
		var weapon = get(stack);
		if (weapon.isEmpty()) return;
		if (weapon.get().canMelee()) doMelee();
		strafing();
		// 近战型 HOLD 武器「只要够得着就只想挥砍」才是 bug：doMelee() 每次命中都会把 meleeTime 拉满，
		// 下面的 meleeFinished() 分支永远进不去 → 技能永远不触发（断魂战戟 / 漩涡护手 / 神怒长槊等）。
		// 因此行为层统一 canMelee()=false（见 mob_weapon_api 的 cataclysm 行为），由 hold 分支负责出招。
		LivingEntity target = mob.getTarget();
		boolean invalidTarget = target == null || !target.isAlive();
		boolean withInRange = !invalidTarget && inHoldRange(stack, target);
		var user = holder.toUser();
		boolean preferMelee = weapon.get().preferMeleeWhenClose() && !invalidTarget && melee.canReachTarget(target);
		if (mob.isUsingItem()) {
			boolean infiniteUse = weapon.get().infiniteUse(mob, stack);
			if (preferMelee) {
				// 贴身了：交回近战 goal（守卫者护手：远距牵引、近身揍）
				mob.stopUsingItem();
			} else if (seeTime < -60 || infiniteUse && !withInRange) {
				mob.stopUsingItem();
			} else if (seeTime > 0 && !invalidTarget) {
				int i = ++usingTicks;
				if (!infiniteUse && i >= weapon.get().holdTime(mob, stack)) {
					meleeAttackTime = weapon.get().trigger(user, stack, target, i);
					// 蓄力已兑现：清掉计数，避免 stop() 把它当成「可续进度」保存下来
					// （否则下次起手直接是满进度，等于白送一次技能）
					usingTicks = 0;
					mob.stopUsingItem();
				} else {
					weapon.get().tickUsing(user, stack, i);
				}
			}
		} else if (!preferMelee && meleeFinished() && --meleeAttackTime <= 0 && seeTime >= -60 && withInRange) {
			// 续上被打断的蓄力：目标没换、还在保留窗口内、且没超过这把武器的蓄力总长
			usingTicks = takeResumeTicks(target, weapon.get().holdTime(mob, stack));
			mob.startUsingItem(holder.getWeaponHand());
			weapon.get().startHolding(user.user(), stack, holder.getWeaponHand());
		}
	}

	/**
	 * 取出可以续上的蓄力进度并清空保存值。
	 * <p>
	 * 只在「同一目标、仍在 {@link #HOLD_RESUME_WINDOW} 内、进度未达 {@code holdTime}」时续上，
	 * 否则从头开始（换目标 / 隔太久 / 已经够长了都不该白送进度）。
	 */
	private int takeResumeTicks(LivingEntity target, int holdTime) {
		if (savedTicks <= 0) return 0;
		long now = mob.level().getGameTime();
		boolean sameTarget = savedTarget == target;
		boolean sameWeapon = savedStack.getItem() == mob.getItemInHand(holder.getWeaponHand()).getItem();
		boolean inWindow = now - savedTime <= HOLD_RESUME_WINDOW;
		int ticks = sameTarget && sameWeapon && inWindow && savedTicks < holdTime ? savedTicks : 0;
		savedTicks = 0;
		savedTarget = null;
		savedStack = ItemStack.EMPTY;
		savedTime = Long.MIN_VALUE;
		return ticks;
	}

}
