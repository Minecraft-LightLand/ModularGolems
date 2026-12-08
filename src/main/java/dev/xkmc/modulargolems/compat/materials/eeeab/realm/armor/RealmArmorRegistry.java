package dev.xkmc.modulargolems.compat.materials.eeeab.realm.armor;

import com.tterrag.registrate.util.entry.ItemEntry;
import dev.xkmc.modulargolems.compat.materials.eeeab.EEEABDispatch;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;

/**
 * 界域盔甲三件套。注册在本模组的 compat registry 里，而不是 GolemItems ——
 * 它们只在 eeeabsmobs 加载时存在。
 * <p>
 * 属性照末影守卫盔甲：防御 14 / 18 / 10，韧性 8，击退抗性 0.3。
 */
public class RealmArmorRegistry {

	public static final ItemEntry<RealmArmorItem> REALM_HELMET;
	public static final ItemEntry<RealmArmorItem> REALM_CHESTPLATE;
	public static final ItemEntry<RealmArmorItem> REALM_SHINGUARD;

	static {
		REALM_HELMET = ModularGolems.REGISTRATE.item("realm_helmet", p -> new RealmArmorItem(p.stacksTo(1),
						ArmorItem.Type.HELMET, 14, 8, 0.3F, RealmArmorPaths.REALM_HELMETS))
				.model((ctx, pvd) -> pvd.generated(ctx, eeeabLoc("item/equipments/" + ctx.getName())))
				.lang("Realm Golem Helmet").register();
		REALM_CHESTPLATE = ModularGolems.REGISTRATE.item("realm_chestplate", p -> new RealmArmorItem(p.stacksTo(1),
						ArmorItem.Type.CHESTPLATE, 18, 8, 0.3F, RealmArmorPaths.REALM_CHESTPLATES))
				.model((ctx, pvd) -> pvd.generated(ctx, eeeabLoc("item/equipments/" + ctx.getName())))
				.lang("Realm Golem Chestplate").register();
		REALM_SHINGUARD = ModularGolems.REGISTRATE.item("realm_shinguard", p -> new RealmArmorItem(p.stacksTo(1),
						ArmorItem.Type.LEGGINGS, 10, 8, 0.3F, RealmArmorPaths.REALM_LEGGINGS))
				.model((ctx, pvd) -> pvd.generated(ctx, eeeabLoc("item/equipments/" + ctx.getName())))
				.lang("Realm Golem Shinguard").register();
	}

	/** 界域联动物品贴图都在 {@code eeeabsmobs} 命名空间下。 */
	public static ResourceLocation eeeabLoc(String id) {
		return new ResourceLocation(EEEABDispatch.MODID, id);
	}

	public static void register() {
	}

}
