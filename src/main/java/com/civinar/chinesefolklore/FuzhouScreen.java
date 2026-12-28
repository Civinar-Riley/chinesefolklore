package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.Fuzhou.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

public final class FuzhouScreen extends AbstractContainerScreen<FuzhouMenu> {
    private static final ResourceLocation BACK = ChineseFolklore.id("textures/gui/talisman_table.png");
    private static final int LEFT = 103, TOP = 20;
    private static final int[] BATCHES = {1,4,8,0};
    private final Deque<BitSet> strokes = new ArrayDeque<>();
    private final BitSet ink = new BitSet();
    private final List<Control> controls = new ArrayList<>();
    private int lastX, lastY, lastPattern = -1;
    private boolean writing;
    private record Control(int x, int y, int w, Runnable action) {
        boolean hit(int a, int b) { return a >= x && b >= y && a < x+w && b < y+14; }
    }
    public FuzhouScreen(FuzhouMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 260; imageHeight = 222;
    }
    @Override public void render(GuiGraphics g, int mx, int my, float dt) {
        if (lastPattern != menu.pattern()) { clearInk(); lastPattern = menu.pattern(); }
        super.render(g, mx, my, dt);
        renderTooltip(g, mx, my);
    }
    @Override protected void renderBg(GuiGraphics g, float dt, int mx, int my) {
        g.blit(BACK, leftPos, topPos, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
    }
    private void label(GuiGraphics g, Component text, int x, int y, int width, int color) {
        float scale = Math.min(1f, width / (float)Math.max(1, font.width(text)));
        g.pose().pushPose(); g.pose().translate(x, y, 0); g.pose().scale(scale, scale, 1);
        g.drawString(font, text, 0, 0, color, false); g.pose().popPose();
    }
    private void button(GuiGraphics g, int x, int y, int w, Component text, boolean active, boolean selected, Runnable action) {
        var b = new Control(x, y, w, action);
        if (active) controls.add(b);
        boolean hot = active && b.hit(mouseX, mouseY);
        g.fill(x, y, x+w, y+14, active ? 0xff623725 : 0xffad9776);
        g.fill(x+1, y+1, x+w-1, y+13, !active ? 0xffd7c49c : hot ? 0xffbd4928 : selected ? 0xff973621 : 0xff62503c);
        int tw = Math.min(w-4, font.width(text));
        label(g, text, x+(w-tw)/2, y+3, w-4, active ? 0xfffce4ad : 0xff8e7757);
    }
    private int mouseX, mouseY;
    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {
        mouseX = mx-leftPos; mouseY = my-topPos; controls.clear();
        int dark = 0xff462b21, red = 0xff952e1c, gold = 0xfffce2a5;
        label(g, title, 13, 9, 78, gold);
        int p = menu.pattern();
        var charm = switch (p) {
            case 1 -> BLAST.get();
            case 2 -> Revelation.CHARM.get();
            case 3 -> HouseWard.PAPER.get();
            case 4 -> Swiftness.CHARM.get();
            default -> SEAL.get();
        };
        label(g, charm.getDescription(), 103, 9, 55, gold);
        label(g, msg(menu.locked() ? (p == 4 ? "swift_locked" : p == 3 ? "ward_locked" : "reveal_locked") : menu.mastered(p) ? "learned" : "trace"), 167, 9, 79, gold);
        for (int i = 0; i < 4; i++) {
            var s = menu.inputs.getItem(i);
            int y = 28 + 24*i;
            label(g, s.isEmpty() ? msg("slot" + i) : s.getHoverName(), 36, y, 55, s.isEmpty() ? red : dark);
            if (s.is(DOG_BLOOD.get())) label(g, msg("portions", portions(s)), 36, y+10, 55, red);
            if (s.is(BRUSH.get())) label(g, Component.literal((s.getMaxDamage()-s.getDamageValue()) + " / " + s.getMaxDamage()), 36, y+10, 55, red);
        }
        BitSet guide = menu.locked() ? new BitSet() : Trace.guide(p);
        guide.stream().forEach(i -> dot(g, i, 0xffd39b64));
        int start = p == 0 ? 19*Trace.W + 9 : 14*Trace.W + 9;
        if (!menu.locked()) dot(g, start, 0xff39574a);
        ink.stream().forEach(i -> dot(g, i, Trace.near(guide, i, menu.tolerance()) ? 0xffa62e1c : 0xfff22921));
        ink.stream().filter(i -> !Trace.near(guide, i, menu.tolerance())).findFirst().ifPresent(i ->
                g.drawString(font, "!", LEFT+i%Trace.W, TOP+i/Trace.W-5, 0xffffffff));
        int progress = menu.locked() ? 0 : Trace.coverage(guide, ink, menu.tolerance());
        label(g, msg("coverage", progress), 167, 25, 82, dark);
        g.fill(167, 36, 248, 38, 0xffb79c70);
        g.fill(167, 36, 167+81*progress/100, 38, red);
        button(g, 167, 42, 39, msg("undo"), !strokes.isEmpty(), false, this::undo);
        button(g, 209, 42, 39, msg("clear"), !strokes.isEmpty(), false, this::clearInk);
        button(g, 167, 59, 81, msg("done"), !ink.isEmpty() && menu.limit() > 0, true, () ->
                PacketDistributor.sendToServer(new Trace(menu.containerId, p, ink.toByteArray())));
        if (menu.mayAssist()) button(g, 10, 118, 81, msg(menu.tolerance() > 3 ? "assist_on" : "assist"), true, menu.tolerance() > 3, () -> send(9));
        else label(g, msg(menu.limit() == 0 ? "need" : "limit", menu.limit()), 13, 120, 79, red);
        for (int i = 0; i < 4; i++) {
            int n = BATCHES[i];
            button(g, 167+i*21, 77, 18, n == 0 ? msg("max") : Component.literal(""+n),
                    menu.mastered(p) && menu.limit() >= Math.max(1, n), menu.selected() == n, () -> send(n));
        }
        label(g, msg(menu.mistakes() > 0 ? "retry" : menu.mastered(p) ? "take" : "hint"), 167, 120, 83, dark);
    }
    private void dot(GuiGraphics g, int i, int color) {
        int x = LEFT+i%Trace.W, y = TOP+i/Trace.W;
        g.fill(x-1, y-1, x+2, y+2, color);
    }
    private void send(int n) { minecraft.gameMode.handleInventoryButtonClick(menu.containerId, n); }
    private void clearInk() { strokes.clear(); ink.clear(); writing = false; }
    private void undo() { strokes.pollLast(); ink.clear(); strokes.forEach(ink::or); }
    private boolean inside(int x, int y) { return x >= 0 && y >= 0 && x < Trace.W && y < Trace.H; }
    @Override public boolean mouseClicked(double mx, double my, int button) {
        int x = (int)mx-leftPos, y = (int)my-topPos;
        if (button == 0 && menu.getCarried().isEmpty()) {
            for (var b : controls) if (b.hit(x, y)) { b.action.run(); return true; }
            if (!menu.locked() && inside(x-LEFT, y-TOP)) {
                writing = true;
                lastX = x-LEFT; lastY = y-TOP;
                var stroke = new BitSet();
                stroke.set(lastY*Trace.W + lastX);
                strokes.addLast(stroke); ink.or(stroke);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }
    @Override public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!writing) return super.mouseDragged(mx, my, button, dx, dy);
        int x = (int)mx-leftPos-LEFT, y = (int)my-topPos-TOP;
        if (inside(x, y)) {
            if (inside(lastX, lastY)) Trace.line(strokes.getLast(), lastX, lastY, x, y);
            else strokes.getLast().set(y*Trace.W+x);
            ink.or(strokes.getLast());
        }
        lastX = x; lastY = y;
        return true;
    }
    @Override public boolean mouseReleased(double mx, double my, int button) {
        if (writing) { writing = false; return true; }
        return super.mouseReleased(mx, my, button);
    }
}
