package dev.xkmc.modulargolems.compat.materials.goety.revelation;

import com.Polarice3.Goety.common.effects.GoetyEffects;
import com.Polarice3.Goety.utils.SEHelper;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import com.tterrag.registrate.util.entry.ItemEntry;
import dev.xkmc.l2damagetracker.contents.attack.AttackCache;
import dev.xkmc.l2damagetracker.contents.attack.DamageModifier;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.metalgolem.MetalGolemEntity;
import dev.xkmc.modulargolems.content.item.equipments.IAttackListenerWeapon;
import dev.xkmc.modulargolems.content.item.equipments.MetalGolemWeaponItem;
import dev.xkmc.modulargolems.init.ModularGolems;
import dev.xkmc.modulargolems.init.data.MGLangData;
import dev.xkmc.modulargolems.init.data.MGTagGen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.generators.ItemModelBuilder;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.client.model.generators.loaders.SeparateTransformsModelBuilder;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import static dev.xkmc.modulargolems.init.ModularGolems.REGISTRATE;

public class ApollyonSword extends MetalGolemWeaponItem implements IAttackListenerWeapon {

	public ApollyonSword(Properties properties, int attackDamage, double percentAttack, float range, float sweep) {
		super(properties, attackDamage, percentAttack, range, sweep);
	}

	@Override
	public void onTick(MetalGolemEntity e, ItemStack stack, InteractionHand hand) {
		long prevTime = stack.getOrCreateTag().getLong("DashAttackTimeStamp");
		if (e.level().getGameTime() < prevTime) return;
		var target = e.getTarget();
		if (target == null) return;
		if (!e.meleeGoal.canReachTarget(target) && e.meleeGoal.isTimeToAttack()) {
			stack.getOrCreateTag().putLong("DashAttackTimeStamp", e.level().getGameTime() + 200);
			Vec3 diff = target.position().subtract(e.position());
			diff = diff.normalize().scale(2);
			if (diff.y <= 0.2) {
				diff = diff.add(0.0F, 0.2, 0.0F);
			}
			e.setDeltaMovement(diff);
			e.hasImpulse = true;
		}
	}

	@Override
	public void onAttack(AttackCache cache, DamageSource source, MetalGolemEntity e, ItemStack stack) {
		var target = cache.getAttackTarget();
		target.invulnerableTime = 0;
		float hp = target.getHealth();
		var tag = stack.getOrCreateTag();
		var id = target.getUUID();
		if (tag.hasUUID("TargetUUID")) {
			var old = tag.getUUID("TargetUUID");
			if (old.equals(id))
				hp = Math.min(hp, tag.getFloat("TargetHealth"));
		}
		tag.putUUID("TargetUUID", id);
		tag.putFloat("TargetHealth", hp);
		target.addEffect(new MobEffectInstance(GoetyEffects.CURSED.get(), 60, 0), e);
	}

	@Override
	public void onDamage(AttackCache cache, DamageSource source, MetalGolemEntity e, ItemStack stack) {
		float diff = cache.getAttackTarget().getHealth() - stack.getOrCreateTag().getFloat("TargetHealth");
		var dmg = Math.max(
				e.getAttributeValue(Attributes.ATTACK_DAMAGE),
				Math.max(cache.getPreDamageOriginal(), cache.getPreDamage()));
		var dmg2 = Math.max(dmg, Math.sqrt(dmg * cache.getAttackTarget().getMaxHealth()));
		cache.addDealtModifier(DamageModifier.nonlinearMiddle(81, x -> {
			var ans = Math.max(x, (float) dmg2) + Math.max(diff, 0);
			if (e.getOwner() != null)
				SEHelper.increaseSouls(e.getOwner(), (int) ans);
			return ans;
		}));

	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> list, TooltipFlag flag) {
		super.appendHoverText(stack, level, list, flag);
		list.add(MGLangData.APOCALYPTIUM_SWORD.get().withStyle(ChatFormatting.GOLD));
		list.add(MGLangData.APOCALYPTIUM_DASH.get().withStyle(ChatFormatting.GOLD));
	}

	/**
	 * 星辰之怒的三档外观：随「神金傀儡装备」的穿戴件数切换贴图。
	 * <p>
	 * 0 件 = 基础贴图；1~3 件 = 半充能；4 件（全套）= 充能。
	 * 之所以挂在装备件数而不是蓄力状态上：这把剑是纯近战武器（{@code MetalGolemWeaponItem}），
	 * 没有蓄力动作，只有「傀儡穿了整套神金装备」才有意义。
	 */
	public static float getAppearanceState(@Nullable LivingEntity user) {
		if (!(user instanceof AbstractGolemEntity<?, ?> golem)) return 0;
		int count = 0;
		for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			ItemStack armor = golem.getItemBySlot(slot);
			if (armor.getItem() instanceof ApollyonArmorItem) count++;
		}
		if (count >= 4) return 1.0F;
		return count > 0 ? 0.5F : 0.0F;
	}

	public static final ResourceLocation APPEARANCE_PROPERTY = ModularGolems.loc("apocalyptium_armor");

	public static ItemEntry<ApollyonSword> buildItem(String id) {
		return REGISTRATE.item(id, p -> new ApollyonSword(p.stacksTo(1).fireResistant(),
						0, 1, 2, 2))
				.model((ctx, pvd) -> {
					// 三档外观：无神金装备 / 部分神金装备 / 全套神金装备。
					// 每档都是一个独立的 separate_transforms 模型（3D 本体 + GUI 平面图标），
					// 由 item_properties 谓词 apocalyptium_armor 在 0 / 0.5 / 1 之间切换。
					String name = ctx.getName();
					ItemModelBuilder half = variant(pvd, name + "_half", name + "_half_charged");
					ItemModelBuilder full = variant(pvd, name + "_full", name + "_charged");
					ItemModelBuilder base = variant(pvd, name, name);
					base.override().predicate(APPEARANCE_PROPERTY, 0.5F).model(half).end()
							.override().predicate(APPEARANCE_PROPERTY, 1.0F).model(full).end();
				})
				.defaultLang().register();
	}

	/**
	 * 生成一档外观的完整物品模型：3D 本体（{@code custom/stellar_apocalypse} + 指定贴图）
	 * 加上 GUI 视角的平面图标。
	 *
	 * @param modelName 该档模型的名字（决定 json 文件名）
	 * @param texture   贴图名（{@code item/equipments/} 下的文件名，不含扩展名）
	 */
	private static ItemModelBuilder variant(RegistrateItemModelProvider pvd, String modelName, String texture) {
		ItemModelBuilder ans = pvd.getBuilder(modelName);
		ans.guiLight(BlockModel.GuiLight.FRONT)
				.customLoader(SeparateTransformsModelBuilder::begin)
				.base(new ItemModelBuilder(null, pvd.existingFileHelper)
						.parent(new ModelFile.UncheckedModelFile(ModularGolems.loc("custom/stellar_apocalypse")))
						.texture("tex", GRCompatRegistry.grLoc("item/equipments/" + texture)))
				.perspective(ItemDisplayContext.GUI, new ItemModelBuilder(null, pvd.existingFileHelper)
						.parent(pvd.getExistingFile(pvd.mcLoc("item/generated")))
						.texture("layer0", GRCompatRegistry.grLoc("item/equipments/stellar_apocalypse_icon")));
		return ans;
	}
}
