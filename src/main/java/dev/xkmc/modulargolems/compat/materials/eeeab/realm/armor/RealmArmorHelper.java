package dev.xkmc.modulargolems.compat.materials.eeeab.realm.armor;

import dev.xkmc.l2library.base.NamedEntry;
import dev.xkmc.modulargolems.compat.materials.eeeab.EEEABCompatRegistry;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemPartType;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;

/**
 * 界域盔甲的阶段判定与部位查询，唯一入口。
 * <p>
 * 与灾变 {@code CataArmorHelper}、传奇怪物 {@code LMArmorHelper} 同构：
 * 技能默认低于 50% 生命才进「完整力量」，穿对应胸甲则无视这条限制 ——
 * 胸甲的特性就是「无视生命值要求」。
 */
public class RealmArmorHelper {

	/** 界域技能的解放阈值（与灾变各套一致）。 */
	public static final float HALF_HEALTH = 0.5F;

	/** 头盔给歼灭导弹的伤害加成（+50%）。 */
	public static final float HEAD_DAMAGE_BONUS = 0.5F;

	/** 护腿给飞跃重砸的伤害加成（+50%）。 */
	public static final float LEGS_DAMAGE_BONUS = 0.5F;

	private static boolean has(AbstractGolemEntity<?, ?> golem, EquipmentSlot slot, Object item) {
		return golem.getItemBySlot(slot).is((Item) item);
	}

	public static boolean helmet(AbstractGolemEntity<?, ?> golem) {
		return has(golem, EquipmentSlot.HEAD, RealmArmorRegistry.REALM_HELMET.get());
	}

	public static boolean chestplate(AbstractGolemEntity<?, ?> golem) {
		return has(golem, EquipmentSlot.CHEST, RealmArmorRegistry.REALM_CHESTPLATE.get());
	}

	public static boolean shinguard(AbstractGolemEntity<?, ?> golem) {
		return has(golem, EquipmentSlot.LEGS, RealmArmorRegistry.REALM_SHINGUARD.get());
	}

	/**
	 * 该侧手臂是否装了歼灭导弹 —— 决定导弹从哪一侧的背部发射架射出。
	 * <p>
	 * 判据与灾变先行者导弹（{@code HarbingerHomingMissileAttackGoal#fireOne}）一致：
	 * 看该手臂材质的 modifier 里有没有这个技能，而不是比对材质 ID ——
	 * 这样「只有右臂是界域」和「两臂都是界域」都能自然覆盖。
	 * <p>
	 * {@code MetalGolemPartType} 的槽位是反的（{@code RIGHT(GolemSlot.LEFT)}），
	 * 但 {@code materials} 的索引直接对应 {@code type.values()} 的 ordinal，
	 * 所以 {@code RIGHT} 是索引 0、{@code LEFT} 是索引 2。
	 */
	public static boolean missileArm(AbstractGolemEntity<?, ?> golem, boolean right) {
		if (!(golem instanceof MetalGolemEntity)) return true;
		var mats = golem.getMaterials();
		int idx = right ? MetalGolemPartType.RIGHT.ordinal() : MetalGolemPartType.LEFT.ordinal();
		if (mats == null || idx >= mats.size()) return false;
		var mat = mats.get(idx);
		if (mat == null) return false;
		return mat.modifiers().containsKey(EEEABCompatRegistry.ANNIHILATION_MISSILE.get());
	}

	/** 头盔：歼灭导弹伤害倍率（穿头盔 1.5，否则 1）。 */
	public static float headMult(AbstractGolemEntity<?, ?> golem) {
		return helmet(golem) ? 1f + HEAD_DAMAGE_BONUS : 1f;
	}

	/** 护腿：飞跃重砸伤害倍率（穿护腿 1.5，否则 1）。 */
	public static float legsMult(AbstractGolemEntity<?, ?> golem) {
		return shinguard(golem) ? 1f + LEGS_DAMAGE_BONUS : 1f;
	}

	/** 血量是否低于 {@code ratio}。 */
	public static boolean isBelow(AbstractGolemEntity<?, ?> golem, float ratio) {
		return golem.getHealth() < golem.getMaxHealth() * ratio;
	}

	/**
	 * 是否已「解放完整力量」：穿了胸甲，或血量低于阈值。
	 * <p>
	 * 胸甲的特性就是跳过这条生命值门槛，所以它恒为真。
	 */
	public static boolean finalForm(AbstractGolemEntity<?, ?> golem) {
		return chestplate(golem) || isBelow(golem, HALF_HEALTH);
	}

	/** 用蝗虫百分比文本，供 tooltip 内联。 */
	public static MutableComponent pct(float ratio) {
		return Component.literal(Math.round(ratio * 100) + "%");
	}

	/** 本地化技能名，供护甲 tooltip 里的 %s 使用。 */
	public static Component skillName(NamedEntry<?> entry) {
		return Component.translatable(entry.getDescriptionId());
	}

	/** 本地化材质名，供 {@code skill_ignore_health} 那一行使用。 */
	public static Component materialName() {
		return Component.translatable("golem_material.eeeabsmobs.realm");
	}

}
