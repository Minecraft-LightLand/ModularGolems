package dev.xkmc.modulargolems.content.menu.wheel;

import dev.xkmc.l2serial.network.SerialPacketBase;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.modulargolems.content.entity.common.AbstractGolemEntity;
import dev.xkmc.modulargolems.content.entity.mode.GolemMode;
import dev.xkmc.modulargolems.content.entity.mode.GolemModes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

@SerialClass
public class GolemSetModeToServer extends SerialPacketBase {

	public static GolemSetModeToServer of(AbstractGolemEntity<?, ?> golem, int mode) {
		var ans = new GolemSetModeToServer();
		ans.golem = golem.getId();
		ans.mode = mode;
		return ans;
	}

	@SerialClass.SerialField
	public int golem, mode;

	@Override
	public void handle(NetworkEvent.Context context) {
		var player = context.getSender();
		if (player == null) return;
		var e = player.level().getEntity(golem);
		if (!(e instanceof AbstractGolemEntity<?, ?> golem)) return;
		if (mode < 0 || mode >= GolemModes.LIST.size()) return;
		var m = GolemModes.LIST.get(mode);
		if (!golem.canWandModify(player)) return;
		applyMode(golem, mode, m);
	}

	/**
	 * 把模式应用到<b>整条骑乘链</b>：先沿 {@code getVehicle()} 找到最顶层的坐骑，
	 * 再向下广播给它的全部（间接）乘客。
	 * <p>
	 * 这样无论是骑在别的傀儡身上还是被别人骑着，改任意一个的模式都会同步到所有成员，
	 * 不会出现「坐骑跟随、乘客停留」这种自相矛盾的组合。
	 */
	private static void applyMode(AbstractGolemEntity<?, ?> golem, int mode, GolemMode m) {
		AbstractGolemEntity<?, ?> root = golem;
		// 向上找到最顶层坐骑（可能是多层叠罗汉）。
		while (root.getVehicle() instanceof AbstractGolemEntity<?, ?> up) {
			root = up;
		}
		// 坐标语义的模式（停留/守卫/游荡）用同一个锚点，也就是玩家真正在操作的那个傀儡的位置。
		// 逐个取各自的 blockPosition() 会让同一条链上的成员各自站一个点，散成一圈。
		BlockPos pos = m.hasPos() ? root.blockPosition() : BlockPos.ZERO;
		setModeRecursive(root, mode, m, pos);
	}

	private static void setModeRecursive(AbstractGolemEntity<?, ?> golem, int mode, GolemMode m, BlockPos pos) {
		golem.setMode(mode, pos);
		for (Entity e : golem.getPassengers()) {
			if (e instanceof AbstractGolemEntity<?, ?> p) setModeRecursive(p, mode, m, pos);
		}
	}

}
