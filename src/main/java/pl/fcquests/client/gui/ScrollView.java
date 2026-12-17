package pl.fcquests.client.gui;

import net.minecraft.client.gui.GuiGraphics;

/** Prosty przewijany obszar z paskiem (wspolrzedne lokalne GUI). */
final class ScrollView {
    int x, y, w, h;
    int barW = 6;
    int contentH;
    int step = 10;
    double offset;
    private boolean dragging;
    private double dragStartY;
    private double dragStartOffset;

    void setBounds(int x, int y, int w, int h, int barW, int contentH, int step) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.barW = barW;
        this.contentH = contentH;
        this.step = Math.max(1, step);
        clamp();
    }

    void reset() {
        offset = 0;
        dragging = false;
    }

    int maxOffset() {
        return Math.max(0, contentH - h);
    }

    boolean needsBar() {
        return contentH > h;
    }

    int barX() {
        return x + w - barW;
    }

    /** Szerokosc obszaru na tresc (bez paska). */
    int contentWidth(int gap) {
        return w - (needsBar() ? barW + gap : 0);
    }

    private void clamp() {
        offset = Math.max(0, Math.min(offset, maxOffset()));
    }

    boolean contains(double lx, double ly) {
        return lx >= x && lx < x + w && ly >= y && ly < y + h;
    }

    void scrollNotches(double notches) {
        offset -= notches * step;
        clamp();
    }

    private int thumbH() {
        if (contentH <= 0) {
            return h;
        }
        int t = (int) ((long) h * h / contentH);
        return Math.max(14, Math.min(h, t));
    }

    private int thumbY() {
        int max = maxOffset();
        if (max == 0) {
            return y;
        }
        return y + (int) Math.round((h - thumbH()) * (offset / max));
    }

    boolean startDrag(double lx, double ly) {
        if (!needsBar() || lx < barX() || lx >= x + w || ly < y || ly >= y + h) {
            return false;
        }
        int th = thumbH();
        int ty = thumbY();
        if (ly < ty || ly >= ty + th) {
            // klik w tor - przeskocz tak, by uchwyt byl pod kursorem
            double track = h - th;
            if (track > 0) {
                offset = (ly - y - th / 2.0) / track * maxOffset();
                clamp();
            }
        }
        dragging = true;
        dragStartY = ly;
        dragStartOffset = offset;
        return true;
    }

    void drag(double ly) {
        if (!dragging) {
            return;
        }
        double track = h - thumbH();
        if (track > 0) {
            offset = dragStartOffset + (ly - dragStartY) * maxOffset() / track;
            clamp();
        }
    }

    void stopDrag() {
        dragging = false;
    }

    void render(GuiGraphics g) {
        if (!needsBar()) {
            return;
        }
        GuiTheme.draw(g, "scroll_track", barX(), y, barW, h);
        GuiTheme.draw(g, "scroll_thumb", barX(), thumbY(), barW, thumbH());
    }
}
