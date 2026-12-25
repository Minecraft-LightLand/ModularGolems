package dev.xkmc.modulargolems.compat.materials.iceandfire;

import com.tterrag.registrate.util.entry.EntityEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;
import dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers.DragonBreathModifier;
import dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers.DragonChargeEntity;
import dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers.DragonLightningEntity;
import dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers.DragonLightningRenderer;
import dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers.DragonChargeRenderer;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers.DragonChargeModifier;
import dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers.FireDragonAttackModifier;
import dev.xkmc.modulargolems.compat.materials.iceandfire.proxy.IAFProxy;
import dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers.IceDragonAttackModifier;
import dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers.IceDragonDefenseModifier;
import dev.xkmc.modulargolems.compat.materials.iceandfire.modifiers.LightningDragonAttackModifier;

import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.world.entity.MobCategory;

import static dev.xkmc.modulargolems.init.registrate.GolemModifiers.reg;

public class IAFCompatRegistry {

	public static final RegistryEntry<FireDragonAttackModifier> FIRE_ATK;
	public static final RegistryEntry<IceDragonAttackModifier> ICE_ATK;
	public static final RegistryEntry<LightningDragonAttackModifier> LIGHTNING_ATK;
	public static final RegistryEntry<IceDragonDefenseModifier> ICE_DEF;
	public static final RegistryEntry<DragonBreathModifier> FIRE_BREATH;
	public static final RegistryEntry<DragonBreathModifier> ICE_BREATH;
	public static final RegistryEntry<DragonBreathModifier> LIGHTNING_BREATH;
	public static final RegistryEntry<DragonChargeModifier> FIRE_CHARGE;
	public static final RegistryEntry<DragonChargeModifier> ICE_CHARGE;
	public static final RegistryEntry<DragonChargeModifier> LIGHTNING_CHARGE;
	/** 龙炎弹弹体，归 MG 自己所有（见 {@link DragonChargeEntity}）。 */
	public static final EntityEntry<DragonChargeEntity> DRAGON_CHARGE;
	/** 雷龙吐息的闪电束（见 {@link DragonLightningEntity}）。 */
	public static final EntityEntry<DragonLightningEntity> DRAGON_LIGHTNING;

	static {
		// 龙炎弹弹体：冰火原版弹体对非龙 owner 不结算伤害，只能自建。
		DRAGON_CHARGE = ModularGolems.REGISTRATE
				.<DragonChargeEntity>entity("dragon_charge", DragonChargeEntity::new, MobCategory.MISC)
				// 原版 fire_dragon_charge 注册为 sized(0.9f, 0.9f)。拖尾偏移以 bbWidth 为幅度，
				// 尺寸不一致会让尾迹明显偏细，所以这里对齐原版。
				//
				// <b>不能加 fireImmune()</b>：Entity#isOnFire 的第一项判断就是 !fireImmune()，
				// 免疫火焰会让 isOnFire() 恒为 false，火弹的火焰渲染层永远不显示 ——
				// 表现就是「弹体不着火」。原版弹体的 builder 链里也没有 fireImmune()。
				.properties(p -> p.noSave().noSummon().sized(0.9F, 0.9F))
				// 弹体没有模型（纯粒子表现），但必须注册渲染器：
				// 缺了它 EntityRenderDispatcher 会拿到 null 并 NPE 崩客户端。
				.renderer(() -> DragonChargeRenderer::new)
				.register();
		DRAGON_LIGHTNING = ModularGolems.REGISTRATE
				.<DragonLightningEntity>entity("dragon_lightning", DragonLightningEntity::new, MobCategory.MISC)
				// 冰火三种弹体（fire/ice/lightning_dragon_charge）原版都是 sized(0.9f, 0.9f)。
				// 同样不加 fireImmune()，与原版 builder 链保持一致。
				.properties(p -> p.noSave().noSummon().sized(0.9F, 0.9F))
				.renderer(() -> DragonLightningRenderer::new)
				.register();
		FIRE_ATK = reg("fire_dragonsteel_attack", () -> new FireDragonAttackModifier(StatFilterType.ATTACK, 5), "Ignite and knockback target");
		ICE_ATK = reg("ice_dragonsteel_attack", () -> new IceDragonAttackModifier(StatFilterType.ATTACK, 5), "Freeze, slow, and knockback target");
		LIGHTNING_ATK = reg("lightning_dragonsteel_attack", () -> new LightningDragonAttackModifier(StatFilterType.ATTACK, 5), "Summon lightning bolt to attack target");
		ICE_DEF = reg("ice_dragonsteel_armor", () -> new IceDragonDefenseModifier(StatFilterType.HEALTH, 5), "Freeze, slow, and knockback attacker when attacked");
		FIRE_BREATH = reg("fire_dragon_breath",
				() -> new DragonBreathModifier(StatFilterType.HEAD, 1, IAFProxy.DragonKind.FIRE),
				"Breathe a continuous beam of fire, damaging every enemy along its path and setting them ablaze");
		ICE_BREATH = reg("ice_dragon_breath",
				() -> new DragonBreathModifier(StatFilterType.HEAD, 1, IAFProxy.DragonKind.ICE),
				"Breathe a continuous beam of frost, damaging every enemy along its path and freezing them");
		LIGHTNING_BREATH = reg("lightning_dragon_breath",
				() -> new DragonBreathModifier(StatFilterType.HEAD, 1, IAFProxy.DragonKind.LIGHTNING),
				"Breathe a continuous beam of lightning, damaging every enemy along its path and knocking them back");
		FIRE_CHARGE = reg("fire_dragon_charge",
				() -> new DragonChargeModifier(StatFilterType.HEAD, 1, IAFProxy.DragonKind.FIRE),
				"Launch an exploding fire dragon charge at the target");
		ICE_CHARGE = reg("ice_dragon_charge",
				() -> new DragonChargeModifier(StatFilterType.HEAD, 1, IAFProxy.DragonKind.ICE),
				"Launch an exploding frost dragon charge at the target");
		LIGHTNING_CHARGE = reg("lightning_dragon_charge",
				() -> new DragonChargeModifier(StatFilterType.HEAD, 1, IAFProxy.DragonKind.LIGHTNING),
				"Launch an exploding lightning dragon charge at the target");
	}

	public static void register() {
	}

}
