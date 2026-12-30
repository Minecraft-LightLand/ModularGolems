package dev.xkmc.modulargolems.content.menu.path;

import dev.xkmc.modulargolems.content.item.card.PathRecordCard;
import dev.xkmc.modulargolems.content.menu.ConfigScreenLayout;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 巡逻路线预览的 3D 轨道视图。
 * 左键拖拽旋转，右键或 Shift+左键拖拽平移，滚轮缩放，中键重置视角。
 */
public final class PathRouteView {

	private static final double DEFAULT_YAW = -35.0;
	private static final double DEFAULT_PITCH = 45.0;
	private static final double MIN_PITCH = -89.0;
	private static final double MAX_PITCH = 89.0;
	private static final double MIN_ZOOM = 0.25;
	private static final double MAX_ZOOM = 8.0;
	private static final double ROTATE_SPEED = 0.6;
	private static final double MAX_SCALE = 6.0;

	private static double yaw = DEFAULT_YAW;
	private static double pitch = DEFAULT_PITCH;
	private static double zoom = 1.0;
	private static double panX;
	private static double panY;

	private PathRouteView() {
	}

	public static void reset() {
		yaw = DEFAULT_YAW;
		pitch = DEFAULT_PITCH;
		zoom = 1.0;
		panX = 0;
		panY = 0;
	}

	public static void rotate(double dx, double dy) {
		yaw -= dx * ROTATE_SPEED;
		pitch = Math.max(MIN_PITCH, Math.min(MAX_PITCH, pitch + dy * ROTATE_SPEED));
	}

	public static void pan(double dx, double dy) {
		panX += dx;
		panY += dy;
	}

	public static void zoom(double delta) {
		zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, zoom * Math.pow(1.15, delta)));
	}

	private record ScreenPoint(int index, double sx, double sy, double depth,
							   double wx, double wy, double wz) {
	}

	public static void render(GuiGraphics g, Font font, int x0, int y0, int x1, int y1,
							  List<PathRecordCard.Pos> list) {
		g.fill(x0, y0, x1, y1, 0x80000000);
		g.fill(x0, y0, x1, y0 + 1, 0xFF8B8B8B);
		g.fill(x0, y1 - 1, x1, y1, 0xFF8B8B8B);
		g.fill(x0, y0, x0 + 1, y1, 0xFF8B8B8B);
		g.fill(x1 - 1, y0, x1, y1, 0xFF8B8B8B);
		if (list.isEmpty()) {
			drawGizmo(g, font, x1, y0);
			return;
		}

		double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE;
		double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
		double minZ = Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
		for (var p : list) {
			var bp = p.pos();
			double px = bp.getX() + 0.5;
			double py = bp.getY() + 0.5;
			double pz = bp.getZ() + 0.5;
			minX = Math.min(minX, px);
			maxX = Math.max(maxX, px);
			minY = Math.min(minY, py);
			maxY = Math.max(maxY, py);
			minZ = Math.min(minZ, pz);
			maxZ = Math.max(maxZ, pz);
		}
		double cx = (minX + maxX) / 2.0;
		double cy = (minY + maxY) / 2.0;
		double cz = (minZ + maxZ) / 2.0;

		double yawRad = Math.toRadians(yaw);
		double pitchRad = Math.toRadians(pitch);
		double cyaw = Math.cos(yawRad), syaw = Math.sin(yawRad);
		double cpit = Math.cos(pitchRad), spit = Math.sin(pitchRad);

		// 用包围球半径算固定比例，旋转时视野不会跳动
		double radius = 2.0;
		for (var p : list) {
			var bp = p.pos();
			double dx = bp.getX() + 0.5 - cx;
			double dy = bp.getY() + 0.5 - cy;
			double dz = bp.getZ() + 0.5 - cz;
			radius = Math.max(radius, Math.sqrt(dx * dx + dy * dy + dz * dz));
		}
		double availW = (x1 - x0) - 2.0 * ConfigScreenLayout.ROUTE_PAD;
		double availH = (y1 - y0) - 2.0 * ConfigScreenLayout.ROUTE_PAD;
		double scale = Math.min(Math.min(availW, availH) / (2.0 * radius * 1.15), MAX_SCALE) * zoom;
		double ox = (x0 + x1) / 2.0 + panX;
		double oy = (y0 + y1) / 2.0 + panY;

		g.enableScissor(x0 + 1, y0 + 1, x1 - 1, y1 - 1);

		// 地面网格（落在最低点所在高度）
		double groundY = minY;
		double span = Math.max(maxX - minX, maxZ - minZ);
		double step = 16.0;
		while (span / step > 12) step *= 2;
		while (step > 4 && span / step < 2) step /= 2;
		double half = span / 2 + step;
		double gx0 = Math.floor((cx - half) / step) * step;
		double gx1 = Math.ceil((cx + half) / step) * step;
		double gz0 = Math.floor((cz - half) / step) * step;
		double gz1 = Math.ceil((cz + half) / step) * step;
		for (double gx = gx0; gx <= gx1 + 1e-6; gx += step) {
			drawWorldLine(g, cx, cy, cz, cyaw, syaw, cpit, spit, scale, ox, oy,
					gx, groundY, gz0, gx, groundY, gz1, 0x28FFFFFF, x0, y0, x1, y1);
		}
		for (double gz = gz0; gz <= gz1 + 1e-6; gz += step) {
			drawWorldLine(g, cx, cy, cz, cyaw, syaw, cpit, spit, scale, ox, oy,
					gx0, groundY, gz, gx1, groundY, gz, 0x28FFFFFF, x0, y0, x1, y1);
		}

		// 每个点到地面的垂线，帮助判断高度差
		for (var p : list) {
			var bp = p.pos();
			double px = bp.getX() + 0.5;
			double py = bp.getY() + 0.5;
			double pz = bp.getZ() + 0.5;
			drawWorldLine(g, cx, cy, cz, cyaw, syaw, cpit, spit, scale, ox, oy,
					px, groundY, pz, px, py, pz, 0x50FFFFFF, x0, y0, x1, y1);
		}

		List<ScreenPoint> pts = new ArrayList<>();
		for (int i = 0; i < list.size(); i++) {
			var bp = list.get(i).pos();
			double px = bp.getX() + 0.5;
			double py = bp.getY() + 0.5;
			double pz = bp.getZ() + 0.5;
			double[] pr = project(px, py, pz, cx, cy, cz, cyaw, syaw, cpit, spit, scale, ox, oy);
			pts.add(new ScreenPoint(i, pr[0], pr[1], pr[2], px, py, pz));
		}

		// 按深度从远到近画连线
		List<int[]> segs = new ArrayList<>();
		for (int i = 0; i < pts.size(); i++) {
			if (pts.size() < 2) break;
			segs.add(new int[]{i, (i + 1) % pts.size()});
		}
		segs.sort(Comparator.comparingDouble(s -> (pts.get(s[0]).depth + pts.get(s[1]).depth) / 2.0));
		for (var s : segs) {
			var a = pts.get(s[0]);
			var b = pts.get(s[1]);
			double dist = Math.sqrt(
					(a.wx - b.wx) * (a.wx - b.wx) +
					(a.wy - b.wy) * (a.wy - b.wy) +
					(a.wz - b.wz) * (a.wz - b.wz));
			int color = dist > 16 ? 0xFFFF5F5F : 0xFF7FCDE0;
			drawLine(g, (int) Math.round(a.sx), (int) Math.round(a.sy),
					(int) Math.round(b.sx), (int) Math.round(b.sy), color, x0, y0, x1, y1);
		}

		// 按深度从远到近画点，近处的点盖在上面
		List<ScreenPoint> sorted = new ArrayList<>(pts);
		sorted.sort(Comparator.comparingDouble(p -> p.depth));
		for (var p : sorted) {
			int sx = (int) Math.round(p.sx);
			int sy = (int) Math.round(p.sy);
			if (sx < x0 - 2 || sx > x1 + 2 || sy < y0 - 2 || sy > y1 + 2) continue;
			int color = p.index == 0 ? 0xFF7FFF7F : 0xFF7FCDE0;
			g.fill(sx - 2, sy - 2, sx + 3, sy + 3, 0xC0101010);
			g.fill(sx - 1, sy - 1, sx + 2, sy + 2, color);
		}

		g.disableScissor();
		drawGizmo(g, font, x1, y0);
	}

	private static double[] project(double px, double py, double pz,
									double cx, double cy, double cz,
									double cyaw, double syaw, double cpit, double spit,
									double scale, double ox, double oy) {
		double dx = px - cx;
		double dy = py - cy;
		double dz = pz - cz;
		double rx = dx * cyaw - dz * syaw;
		double rz = dx * syaw + dz * cyaw;
		double sx = ox + rx * scale;
		double sy = oy + (rz * spit - dy * cpit) * scale;
		double depth = dy * spit + rz * cpit;
		return new double[]{sx, sy, depth};
	}

	private static void drawWorldLine(GuiGraphics g,
									  double cx, double cy, double cz,
									  double cyaw, double syaw, double cpit, double spit,
									  double scale, double ox, double oy,
									  double ax, double ay, double az,
									  double bx, double by, double bz,
									  int color, int x0, int y0, int x1, int y1) {
		double[] a = project(ax, ay, az, cx, cy, cz, cyaw, syaw, cpit, spit, scale, ox, oy);
		double[] b = project(bx, by, bz, cx, cy, cz, cyaw, syaw, cpit, spit, scale, ox, oy);
		drawLine(g, (int) Math.round(a[0]), (int) Math.round(a[1]),
				(int) Math.round(b[0]), (int) Math.round(b[1]), color, x0, y0, x1, y1);
	}

	private static void drawLine(GuiGraphics g, int x0, int y0, int x1, int y1, int color,
								 int cx0, int cy0, int cx1, int cy1) {
		int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
		if (steps == 0) {
			if (x0 >= cx0 && x0 < cx1 && y0 >= cy0 && y0 < cy1) {
				g.fill(x0, y0, x0 + 1, y0 + 1, color);
			}
			return;
		}
		for (int i = 0; i <= steps; i++) {
			int x = (int) Math.round(x0 + (x1 - x0) * (i / (double) steps));
			int y = (int) Math.round(y0 + (y1 - y0) * (i / (double) steps));
			if (x >= cx0 && x < cx1 && y >= cy0 && y < cy1) {
				g.fill(x, y, x + 1, y + 1, color);
			}
		}
	}

	/** 右上角方向指示：X 红、Y 绿、Z 蓝，N 为北（世界 -Z）。 */
	private static void drawGizmo(GuiGraphics g, Font font, int x1, int y0) {
		double yawRad = Math.toRadians(yaw);
		double pitchRad = Math.toRadians(pitch);
		double cyaw = Math.cos(yawRad), syaw = Math.sin(yawRad);
		double cpit = Math.cos(pitchRad), spit = Math.sin(pitchRad);
		int ox = x1 - 18;
		int oy = y0 + 16;
		int len = 8;
		drawAxis(g, font, "X", ox, oy, len * cyaw, len * syaw * spit, 0xFFFF6B6B);
		drawAxis(g, font, "Y", ox, oy, 0, -len * cpit, 0xFF7FFF7F);
		drawAxis(g, font, "Z", ox, oy, -len * syaw, len * cyaw * spit, 0xFF6B9BFF);
		if (Math.abs(cpit) > 0.15) {
			int nx = (int) Math.round(ox + len * 1.25 * syaw);
			int ny = (int) Math.round(oy - len * 1.25 * cyaw * spit);
			g.drawString(font, "N", nx - 3, ny - 4, 0xFFFFFFFF, false);
		}
	}

	private static void drawAxis(GuiGraphics g, Font font, String label,
								 int ox, int oy, double dx, double dy, int color) {
		int ex = (int) Math.round(ox + dx);
		int ey = (int) Math.round(oy + dy);
		drawLine(g, ox, oy, ex, ey, color, Integer.MIN_VALUE / 2, Integer.MIN_VALUE / 2, Integer.MAX_VALUE / 2, Integer.MAX_VALUE / 2);
		g.drawString(font, label, ex + (dx >= 0 ? 2 : -7), ey - 4, color, false);
	}

}
