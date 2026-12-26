package dev.xkmc.modulargolems.compat.maid;

import com.github.tartaricacid.touhoulittlemaid.client.gui.sound.MaidSoundPackGui;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.util.EntityCacheUtil;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.humanoid.HumanoidGolemEntity;
import dev.xkmc.modulargolems.init.ModularGolems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import java.util.Objects;
import java.util.concurrent.ExecutionException;

import static com.github.tartaricacid.touhoulittlemaid.util.EntityCacheUtil.clearMaidDataResidue;

/**
 * 复用 TLM 的女仆音效包界面（带音效预览、翻页布局）给傀儡选音效包。
 * <p>
 * TLM 的界面向 EntityMaid 读写 soundPackId，这里拿一个临时的 EntityMaid 代理，
 * 音效包一旦在界面上被应用，就把结果同步到傀儡身上。
 */
public class GolemMaidSoundGui extends MaidSoundPackGui {

	private final AbstractGolemEntity<?, ?> golem;
	private final EntityMaid proxy;
	private final Screen back;

	private GolemMaidSoundGui(AbstractGolemEntity<?, ?> golem, EntityMaid proxy, Screen back) {
		super(proxy);
		this.golem = golem;
		this.proxy = proxy;
		this.back = back;
	}

	public static void open(AbstractGolemEntity<?, ?> golem, Screen back) {
		Level level = Minecraft.getInstance().level;
		if (level == null) return;
		EntityMaid proxy;
		try {
			proxy = (EntityMaid) EntityCacheUtil.ENTITY_CACHE.get(EntityMaid.TYPE, () -> {
				Entity e = EntityMaid.TYPE.create(level);
				return Objects.requireNonNullElseGet(e, () -> new EntityMaid(level));
			});
		} catch (ExecutionException | ClassCastException e) {
			return;
		}
		clearMaidDataResidue(proxy, false);
		proxy.setSoundPackId(golem.getSoundPackId());
		proxy.setId(golem.getId());
		var player = Minecraft.getInstance().player;
		if (player != null) proxy.setPos(player.getX(), player.getY(), player.getZ());
		Minecraft.getInstance().setScreen(new GolemMaidSoundGui(golem, proxy, back));
	}

	@Override
	public void tick() {
		super.tick();
		sync();
	}

	@Override
	public void onClose() {
		sync();
		if (back != null) {
			Minecraft.getInstance().setScreen(back);
			return;
		}
		super.onClose();
	}

	private void sync() {
		String id = proxy.getSoundPackId();
		if (!id.equals(golem.getSoundPackId())) {
			golem.setSoundPackId(id);
			String modelId = golem instanceof HumanoidGolemEntity human ? human.getMaidModelId() : null;
			ModularGolems.HANDLER.toServer(SetMaidModelToServer.of(golem.getId(), modelId, id));
		}
	}

}
