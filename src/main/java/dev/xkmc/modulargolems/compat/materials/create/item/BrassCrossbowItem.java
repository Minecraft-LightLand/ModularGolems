package dev.xkmc.modulargolems.compat.materials.create.item;

import dev.xkmc.modulargolems.compat.materials.create.CreateCompatRegistry;
import dev.xkmc.modulargolems.compat.materials.create.client.BrassCrossbowBEWLR;
import dev.xkmc.modulargolems.compat.materials.create.modifier.MechForceEffect;
import dev.xkmc.modulargolems.compat.materials.create.modifier.MechMobileEffect;
import dev.xkmc.modulargolems.content.client.armor.GolemModelPaths;
import dev.xkmc.modulargolems.content.item.ranged.MetalGolemMechaBowItem;
import dev.xkmc.modulargolems.init.data.MGLangData;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * 黄铜机械弩：机械动力联动的远程武器。
 * <p>
 * 蒸汽动力（{@link CreateCompatRegistry#EFF_MOBILE} / {@link CreateCompatRegistry#EFF_FORCE}）生效期间
 * 射速大幅提高（pull time 减半），判定与「风驰天下」的冷却减半相同。
 */
public class BrassCrossbowItem extends MetalGolemMechaBowItem {

	public BrassCrossbowItem(Properties properties, int baseline, int atk) {
		super(properties, baseline, atk);
	}

	public static boolean isSteamPowered(LivingEntity user) {
		if (user.hasEffect(CreateCompatRegistry.EFF_MOBILE.get()) || user.hasEffect(CreateCompatRegistry.EFF_FORCE.get()))
			return true;
		// 原版药水效果不会同步到非玩家实体（傀儡）的客户端；客户端改判 effect 加的 attribute modifier。
		var move = user.getAttribute(Attributes.MOVEMENT_SPEED);
		if (move != null && move.getModifier(MechMobileEffect.UUID) != null) return true;
		var atk = user.getAttribute(Attributes.ATTACK_DAMAGE);
		return atk != null && atk.getModifier(MechForceEffect.UUID) != null;
	}

	@Override
	public int getPullTime(LivingEntity user) {
		int ans = super.getPullTime(user);
		return isSteamPowered(user) ? Math.max(1, ans / 3) : ans;
	}

	@Override
	public SoundEvent getShootSound() {
		return SoundEvents.CROSSBOW_SHOOT;
	}

	@Override
	public int getShootCooldown(ItemStack stack) {
		return 4;
	}

	/** 默认 5 发。 */
	@Override
	public int getBaseShoot(ItemStack stack) {
		return 5;
	}

	/** 每级多重射击 +3 发（默认 5 → 多重射击 I 为 8 发）。 */
	@Override
	public int getMultishotBonus() {
		return 3;
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> list, TooltipFlag flag) {
		// super 先给出“只对大型傀儡生效”与弓的固有数值，保证它永远在最上面
		super.appendHoverText(stack, level, list, flag);
		list.add(MGLangData.MECHANICAL_ENGINE_BOOST.get(Component.translatable(CreateCompatRegistry.BODY.get().getDescriptionId())
				.withStyle(ChatFormatting.LIGHT_PURPLE)));
	}

	@Override
	public @Nullable ResourceLocation getModelForHand(InteractionHand hand) {
		return hand == InteractionHand.MAIN_HAND ? GolemModelPaths.BRASS_CROSSBOW_MAINHAND : GolemModelPaths.BRASS_CROSSBOW_OFFHAND;
	}

	@Override
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(BrassCrossbowBEWLR.EXTENSIONS);
	}

}
