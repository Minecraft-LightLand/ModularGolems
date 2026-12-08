package dev.xkmc.modulargolems.compat.materials.cataclysm.modifiers;

import dev.xkmc.modulargolems.compat.materials.cataclysm.armor.CataArmorHelper;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.GolemFlags;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import java.util.List;
import java.util.function.Consumer;

/**
 * 凋灵力场：凋灵合金傀儡的核心被动。
 * <p>
 * 对齐原 boss {@code The_Harbinger_Entity}：
 * <ul>
 *   <li>火焰免疫 —— 原 boss 不烧；</li>
 *   <li>免疫凋零 —— 原 boss 的 {@code canBeAffected} 直接排除
 *       {@code MobEffects.WITHER}；</li>
 *   <li>二阶段免疫弹射物 —— {@code hurt()} 里 {@code isPowered()} 时
 *       {@code source.getDirectEntity() instanceof AbstractArrow} 直接 return false；</li>
 *   <li>二阶段的红色凋灵护甲 —— 渲染层的 {@code The_Harbinger_Shield_Layer}，
 *       用 {@code RenderType.energySwirl} 叠一层。傀儡侧对应
 *       {@code HarbingerForceFieldLayer}。</li>
 * </ul>
 * 傀儡额外加了击杀回血；每秒回血由材质自带的 {@code STAT_REGEN} 属性负责，不重复实现。
 * <p>
 * 弹射物只做免疫（取消伤害），不改变弹体本身 —— 与 {@code ProjectileRejectModifier}
 * 和原 boss 都一致。
 */
public class HarbingerForceFieldModifier extends GolemModifier {

	/** 击杀生物后回复的生命值。 */
	public static final float KILL_HEAL = 5.0F;

	public HarbingerForceFieldModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	/** 是否已进入力场激活状态（生命值低于一半，或穿先行者胸甲）。 */
	public static boolean active(AbstractGolemEntity<?, ?> golem) {
		return CataArmorHelper.harbingerFinalForm(golem);
	}

	/**
	 * 火焰免疫。
	 * <p>
	 * 照 {@code FireImmuneModifier}：光在 {@code onAttacked} 里取消 {@code IS_FIRE} 只挡住
	 * 火焰伤害，防不了持续燃烧，还要注册 {@link GolemFlags#FIRE_IMMUNE} 标志。
	 */
	@Override
	public void onRegisterFlag(Consumer<GolemFlags> addFlag) {
		addFlag.accept(GolemFlags.FIRE_IMMUNE);
	}


	/** 击杀生物后回血。 */
	@Override
	public void onKillTarget(AbstractGolemEntity<?, ?> golem, LivingEntity entity, LivingDeathEvent event, int level) {
		golem.heal(KILL_HEAL);
	}

	/** 免疫凋零效果。火焰免疫见 {@link #onRegisterFlag}。 */
	@Override
	public boolean isImmuneTo(AbstractGolemEntity<?, ?> golem, MobEffectInstance ins, int level) {
		return ins.getEffect() == MobEffects.WITHER;
	}

	/**
	 * 火焰免疫（全程）+ 弹射物免疫（仅力场激活时）。
	 * <p>
	 * 弹射物部分照 {@code ProjectileRejectModifier} 的写法：只判
	 * {@link DamageTypeTags#IS_PROJECTILE} 并取消伤害，跳过
	 * {@link DamageTypeTags#BYPASSES_INVULNERABILITY}（虚空伤害之类不该被挡）。
	 * <p>
	 * 火焰另由 {@link #onRegisterFlag} 的 {@code FIRE_IMMUNE} 兜底，否则只能挡伤害、
	 * 挡不住持续燃烧。
	 */
	@Override
	public void onAttacked(AbstractGolemEntity<?, ?> entity, LivingAttackEvent event, int level) {
		var source = event.getSource();
		// 火焰伤害：全程免疫，与原 boss 一致（它不烧）。
		if (source.is(DamageTypeTags.IS_FIRE)) {
			event.setCanceled(true);
			return;
		}
		// 弹射物：只在力场激活（生命值低于一半，或穿先行者胸甲）时免疫。
		if (!active(entity)) return;
		if (!source.is(DamageTypeTags.IS_PROJECTILE)) return;
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
		event.setCanceled(true);
	}

	@Override
	public List<MutableComponent> getDetail(int v) {
		var aqua = ChatFormatting.AQUA;
		var kill = Component.literal(String.valueOf((int) KILL_HEAL)).withStyle(aqua);
		var thr = CataArmorHelper.healthPct(CataArmorHelper.HALF_HEALTH).copy().withStyle(aqua);
		return List.of(Component.translatable(getDescriptionId() + ".desc", kill, thr)
				.withStyle(ChatFormatting.GREEN));
	}

}
