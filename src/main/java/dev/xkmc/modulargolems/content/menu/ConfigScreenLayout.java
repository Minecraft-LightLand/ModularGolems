package dev.xkmc.modulargolems.content.menu;

/** 配置界面（通用配置 / 参数配置 / 拾取升级 / 攻击目标）共用的布局常量。统一改这里就能让四个界面保持一致。 */
public final class ConfigScreenLayout {

	private ConfigScreenLayout() {
	}

	/** 左右边距：按钮 / 输入框距界面边缘各留 7。 */
	public static final int MARGIN = 7;
	/** 每页配置项数量。 */
	public static final int PAGE_SIZE = 4;
	/** 配置项行距 / 首行起始偏移 / 行高（通用配置与参数配置共用）。 */
	public static final int ROW_STEP = 19;
	public static final int FIRST_ROW = 38;
	public static final int ROW_HEIGHT = 16;
	/** 参数配置页的标签列宽（输入框在标签右侧）。 */
	public static final int LABEL_WIDTH = 126;
	/** 翻页按钮：尺寸 11、水平间距 13，左按钮统一在 left+145。 */
	public static final int PAGE_BTN_X = 145;
	public static final int PAGE_BTN_SIZE = 11;
	public static final int PAGE_BTN_STEP = 13;
	/** 通用配置 / 参数配置页的翻页按钮 Y。 */
	public static final int CONFIG_PAGE_BTN_Y = 114;
	/** 拾取升级页翻页按钮 Y（top+71）与「当前状态」文字 Y（top+84）。 */
	public static final int ITEM_PAGE_BTN_Y = 94;
	/** 攻击目标页翻页按钮 Y（top+79）。 */
	public static final int TARGET_PAGE_BTN_Y = 102;
	/** 拾取升级 / 攻击目标页「当前状态」文字 Y（top+84）。 */
	public static final int STATE_Y = 17;
	/** 「当前状态」两行文字：第一行偏移（相对 titleLabelY）与行距。 */
	public static final int STATE_HEAD_Y = 11;
	public static final int STATE_LINE_GAP = 10;
	/** 拾取升级 / 巡逻配置页「重置」文字的 Y（相对 top，与原按钮位置一致）。 */
	public static final int RESET_TEXT_Y = 17;
	/** 自绘文字「重置」的命中高度（与攻击目标页的两行重置一致）。 */
	public static final int RESET_TEXT_H = 13;
	/** 巡逻配置页路线预览框的上下边界（相对 top）与内边距。 */
	public static final int ROUTE_TOP = 38;
	public static final int ROUTE_BOTTOM = 104;
	public static final int ROUTE_PAD = 6;

}
