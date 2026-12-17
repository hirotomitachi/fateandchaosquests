package pl.fcquests.client.gui;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Pomocnicze rysowanie tekstu. */
public final class GuiUtil {
    // Aktualna transformacja ekranu (przesuniecie + skala), ustawiana przez ekran na poczatku renderu.
    private static int originX = 0;
    private static int originY = 0;
    private static float scale = 1f;

    private GuiUtil() {
    }

    /** Ustawia transformacje uzywana przez {@link #scissor}. Wolac na poczatku rysowania ekranu. */
    public static void setTransform(int ox, int oy, float s) {
        originX = ox;
        originY = oy;
        scale = s;
    }

    /**
     * Przyciecie (scissor) we wspolrzednych lokalnych GUI. W Minecraft 1.20.1 GuiGraphics#enableScissor NIE uwzglednia
     * macierzy PoseStack (przesuniecia i skali), wiec bez tego przeliczenia przyciecie trafia w zle miejsce ekranu.
     * Kazde wywolanie trzeba sparowac z g.disableScissor().
     */
    public static void scissor(GuiGraphics g, int x1, int y1, int x2, int y2) {
        int ax1 = originX + (int) Math.floor(x1 * scale);
        int ay1 = originY + (int) Math.floor(y1 * scale);
        int ax2 = originX + (int) Math.ceil(x2 * scale);
        int ay2 = originY + (int) Math.ceil(y2 * scale);
        g.enableScissor(ax1, ay1, Math.max(ax1, ax2), Math.max(ay1, ay2));
    }

    /** Szerokosc ptaszka rysowanego przez {@link #checkMark}. */
    public static final int CHECK_W = 7;

    /** Rysuje maly ptaszek (7x6 px) w lewym gorny rogu (x,y); niezalezny od czcionki. */
    public static void checkMark(GuiGraphics g, int x, int y, int color) {
        int c = 0xFF000000 | color;
        g.fill(x + 5, y, x + 7, y + 1, c);
        g.fill(x + 4, y + 1, x + 6, y + 2, c);
        g.fill(x + 3, y + 2, x + 5, y + 3, c);
        g.fill(x, y + 3, x + 2, y + 4, c);
        g.fill(x + 2, y + 3, x + 4, y + 4, c);
        g.fill(x + 1, y + 4, x + 3, y + 5, c);
        g.fill(x + 2, y + 5, x + 3, y + 6, c);
    }

    /**
     * Tekst, ktory mieszczac sie w szerokosci w jest zwyklym tekstem, a gdy jest za dlugi - przewija sie
     * automatycznie tam i z powrotem (marquee), przyciety do pola.
     */
    public static void marquee(GuiGraphics g, Font font, Component text, int x, int y, int w, int color, boolean center) {
        if (w <= 0) {
            return;
        }
        int tw = font.width(text);
        if (tw <= w) {
            int dx = center ? (w - tw) / 2 : 0;
            g.drawString(font, text, x + dx, y, color, false);
            return;
        }
        int overflow = tw - w;
        double speed = 22.0;
        double pause = 1.2;
        double travel = overflow / speed;
        double cycle = 2 * (travel + pause);
        double t = (Util.getMillis() / 1000.0) % cycle;
        double off;
        if (t < pause) {
            off = 0;
        } else if (t < pause + travel) {
            off = (t - pause) * speed;
        } else if (t < 2 * pause + travel) {
            off = overflow;
        } else {
            off = overflow - (t - 2 * pause - travel) * speed;
        }
        scissor(g, x, y - 1, x + w, y + font.lineHeight + 1);
        g.drawString(font, text, x - (int) Math.round(off), y, color, false);
        g.disableScissor();
    }
}
