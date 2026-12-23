package com.buffy.fortuna;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

public class FortunaScreen extends AbstractContainerScreen<FortunaMenu> {

    private static final int W = FortunaMenu.PANEL_W;
    private static final int H = FortunaMenu.PANEL_H;

    private static final int COL_PANEL_BORDER = 0xFF1E4A52;
    private static final int COL_PANEL_TOP = 0xFF0E2229;
    private static final int COL_PANEL_BOTTOM = 0xFF08161B;
    private static final int COL_INNER_BORDER = 0xFF1A4149;
    private static final int COL_INNER_TOP = 0xFF0A1B21;
    private static final int COL_INNER_BOTTOM = 0xFF07141A;
    private static final int COL_CARD_BORDER = 0xFF1D424A;
    private static final int COL_CARD_TOP = 0xFF102A31;
    private static final int COL_CARD_BOTTOM = 0xFF0B1E25;
    private static final int COL_LATTICE = 0x2A34E0C8;
    private static final int COL_SLOT_BG = 0xFF071217;
    private static final int COL_SLOT_BORDER = 0xFF1B3C44;
    private static final int COL_SLOT_HOVER = 0xFF12323A;
    private static final int COL_GOLD = 0xFF4CE8C5;
    private static final int COL_TEXT = 0xFFE6F4F2;
    private static final int COL_DIM = 0xFF7E9AA0;
    private static final int COL_GREEN = 0xFF5CE08A;
    private static final int COL_RED = 0xFFFF6B7A;

    private float animChance = 0.0f;
    private boolean spinVisual = false;
    private long spinStartMs = 0L;
    private long spinDurationMs = 3000L;
    private float spinLanding = 0.0f;
    private int spinTurns = 4;
    private int lastSpinTick = -1;
    private boolean spinSoundDone = false;

    public FortunaScreen(FortunaMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = W;
        this.imageHeight = H;
        this.inventoryLabelY = 1000;
    }

    private static class Btn {
        final int x;
        final int y;
        final int w;
        final int h;
        final int id;
        final String label;
        final int style;
        final boolean enabled;

        Btn(int x, int y, int w, int h, int id, String label, int style, boolean enabled) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.id = id;
            this.label = label;
            this.style = style;
            this.enabled = enabled;
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        FortunaMenu.Mode mode = this.menu.getMode();
        float target = this.menu.getData(FortunaMenu.DATA_CHANCE) / 1000.0f;
        this.animChance += (target - this.animChance) * 0.25f;
        if (Math.abs(target - this.animChance) < 0.05f) {
            this.animChance = target;
        }

        boolean spinningNow = mode == FortunaMenu.Mode.UPGRADER && this.menu.getData(FortunaMenu.DATA_SPINNING) == 1;
        if (spinningNow && !this.spinVisual) {
            this.spinVisual = true;
            this.spinStartMs = System.currentTimeMillis();
            int ticks = Math.max(20, this.menu.getData(FortunaMenu.DATA_SPINTICKS));
            this.spinDurationMs = ticks * 50L;
            this.spinLanding = this.menu.getData(FortunaMenu.DATA_CHANCE) / 1000.0f * 3.6f;
            this.spinTurns = 3 + (ticks % 3);
            this.lastSpinTick = -1;
            this.spinSoundDone = false;
        }
        if (this.spinVisual) {
            if (mode != FortunaMenu.Mode.UPGRADER) {
                this.spinVisual = false;
            } else {
                float p = Math.min(1.0f, (System.currentTimeMillis() - this.spinStartMs) / (float) this.spinDurationMs);
                int tk = (int) (p * 40.0f);
                if (tk != this.lastSpinTick) {
                    this.lastSpinTick = tk;
                    boolean play = p < 0.45f ? (tk % 2 == 0) : (p < 0.75f ? (tk % 4 == 0) : (tk % 6 == 0));
                    if (play && this.minecraft != null) {
                        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.9f + p * 0.5f));
                    }
                }
                if (p >= 1.0f && !spinningNow) {
                    this.spinVisual = false;
                    if (!this.spinSoundDone) {
                        this.spinSoundDone = true;
                        int res = this.menu.getData(FortunaMenu.DATA_RESULT);
                        if (this.minecraft != null) {
                            if (res == 1) {
                                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.0f));
                            } else if (res == 2) {
                                this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ANVIL_USE, 0.9f));
                            }
                        }
                    }
                }
            }
        }
    }

    private float spinProgress() {
        return Math.min(1.0f, (System.currentTimeMillis() - this.spinStartMs) / (float) this.spinDurationMs);
    }

    private boolean spinActive() {
        if (this.menu.getMode() != FortunaMenu.Mode.UPGRADER) {
            return false;
        }
        boolean spinningNow = this.menu.getData(FortunaMenu.DATA_SPINNING) == 1;
        if (!this.spinVisual) {
            return spinningNow;
        }
        return this.spinProgress() < 1.0f || spinningNow;
    }

    private boolean resultActive() {
        return this.menu.getMode() == FortunaMenu.Mode.UPGRADER && !this.spinActive()
                && this.menu.getData(FortunaMenu.DATA_SPINNING) == 0 && this.menu.getData(FortunaMenu.DATA_RESULT) != 0;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        if (this.menu.getMode() == FortunaMenu.Mode.UPGRADER && this.menu.isPickerOpen()) {
            this.drawPickerOverlay(g, mouseX, mouseY);
            for (Btn b : buildButtons()) {
                this.drawBtn(g, b, mouseX, mouseY);
            }
        }
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int px = this.leftPos;
        int py = this.topPos;
        FortunaMenu.Mode mode = this.menu.getMode();
        boolean picker = this.menu.isPickerOpen();

        FortunaRender.card(g, px, py, px + W, py + H, 8, COL_PANEL_BORDER, COL_PANEL_TOP, COL_PANEL_BOTTOM);
        FortunaRender.card(g, px + 8, py + 18, px + W - 8, py + H - 28, 6, COL_INNER_BORDER, COL_INNER_TOP, COL_INNER_BOTTOM);
        FortunaRender.diamondGrid(g, px + 10, py + 20, px + W - 10, py + H - 30, 14, COL_LATTICE);

        this.drawHeader(g, px, py);

        switch (mode) {
            case HUB:
                this.drawHub(g, px, py, mouseX, mouseY);
                break;
            case UPGRADER:
                this.drawUpgrader(g, px, py, mouseX, mouseY);
                break;
            case SELL:
                this.drawSell(g, px, py, mouseX, mouseY);
                break;
            case CONFIRM:
                this.drawConfirm(g, px, py, mouseX, mouseY);
                break;
            case SHOP:
            case CASES:
            case PREVIEW:
                this.drawGridFrames(g, mouseX, mouseY);
                break;
            case RECIPES:
                this.drawRecipes(g, px, py, mouseX, mouseY);
                break;
            default:
                break;
        }

        this.drawInventoryFrames(g, mouseX, mouseY);
        this.drawGridSideText(g, px, py, mode);
        this.drawBottomBar(g, px, py);

        if (!picker) {
            for (Btn b : buildButtons()) {
                this.drawBtn(g, b, mouseX, mouseY);
            }
        }
    }

    private void drawHeader(GuiGraphics g, int px, int py) {
        String title = "FORTUNA";
        int tw = this.font.width(title);
        int total = 14 + tw;
        int sx = px + (W - total) / 2;
        FortunaRender.diamond(g, sx + 5, py + 9, 5.0f, COL_GOLD);
        FortunaRender.diamond(g, sx + 5, py + 9, 2.4f, COL_PANEL_TOP);
        g.drawString(this.font, title, sx + 14, py + 5, COL_TEXT, true);
        g.drawCenteredString(this.font, subtitle(), px + W / 2, py + 22, COL_GOLD);
    }

    private String subtitle() {
        boolean picker = this.menu.isPickerOpen();
        switch (this.menu.getMode()) {
            case UPGRADER:
                return picker ? "Каталог целей" : (spinActive() ? "Апгрейд..." : "Апгрейдер");
            case SHOP:
                return "Магазин";
            case SELL:
                return "Продажа предметов";
            case CASES:
                return "Кейсы · ЛКМ открыть, ПКМ награды";
            case CONFIRM:
                return "Подтверждение";
            case PREVIEW:
                return "Награды кейса";
            case RECIPES:
                return "Крафты";
            default:
                return "Главное меню";
        }
    }

    private void frame(GuiGraphics g, int sx, int sy, int mouseX, int mouseY) {
        int x = this.leftPos + sx;
        int y = this.topPos + sy;
        boolean hov = mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16;
        g.fill(x - 1, y - 1, x + 17, y + 17, hov ? COL_GOLD : COL_SLOT_BORDER);
        g.fill(x, y, x + 16, y + 16, hov ? COL_SLOT_HOVER : COL_SLOT_BG);
    }

    private void drawRecipes(GuiGraphics g, int px, int py, int mouseX, int mouseY) {
        FortunaRender.card(g, px + 96, py + 52, px + 274, py + 146, 6, COL_CARD_BORDER, COL_CARD_TOP, COL_CARD_BOTTOM);
        FortunaRender.diamondGrid(g, px + 98, py + 54, px + 272, py + 144, 14, COL_LATTICE);
        for (int i = 0; i < 9; i++) {
            int sx = FortunaMenu.RECIPE_GRID_X + (i % 3) * 18;
            int sy = FortunaMenu.RECIPE_GRID_Y + (i / 3) * 18;
            this.frame(g, sx, sy, mouseX, mouseY);
        }
        this.frame(g, FortunaMenu.RECIPE_RESULT_X, FortunaMenu.RECIPE_RESULT_Y, mouseX, mouseY);
        g.fill(px + 177, py + 105, px + 197, py + 108, COL_GOLD);
        FortunaRender.triangle(g, px + 197, py + 99, px + 197, py + 113, px + 205, py + 106, COL_GOLD);
        ItemStack res = this.menu.getSlot(FortunaMenu.RECIPE_RESULT_SLOT).getItem();
        if (!res.isEmpty()) {
            g.drawCenteredString(this.font, res.getHoverName().getString(), px + 144, py + 59, COL_GOLD);
        }
    }

    private void drawInventoryFrames(GuiGraphics g, int mouseX, int mouseY) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.frame(g, FortunaMenu.INV_X + col * 18, FortunaMenu.INV_Y + row * 18, mouseX, mouseY);
            }
        }
        for (int col = 0; col < 9; col++) {
            this.frame(g, FortunaMenu.INV_X + col * 18, FortunaMenu.HOTBAR_Y, mouseX, mouseY);
        }
    }

    private void drawGridFrames(GuiGraphics g, int mouseX, int mouseY) {
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 9; col++) {
                this.frame(g, FortunaMenu.GRID_X + col * 18, FortunaMenu.GRID_Y + row * 18, mouseX, mouseY);
            }
        }
    }

    private void drawGridSideText(GuiGraphics g, int px, int py, FortunaMenu.Mode mode) {
        if (mode != FortunaMenu.Mode.SHOP && mode != FortunaMenu.Mode.CASES && mode != FortunaMenu.Mode.PREVIEW
                && mode != FortunaMenu.Mode.RECIPES) {
            return;
        }
        int page = this.menu.getData(FortunaMenu.DATA_PAGE);
        int maxPage = this.menu.getData(FortunaMenu.DATA_MAXPAGE);
        g.drawCenteredString(this.font, "стр.", px + 241, py + 110, COL_DIM);
        g.drawCenteredString(this.font, (page + 1) + "/" + (maxPage + 1), px + 241, py + 122, COL_TEXT);
    }

    private void drawBottomBar(GuiGraphics g, int px, int py) {
        double bal = this.menu.getMoney(FortunaMenu.DATA_BAL_WHOLE, FortunaMenu.DATA_BAL_FRAC);
        String bs = "Баланс: " + Economy.fmt(bal);
        g.drawString(this.font, bs, px + W - 10 - this.font.width(bs), py + 240, COL_GOLD, false);
    }

    private void drawHub(GuiGraphics g, int px, int py, int mouseX, int mouseY) {
        int[][] cards = {{26, 48}, {148, 48}, {26, 98}, {148, 98}};
        String[] titles = {"Апгрейдер", "Магазин", "Кейсы", "Крафты"};
        String[][] desc = {
            {"Улучшай вещи", "риск и шанс"},
            {"Покупка и", "продажа"},
            {"Рулетка", "наград"},
            {"Рецепты", "новых вещей"}
        };
        for (int i = 0; i < 4; i++) {
            int cx = cards[i][0];
            int cy = cards[i][1];
            int w = 114;
            int h = 44;
            boolean hov = mouseX >= px + cx && mouseX < px + cx + w && mouseY >= py + cy && mouseY < py + cy + h;
            FortunaRender.card(g, px + cx, py + cy, px + cx + w, py + cy + h, 6,
                    hov ? COL_GOLD : COL_CARD_BORDER, COL_CARD_TOP, COL_CARD_BOTTOM);
            FortunaRender.diamondGrid(g, px + cx + 2, py + cy + 2, px + cx + w - 2, py + cy + h - 2, 12, COL_LATTICE);
            this.frame(g, i % 2 == 0 ? 32 : 154, i < 2 ? 55 : 105, mouseX, mouseY);
            g.drawString(this.font, titles[i], px + cx + 28, py + cy + 8, COL_GOLD, false);
            g.drawString(this.font, desc[i][0], px + cx + 28, py + cy + 21, COL_TEXT, false);
            g.drawString(this.font, desc[i][1], px + cx + 28, py + cy + 31, COL_DIM, false);
        }
    }

    private void drawUpgrader(GuiGraphics g, int px, int py, int mouseX, int mouseY) {
        FortunaRender.card(g, px + 14, py + 36, px + 94, py + 118, 6, COL_CARD_BORDER, COL_CARD_TOP, COL_CARD_BOTTOM);
        FortunaRender.diamondGrid(g, px + 16, py + 38, px + 92, py + 116, 13, COL_LATTICE);
        FortunaRender.card(g, px + 194, py + 36, px + 274, py + 118, 6, COL_CARD_BORDER, COL_CARD_TOP, COL_CARD_BOTTOM);
        FortunaRender.diamondGrid(g, px + 196, py + 38, px + 272, py + 116, 13, COL_LATTICE);
        this.frame(g, FortunaMenu.HERO_INPUT_X, FortunaMenu.HERO_INPUT_Y, mouseX, mouseY);
        this.frame(g, FortunaMenu.HERO_TARGET_X, FortunaMenu.HERO_TARGET_Y, mouseX, mouseY);

        boolean spin = this.spinActive();
        boolean res = this.resultActive();
        int result = this.menu.getData(FortunaMenu.DATA_RESULT);

        if (!this.menu.getSlot(FortunaMenu.INPUT_SLOT).hasItem()) {
            if (spin) {
                g.drawCenteredString(this.font, "Крутится...", px + 54, py + 74, COL_GOLD);
                g.drawCenteredString(this.font, "удачи!", px + 54, py + 86, COL_DIM);
            } else if (res) {
                g.drawCenteredString(this.font, "Раунд", px + 54, py + 74, COL_DIM);
                g.drawCenteredString(this.font, "завершён", px + 54, py + 86, COL_DIM);
            } else {
                g.drawCenteredString(this.font, "Выбери предмет", px + 54, py + 74, COL_TEXT);
                g.drawCenteredString(this.font, "для апгрейда", px + 54, py + 86, COL_TEXT);
                g.drawCenteredString(this.font, "клик по слоту", px + 54, py + 100, COL_DIM);
            }
        }
        if (res) {
            if (result == 1) {
                g.drawCenteredString(this.font, "ПОБЕДА", px + 234, py + 74, COL_GREEN);
                g.drawCenteredString(this.font, "предмет получен", px + 234, py + 86, COL_GREEN);
            } else {
                g.drawCenteredString(this.font, "ПРОВАЛ", px + 234, py + 74, COL_RED);
                g.drawCenteredString(this.font, "предмет потерян", px + 234, py + 86, COL_RED);
            }
        } else if (spin) {
            g.drawCenteredString(this.font, "Барабан", px + 234, py + 74, COL_GOLD);
            g.drawCenteredString(this.font, "крутится...", px + 234, py + 86, COL_DIM);
        } else if (!this.menu.isSelected()) {
            g.drawCenteredString(this.font, "Выбери желаемый", px + 234, py + 74, COL_TEXT);
            g.drawCenteredString(this.font, "предмет", px + 234, py + 86, COL_TEXT);
            g.drawCenteredString(this.font, "клик — каталог", px + 234, py + 100, COL_DIM);
        } else {
            g.drawCenteredString(this.font, "Цель выбрана", px + 234, py + 74, COL_GREEN);
            g.drawCenteredString(this.font, "клик — сменить", px + 234, py + 86, COL_DIM);
        }
        this.drawGauge(g, px, py, spin, res);
    }

    private void drawGauge(GuiGraphics g, int px, int py, boolean spin, boolean res) {
        int cx = px + 144;
        int cy = py + 76;
        float chanceShown;
        float angleDeg;
        if (spin && this.spinVisual) {
            float p = this.spinProgress();
            float e = 1.0f - (float) Math.pow(1.0 - p, 3.0);
            angleDeg = e * (360.0f * this.spinTurns + this.spinLanding);
            if (p >= 0.999f) {
                angleDeg = 360.0f * this.spinTurns + this.spinLanding;
            }
            chanceShown = ((angleDeg % 360.0f) + 360.0f) % 360.0f / 3.6f;
        } else {
            chanceShown = Math.max(0.0f, Math.min(100.0f, this.animChance));
            angleDeg = chanceShown * 3.6f;
        }
        int c = FortunaRender.chanceColor(chanceShown);
        FortunaRender.disc(g, cx, cy, 43.0f, 0xFF081A20);
        FortunaRender.disc(g, cx, cy, 41.0f, 0xFF0D262D);
        FortunaRender.segmentRing(g, cx, cy, 30.0f, 39.0f, 44, chanceShown / 100.0f, 0xFF17363E, c);
        FortunaRender.disc(g, cx, cy, 27.0f, 0xFF061117);
        double a = Math.toRadians(angleDeg);
        float sx = (float) Math.sin(a);
        float co = (float) Math.cos(a);
        FortunaRender.pointer(g, cx, cy, 25.0f, 41.0f, 2.5f, angleDeg, COL_GOLD);
        FortunaRender.diamond(g, cx + sx * 44.0f, cy - co * 44.0f, 4.0f, COL_GOLD);
        FortunaRender.disc(g, cx, cy, 5.0f, 0xFF0A1D24);
        FortunaRender.disc(g, cx, cy, 2.2f, COL_GOLD);
        String cs = String.format(Locale.ROOT, "%.2f%%", chanceShown);
        g.drawCenteredString(this.font, cs, cx, cy - 10, c);
        if (spin) {
            g.drawCenteredString(this.font, "КРУТИМ...", cx, cy + 2, COL_GOLD);
        } else if (res) {
            int result = this.menu.getData(FortunaMenu.DATA_RESULT);
            g.drawCenteredString(this.font, result == 1 ? "УСПЕХ" : "ПРОВАЛ", cx, cy + 2, result == 1 ? COL_GREEN : COL_RED);
        } else {
            g.drawCenteredString(this.font, "шанс", cx, cy + 2, COL_DIM);
        }
    }

    private void drawPickerOverlay(GuiGraphics g, int mouseX, int mouseY) {
        int px = this.leftPos;
        int py = this.topPos;
        FortunaRender.card(g, px + 14, py + 34, px + 274, py + 230, 6, COL_CARD_BORDER, COL_INNER_TOP, COL_INNER_BOTTOM);
        FortunaRender.diamondGrid(g, px + 16, py + 36, px + 272, py + 228, 14, COL_LATTICE);
        g.drawCenteredString(this.font, "Выбери цель улучшения", px + 144, py + 46, COL_GOLD);
        for (int i = 0; i < FortunaMenu.TARGET_SLOTS.length; i++) {
            int sx = FortunaMenu.PICKER_GRID_X + (i % 10) * 18;
            int sy = FortunaMenu.PICKER_GRID_Y + (i / 10) * 18;
            this.frame(g, sx, sy, mouseX, mouseY);
            ItemStack st = this.menu.getSlot(FortunaMenu.TARGET_SLOTS[i]).getItem();
            if (!st.isEmpty()) {
                g.renderItem(st, px + sx, py + sy);
                g.renderItemDecorations(this.font, st, px + sx, py + sy);
            }
        }
        int page = this.menu.getData(FortunaMenu.DATA_PAGE);
        int maxPage = this.menu.getData(FortunaMenu.DATA_MAXPAGE);
        if (maxPage > 0) {
            g.drawCenteredString(this.font, "Стр. " + (page + 1) + " / " + (maxPage + 1), px + 144, py + 146, COL_DIM);
        }
        int cnt = this.menu.getData(FortunaMenu.DATA_ITEMS);
        g.drawCenteredString(this.font, "Доступных целей: " + cnt, px + 144, py + 162, COL_DIM);
        if (cnt == 0) {
            g.drawCenteredString(this.font, "Положи предмет в слот и проверь его цену", px + 144, py + 178, COL_RED);
        } else {
            g.drawCenteredString(this.font, "Нажми на предмет, чтобы выбрать целью", px + 144, py + 178, COL_DIM);
        }
    }

    private void drawSell(GuiGraphics g, int px, int py, int mouseX, int mouseY) {
        FortunaRender.card(g, px + 88, py + 36, px + 200, py + 120, 6, COL_CARD_BORDER, COL_CARD_TOP, COL_CARD_BOTTOM);
        FortunaRender.diamondGrid(g, px + 90, py + 38, px + 198, py + 118, 13, COL_LATTICE);
        this.frame(g, FortunaMenu.SELL_INPUT_X, FortunaMenu.SELL_INPUT_Y, mouseX, mouseY);
        boolean has = this.menu.getSlot(FortunaMenu.INPUT_SLOT).hasItem();
        double unit = this.menu.getMoney(FortunaMenu.DATA_UNIT_WHOLE, FortunaMenu.DATA_UNIT_FRAC);
        double total = this.menu.getMoney(FortunaMenu.DATA_TOTAL_WHOLE, FortunaMenu.DATA_TOTAL_FRAC);
        if (!has) {
            g.drawCenteredString(this.font, "Положи предмет", px + 144, py + 78, COL_TEXT);
            g.drawCenteredString(this.font, "в слот выше", px + 144, py + 90, COL_DIM);
        } else {
            g.drawCenteredString(this.font, "Цена за шт: " + Economy.fmt(unit), px + 144, py + 76, COL_TEXT);
            g.drawCenteredString(this.font, "Всего: " + Economy.fmt(total), px + 144, py + 90, COL_GOLD);
        }
    }

    private void drawConfirm(GuiGraphics g, int px, int py, int mouseX, int mouseY) {
        FortunaRender.card(g, px + 64, py + 44, px + 224, py + 150, 6, COL_CARD_BORDER, COL_CARD_TOP, COL_CARD_BOTTOM);
        FortunaRender.diamondGrid(g, px + 66, py + 46, px + 222, py + 148, 14, COL_LATTICE);
        this.frame(g, 136, 58, mouseX, mouseY);
        ItemStack icon = this.menu.getSlot(FortunaMenu.CONFIRM_INFO).getItem();
        if (!icon.isEmpty()) {
            String nm = icon.getHoverName().getString();
            if (this.font.width(nm) > 140) {
                nm = this.font.plainSubstrByWidth(nm, 137) + "…";
            }
            g.drawCenteredString(this.font, nm, px + 144, py + 82, COL_GOLD);
        }
        double cost = this.menu.getMoney(FortunaMenu.DATA_UNIT_WHOLE, FortunaMenu.DATA_UNIT_FRAC);
        double bal = this.menu.getMoney(FortunaMenu.DATA_BAL_WHOLE, FortunaMenu.DATA_BAL_FRAC);
        g.drawCenteredString(this.font, "Стоимость: " + Economy.fmt(cost), px + 144, py + 94, COL_TEXT);
        g.drawCenteredString(this.font, "Баланс: " + Economy.fmt(bal), px + 144, py + 105, COL_DIM);
    }

    private List<Btn> buildButtons() {
        List<Btn> l = new ArrayList<Btn>();
        FortunaMenu.Mode mode = this.menu.getMode();
        boolean picker = this.menu.isPickerOpen();
        boolean spinningNow = mode == FortunaMenu.Mode.UPGRADER && this.menu.getData(FortunaMenu.DATA_SPINNING) == 1;
        if (mode == FortunaMenu.Mode.HUB) {
            l.add(new Btn(26, 48, 114, 44, FortunaMenu.BTN_CLICK + 10, "", -1, true));
            l.add(new Btn(148, 48, 114, 44, FortunaMenu.BTN_CLICK + 12, "", -1, true));
            l.add(new Btn(26, 98, 114, 44, FortunaMenu.BTN_CLICK + 14, "", -1, true));
            l.add(new Btn(148, 98, 114, 44, FortunaMenu.BTN_CLICK + 16, "", -1, true));
        }
        if (mode != FortunaMenu.Mode.HUB) {
            String backLabel = (mode == FortunaMenu.Mode.UPGRADER && picker) ? "Закрыть" : "← Назад";
            int backId = (mode == FortunaMenu.Mode.UPGRADER && picker)
                    ? FortunaMenu.BTN_CLICK + FortunaMenu.TARGET_DISPLAY_SLOT
                    : FortunaMenu.BTN_CLICK + FortunaMenu.BACK_SLOT;
            l.add(new Btn(10, 237, 58, 16, backId, backLabel, 1, !spinningNow));
        }
        int page = this.menu.getData(FortunaMenu.DATA_PAGE);
        int maxPage = this.menu.getData(FortunaMenu.DATA_MAXPAGE);
        if (mode == FortunaMenu.Mode.UPGRADER && picker) {
            if (page > 0) {
                l.add(new Btn(200, 42, 28, 16, FortunaMenu.BTN_CLICK + FortunaMenu.PREV_SLOT, "<", 1, true));
            }
            if (page < maxPage) {
                l.add(new Btn(232, 42, 34, 16, FortunaMenu.BTN_CLICK + FortunaMenu.NEXT_SLOT, ">", 1, true));
            }
        } else if (mode == FortunaMenu.Mode.SHOP || mode == FortunaMenu.Mode.CASES
                || mode == FortunaMenu.Mode.PREVIEW || mode == FortunaMenu.Mode.RECIPES) {
            if (page > 0) {
                l.add(new Btn(232, 84, 18, 16, FortunaMenu.BTN_CLICK + FortunaMenu.PREV_SLOT, "<", 1, true));
            }
            if (page < maxPage) {
                l.add(new Btn(252, 84, 18, 16, FortunaMenu.BTN_CLICK + FortunaMenu.NEXT_SLOT, ">", 1, true));
            }
        }
        switch (mode) {
            case UPGRADER:
                if (!picker) {
                    boolean hasInput = this.menu.getSlot(FortunaMenu.INPUT_SLOT).hasItem() && !spinningNow;
                    boolean hasTarget = this.menu.isSelected() && !spinningNow;
                    l.add(new Btn(14, 124, 142, 22, FortunaMenu.BTN_UPGRADE, "УЛУЧШИТЬ", 0, hasInput && hasTarget));
                    String[] labels = {"x2", "x4", "x8", "35%", "55%", "75%"};
                    for (int i = 0; i < 6; i++) {
                        l.add(new Btn(160 + i * 19, 124, 18, 22, FortunaMenu.BTN_PRESET_BASE + i, labels[i],
                                i < 3 ? 1 : (i == 5 ? 6 : 2), hasInput));
                    }
                    l.add(new Btn(194, 36, 80, 82, FortunaMenu.BTN_CLICK + FortunaMenu.TARGET_DISPLAY_SLOT, "", -1, !spinningNow));
                }
                break;
            case SHOP:
                l.add(new Btn(160, 42, 52, 16, 0, "Покупка", 3, true));
                l.add(new Btn(216, 42, 52, 16, FortunaMenu.BTN_CLICK + FortunaMenu.SELL_TAB, "Продажа", 4, true));
                break;
            case SELL:
                l.add(new Btn(160, 42, 52, 16, FortunaMenu.BTN_CLICK + FortunaMenu.BUY_TAB, "Покупка", 4, true));
                l.add(new Btn(216, 42, 52, 16, 0, "Продажа", 3, true));
                l.add(new Btn(100, 128, 88, 20, FortunaMenu.BTN_CLICK + FortunaMenu.SELL_BUTTON, "ПРОДАТЬ ВСЁ", 0,
                        this.menu.getSlot(FortunaMenu.INPUT_SLOT).hasItem()));
                break;
            case CONFIRM:
                l.add(new Btn(78, 120, 64, 20, FortunaMenu.BTN_CLICK + FortunaMenu.CONFIRM_YES, "ОТКРЫТЬ", 0, true));
                l.add(new Btn(146, 120, 64, 20, FortunaMenu.BTN_CLICK + FortunaMenu.CONFIRM_NO, "Отмена", 1, true));
                break;
            default:
                break;
        }
        return l;
    }

    private void drawBtn(GuiGraphics g, Btn b, int mouseX, int mouseY) {
        if (b.style < 0) {
            return;
        }
        int x = this.leftPos + b.x;
        int y = this.topPos + b.y;
        boolean hov = b.enabled && mouseX >= x && mouseX < x + b.w && mouseY >= y && mouseY < y + b.h;
        int border;
        int top;
        int bottom;
        int text;
        switch (b.style) {
            case 0:
                if (!b.enabled) {
                    border = 0xFF1B3037;
                    top = 0xFF0F2329;
                    bottom = 0xFF0A1B21;
                    text = 0xFF5A747A;
                } else if (hov) {
                    border = FortunaRender.lerpColor(0xFF157F72, -1, 0.35f);
                    top = FortunaRender.lerpColor(0xFF7DF5DD, -1, 0.18f);
                    bottom = FortunaRender.lerpColor(0xFF1FAE97, -1, 0.18f);
                    text = 0xFF04201C;
                } else {
                    border = 0xFF157F72;
                    top = 0xFF7DF5DD;
                    bottom = 0xFF1FAE97;
                    text = 0xFF04201C;
                }
                break;
            case 2:
            case 6:
                border = hov ? FortunaRender.lerpColor(0xFF1E4A52, -1, 0.3f) : 0xFF1E4A52;
                top = hov ? FortunaRender.lerpColor(0xFF11303A, -1, 0.12f) : 0xFF11303A;
                bottom = hov ? FortunaRender.lerpColor(0xFF0B222A, -1, 0.12f) : 0xFF0B222A;
                text = !b.enabled ? 0xFF5A747A : (b.style == 6 ? COL_GREEN : COL_GOLD);
                break;
            case 3:
                border = COL_GOLD;
                top = 0xFF12323A;
                bottom = 0xFF0C242B;
                text = COL_GOLD;
                break;
            case 4:
                border = hov ? FortunaRender.lerpColor(0xFF1B3C44, -1, 0.3f) : 0xFF1B3C44;
                top = 0xFF0F262D;
                bottom = 0xFF0A1C22;
                text = hov ? COL_TEXT : COL_DIM;
                break;
            default:
                if (!b.enabled) {
                    border = 0xFF1B3037;
                    top = 0xFF0F2329;
                    bottom = 0xFF0A1B21;
                    text = 0xFF5A747A;
                } else if (hov) {
                    border = FortunaRender.lerpColor(0xFF1E4A52, -1, 0.3f);
                    top = FortunaRender.lerpColor(0xFF11303A, -1, 0.14f);
                    bottom = FortunaRender.lerpColor(0xFF0B222A, -1, 0.14f);
                    text = COL_TEXT;
                } else {
                    border = 0xFF1E4A52;
                    top = 0xFF11303A;
                    bottom = 0xFF0B222A;
                    text = COL_TEXT;
                }
                break;
        }
        FortunaRender.card(g, x, y, x + b.w, y + b.h, b.h >= 20 ? 5 : 4, border, top, bottom);
        int tw = this.font.width(b.label);
        g.drawString(this.font, b.label, x + (b.w - tw) / 2, y + (b.h - 8) / 2, text, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.menu.getMode() == FortunaMenu.Mode.UPGRADER && this.menu.getData(FortunaMenu.DATA_SPINNING) == 1) {
            return true;
        }
        if (button == 0) {
            for (Btn b : buildButtons()) {
                if (!b.enabled) {
                    continue;
                }
                int x = this.leftPos + b.x;
                int y = this.topPos + b.y;
                if (mouseX >= x && mouseX < x + b.w && mouseY >= y && mouseY < y + b.h) {
                    if (b.id > 0) {
                        this.sendButton(b.id);
                    }
                    return true;
                }
            }
        }
        if (this.menu.getMode() == FortunaMenu.Mode.UPGRADER && this.menu.isPickerOpen()) {
            if (button == 0) {
                int rx = (int) (mouseX - this.leftPos);
                int ry = (int) (mouseY - this.topPos);
                for (int i = 0; i < FortunaMenu.TARGET_SLOTS.length; i++) {
                    int sx = FortunaMenu.PICKER_GRID_X + (i % 10) * 18;
                    int sy = FortunaMenu.PICKER_GRID_Y + (i / 10) * 18;
                    if (rx >= sx - 1 && rx < sx + 17 && ry >= sy - 1 && ry < sy + 17) {
                        if (!this.menu.getSlot(FortunaMenu.TARGET_SLOTS[i]).getItem().isEmpty() && this.minecraft != null && this.minecraft.gameMode != null) {
                            this.minecraft.gameMode.handleInventoryMouseClick(this.menu.containerId, FortunaMenu.TARGET_SLOTS[i], 0, ClickType.PICKUP, this.minecraft.player);
                        }
                        return true;
                    }
                }
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void sendButton(int id) {
        if (this.minecraft == null || this.minecraft.gameMode == null) {
            return;
        }
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.9f));
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }
}
