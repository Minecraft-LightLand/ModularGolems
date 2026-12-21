package dev.xkmc.modulargolems.compat.materials.mowziesmobs;

import com.bobmowzie.mowziesmobs.server.entity.EntityHandler;
import com.bobmowzie.mowziesmobs.server.entity.effects.EntityAxeAttack;
import com.bobmowzie.mowziesmobs.server.item.ItemHandler;
import dev.xkmc.l2damagetracker.contents.attack.DamageData;
import dev.xkmc.l2damagetracker.contents.attack.DamageModifier;
import dev.xkmc.modulargolems.content.core.StatFilterType;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.common.GolemFlags;
import dev.xkmc.modulargolems.content.modifier.base.GolemModifier;
import dev.xkmc.modulargolems.content.modifier.special.EarthquakeHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;

public class SlamModifier extends GolemModifier implements EarthquakeHelper.Modifier {

	public static final int COOLDOWN = 200;


	public SlamModifier(StatFilterType type, int maxLevel) {
		super(type, maxLevel);
	}

	@Override
	public void onRegisterFlag(Consumer<GolemFlags> cons) {
		cons.accept(GolemFlags.EARTH_QUAKE);
	}

	@Override
	public void onDamaged(AbstractGolemEntity<?, ?> entity, DamageData.Defence event, int level) {
		if (EarthquakeHelper.isLeaping(entity))
			event.addDealtModifier(DamageModifier.multTotal(EarthquakeHelper.LEAP_DAMAGE_MULT, getRegistryName()));
	}

	@Override
	public void performJump(AbstractGolemEntity<?, ?> golem, int lv) {
		LivingEntity target = golem.getTarget();
		if (target == null) {
			golem.addDeltaMovement(new Vec3(0, 1.3, 0));
			return;
		}
		Vec3 flat = new Vec3(target.getX() - golem.getX(), 0, target.getZ() - golem.getZ());
		if (flat.lengthSqr() < 1e-6) {
			Vec3 look = golem.getLookAngle();
			flat = new Vec3(look.x, 0, look.z);
			if (flat.lengthSqr() < 1e-6) flat = new Vec3(0, 0, 1);
		}
		double dist = flat.length();
		flat = flat.normalize();
		double travel = Math.max(dist - 3.0, 0.5);
		golem.setDeltaMovement(flat.x * travel / 32.0, 1.3, flat.z * travel / 32.0);
	}

	@Override
	public void performEarthQuake(AbstractGolemEntity<?, ?> golem, int level) {
		// 乘客释放时落点在坐骑身上：坐标/朝向跟 anchor，属性仍用 golem。
		var anchor = EarthquakeHelper.Modifier.anchorOf(golem);
		EntityAxeAttack axeAttack = new EntityAxeAttack(EntityHandler.AXE_ATTACK.get(), anchor.level(), golem, true);
		axeAttack.absMoveTo(anchor.getX(), anchor.getY(), anchor.getZ(), anchor.getYRot(), anchor.getXRot());
		axeAttack.setAxeStack(ItemHandler.WROUGHT_AXE.get().getDefaultInstance());
		axeAttack.tickCount = 13;
		anchor.level().addFreshEntity(axeAttack);
	}

	@Override
	public double getEarthquakeRangeSqr(AbstractGolemEntity<?, ?> golem, LivingEntity target, int lv) {
		return target.onGround() ? 144 : -100;
	}

	@Override
	public List<MutableComponent> getDetail(int v) {
		return List.of(Component.translatable(getDescriptionId() + ".desc", EarthquakeHelper.leapReduction()).withStyle(ChatFormatting.GREEN));
	}

}
