package dev.xkmc.modulargolems.compat.materials.eeeab;

import com.eeeab.eeeabsmobs.EEEABMobs;
import com.eeeab.eeeabsmobs.sever.init.EntityInit;
import com.tterrag.registrate.providers.RegistrateLangProvider;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;
import dev.xkmc.l2library.serial.config.ConfigDataProvider;
import dev.xkmc.modulargolems.compat.materials.common.ModDispatch;
import dev.xkmc.modulargolems.init.loot.MGGLMGen;
import net.minecraft.data.DataGenerator;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

public class EEEABDispatch extends ModDispatch {

	public static final String MODID = EEEABMobs.MOD_ID;

	public EEEABDispatch() {
		super(() -> EEEABClient::new);
		EEEABCompatRegistry.register();
		// 湮灭激光预警期的蓄力特效：只在客户端、且仅当本 mod 加载时注册（EEEABDispatch 只在 eeeab 加载时创建）。
		DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MinecraftForge.EVENT_BUS.addListener(MGGuardianLaserClient::onClientTick));
	}

	@Override
	protected void genLang(RegistrateLangProvider pvd) {
		pvd.add("golem_material." + MODID + ".realm", "Realm");
	}

	@Override
	public void genRecipe(RegistrateRecipeProvider pvd) {
		EEEABRecipeGen.genRecipe(pvd);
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
