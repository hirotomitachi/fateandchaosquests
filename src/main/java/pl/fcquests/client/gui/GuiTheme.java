package pl.fcquests.client.gui;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import pl.fcquests.FCQuests;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Tekstury i uklad GUI dziennika. Wszystko mozna podmienic resourcepackiem:
 *  - tekstury: assets/fcquests/textures/gui/journal/*.png (dowolne rozmiary, nie musza byc kwadratowe)
 *  - uklad, marginesy 9-slice i kolory: assets/fcquests/journal_layout.json
 */
public final class GuiTheme {
    public static final String[] TEXTURE_NAMES = {
            "frame", "tab_active", "tab_inactive", "tab_static",
            "row", "row_hover", "row_viewed", "row_selected",
            "icon_slot", "icon_slot_viewed", "icon_slot_selected",
            "subquest_row", "panel_subquests", "panel_description",
            "scroll_track", "scroll_thumb",
            "button", "button_hover", "button_disabled"
    };

    public static final class Rect {
        public int x, y, w, h;

        public Rect() {
        }

        public Rect(int x, int y, int w, int h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        public boolean contains(double px, double py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    /** Uklad GUI (wartosci domyslne = koncept ze szkicu). Pola brakujace w JSON zostaja domyslne. */
    public static final class Layout {
        public int width = 400;
        public int height = 204;
        public Rect tabMissions = new Rect(0, 0, 133, 22);
        public Rect tabCompleted = new Rect(135, 0, 131, 22);
        public Rect tabNick = new Rect(267, 0, 133, 22);
        public Rect missionList = new Rect(0, 24, 133, 180);
        public Rect subquestList = new Rect(135, 47, 131, 94);
        public Rect description = new Rect(267, 24, 133, 157);
        public Rect button = new Rect(267, 183, 133, 21);
        public int rowHeight = 22;
        public int subRowHeight = 20;
        public int iconSlotWidth = 20;
        public int levelColumnWidth = 18;
        public int scrollbarWidth = 6;
        public int scrollbarGap = 2;
        public int textPadding = 4;
        public Map<String, int[]> borders = new HashMap<>();
        public Map<String, String> colors = new HashMap<>();
    }

    public static final class Tex {
        public ResourceLocation loc;
        public int w, h;
        public int bl = 2, bt = 2, br = 2, bb = 2;
    }

    private static final Map<String, int[]> DEFAULT_BORDERS = new HashMap<>();
    private static final Map<String, Integer> DEFAULT_COLORS = new HashMap<>();

    static {
        DEFAULT_BORDERS.put("frame", new int[]{3, 3, 3, 3});
        DEFAULT_BORDERS.put("scroll_track", new int[]{1, 1, 1, 1});
        DEFAULT_BORDERS.put("scroll_thumb", new int[]{1, 1, 1, 1});

        DEFAULT_COLORS.put("tabActiveText", 0xFFFFFF);
        DEFAULT_COLORS.put("tabInactiveText", 0x000000);
        DEFAULT_COLORS.put("tabStaticText", 0x000000);
        DEFAULT_COLORS.put("rowText", 0x000000);
        DEFAULT_COLORS.put("rowSelectedText", 0xFFFFFF);
        DEFAULT_COLORS.put("subquestText", 0x000000);
        DEFAULT_COLORS.put("descriptionText", 0x1A1A1A);
        DEFAULT_COLORS.put("buttonText", 0xFFFFFF);
        DEFAULT_COLORS.put("buttonDisabledText", 0xAAAAAA);
        DEFAULT_COLORS.put("emptyText", 0x555555);
    }

    private static final Map<String, Tex> TEX = new HashMap<>();
    public static volatile Layout layout = new Layout();

    private GuiTheme() {
    }

    public static void reload(ResourceManager rm) {
        Layout loaded = new Layout();
        try {
            Optional<Resource> res = rm.getResource(new ResourceLocation(FCQuests.MODID, "journal_layout.json"));
            if (res.isPresent()) {
                try (InputStream in = res.get().open();
                     InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                    Layout parsed = new Gson().fromJson(reader, Layout.class);
                    if (parsed != null) {
                        loaded = sanitize(parsed);
                    }
                }
            }
        } catch (Exception e) {
            FCQuests.LOGGER.warn("[FCQuests] Niepoprawny journal_layout.json - uzywam ukladu domyslnego", e);
            loaded = new Layout();
        }
        layout = loaded;

        Map<String, Tex> newTex = new HashMap<>();
        for (String name : TEXTURE_NAMES) {
            ResourceLocation loc = new ResourceLocation(FCQuests.MODID, "textures/gui/journal/" + name + ".png");
            try {
                Optional<Resource> res = rm.getResource(loc);
                if (res.isEmpty()) {
                    continue;
                }
                try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
                    Tex t = new Tex();
                    t.loc = loc;
                    t.w = img.getWidth();
                    t.h = img.getHeight();
                    int[] b = loaded.borders.get(name);
                    if (b == null) {
                        b = DEFAULT_BORDERS.get(name);
                    }
                    if (b != null && b.length == 4) {
                        t.bl = b[0];
                        t.bt = b[1];
                        t.br = b[2];
                        t.bb = b[3];
                    }
                    newTex.put(name, t);
                }
            } catch (Exception e) {
                FCQuests.LOGGER.warn("[FCQuests] Nie mozna wczytac tekstury {} - uzywam zastepczej", name, e);
            }
        }
        TEX.clear();
        TEX.putAll(newTex);
    }

    private static Layout sanitize(Layout l) {
        Layout d = new Layout();
        if (l.width < 100) l.width = d.width;
        if (l.height < 60) l.height = d.height;
        if (l.tabMissions == null) l.tabMissions = d.tabMissions;
        if (l.tabCompleted == null) l.tabCompleted = d.tabCompleted;
        if (l.tabNick == null) l.tabNick = d.tabNick;
        if (l.missionList == null) l.missionList = d.missionList;
        if (l.subquestList == null) l.subquestList = d.subquestList;
        if (l.description == null) l.description = d.description;
        if (l.button == null) l.button = d.button;
        if (l.rowHeight < 8) l.rowHeight = d.rowHeight;
        if (l.subRowHeight < 8) l.subRowHeight = d.subRowHeight;
        if (l.iconSlotWidth < 0) l.iconSlotWidth = d.iconSlotWidth;
        if (l.levelColumnWidth < 0) l.levelColumnWidth = d.levelColumnWidth;
        if (l.scrollbarWidth < 2) l.scrollbarWidth = d.scrollbarWidth;
        if (l.scrollbarGap < 0) l.scrollbarGap = 0;
        if (l.textPadding < 0) l.textPadding = 0;
        if (l.borders == null) l.borders = new HashMap<>();
        if (l.colors == null) l.colors = new HashMap<>();
        return l;
    }

    public static int color(String name) {
        String s = layout.colors.get(name);
        if (s != null) {
            try {
                String t = s.startsWith("#") ? s.substring(1) : s;
                return Integer.parseInt(t, 16) & 0xFFFFFF;
            } catch (NumberFormatException ignored) {
                // spadamy do domyslnego
            }
        }
        Integer def = DEFAULT_COLORS.get(name);
        return def != null ? def : 0x000000;
    }

    /** Rysuje teksture o nazwie name rozciagnieta na (x,y,w,h) metoda 9-slice. Gdy brak tekstury - prosty prostokat. */
    public static void draw(GuiGraphics g, String name, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) {
            return;
        }
        Tex t = TEX.get(name);
        if (t == null) {
            fallback(g, name, x, y, w, h);
            return;
        }
        int bl = Math.min(t.bl, t.w / 2), br = Math.min(t.br, t.w - bl);
        int bt = Math.min(t.bt, t.h / 2), bb = Math.min(t.bb, t.h - bt);
        if (w <= bl + br || h <= bt + bb) {
            g.blit(t.loc, x, y, w, h, 0, 0, t.w, t.h, t.w, t.h);
            return;
        }
        int cw = w - bl - br, ch = h - bt - bb;
        int sw = t.w - bl - br, sh = t.h - bt - bb;

        piece(g, t, x, y, bl, bt, 0, 0, bl, bt);
        piece(g, t, x + bl, y, cw, bt, bl, 0, sw, bt);
        piece(g, t, x + bl + cw, y, br, bt, t.w - br, 0, br, bt);

        piece(g, t, x, y + bt, bl, ch, 0, bt, bl, sh);
        piece(g, t, x + bl, y + bt, cw, ch, bl, bt, sw, sh);
        piece(g, t, x + bl + cw, y + bt, br, ch, t.w - br, bt, br, sh);

        piece(g, t, x, y + bt + ch, bl, bb, 0, t.h - bb, bl, bb);
        piece(g, t, x + bl, y + bt + ch, cw, bb, bl, t.h - bb, sw, bb);
        piece(g, t, x + bl + cw, y + bt + ch, br, bb, t.w - br, t.h - bb, br, bb);
    }

    private static void piece(GuiGraphics g, Tex t, int dx, int dy, int dw, int dh, int sx, int sy, int sw, int sh) {
        if (dw <= 0 || dh <= 0 || sw <= 0 || sh <= 0) {
            return;
        }
        g.blit(t.loc, dx, dy, dw, dh, (float) sx, (float) sy, sw, sh, t.w, t.h);
    }

    private static void fallback(GuiGraphics g, String name, int x, int y, int w, int h) {
        boolean dark = name.equals("tab_active") || name.equals("row_selected") || name.equals("icon_slot_selected")
                || name.equals("button") || name.equals("scroll_thumb");
        int fill = dark ? 0xFF000000 : (name.equals("button_disabled") ? 0xFF888888 : (name.equals("button_hover") ? 0xFF333333
                : (name.equals("scroll_track") ? 0xFFBBBBBB : (name.equals("row_hover") ? 0xFFDDDDDD
                : (name.equals("row_viewed") || name.equals("icon_slot_viewed") ? 0xFFB0B0B0 : 0xFFFFFFFF)))));
        int border = 0xFF000000;
        g.fill(x, y, x + w, y + h, border);
        if (w > 2 && h > 2) {
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
        }
    }
}
