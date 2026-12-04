package dev.xkmc.modulargolems.compat.materials.eeeab;

import com.eeeab.eeeabsmobs.EEEABMobs;
import com.eeeab.eeeabsmobs.sever.init.EntityInit;
import com.tterrag.registrate.providers.RegistrateLangProvider;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import dev.xkmc.l2library.serial.config.ConfigDataProvider;
import dev.xkmc.modulargolems.compat.materials.common.ModDispatch;
import dev.xkmc.modulargolems.init.loot.MGGLMGen;
import net.minecraft.data.DataGenerator;
import org.jetbrains.annotations.Nullable;

public class EEEABDispatch extends ModDispatch {

	public static final String MODID = EEEABMobs.MOD_ID;

	public EEEABDispatch() {
		super(() -> EEEABClient::new);
		EEEABCompatRegistry.register();
	}

	@Override
	protected void genLang(RegistrateLangProvider pvd) {
		pvd.add("golem_material." + MODID + ".realm", "Realm");
	}

	@Override
	public void genRecipe(RegistrateRecipeProvider pvd) {
		EEEABProxy.genRecipe(pvd);
	}

	@Override
	public @Nullable ConfigDataProvider getDataGen(DataGenerator gen) {
		return new EEEABConfigGen(gen);
	}

	/**
	 * 斩铁巨斧名单：金属傀儡手持斩铁巨斧击杀界域戍卫时，掉落界域材质的傀儡部件。
	 * <p>
	 * 与灾变 {@code CataDispatch} 同一写法：可直接引用 mod 的实体注册类。
	 * eeeab 没有 {@code ModEntities}，实体都注册在 {@code EntityInit} 里。
	 */
	@Override
	public void genLootModifier(MGGLMGen pvd) {
		pvd.drop(MODID, EntityInit.REALM_WARDEN.get(), "realm");
	}

}
