package dev.xkmc.modulargolems.compat.materials.eeeab.realm;

import dev.xkmc.l2damagetracker.contents.attack.AttackCache;
import dev.xkmc.l2damagetracker.contents.attack.DamageModifier;
import dev.xkmc.modulargolems.compat.materials.eeeab.EEEABDispatch;
import dev.xkmc.modulargolems.compat.materials.eeeab.EEEABProxy;
import dev.xkmc.modulargolems.compat.materials.eeeab.EEEABProxyImpl;
import dev.xkmc.modulargolems.compat.materials.eeeab.realm.armor.RealmArmorHelper;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * 界域戍卫 - 后跳齐射导弹。
 * <p>
 * 对应 {@code EntityRealmWarden.spawnAnnihilatorMissiles}：先向后跳跃拉开距离，落地后向两侧各发射 4（二阶段 5）枚
 * {@code EntityAnnihilatorMissile}。弹体虽是 Annihilator 的，但这个招式属于界域戍卫，不是 Annihilator。
 */
public class AnnihilationMissileModifier extends GolemModifier {

	/** 冷却（tick）。 */
	public static final int COOLDOWN = 100;

	/** 施放距离下限（格）。 */
	public static final int MIN_RANGE = 0;

	/** 施放距离上限（格）。 */
	public static final int MAX_RANGE = 32;

	/** 齐射间隔（tick）。 */
	public static final int BURST_DELAY = 5;

	/**
	 * 单侧发射架的导弹数。
	 * <p>
	 * 常态 {@link EEEABProxyImpl#MISSILE_COUNT_BASE} 枚；
	 * 低于 50% 生命、或穿界域胸甲时 {@link EEEABProxyImpl#MISSILE_COUNT_UNLEASHED} 枚。
	 * 胸甲「无视生命值要求」，所以穿着时恒为解放状态。
	 */
	public static int sideCount(AbstractGolemEntity<?, ?> golem) {
		boolean unleashed = RealmArmorHelper.finalForm(golem);
		return unleashed ? EEEABProxyImpl.MISSILE_COUNT_UNLEASHED : EEEABProxyImpl.MISSILE_COUNT_BASE;
	}

	/**
	 * 本轮齐射的导弹总数 = 单侧数量 × 装了该技能的手臂数。
	 * <p>
	 * 两臂都装时等级为 2（{@code getModifiersExtended} 累加），导弹数是单臂的两倍。
	 */
	public static int missileCount(AbstractGolemEntity<?, ?> golem, int level) {
		return sideCount(golem) * Math.max(1, Math.min(level, 2));
	}

	/** 冷却固定，不随等级缩短 —— 单臂时导弹数会减半，减冷却会让它反而更强。 */
	public static int cooldownFor(int lv) {
		return COOLDOWN;
	}

	/**
	 * EEEAB {@code EntityOverloadExplode} 的伤害类型。感电效果到期时爆炸，
	 * 由于 {@code EntityOverloadExplode} 只给 caster 赋值而没有给 {@code EntityExplode.owner} 赋值，
	 * 爆炸不会排除任何实体，近身命中的施加者自己也会吃到伤害。界域傀儡免疫此伤害。
	 */
	private static final ResourceKey<DamageType> OVERLOAD_EXPLODE =
			ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(EEEABDispatch.MODID, "overload_explode"));

	public AnnihilationMissileModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterGoals(AbstractGolemEntity<?, ?> entity, int lv, BiConsumer<Integer, Goal> addGoal) {
		addGoal.accept(20, new AnnihilationMissileAttackGoal(entity, lv).withName(this.getDescriptionId()));
	}

	@Override
	public List<MutableComponent> getDetail(int v) {
		var aqua = ChatFormatting.AQUA;
		// 两臂都装时等级为 2，导弹数翻倍。
		int arms = Math.max(1, Math.min(v, 2));
		var base = Component.literal(String.valueOf(EEEABProxyImpl.MISSILE_COUNT_BASE * arms)).withStyle(aqua);
		var thr = Component.literal(Math.round(RealmArmorHelper.HALF_HEALTH * 100) + "%").withStyle(aqua);
		var unleashed = Component.literal(String.valueOf(EEEABProxyImpl.MISSILE_COUNT_UNLEASHED * arms)).withStyle(aqua);
		return List.of(Component.translatable(getDescriptionId() + ".desc", base, thr, unleashed)
				.withStyle(ChatFormatting.GREEN));
	}

	@Override
	public void onAttacked(AbstractGolemEntity<?, ?> entity, LivingAttackEvent event, int level) {
		if (event.getSource().is(OVERLOAD_EXPLODE)) {
			event.setCanceled(true);
		}
	}

	/**
	 * 界域头盔：歼灭导弹伤害 +50%，并且无视目标的受击无敌帧。
	 * <p>
	 * 判定方式与腾炎 / 末影守卫头盔一致 —— 在 {@code modifyDamage} 里按「来源是不是本技能的弹体」
	 * 筛，避免影响傀儡的其它伤害。
	 */
	@Override
	public void modifyDamage(AttackCache cache,
			AbstractGolemEntity<?, ?> entity, int level) {
		var event = cache.getLivingHurtEvent();
		if (event == null) return;
		var direct = event.getSource().getDirectEntity();
		if (direct == null || !EEEABProxy.isAnnihilationMissile(direct)) return;
		if (!RealmArmorHelper.helmet(entity)) return;
		cache.addHurtModifier(DamageModifier
				.multTotal(1 + RealmArmorHelper.HEAD_DAMAGE_BONUS));
	}

	/**
	 * 界域头盔：接管导弹的追踪。
	 * <p>
	 * 照腾炎头盔对火球的做法（{@code IgnisFireballModifier#steer}）：每 tick 把速度方向
	 * 掰向「当前目标」的眼睛位置，速度大小保持不变。
	 * <p>
	 * 为什么不用弹体自带的追踪：它只在 {@code tickCount == trackingDelayTime} 那一帧
	 * 刷新一次目标点，之后对着固定的 {@code targetPos} 飞 —— 目标移动就打偏，
	 * 目标消失也不会换人。这里每 tick 重新读 {@code golem.getTarget()}，
	 * 目标换了自然跟上；目标没了就退回收到的 {@code fallback}。
	 */
	@Override
	public void onAiStep(AbstractGolemEntity<?, ?> golem, int level) {
		if (golem.level().isClientSide()) return;
		if (!RealmArmorHelper.helmet(golem)) return;
		LivingEntity main = golem.getTarget();
		EEEABProxy.steerAnnihilationMissiles(golem, main);
	}

	/** 界域头盔：导弹无视目标的受击无敌帧。 */
	@Override
	public void onAttackTarget(AbstractGolemEntity<?, ?> entity, LivingAttackEvent event, int level) {
		if (!RealmArmorHelper.helmet(entity)) return;
		var direct = event.getSource().getDirectEntity();
		if (direct == null || !EEEABProxy.isAnnihilationMissile(direct)) return;
		event.getEntity().invulnerableTime = 0;
	}

}
