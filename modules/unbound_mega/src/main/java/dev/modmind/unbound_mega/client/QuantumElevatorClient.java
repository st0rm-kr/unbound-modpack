package dev.modmind.unbound_mega.client;

import dev.modmind.unbound_mega.elevator.QuantumElevator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Client-side controller for Quantum Elevator:
 * - Instant Space (jump) / Shift (sneak) vertical step while standing on a pad.
 * - Create-inspired ultra-minimal numbered floor dial on normal right-click (click / scroll / 1-9 instant warp).
 * - Compact label/color editor tucked cleanly behind Shift + Right-Click.
 */
public final class QuantumElevatorClient {
    private static boolean prevJump;
    private static boolean prevSneak;
    private static int clientCooldown;
    private static ClientRide activeRide;

    private static final class ClientRide {
        final double x, z, fromY, toY;
        final double durationSec;
        final int accentColor;
        final String label;
        final long startNanos;
        boolean finished;
        long finishNanos;

        ClientRide(QuantumElevator.RidePayload p) {
            this.x = p.x();
            this.z = p.z();
            this.fromY = p.fromY();
            this.toY = p.toY();
            this.durationSec = Math.max(0.25, p.durationTicks() * 0.05);
            this.accentColor = p.accentColor();
            this.label = p.label();
            this.startNanos = System.nanoTime();
        }

        double progress(long now) {
            return Math.max(0.0, Math.min(1.0, (now - startNanos) / (durationSec * 1_000_000_000.0)));
        }
    }

    private QuantumElevatorClient() {}

    public static void install() {
        QuantumElevator.clientScreenOpener = QuantumElevatorClient::openOrUpdateScreen;
        QuantumElevator.clientRideStarter = QuantumElevatorClient::startClientRide;
        NeoForge.EVENT_BUS.addListener(QuantumElevatorClient::onMovementInput);
        NeoForge.EVENT_BUS.addListener(QuantumElevatorClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(QuantumElevatorClient::onRenderFrame);
        NeoForge.EVENT_BUS.addListener(QuantumElevatorClient::onRenderHud);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> activeRide = null);
    }

    private static void startClientRide(QuantumElevator.RidePayload payload) {
        activeRide = new ClientRide(payload);
        var player = Minecraft.getInstance().player;
        if (player != null) {
            player.noPhysics = true;
            player.setNoGravity(true);
            player.setDeltaMovement(0.0, 0.0, 0.0);
        }
    }

    private static void onClientTick(ClientTickEvent.Pre event) {
        var ride = activeRide;
        if (ride == null) return;
        var player = Minecraft.getInstance().player;
        if (player == null || !player.isAlive()) {
            activeRide = null;
            return;
        }
        long now = System.nanoTime();
        if (!ride.finished) {
            double p = ride.progress(now);
            if (p >= 1.0) {
                ride.finished = true;
                ride.finishNanos = now;
                player.noPhysics = false;
                player.setNoGravity(false);
                player.fallDistance = 0.0f;
                player.setDeltaMovement(0.0, 0.0, 0.0);
            } else {
                player.noPhysics = true;
                player.setNoGravity(true);
                player.fallDistance = 0.0f;
                player.setDeltaMovement(0.0, 0.0, 0.0);
            }
        } else if ((now - ride.finishNanos) > 550_000_000L) {
            activeRide = null;
        }
    }

    private static void onRenderFrame(RenderFrameEvent.Pre event) {
        var ride = activeRide;
        if (ride == null || ride.finished) return;
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        long now = System.nanoTime();
        double p = ride.progress(now);
        double eased = QuantumElevator.easeInOutCubic(p);
        double curY = ride.fromY + (ride.toY - ride.fromY) * eased;
        player.noPhysics = true;
        player.setNoGravity(true);
        player.setDeltaMovement(0.0, 0.0, 0.0);
        player.setPos(ride.x, curY, ride.z);
        player.setOldPosAndRot();
        if (p >= 1.0) {
            ride.finished = true;
            ride.finishNanos = now;
            player.noPhysics = false;
            player.setNoGravity(false);
        }
    }

    private static void onRenderHud(RenderGuiEvent.Post event) {
        var ride = activeRide;
        if (ride == null) return;
        var mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        long now = System.nanoTime();
        double p = ride.progress(now);
        float fade = ride.finished
                ? (float) Math.max(0.0, 1.0 - (now - ride.finishNanos) / 550_000_000.0)
                : 1.0f;
        if (fade <= 0.01f) return;

        var g = event.getGuiGraphics();
        int w = g.guiWidth();
        int h = g.guiHeight();
        int rgb = ride.accentColor & 0x00FFFFFF;
        boolean ascending = ride.toY > ride.fromY;

        // Subtle animated vertical maglev speed lines along left & right screen edges
        if (!ride.finished) {
            float speedFactor = (float) Math.sin(p * Math.PI);
            int edgeAlpha = (int) (46 * speedFactor);
            if (edgeAlpha > 2) {
                int bandCol = (edgeAlpha << 24) | rgb;
                g.fill(0, 0, 5, h, bandCol);
                g.fill(w - 5, 0, w, h, bandCol);
                int streaks = 6;
                for (int i = 0; i < streaks; i++) {
                    double flow = ((now / 1_000_000_000.0) * 2.8 + i / (double) streaks) % 1.0;
                    int sy = ascending ? (int) (flow * h) : (int) ((1.0 - flow) * h);
                    int sCol = ((int) (130 * speedFactor) << 24) | rgb;
                    g.fill(8 + (i % 2) * 5, sy, 10 + (i % 2) * 5, Math.min(h, sy + 26), sCol);
                    g.fill(w - 10 - (i % 2) * 5, sy, w - 8 - (i % 2) * 5, Math.min(h, sy + 26), sCol);
                }
            }
        }

        // Sleek compact sci-fi maglev floor transit pill above hotbar
        double eased = QuantumElevator.easeInOutCubic(p);
        int liveY = (int) Math.round(ride.fromY + (ride.toY - ride.fromY) * eased);
        String title = (ascending ? "↑ " : "↓ ") + (ride.finished ? "已抵达 · " : "量子磁悬浮 · ") + ride.label + "  Y=" + liveY;
        int pillW = Math.max(176, mc.font.width(title) + 24);
        int pillH = 26;
        int left = (w - pillW) / 2;
        int top = h - 68;
        int bgA = (int) (205 * fade);
        int borderA = (int) (220 * fade);
        int textA = Math.max(8, (int) (255 * fade));

        g.fill(left, top, left + pillW, top + pillH, (bgA << 24) | 0x0A131E);
        g.fill(left, top, left + pillW, top + 2, (borderA << 24) | rgb);
        g.drawCenteredString(mc.font, title, w / 2, top + 6, (textA << 24) | 0xE6F8FF);

        // Smooth glowing progress bar
        int barLeft = left + 10;
        int barW = pillW - 20;
        int barTop = top + 19;
        g.fill(barLeft, barTop, barLeft + barW, barTop + 3, ((int) (110 * fade) << 24) | 0x1E3347);
        int fillW = Math.max(2, (int) Math.round(barW * eased));
        g.fill(barLeft, barTop, barLeft + fillW, barTop + 3, (borderA << 24) | rgb);
    }

    private static void openOrUpdateScreen(QuantumElevator.SyncPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        boolean configMode = payload.data().getBoolean("configMode");
        if (configMode) {
            if (mc.screen instanceof ElevatorConfigScreen existing && existing.padPos.equals(payload.padPos())) {
                existing.refreshData(payload.data());
            } else {
                mc.setScreen(new ElevatorConfigScreen(payload.padPos(), payload.data()));
            }
        } else {
            mc.setScreen(new ElevatorDialScreen(payload.padPos(), payload.data()));
        }
    }

    private static void onMovementInput(MovementInputUpdateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        var player = event.getEntity();
        var level = mc.level;
        if (activeRide != null && !activeRide.finished) {
            event.getInput().forwardImpulse = 0.0f;
            event.getInput().leftImpulse = 0.0f;
            event.getInput().jumping = false;
            event.getInput().shiftKeyDown = false;
            return;
        }
        if (player == null || level == null || mc.screen != null || player.isSpectator()
                || player.getAbilities().flying) {
            prevJump = false;
            prevSneak = false;
            return;
        }
        if (clientCooldown > 0) clientCooldown--;

        var input = event.getInput();
        boolean jumping = input.jumping;
        boolean sneaking = input.shiftKeyDown;

        boolean jumpEdge = jumping && !prevJump;
        boolean sneakEdge = sneaking && !prevSneak;
        prevJump = jumping;
        prevSneak = sneaking;

        if (clientCooldown > 0 || (!jumpEdge && !sneakEdge)) return;

        BlockPos below = BlockPos.containing(player.getX(), player.getY() - 0.15, player.getZ());
        if (!level.getBlockState(below).is(QuantumElevator.BLOCK.get())) return;
        if (!player.onGround() && Math.abs(player.getY() - (below.getY() + 1.0)) > 0.35) return;

        int dir = jumpEdge ? 1 : -1;
        clientCooldown = 6;
        if (jumpEdge) {
            input.jumping = false;
        }
        PacketDistributor.sendToServer(new QuantumElevator.MovePayload(below, dir));
    }

    private record FloorEntry(int y, int num, String name, int colorIdx, boolean current, boolean safe) {}

    private static List<FloorEntry> parseFloorsAscending(CompoundTag data) {
        List<FloorEntry> out = new ArrayList<>();
        ListTag list = data.getList("floors", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            out.add(new FloorEntry(
                    t.getInt("y"),
                    t.getInt("num"),
                    t.getString("name"),
                    Math.floorMod(t.getInt("color"), QuantumElevator.ACCENT_COLORS.length),
                    t.getBoolean("current"),
                    t.getBoolean("safe")
            ));
        }
        out.sort(Comparator.comparingInt(FloorEntry::num));
        return out;
    }

    // ---- 1. Create-Inspired Ultra-Minimal Numbered Floor Dial (Normal Right-Click) ----

    public static final class ElevatorDialScreen extends Screen {
        final BlockPos padPos;
        private final List<FloorEntry> floors;
        private final int currentColor;
        private int selectedIndex;
        private int currentFloorNum = 1;

        private static final int COLS = 5;
        private static final int CELL_W = 38;
        private static final int CELL_H = 30;
        private static final int GAP = 6;

        private int panelW;
        private int panelH;
        private int left;
        private int top;

        public ElevatorDialScreen(BlockPos padPos, CompoundTag data) {
            super(Component.translatable("screen.unbound_mega.quantum_elevator"));
            this.padPos = padPos;
            this.floors = parseFloorsAscending(data);
            this.currentColor = Math.floorMod(data.getInt("currentColor"), QuantumElevator.ACCENT_COLORS.length);
            this.selectedIndex = 0;
            for (int i = 0; i < floors.size(); i++) {
                if (floors.get(i).current()) {
                    this.selectedIndex = i;
                    this.currentFloorNum = floors.get(i).num();
                    break;
                }
            }
        }

        @Override
        protected void init() {
            int count = Math.max(1, floors.size());
            int cols = Math.min(COLS, count);
            int rows = Math.max(1, (count + COLS - 1) / COLS);
            int gridW = cols * CELL_W + (cols - 1) * GAP;
            int gridH = rows * CELL_H + (rows - 1) * GAP;

            panelW = Math.max(228, gridW + 32);
            panelH = 34 + gridH + 46;
            left = (width - panelW) / 2;
            top = (height - panelH) / 2;

            int gridLeft = left + (panelW - gridW) / 2;
            int gridTop = top + 34;

            for (int i = 0; i < floors.size(); i++) {
                final int idx = i;
                FloorEntry f = floors.get(i);
                int col = i % COLS;
                int row = i / COLS;
                int bx = gridLeft + col * (CELL_W + GAP);
                int by = gridTop + row * (CELL_H + GAP);
                String label = f.num() + "F";
                Button btn = Button.builder(Component.literal(label), b -> warpToIndex(idx))
                        .bounds(bx, by, CELL_W, CELL_H)
                        .build();
                btn.active = !f.current() && f.safe();
                addRenderableWidget(btn);
            }
        }

        private void warpToIndex(int idx) {
            if (idx < 0 || idx >= floors.size()) return;
            FloorEntry f = floors.get(idx);
            if (f.current() || !f.safe()) return;
            PacketDistributor.sendToServer(new QuantumElevator.ActionPayload(
                    padPos, QuantumElevator.ACTION_TELEPORT, f.y(), ""));
            onClose();
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
            if (floors.size() > 1) {
                int delta = scrollY > 0 ? 1 : -1;
                selectedIndex = Math.floorMod(selectedIndex + delta, floors.size());
                return true;
            }
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }

        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            // Instant 1..9 floor warp (main row or numpad)
            if (keyCode >= GLFW.GLFW_KEY_1 && keyCode <= GLFW.GLFW_KEY_9) {
                int targetNum = keyCode - GLFW.GLFW_KEY_1 + 1;
                for (int i = 0; i < floors.size(); i++) {
                    if (floors.get(i).num() == targetNum) {
                        warpToIndex(i);
                        return true;
                    }
                }
            }
            if (keyCode >= GLFW.GLFW_KEY_KP_1 && keyCode <= GLFW.GLFW_KEY_KP_9) {
                int targetNum = keyCode - GLFW.GLFW_KEY_KP_1 + 1;
                for (int i = 0; i < floors.size(); i++) {
                    if (floors.get(i).num() == targetNum) {
                        warpToIndex(i);
                        return true;
                    }
                }
            }
            if (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_RIGHT || keyCode == GLFW.GLFW_KEY_W) {
                if (!floors.isEmpty()) selectedIndex = Math.floorMod(selectedIndex + 1, floors.size());
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_DOWN || keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_S) {
                if (!floors.isEmpty()) selectedIndex = Math.floorMod(selectedIndex - 1, floors.size());
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER || keyCode == GLFW.GLFW_KEY_SPACE) {
                warpToIndex(selectedIndex);
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        @Override
        public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            super.renderBackground(g, mouseX, mouseY, partialTick);
            int accent = QuantumElevator.ACCENT_COLORS[currentColor];

            // Sleek compact dark-glass sci-fi dial card
            g.fill(left, top, left + panelW, top + panelH, 0xEC0A111A);
            g.fill(left, top, left + panelW, top + 2, accent);
            g.fill(left, top + panelH - 1, left + panelW, top + panelH, 0x88264A64);
            g.fill(left, top, left + 1, top + panelH, 0x88264A64);
            g.fill(left + panelW - 1, top, left + panelW, top + panelH, 0x88264A64);

            // Minimal header
            g.drawString(font, "量子电梯", left + 14, top + 11, accent, false);
            String curBadge = "当前 " + currentFloorNum + "F";
            g.drawString(font, curBadge, left + panelW - 14 - font.width(curBadge), top + 11, 0xFFB8D9EC, false);

            // Track hovered button to show its concise zone subtitle
            int hoveredIdx = -1;
            int count = Math.max(1, floors.size());
            int cols = Math.min(COLS, count);
            int gridW = cols * CELL_W + (cols - 1) * GAP;
            int gridLeft = left + (panelW - gridW) / 2;
            int gridTop = top + 34;

            for (int i = 0; i < floors.size(); i++) {
                int col = i % COLS;
                int row = i / COLS;
                int bx = gridLeft + col * (CELL_W + GAP);
                int by = gridTop + row * (CELL_H + GAP);
                FloorEntry f = floors.get(i);
                int fAccent = QuantumElevator.ACCENT_COLORS[f.colorIdx()];

                boolean hovered = mouseX >= bx && mouseX <= bx + CELL_W && mouseY >= by && mouseY <= by + CELL_H;
                if (hovered) {
                    hoveredIdx = i;
                    selectedIndex = i;
                }
                // Crisp colored top strip & selection highlight frame around each number pad
                if (f.current()) {
                    g.fill(bx - 1, by - 1, bx + CELL_W + 1, by + CELL_H + 1, fAccent);
                } else if (i == selectedIndex) {
                    g.fill(bx - 1, by - 1, bx + CELL_W + 1, by + CELL_H + 1, 0xCCFFFFFF);
                } else {
                    g.fill(bx, by - 1, bx + CELL_W, by, fAccent);
                }
            }

            // Single concise floor-zone line below the number buttons
            int activeIdx = hoveredIdx >= 0 ? hoveredIdx : selectedIndex;
            if (activeIdx >= 0 && activeIdx < floors.size()) {
                FloorEntry sel = floors.get(activeIdx);
                int selColor = QuantumElevator.ACCENT_COLORS[sel.colorIdx()];
                String zoneName = sel.name().isEmpty() ? ("第 " + sel.num() + " 层") : sel.name();
                String status = sel.current() ? " (当前)" : (!sel.safe() ? " (受阻)" : "");
                String line = sel.num() + "F · " + zoneName + status;
                g.drawCenteredString(font, line, left + panelW / 2, top + panelH - 34, selColor);
            }

            // Micro hint
            String hint = "点击数字 / 按 1-9 / 滚轮直达 · 潜行右键改名";
            g.drawCenteredString(font, hint, left + panelW / 2, top + panelH - 18, 0xFF6B8BA0);
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            super.render(g, mouseX, mouseY, partialTick);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }

    // ---- 2. Minimal Floor Label Editor (Shift + Right-Click Only) ----

    public static final class ElevatorConfigScreen extends Screen {
        final BlockPos padPos;
        private CompoundTag data;
        private EditBox nameBox;
        private int currentColor;

        private static final int PANEL_W = 264;
        private static final int PANEL_H = 96;

        public ElevatorConfigScreen(BlockPos padPos, CompoundTag data) {
            super(Component.literal("楼层标签设置"));
            this.padPos = padPos;
            this.data = data;
            this.currentColor = Math.floorMod(data.getInt("currentColor"), QuantumElevator.ACCENT_COLORS.length);
        }

        void refreshData(CompoundTag next) {
            this.data = next;
            this.currentColor = Math.floorMod(next.getInt("currentColor"), QuantumElevator.ACCENT_COLORS.length);
            if (nameBox != null) nameBox.setValue(next.getString("currentName"));
            rebuildWidgets();
        }

        @Override
        protected void init() {
            int left = (width - PANEL_W) / 2;
            int top = (height - PANEL_H) / 2;

            String prev = nameBox != null ? nameBox.getValue() : data.getString("currentName");
            nameBox = new EditBox(font, left + 14, top + 34, 174, 20, Component.literal("楼层简称"));
            nameBox.setMaxLength(18);
            nameBox.setHint(Component.literal("如: 生态风景区 / 舰桥"));
            nameBox.setValue(prev);
            addRenderableWidget(nameBox);

            String colorLabel = QuantumElevator.COLOR_NAMES[currentColor];
            addRenderableWidget(Button.builder(Component.literal(colorLabel), b -> {
                PacketDistributor.sendToServer(new QuantumElevator.ActionPayload(
                        padPos, QuantumElevator.ACTION_COLOR, padPos.getY(), ""));
            }).bounds(left + 194, top + 34, 56, 20).build());

            addRenderableWidget(Button.builder(Component.literal("保存"), b -> {
                PacketDistributor.sendToServer(new QuantumElevator.ActionPayload(
                        padPos, QuantumElevator.ACTION_RENAME, padPos.getY(), nameBox.getValue()));
                onClose();
            }).bounds(left + PANEL_W - 118, top + 64, 50, 20).build());

            addRenderableWidget(Button.builder(Component.literal("关闭"), b -> onClose())
                    .bounds(left + PANEL_W - 62, top + 64, 48, 20).build());
        }

        @Override
        public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            super.renderBackground(g, mouseX, mouseY, partialTick);
            int left = (width - PANEL_W) / 2;
            int top = (height - PANEL_H) / 2;
            int accent = QuantumElevator.ACCENT_COLORS[currentColor];

            g.fill(left, top, left + PANEL_W, top + PANEL_H, 0xEC0A111A);
            g.fill(left, top, left + PANEL_W, top + 2, accent);
            g.fill(left, top + PANEL_H - 1, left + PANEL_W, top + PANEL_H, 0x88264A64);
            g.fill(left, top, left + 1, top + PANEL_H, 0x88264A64);
            g.fill(left + PANEL_W - 1, top, left + PANEL_W, top + PANEL_H, 0x88264A64);

            g.drawString(font, "楼层简称与色标", left + 14, top + 12, accent, false);
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            super.render(g, mouseX, mouseY, partialTick);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
