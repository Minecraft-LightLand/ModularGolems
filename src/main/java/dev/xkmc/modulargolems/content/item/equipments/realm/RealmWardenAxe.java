package dev.xkmc.modulargolems.content.item.equipments.realm;

import dev.xkmc.l2damagetracker.contents.attack.AttackCache;
import dev.xkmc.l2damagetracker.contents.attack.CreateSourceEvent;
import dev.xkmc.l2damagetracker.contents.attack.DamageModifier;
import dev.xkmc.l2damagetracker.contents.damage.DefaultDamageState;
import dev.xkmc.modulargolems.compat.materials.eeeab.EEEABProxy;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.content.item.equipments.IAttackListenerWeapon;
import dev.xkmc.modulargolems.content.item.equipments.MetalGolemWeaponItem;
import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 戍卫战斧（界域联动，大型傀儡专属）。属性同下界合金战斧额外 +60% 攻击伤害，并附带「界域戍卫」特性：
 * 近战伤害穿透护甲；对受到感电效果的目标造成更高伤害。特性只写在本武器代码里，且要求傀儡拥有界域部件（eeeabsmobs:realm）才生效。
 */
public class RealmWardenAxe extends MetalGolemWeaponItem implements IAttackListenerWeapon {

	/** 音效最小间隔（tick）。横扫一次命中多个目标时，避免同一 tick 叠放多次。 */
	private static final int SOUND_INTERVAL = 5;

	/** 记录每个傀儡上次播放的 tick。物品是单例，多个傀儡会共享同一实例，故按实体区分。 */
	private final Map<MetalGolemEntity, Integer> lastSoundTick = new WeakHashMap<>();

	/** 界域材质 id（eeeabsmobs:realm）。用字面量，避免核心类引用可选 mod 的类。 */
	private static final ResourceLocation REALM_MATERIAL = new ResourceLocation("eeeabsmobs", "realm");

	public RealmWardenAxe(Properties properties) {
		super(properties, 0, 0.6, 0, 2);
	}

	@Override
	public void onCreateSource(AbstractGolemEntity<?, ?> golem, CreateSourceEvent event, ItemStack stack) {
		if (!hasRealmPart(golem)) return;
		if (event.getResult() == null) return;
		if (!event.getResult().validState(DefaultDamageState.BYPASS_ARMOR)) return;
		event.enable(DefaultDamageState.BYPASS_ARMOR);
	}

	/**
	 * 挥砍命中音效（谴雷战斧）：播放 {@code giant_axe_hit}。
	 * <p>
	 * 由 {@code ModifierEventListeners#onWeaponMeleeHit} 在原生 {@code LivingHurtEvent}
	 * 上回调，与 eeeab 自己播命中音效的方式一致。不要改回 AttackCache 的
	 * {@code onHurt} / {@code onDamage}：那条链路要求 {@code source.is(L2DamageTypes.DIRECT)}
	 * 且只在特定 Stage 派发，实测拿不到。
	 */
	@Override
	public void onMeleeHit(MetalGolemEntity e, ItemStack stack, Entity target) {
		// 命中音效只跟「拿着这把武器挥砍命中」有关，不要求界域部件
		if (target instanceof LivingEntity le && shouldPlaySound(e)) {
			EEEABProxy.giantAxeHitSound(e, le.getBoundingBox().getCenter());
		}
	}

	@Override
	public void onHurt(AttackCache cache, DamageSource source, MetalGolemEntity e, ItemStack stack) {
		if (!hasRealmPart(e)) return;
		var target = cache.getAttackTarget();
		if (target == null || !isElectrified(target)) return;
		cache.addHurtModifier(DamageModifier.multTotal(1.3F));
	}

	/**
	 * 按傀儡节流：同一傀儡 SOUND_INTERVAL tick 内只响一次。
	 * <p>
	 * 用弱引用键，傀儡卸载后条目自动回收，避免 Map 随实体 id 无限增长。
	 */
	private boolean shouldPlaySound(MetalGolemEntity e) {
		var last = lastSoundTick.get(e);
		if (last != null && e.tickCount - last < SOUND_INTERVAL) return false;
		lastSoundTick.put(e, e.tickCount);
		return true;
	}

	/** 是否拥有界域部件（照音波炮判定幽匿部件的写法：遍历傀儡材质）。 */
	private static boolean hasRealmPart(AbstractGolemEntity<?, ?> golem) {
		for (var m : golem.getMaterials()) {
			if (m.id().equals(REALM_MATERIAL)) return true;
		}
		return false;
	}

	private static boolean isElectrified(LivingEntity target) {
		for (MobEffectInstance ins : target.getActiveEffects()) {
			ResourceLocation id = ForgeRegistries.MOB_EFFECTS.getKey(ins.getEffect());
			if (id != null && id.getNamespace().equals("eeeabsmobs") && id.getPath().contains("electr")) return true;
		}
		return false;
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> list, TooltipFlag flag) {
		super.appendHoverText(stack, level, list, flag);
		list.add(MGLangData.REALM_WARDEN.get().withStyle(ChatFormatting.GOLD));
	}

}
