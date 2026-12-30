package dev.xkmc.modulargolems.content.menu.ghost;

import dev.xkmc.l2serial.network.SerialPacketBase;
import dev.xkmc.l2serial.serialization.SerialClass;
import dev.xkmc.modulargolems.content.menu.filter.ItemConfigMenu;
import dev.xkmc.modulargolems.content.menu.target.TargetConfigMenu;
import net.minecraftforge.network.NetworkEvent;

/** 过滤器界面翻页：把客户端翻到的页码告诉服务端菜单（服务端 click 的 slot 映射要用同一页）。 */
@SerialClass
public class SetFilterPageToServer extends SerialPacketBase {

	@SerialClass.SerialField
	public int page;

	@Deprecated
	public SetFilterPageToServer() {

	}

	public SetFilterPageToServer(int page) {
		this.page = page;
	}

	@Override
	public void handle(NetworkEvent.Context context) {
		var sender = context.getSender();
		if (sender == null) return;
		if (sender.containerMenu instanceof TargetConfigMenu menu) menu.setPage(page);
		else if (sender.containerMenu instanceof ItemConfigMenu menu) menu.setPage(page);
	}

}
