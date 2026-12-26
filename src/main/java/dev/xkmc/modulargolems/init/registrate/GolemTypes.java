package dev.xkmc.modulargolems.init.registrate;

import com.tterrag.registrate.util.entry.EntityEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;
import dev.xkmc.l2library.base.L2Registrate;
import dev.xkmc.modulargolems.content.core.GolemStatType;
import dev.xkmc.modulargolems.content.core.GolemType;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemEntity;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemModel;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemRenderer;
import dev.xkmc.modulargolems.content.entity.dog.DogGolemType;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemEntity;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemModel;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemRenderer;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemType;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemModel;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemRenderer;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemType;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Supplier;

import static dev.xkmc.modulargolems.init.ModularGolems.REGISTRATE;

public class GolemTypes {

	public static final L2Registrate.RegistryInstance<GolemModifier> MODIFIERS = REGISTRATE.newRegistry("modifier", GolemModifier.class);
	public static final L2Registrate.RegistryInstance<GolemStatType> STAT_TYPES = REGISTRATE.newRegistry("stat_type", GolemStatType.class);
	public static final L2Registrate.RegistryInstance<GolemType<?, ?>> TYPES = REGISTRATE.newRegistry("golem_type", GolemType.class);

	public static RegistryEntry<Attribute> GOLEM_REGEN = REGISTRATE.simple("golem_regen", ForgeRegistries.ATTRIBUTES.getRegistryKey(),
			() -> new RangedAttribute("attribute.name.golem_regen", 0, 0, 1000).setSyncable(true));
	public static RegistryEntry<Attribute> GOLEM_SWEEP = REGISTRATE.simple("golem_sweep", ForgeRegistries.ATTRIBUTES.getRegistryKey(),
			() -> new RangedAttribute("attribute.name.golem_sweep", 0, 0, 1000).setSyncable(true));
	public static RegistryEntry<Attribute> GOLEM_SIZE = REGISTRATE.simple("golem_size", ForgeRegistries.ATTRIBUTES.getRegistryKey(),
			() -> new RangedAttribute("attribute.name.golem_size", 1, 0, 1000).setSyncable(true));
	public static RegistryEntry<Attribute> GOLEM_JUMP = REGISTRATE.simple("golem_jump", ForgeRegistries.ATTRIBUTES.getRegistryKey(),
			() -> new RangedAttribute("attribute.name.golem_jump", 0.5, 0, 1000).setSyncable(true));
	public static RegistryEntry<Attribute> DYNAMIC_REDUCTION = REGISTRATE.simple("dynamic_reduction", ForgeRegistries.ATTRIBUTES.getRegistryKey(),
			() -> new RangedAttribute("attribute.name.dynamic_reduction", 0, 0, 10).setSyncable(true));
	public static RegistryEntry<Attribute> CHARGE_DAMAGE = REGISTRATE.simple("charge_damage", ForgeRegistries.ATTRIBUTES.getRegistryKey(),
			() -> new RangedAttribute("attribute.name.charge_damage", 1, 0, 1000).setSyncable(true));

	public static final RegistryEntry<GolemStatType> STAT_HEALTH = regStat("max_health", () -> Attributes.MAX_HEALTH, GolemStatType.Kind.BASE, StatFilterType.HEALTH);
	public static final RegistryEntry<GolemStatType> STAT_ATTACK = regStat("attack", () -> Attributes.ATTACK_DAMAGE, GolemStatType.Kind.BASE, StatFilterType.ATTACK);
	public static final RegistryEntry<GolemStatType> STAT_REGEN = regStat("regen", GOLEM_REGEN, GolemStatType.Kind.ADD, StatFilterType.HEALTH);
	public static final RegistryEntry<GolemStatType> STAT_SWEEP = regStat("sweep", GOLEM_SWEEP, GolemStatType.Kind.ADD, StatFilterType.ATTACK);
	public static final RegistryEntry<GolemStatType> STAT_ARMOR = regStat("armor", () -> Attributes.ARMOR, GolemStatType.Kind.ADD, StatFilterType.HEALTH);
	public static final RegistryEntry<GolemStatType> STAT_TOUGH = regStat("tough", () -> Attributes.ARMOR_TOUGHNESS, GolemStatType.Kind.ADD, StatFilterType.HEALTH);
	public static final RegistryEntry<GolemStatType> STAT_KBRES = regStat("knockback_resistance", () -> Attributes.KNOCKBACK_RESISTANCE, GolemStatType.Kind.ADD, StatFilterType.HEALTH);
	public static final RegistryEntry<GolemStatType> STAT_ATKKB = regStat("attack_knockback", () -> Attributes.ATTACK_KNOCKBACK, GolemStatType.Kind.ADD, StatFilterType.ATTACK);
	public static final RegistryEntry<GolemStatType> STAT_WEIGHT = regStat("weight", () -> Attributes.MOVEMENT_SPEED, GolemStatType.Kind.PERCENT, StatFilterType.MASS);
	public static final RegistryEntry<GolemStatType> STAT_SPEED = regStat("speed", () -> Attributes.MOVEMENT_SPEED, GolemStatType.Kind.PERCENT, StatFilterType.MOVEMENT);
	public static final RegistryEntry<GolemStatType> STAT_JUMP = regStat("jump_strength", GOLEM_JUMP, GolemStatType.Kind.PERCENT, StatFilterType.MOVEMENT);
	public static final RegistryEntry<GolemStatType> STAT_HEALTH_P = regStat("max_health_percent", () -> Attributes.MAX_HEALTH, GolemStatType.Kind.PERCENT, StatFilterType.HEALTH);
	public static final RegistryEntry<GolemStatType> STAT_SIZE = regStat("max_size", GOLEM_SIZE, GolemStatType.Kind.ADD, StatFilterType.HEALTH);
	public static final RegistryEntry<GolemStatType> STAT_SIZE_P = regStat("max_size_percentage", GOLEM_SIZE, GolemStatType.Kind.PERCENT, StatFilterType.HEALTH);
	public static final RegistryEntry<GolemStatType> STAT_RANGE = regStat("range", ForgeMod.ENTITY_REACH, GolemStatType.Kind.ADD, StatFilterType.ATTACK);
	public static final RegistryEntry<GolemStatType> STAT_DR = regStat("dynamic_reduction", DYNAMIC_REDUCTION, GolemStatType.Kind.ADD, StatFilterType.HEALTH);

	public static final EntityEntry<MetalGolemEntity> ENTITY_GOLEM;
	public static final EntityEntry<HumanoidGolemEntity> ENTITY_HUMANOID;
	public static final EntityEntry<DogGolemEntity> ENTITY_DOG;

	public static final RegistryEntry<MetalGolemType> TYPE_GOLEM;
	public static final RegistryEntry<HumanoidGolemType> TYPE_HUMANOID;
	public static final RegistryEntry<DogGolemType> TYPE_DOG;

	static {
		ENTITY_GOLEM = REGISTRATE.entity("metal_golem", MetalGolemEntity::new, MobCategory.MISC)
				.properties(e -> e.sized(1.4F, 2.7F).clientTrackingRange(10))
				.renderer(() -> MetalGolemRenderer::new)
				.attributes(() -> Mob.createMobAttributes()
						.add(Attributes.MAX_HEALTH, 100.0D)
						.add(Attributes.ATTACK_DAMAGE, 15.0D)
						.add(Attributes.MOVEMENT_SPEED, 0.25D)
						.add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
						.add(Attributes.ATTACK_SPEED, 4.0D)
						.add(Attributes.ATTACK_KNOCKBACK, 1.0D)
						.add(ForgeMod.ENTITY_REACH.get(), 2)
						.add(Attributes.FOLLOW_RANGE, 35)
						.add(GOLEM_REGEN.get())
						.add(GOLEM_SWEEP.get())
						.add(GOLEM_SIZE.get(), 3)
						.add(DYNAMIC_REDUCTION.get())
						.add(CHARGE_DAMAGE.get())
				).tag(MGTagGen.GOLEM_FRIENDLY).register();

		ENTITY_HUMANOID = REGISTRATE.entity("humanoid_golem", HumanoidGolemEntity::new, MobCategory.MISC)
				.properties(e -> e.sized(0.6F, 1.95F).clientTrackingRange(10))
				.renderer(() -> HumanoidGolemRenderer::new)
				.attributes(() -> Mob.createMobAttributes()
						.add(Attributes.MAX_HEALTH, 20.0D)
						.add(Attributes.ATTACK_DAMAGE, 4.0D)
						.add(Attributes.MOVEMENT_SPEED, 0.25D)
						.add(Attributes.KNOCKBACK_RESISTANCE, 0)
						.add(Attributes.ATTACK_SPEED, 4.0D)
						.add(Attributes.ATTACK_KNOCKBACK, 0.4D)
						.add(ForgeMod.ENTITY_REACH.get(), 1)
						.add(Attributes.FOLLOW_RANGE, 35.0D)
						.add(GOLEM_REGEN.get())
						.add(GOLEM_SWEEP.get(), 2)
						.add(GOLEM_SIZE.get(), 2.5)
						.add(DYNAMIC_REDUCTION.get())
						.add(CHARGE_DAMAGE.get())
				).tag(MGTagGen.GOLEM_FRIENDLY).register();

		ENTITY_DOG = REGISTRATE.entity("dog_golem", DogGolemEntity::new, MobCategory.MISC)
				.properties(e -> e.sized(0.6F, 0.85F).clientTrackingRange(10))
				.renderer(() -> DogGolemRenderer::new)
				.attributes(() -> Mob.createMobAttributes()
						.add(Attributes.MAX_HEALTH, 8.0D)
						.add(Attributes.ATTACK_DAMAGE, 4.0D)
						.add(Attributes.MOVEMENT_SPEED, 0.3D)
						.add(Attributes.KNOCKBACK_RESISTANCE, 0)
						.add(Attributes.ATTACK_SPEED, 4.0D)
						.add(Attributes.ATTACK_KNOCKBACK, 0.4D)
						.add(ForgeMod.ENTITY_REACH.get(), 1.5)
						.add(Attributes.FOLLOW_RANGE, 35.0D)
						.add(GOLEM_JUMP.get(), 0.5D)
						.add(GOLEM_REGEN.get())
						.add(GOLEM_SIZE.get(), 1)
						.add(DYNAMIC_REDUCTION.get())
						.add(CHARGE_DAMAGE.get())
				).tag(MGTagGen.GOLEM_FRIENDLY).register();

		TYPE_GOLEM = REGISTRATE.generic(TYPES, "metal_golem",
						() -> new MetalGolemType(ENTITY_GOLEM, () -> MetalGolemModel::new))
				.defaultLang().register();

		TYPE_HUMANOID = REGISTRATE.generic(TYPES, "humanoid_golem",
						() -> new HumanoidGolemType(ENTITY_HUMANOID, () -> HumanoidGolemModel::new))
				.defaultLang().register();

		TYPE_DOG = REGISTRATE.generic(TYPES, "dog_golem",
						() -> new DogGolemType(ENTITY_DOG, () -> DogGolemModel::new))
				.defaultLang().register();
	}

	private static RegistryEntry<GolemStatType> regStat(String id, Supplier<Attribute> sup, GolemStatType.Kind kind, StatFilterType type) {
		return REGISTRATE.generic(STAT_TYPES, id, () -> new GolemStatType(sup, kind, type)).register();
	}

	public static void register() {

	}

}
