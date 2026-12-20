package dev.modmind.unbound_mega.client;

import dev.modmind.unbound_mega.compat.unbound.UnboundLiveUi;
import static dev.modmind.unbound_mega.compat.unbound.UnboundLiveUi.*;
import dev.modmind.unbound_mega.machine.CosmosNetwork.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Interactive 3D Tactical Holographic Power-Grid Screen for the Dyson High-Energy Ray Receiver.
 * Supports 48-block spherical 3D orbit/zoom inspection, direct 3D node picking,
 * per-machine wireless connect/disconnect toggling, mode switching, and beam visibility control.
 */
public final class RayGridScreen extends Screen {
    private static final float VP_X = 96f, VP_Y = 264f, VP_W = 1130f, VP_H = 736f;
    private static final float VP_CX = VP_X + VP_W * 0.5f, VP_CY = VP_Y + VP_H * 0.53f;
    private static final float PANEL_X = 1254f, PANEL_Y = 264f, PANEL_W = 574f, PANEL_H = 736f;
    private static final String[] MODE_LABELS = {"全部FE科技", "仅巨构设施", "仅线缆输出"};

    private record Node(long pos, int dx, int dy, int dz, double dist, String name,
                        int energy, int maxEnergy, boolean connected, boolean blocked, boolean mega) {}
    private record Projected(Node node, float sx, float sy, float depth, float baseSx, float baseSy) {}

    private final UnboundLiveUi ui = new UnboundLiveUi();
    private RayGridSyncPayload snapshot;
    private List<Node> nodes = List.of();
    private long selectedPos = Long.MIN_VALUE;
    private double yaw = 0.65, pitch = 0.52, zoom = 1.0;
    private boolean dragging;
    private double lastDragX, lastDragY;
    private int scroll, tickCount;
    private long lastClickPos = Long.MIN_VALUE;
    private long lastClickMs;
    private List<Projected> projectedCache = List.of();

    public RayGridScreen(RayGridSyncPayload packet) {
        super(Component.literal("戴森无线电网终端"));
        update(packet);
    }

    static void receive(RayGridSyncPayload msg) {
        var mc = Minecraft.getInstance();
        if (!msg.data().getBoolean("refresh")) {
            mc.setScreen(new RayGridScreen(msg));
        } else if (mc.screen instanceof RayGridScreen screen && screen.snapshot.pos().equals(msg.pos())) {
            screen.update(msg);
        }
    }

    private void update(RayGridSyncPayload packet) {
        this.snapshot = packet;
        var list = new ArrayList<Node>();
        var raw = packet.data().getList("nodes", Tag.TAG_COMPOUND);
        for (int i = 0; i < raw.size(); i++) {
            var n = raw.getCompound(i);
            list.add(new Node(
                    n.getLong("pos"), n.getInt("dx"), n.getInt("dy"), n.getInt("dz"),
                    n.getDouble("dist"), n.getString("name"),
                    n.getInt("energy"), n.getInt("maxEnergy"),
                    n.getBoolean("connected"), n.getBoolean("blocked"), n.getBoolean("mega")));
        }
        this.nodes = list;
        if (selectedPos != Long.MIN_VALUE && nodes.stream().noneMatch(n -> n.pos == selectedPos)) {
            selectedPos = nodes.isEmpty() ? Long.MIN_VALUE : nodes.getFirst().pos;
        } else if (selectedPos == Long.MIN_VALUE && !nodes.isEmpty()) {
            selectedPos = nodes.getFirst().pos;
        }
    }

    private void sendAction(int action, long targetPos) {
        PacketDistributor.sendToServer(new RayGridActionPayload(snapshot.pos(), action, targetPos));
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void tick() {
        if (++tickCount % 20 == 0) sendAction(5, 0L);
    }

    @Override public void removed() {
        ui.close();
        super.removed();
    }

    private float[] project(double wx, double wy, double wz) {
        double cy = Math.cos(yaw), sy = Math.sin(yaw);
        double cp = Math.cos(pitch), sp = Math.sin(pitch);
        double rx = wx * cy - wz * sy;
        double rz = wx * sy + wz * cy;
        double ry = wy * cp - rz * sp;
        double dz = wy * sp + rz * cp;
        double camDist = 115.0 / zoom;
        double persp = camDist / Math.max(24.0, camDist + dz);
        float scale = (float)(8.6 * zoom * persp);
        return new float[]{VP_CX + (float)(rx * scale), VP_CY - (float)(ry * scale), (float)dz};
    }

    private void drawRing3D(double radius, double yLevel, int color, int segs) {
        float[] pts = new float[(segs + 1) * 2];
        for (int i = 0; i <= segs; i++) {
            double a = i * Math.PI * 2.0 / segs;
            float[] p = project(Math.cos(a) * radius, yLevel, Math.sin(a) * radius);
            pts[i * 2] = p[0];
            pts[i * 2 + 1] = p[1];
        }
        ui.path(color, pts);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        if (!dragging) yaw += 0.0022;
        ui.begin(this, g, mx, my);
        ui.box(0, 0, 1920, 1080, 0xf20b1015);

        var data = snapshot.data();
        int power = data.getInt("power");
        int mode = Math.clamp(data.getInt("mode"), 0, 2);
        boolean active = data.getBoolean("active");
        boolean beams = data.getBoolean("beams");
        int range = Math.max(16, data.getInt("range"));
        long linkedCount = nodes.stream().filter(Node::connected).count();
        String statusWord = active ? "在线输电" : "无戴森能量";
        String statusDetail = number(power) + " FE/t  ·  已连 " + linkedCount + " / " + nodes.size() + " 台  ·  半径 " + range + " 格";
        ui.header("戴森无线电网终端", "WIRELESS GRID", "04 / E", statusWord, statusDetail, active);

        // === Left Interactive 3D Tactical Hologram Viewport ===
        ui.box(VP_X, VP_Y, VP_W, VP_H, 0xcc0d151d);
        ui.box(VP_X, VP_Y, VP_W, 4, active ? CYAN : ORANGE);
        ui.text("3D 全息电网沙盘  ·  左键拖拽旋转  ·  滚轮缩放  ·  点击节点选中 / 双击切换连接",
                VP_X + 22, VP_Y + 14, VP_W - 44, DIM);

        // 3D Concentric Radar Rings (16m / 32m / 48m) + Cardinal Crosshairs
        drawRing3D(16, 0, 0x3842d8f0, 40);
        drawRing3D(32, 0, 0x4842d8f0, 48);
        drawRing3D(range, 0, 0x8856e8ff, 60);
        drawRing3D(range * 0.72, 16, 0x2242d8f0, 40);
        drawRing3D(range * 0.72, -16, 0x2242d8f0, 40);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI * 0.5;
            float[] a0 = project(Math.cos(a) * range, 0, Math.sin(a) * range);
            float[] a1 = project(-Math.cos(a) * range, 0, -Math.sin(a) * range);
            ui.line(a0[0], a0[1], a1[0], a1[1], 0x2642d8f0);
        }

        // Central Ray Receiver Spire (0, 0, 0) -> (0, 4.2, 0)
        float[] centerBase = project(0, 0, 0);
        float[] centerCore = project(0, 4.2, 0);
        float[] skyTop = project(0, 26.0, 0);
        if (active) ui.line(centerCore[0], centerCore[1], skyTop[0], skyTop[1], 0xaa66f2ff);
        ui.line(centerBase[0], centerBase[1], centerCore[0], centerCore[1], 0xffffbe4a);
        ui.disc(centerCore[0], centerCore[1], 11f, active ? 0x554ae8ff : 0x44ff8833);
        ui.disc(centerCore[0], centerCore[1], 5.5f, active ? 0xfffff2b8 : ORANGE);

        // Project all FE machines & sort far-to-near for crisp 3D depth layering
        var projected = new ArrayList<Projected>(nodes.size());
        for (var n : nodes) {
            float[] p = project(n.dx, n.dy, n.dz);
            float[] b = project(n.dx, 0, n.dz);
            projected.add(new Projected(n, p[0], p[1], p[2], b[0], b[1]));
        }
        projected.sort(Comparator.comparingDouble(p -> -p.depth));
        this.projectedCache = projected;

        float smx = ui.sx(mx), smy = ui.sy(my);
        double animPhase = (System.currentTimeMillis() % 1800L) / 1800.0;
        for (var pr : projected) {
            boolean inside = pr.sx >= VP_X + 12 && pr.sx <= VP_X + VP_W - 12 && pr.sy >= VP_Y + 48 && pr.sy <= VP_Y + VP_H - 12;
            if (!inside) continue;
            var n = pr.node;
            boolean sel = n.pos == selectedPos;
            boolean hov = Math.hypot(smx - pr.sx, smy - pr.sy) <= 18.0;

            // Ground projection stalk
            ui.line(pr.baseSx, pr.baseSy, pr.sx, pr.sy, 0x448aa0b2);
            ui.disc(pr.baseSx, pr.baseSy, 2.5f, 0x558aa0b2);

            // Wireless power laser tether + traveling energy pulse dot
            if (n.connected && active) {
                ui.line(centerCore[0], centerCore[1], pr.sx, pr.sy, sel ? 0xeeffe27a : 0x993de8ff);
                double t = (animPhase + ((n.pos & 31) / 31.0)) % 1.0;
                float px = (float)(centerCore[0] + (pr.sx - centerCore[0]) * t);
                float py = (float)(centerCore[1] + (pr.sy - centerCore[1]) * t);
                ui.disc(px, py, 3.8f, 0xfffff2a8);
            } else if (sel) {
                ui.line(centerCore[0], centerCore[1], pr.sx, pr.sy, 0x44ff8238);
            }

            // Node 3D marker
            int coreCol = n.connected ? (n.mega ? 0xff4ef4ff : 0xff7dffb3) : 0xffc86438;
            float r = sel ? 9.5f : (hov ? 8.0f : 6.2f);
            if (sel || hov) {
                ui.disc(pr.sx, pr.sy, r + 6.0f, sel ? 0x44ffe27a : 0x33ffffff);
                // Rotating target-lock corner brackets
                float br = r + 9.0f;
                ui.line(pr.sx - br, pr.sy - br, pr.sx - br + 7, pr.sy - br, CREAM);
                ui.line(pr.sx - br, pr.sy - br, pr.sx - br, pr.sy - br + 7, CREAM);
                ui.line(pr.sx + br, pr.sy + br, pr.sx + br - 7, pr.sy + br, CREAM);
                ui.line(pr.sx + br, pr.sy + br, pr.sx + br, pr.sy + br - 7, CREAM);
            }
            ui.disc(pr.sx, pr.sy, r, coreCol);
            if (sel || hov || nodes.size() <= 14) {
                ui.text(n.name, pr.sx + 13, pr.sy - 14, 220, sel ? CREAM : (n.connected ? CYAN : DIM));
            }
        }

        // Viewport Bottom Legend
        ui.text("青/绿点：已建联无线供电    橙点：已断开    中心金塔：戴森聚束塔", VP_X + 22, VP_Y + VP_H - 36, VP_W - 44, DIM);

        // === Right Control & Inspector Panel ===
        ui.box(PANEL_X, PANEL_Y, PANEL_W, PANEL_H, 0xdd121a22);
        ui.box(PANEL_X, PANEL_Y, PANEL_W, 4, ORANGE);

        // Top Controls (Mode + Beams + Connect All / Disconnect All)
        ui.button("模式：" + MODE_LABELS[mode], PANEL_X + 20, PANEL_Y + 20, 260, 50, false, () -> sendAction(3, 0L));
        ui.button("激光：" + (beams ? "开启" : "隐藏"), PANEL_X + 292, PANEL_Y + 20, 262, 50, beams, () -> sendAction(4, 0L));
        ui.button("全部建联", PANEL_X + 20, PANEL_Y + 80, 260, 46, true, () -> sendAction(1, 0L));
        ui.button("全部断开", PANEL_X + 292, PANEL_Y + 80, 262, 46, false, () -> sendAction(2, 0L));

        // Selected Node Inspector Box
        ui.box(PANEL_X + 20, PANEL_Y + 140, PANEL_W - 40, 228, CELL);
        Node selNode = nodes.stream().filter(n -> n.pos == selectedPos).findFirst().orElse(null);
        if (selNode == null) {
            ui.bold("48 格内暂无支持 FE 的机器", PANEL_X + 40, PANEL_Y + 188, PANEL_W - 80, DIM);
            ui.text("放置支持 FE 的科技设备即可自动发现", PANEL_X + 40, PANEL_Y + 236, PANEL_W - 80, DIM);
        } else {
            ui.bold(selNode.name, PANEL_X + 38, PANEL_Y + 154, PANEL_W - 76, CREAM);
            String posInfo = String.format(Locale.ROOT, "相对坐标 (%+d, %+d, %+d)  ·  距离 %.1f 格",
                    selNode.dx, selNode.dy, selNode.dz, selNode.dist);
            ui.text(posInfo, PANEL_X + 38, PANEL_Y + 196, PANEL_W - 76, DIM);
            double ratio = (double) selNode.energy / Math.max(1, selNode.maxEnergy);
            ui.gauge("设备电量", number(selNode.energy) + " / " + number(selNode.maxEnergy), "FE",
                    ratio, selNode.connected ? CYAN : ORANGE, PANEL_X + 38, PANEL_Y + 234, PANEL_W - 76);
            String btnLabel = selNode.connected ? "取消连接（断开无线供电）" : "建立连接（启用无线供电）";
            ui.button(btnLabel, PANEL_X + 38, PANEL_Y + 306, PANEL_W - 76, 50, !selNode.connected,
                    () -> sendAction(0, selNode.pos));
        }

        // Scrollable Compact Node List (bottom half of right panel)
        ui.text("范围内设备列表（" + nodes.size() + " 台）", PANEL_X + 24, PANEL_Y + 382, PANEL_W - 48, DIM);
        int perPage = 5;
        int maxScroll = Math.max(0, nodes.size() - perPage);
        scroll = Math.clamp(scroll, 0, maxScroll);
        for (int i = 0; i < perPage && scroll + i < nodes.size(); i++) {
            var n = nodes.get(scroll + i);
            float ry = PANEL_Y + 418 + i * 60;
            boolean sel = n.pos == selectedPos;
            ui.box(PANEL_X + 20, ry, PANEL_W - 40, 52, sel ? 0xee243442 : 0xbb161f27);
            ui.box(PANEL_X + 20, ry, 6, 52, n.connected ? CYAN : ORANGE);
            ui.text(n.name, PANEL_X + 38, ry + 10, 290, sel ? CREAM : 0xffccd6df);
            ui.text(String.format(Locale.ROOT, "%.0f格", n.dist), PANEL_X + 334, ry + 10, 74, DIM);
            ui.hit(PANEL_X + 20, ry, PANEL_W - 156, 52, () -> selectedPos = n.pos);
            ui.button(n.connected ? "已连" : "断开", PANEL_X + PANEL_W - 130, ry + 6, 102, 40, n.connected, () -> {
                selectedPos = n.pos;
                sendAction(0, n.pos);
            });
        }

        ui.finish(g);
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (ui.click(mx, my, button)) return true;
        if (button == 0) {
            float sx = ui.sx(mx), sy = ui.sy(my);
            if (sx >= VP_X && sx <= VP_X + VP_W && sy >= VP_Y && sy <= VP_Y + VP_H) {
                // Hit-test 3D nodes front-to-back (reverse of far-to-near render list)
                for (int i = projectedCache.size() - 1; i >= 0; i--) {
                    var pr = projectedCache.get(i);
                    if (Math.hypot(sx - pr.sx, sy - pr.sy) <= 18.0) {
                        long now = System.currentTimeMillis();
                        selectedPos = pr.node.pos;
                        if (lastClickPos == pr.node.pos && now - lastClickMs < 380L) {
                            sendAction(0, pr.node.pos);
                            lastClickPos = Long.MIN_VALUE;
                        } else {
                            lastClickPos = pr.node.pos;
                            lastClickMs = now;
                        }
                        return true;
                    }
                }
                dragging = true;
                lastDragX = mx;
                lastDragY = my;
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0) dragging = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging && button == 0) {
            yaw += (mx - lastDragX) * 0.011;
            pitch = Math.clamp(pitch + (my - lastDragY) * 0.009, 0.08, 1.48);
            lastDragX = mx;
            lastDragY = my;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        float sx = ui.sx(mx);
        if (sx >= PANEL_X) {
            scroll = Math.max(0, scroll + (dy < 0 ? 1 : -1));
        } else {
            zoom = Math.clamp(zoom * (dy > 0 ? 1.12 : 0.89), 0.55, 2.40);
        }
        return true;
    }
}
