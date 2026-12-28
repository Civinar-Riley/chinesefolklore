package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.Shrine.label;
import static com.civinar.chinesefolklore.ShrineMenu.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

final class ShrineScreen extends AbstractContainerScreen<ShrineMenu> {
    private static final int JADE = 0xff1e5048, INK = 0xff40281c, GOLD = 0xffefc877, PAPER = 0xfff7e7bd;
    private static final int RED = 0xff943327, MUTED = 0xff836b52, LINE = 0xffc8a266;
    ShrineScreen(ShrineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 270;
        imageHeight = 222;
    }
    @Override protected void renderBg(GuiGraphics g, float dt, int mx, int my) {
        g.fill(leftPos, topPos, leftPos+270, topPos+222, JADE);
        g.renderOutline(leftPos+3, topPos+3, 264, 216, GOLD);
        g.fill(leftPos+7, topPos+28, leftPos+263, topPos+215, PAPER);
    }
    private void text(GuiGraphics g, Component c, int x, int y, int color) { g.drawString(font, c, x, y, color, false); }
    private void center(GuiGraphics g, Component c, int x, int y, int color) { text(g, c, x-font.width(c)/2, y, color); }
    private boolean over(int x, int y, int w, int h, double mx, double my) {
        return mx >= x && mx < x+w && my >= y && my < y+h;
    }
    private void requirement(GuiGraphics g, int x, ItemStack stack, Component name, int count, int need) {
        g.renderItem(stack, x, 58);
        text(g, name, x+20, 62, INK);
        int color = count >= need ? JADE : RED;
        text(g, Component.literal(count+" / "+need), x+20, 75, color);
        if (count < need) text(g, Fuzhou.msg("lack"), x+77, 75, RED);
    }
    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {
        var d = menu.data;
        int left = d.get(LEFT), choice = d.get(CHOICE), result = d.get(RESULT);
        double x = mx-leftPos, y = my-topPos;
        text(g, title, 15, 11, GOLD);
        g.renderItem(new ItemStack(HouseWard.PAPER.get()), 131, 6);
        boolean study = d.get(KNOWN) == 0;
        if (study && left == 0 && over(129,5,130,21,x,y)) g.renderOutline(129,5,130,21,GOLD);
        center(g, label(study ? "study" : "studied"), 202, 11, study ? GOLD : PAPER);
        center(g, label("blessing"), 135, 38, JADE);
        g.fill(16,51,254,52,LINE);
        requirement(g, 19, new ItemStack(ChineseFolklore.INCENSE.get().asItem()), Economy.label("lit_stick"), d.get(LIT), 1);
        requirement(g, 147, new ItemStack(Fuzhou.COIN.get()), Fuzhou.COIN.get().getDescription(), d.get(BALANCE), COST);
        g.fill(134,57,135,85,LINE);
        g.fill(16,90,254,91,LINE);
        text(g, label("offering"), 17, 98, INK);
        for (int n = 0; n < 4; n++) {
            int a = 16+60*n;
            boolean selected = n == choice, hot = left == 0 && over(a,112,58,40,x,y);
            boolean lack = n > 0 && d.get(STOCK+n-1) == 0;
            g.fill(a,112,a+58,152,selected ? (lack ? RED : JADE) : hot ? 0xfffff2cf : 0xffebd5a4);
            g.renderOutline(a,112,58,40,hot ? RED : selected ? JADE : LINE);
            if (n == 0) center(g, label("none"), a+29, 128, selected ? PAPER : INK);
            else {
                g.renderItem(new ItemStack(food(n)), a+10, 116);
                text(g, Component.literal("×"+d.get(STOCK+n-1)), a+29, 121, selected ? PAPER : lack ? RED : JADE);
                center(g, label("food"+n), a+29, 137, selected ? PAPER : INK);
            }
        }
        Component status = switch (result) {
            case 0 -> label(d.get(LIT) == 0 ? "light" : choice == 0 ? "optional" : d.get(STOCK+choice-1) == 0 ? "missing" : "draw");
            case INTERRUPTED -> Fuzhou.msg("interrupted");
            case BLESSED -> label("complete");
            case SEARCHING -> label("searching");
            case NO_CLUE -> label("no_clue");
            default -> label(result>=DIRECTION+8 ? "temple_clue" : "clue", label("dir"+(result-DIRECTION)%8));
        };
        g.drawWordWrap(font, status, 17, 159, 237, result == INTERRUPTED ? RED : INK);
        g.fill(16,182,254,184,LINE);
        if (left > 0) g.fill(16,182,16+238*(TIME-left)/TIME,184,JADE);
        text(g, Fuzhou.msg("seconds", left == 0 ? TIME/20 : (left+19)/20), 19, 196, JADE);
        int color = left > 0 ? INK : menu.ready() ? RED : MUTED;
        g.fill(137,189,254,209,color);
        if (over(137,189,117,20,x,y)) g.renderOutline(139,191,113,16,GOLD);
        center(g, Fuzhou.msg(left > 0 ? "cancel" : "begin"), 195, 195, PAPER);
    }
    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        double x = mx-leftPos, y = my-topPos;
        boolean idle = menu.data.get(LEFT) == 0;
        int key = -1;
        if (idle && menu.data.get(KNOWN) == 0 && over(129,5,130,21,x,y)) key = STUDY;
        if (idle) for (int i = 0; i < 4; i++) if (over(16+i*60,112,58,40,x,y)) key = i;
        if ((!idle || menu.ready()) && over(137,189,117,20,x,y)) key = idle ? BEGIN : CANCEL;
        if (key < 0) return false;
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, key);
        return true;
    }
}
