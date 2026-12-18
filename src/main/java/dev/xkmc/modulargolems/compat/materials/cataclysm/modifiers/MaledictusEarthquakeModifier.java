package dev.xkmc.modulargolems.compat.materials.cataclysm.modifiers;

import dev.xkmc.modulargolems.compat.materials.cataclysm.armor.CataArmorHelper;
import dev.xkmc.cataclysm_mux.GolemCataProxy;
import dev.xkmc.cataclysm_mux.MWCataProxy;
import dev.xkmc.modulargolems.compat.materials.cataclysm.CataDispatch;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.GolemFlags;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import dev.xkmc.modulargolems.util.GolemTargetUtil;
import dev.xkmc.modulargolems.util.GolemUtils;
import dev.xkmc.modulargolems.util.SkillSound;
import dev.xkmc.modulargolems.util.GolemCombatHelper;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.function.Consumer;

public class MaledictusEarthquakeModifier extends GolemModifier implements EarthquakeHelper.Modifier {
	public static final int COOLDOWN = 200;
	/** 起跳可及的最大水平距离（格）。 */
	public static final int MAX_RANGE = 25;

	public MaledictusEarthquakeModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterFlag(Consumer<GolemFlags> cons) {
		cons.accept(GolemFlags.EARTH_QUAKE);
	}

	@Override
	public void onHurt(AbstractGolemEntity<?, ?> entity, LivingHurtEvent event, int level) {
		if (EarthquakeHelper.isLeaping(entity)) event.setAmount(event.getAmount() * EarthquakeHelper.LEAP_DAMAGE_MULT);
	}

	@Override
	public void handleEvent(AbstractGolemEntity<?, ?> golem, int value, byte event) {
		if (event == EarthquakeHelper.FLAG) {
			EarthquakeHelper.makeParticles(golem, 0, 0);
		}
	}

	/**
	 * 落地后第二段战戟（{@code spawnHalberdCircle} 带 delay 的几圈）的最晚 delay（tick）。
	 * 落地伤害（第一段）之后到这批战戟召出来之前仍算「施放中」，之后才进冷却。
	 */
	private static final int SECOND_HALBERD_DELAY = 23;

	/** 第二段战戟倒计时（tick）；> 0 表示仍在施放中。 */
	private static final String KEY_SECOND = "MaledictusLeapSecond";

	@Override
	public int getCoolDown(AbstractGolemEntity<?, ?> golem, int lv) {
		return CataArmorHelper.maledictusLegs(golem) ? COOLDOWN / 2 : COOLDOWN;
	}

	/** 第二段战戟还没召出来（{@code KEY_SECOND} 倒计时中）→ 仍算「施放中」。 */
	@Override
	public boolean isCasting(AbstractGolemEntity<?, ?> golem) {
		return golem.getPersistentData().getInt(KEY_SECOND) > 0;
	}

	@Override
	public void onAiStep(AbstractGolemEntity<?, ?> golem, int level) {
		if (golem.level().isClientSide()) return;
		var data = golem.getPersistentData();
		int timer = data.getInt(KEY_SECOND);
		if (timer <= 0) return;
		timer--;
		if (timer > 0) {
			data.putInt(KEY_SECOND, timer);
			return;
		}
		data.remove(KEY_SECOND);
		// 第二段战戟全部召出：冷却从此刻才开始（落地时 addCD 写的时间戳推到这时）。
		data.putLong(self().getID() + ":timestamp", golem.level().getGameTime());
	}

	@Override
	public void onAttackTarget(AbstractGolemEntity<?, ?> entity, LivingAttackEvent event, int level) {
		var source = event.getSource();
		var direct = source.getDirectEntity();
		if (direct != null && direct.getType().builtInRegistryHolder().unwrapKey().orElseThrow().location()
				.equals(new ResourceLocation(CataDispatch.MODID, "phantom_halberd"))) {
			if (CataArmorHelper.maledictusHelmet(entity)) {
				event.getEntity().invulnerableTime = 0;
			}
		}
	}

	@Override
	public double getEarthquakeRangeSqr(AbstractGolemEntity<?, ?> golem, LivingEntity target, int lv) {
		return (double) MAX_RANGE * MAX_RANGE;
	}

	@Override
	public void performEarthQuake(AbstractGolemEntity<?, ?> golem, int level) {
		// 乘客释放时落点在坐骑身上：坐标/范围/粒子跟 anchor，属性仍用 golem。
		var anchor = EarthquakeHelper.Modifier.anchorOf(golem);
		SkillSound.playQuakeOnly(anchor, SoundEvents.GENERIC_EXPLODE, 1.5F, 1.0F + golem.getRandom().nextFloat() * 0.1F);
		for (LivingEntity entity : anchor.level().getEntitiesOfClass(LivingEntity.class, anchor.getBoundingBox().inflate(7.0))) {
			if (GolemTargetUtil.canTarget(golem, entity)) {
				float damage = GolemUtils.adjustedDamage(
						(float) golem.getAttributeValue(Attributes.ATTACK_DAMAGE),
						entity.getMaxHealth() * GolemCataProxy.maledictusEarthquakeDamage()
				);
				var src = golem.damageSources().mobAttack(golem);
				boolean flag = entity.hurt(src, damage);
				if (!flag) GolemCombatHelper.breakShield(golem, entity, src);
				if (flag) {
					EarthquakeHelper.launch(anchor, entity, 0.5f);
				}
			}
		}
		Vec3 pos = EarthquakeHelper.findFloor(anchor.level(), anchor.position(), 8);
		if (pos == null) pos = anchor.position();
		GolemCataProxy.screenShake(anchor, 15F);
		MWCataProxy.spawnWindmillHalberd(golem, pos, 6, 10, 1.0F, 0.75F, 0.2F, 1);
		MWCataProxy.spawnWindmillHalberd(golem, pos, 4, 10, 1.0F, 1.2F, 0.15F, 1);
		MWCataProxy.spawnHalberdCircle(golem, pos, 14, 4.0F, 19);
		MWCataProxy.spawnHalberdCircle(golem, pos, 16, 5.5F, 20);
		MWCataProxy.spawnHalberdCircle(golem, pos, 18, 6.5F, 22);
		MWCataProxy.spawnHalberdCircle(golem, pos, 20, 7.5F, 23);
		// 上面几圈战戟是带 delay 的「第二段」：从落地到它们出来之前都算施放中，放完才进冷却。
		golem.getPersistentData().putInt(KEY_SECOND, SECOND_HALBERD_DELAY);
	}



	@Override
	public List<MutableComponent> getDetail(int v) {
		return List.of(Component.translatable(getDescriptionId() + ".desc", EarthquakeHelper.leapReduction()).withStyle(ChatFormatting.GREEN));
	}

}
