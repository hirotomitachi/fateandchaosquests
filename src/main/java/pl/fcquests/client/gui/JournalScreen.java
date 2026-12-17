package pl.fcquests.client.gui;

import dev.ftb.mods.ftbquests.client.FTBQuestsClient;
import dev.ftb.mods.ftbquests.quest.BaseQuestFile;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import pl.fcquests.client.ClientJournalState;
import pl.fcquests.client.ClientModEvents;
import pl.fcquests.data.MissionDef;
import pl.fcquests.data.MissionLogic;
import pl.fcquests.data.TrackedState;
import pl.fcquests.net.Net;
import pl.fcquests.net.TrackRequestPacket;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Dziennik questow. Uklad: zakladki (Questy / Ukonczone / nick), lista questow po lewej,
 * lista podquestow w srodku, opis aktualnego podquesta po prawej i przycisk "Sledz" / "Odznacz".
 */
public class JournalScreen extends Screen {
    private enum Tab {MISSIONS, COMPLETED}
    private Tab tab = Tab.MISSIONS;
    private String viewedId = null;
    private int selectedSubquest = -1;
    private final ScrollView missionScroll = new ScrollView();
    private final ScrollView subScroll = new ScrollView();
    private final ScrollView descScroll = new ScrollView();
    private long lastClickTime;
    private String lastClickId = "";
    private float scale = 1f;
    private int ox, oy;
    private BaseQuestFile file;
    private TeamData data;
    private final List<MissionDef> list = new ArrayList<>();
    private final Map<String, ItemStack> iconCache = new HashMap<>();

    public JournalScreen() {
        super(Component.translatable("key.fcquests.open"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ dane
    private void updateTransform() {
        GuiTheme.Layout l = GuiTheme.layout;
        scale = Math.min(1f, Math.min((this.width - 8f) / l.width, (this.height - 8f) / l.height));
        if (scale < 0.1f) {
            scale = 0.1f;
        }
        ox = Math.round((this.width - l.width * scale) / 2f);
        oy = Math.round((this.height - l.height * scale) / 2f);
    }

    private void refreshData() {
        file = null;
        data = null;
        try {
            if (FTBQuestsClient.isClientDataLoaded()) {
                file = FTBQuestsClient.getClientQuestFile();
                data = FTBQuestsClient.getClientPlayerData();
            }
        } catch (Exception ignored) {
            file = null;
            data = null;
        }
        list.clear();
        if (file != null && data != null) {
            for (MissionDef m : ClientJournalState.missions) {
                if (!MissionLogic.started(m, file, data)) {
                    continue;
                }
                boolean done = MissionLogic.complete(m, file, data);
                if (done == (tab == Tab.COMPLETED)) {
                    list.add(m);
                }
            }
            final String tracked = ClientJournalState.tracked.missionId;
            list.sort(Comparator.comparing((MissionDef m) -> !m.id.equals(tracked))
                    .thenComparingInt(m -> m.level)
                    .thenComparing(m -> m.title.toLowerCase(Locale.ROOT)));
        }
        if (viewedId == null || findInList(viewedId) == null) {
            viewedId = null;
            if (!list.isEmpty()) {
                MissionDef tr = findInList(ClientJournalState.tracked.missionId);
                viewedId = tr != null ? tr.id : list.get(0).id;
            }
        }
        autoSelectSubquest();
    }

    private MissionDef findInList(String id) {
        if (id == null) {
            return null;
        }
        for (MissionDef m : list) {
            if (m.id.equals(id)) {
                return m;
            }
        }
        return null;
    }

    private ItemStack iconFor(MissionDef m) {
        return iconCache.computeIfAbsent(m.id + "|" + m.icon, k -> {
            if (m.icon.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ResourceLocation rl = ResourceLocation.tryParse(m.icon);
            if (rl == null) {
                return ItemStack.EMPTY;
            }
            Item item = ForgeRegistries.ITEMS.getValue(rl);
            if (item == null || item == Items.AIR) {
                return ItemStack.EMPTY;
            }
            return new ItemStack(item);
        });
    }

    private void autoSelectSubquest() {
        MissionDef m = viewed();
        if (m == null || file == null || data == null) {
            selectedSubquest = -1;
            return;
        }
        int idx = MissionLogic.currentIndex(m, file, data);
        if (idx >= 0) {
            selectedSubquest = idx;
        } else if (!m.subs.isEmpty()) {
            selectedSubquest = m.subs.size() - 1;
        } else {
            selectedSubquest = -1;
        }
    }

    // ------------------------------------------------------------------ rysowanie
    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        updateTransform();
        GuiUtil.setTransform(ox, oy, scale);
        refreshData();
        GuiTheme.Layout l = GuiTheme.layout;
        double lx = (mouseX - ox) / scale;
        double ly = (mouseY - oy) / scale;
        g.pose().pushPose();
        g.pose().translate(ox, oy, 0);
        g.pose().scale(scale, scale, 1f);

        GuiTheme.draw(g, "frame", 0, 0, l.width, l.height);

        renderTabs(g, l);
        renderMissionList(g, l, lx, ly);
        renderSubquests(g, l, lx, ly);
        renderDescription(g, l);
        renderButton(g, l, lx, ly);

        g.pose().popPose();
    }

    private void renderTabs(GuiGraphics g, GuiTheme.Layout l) {
        drawTab(g, l.tabMissions, tab == Tab.MISSIONS ? "tab_active" : "tab_inactive",
                Component.translatable("gui.fcquests.tab.missions"),
                GuiTheme.color(tab == Tab.MISSIONS ? "tabActiveText" : "tabInactiveText"));
        drawTab(g, l.tabCompleted, tab == Tab.COMPLETED ? "tab_active" : "tab_inactive",
                Component.translatable("gui.fcquests.tab.completed"),
                GuiTheme.color(tab == Tab.COMPLETED ? "tabActiveText" : "tabInactiveText"));
        Component nick = Minecraft.getInstance().player != null
                ? Minecraft.getInstance().player.getName()
                : Component.empty();
        drawTab(g, l.tabNick, "tab_static", nick, GuiTheme.color("tabStaticText"));
    }

    private void drawTab(GuiGraphics g, GuiTheme.Rect r, String tex, Component label, int color) {
        GuiTheme.draw(g, tex, r.x, r.y, r.w, r.h);
        int pad = GuiTheme.layout.textPadding;
        GuiUtil.marquee(g, this.font, label, r.x + pad, r.y + (r.h - 8) / 2, r.w - pad * 2, color, true);
    }

    private void renderMissionList(GuiGraphics g, GuiTheme.Layout l, double lx, double ly) {
        GuiTheme.Rect r = l.missionList;
        int rowH = l.rowHeight;
        missionScroll.setBounds(r.x, r.y, r.w, r.h, l.scrollbarWidth, list.size() * rowH, rowH);
        int listW = missionScroll.contentWidth(l.scrollbarGap);
        if (file == null || data == null) {
            GuiUtil.marquee(g, this.font, Component.translatable("gui.fcquests.loading"),
                    r.x + 4, r.y + 6, listW - 8, GuiTheme.color("emptyText"), false);
            return;
        }
        if (list.isEmpty()) {
            GuiUtil.marquee(g, this.font, Component.translatable("gui.fcquests.empty"),
                    r.x + 4, r.y + 6, listW - 8, GuiTheme.color("emptyText"), false);
            return;
        }
        String trackedId = ClientJournalState.tracked.missionId;
        int pad = l.textPadding;
        int slotW = l.iconSlotWidth;
        int rowW = listW - slotW;
        GuiUtil.scissor(g, r.x, r.y, r.x + listW, r.y + r.h);
        for (int i = 0; i < list.size(); i++) {
            int ry = r.y + i * rowH - (int) missionScroll.offset;
            if (ry + rowH <= r.y || ry >= r.y + r.h) {
                continue;
            }
            MissionDef m = list.get(i);
            boolean isTracked = m.id.equals(trackedId);
            boolean viewed = m.id.equals(viewedId);
            boolean hover = lx >= r.x && lx < r.x + listW && ly >= Math.max(ry, r.y) && ly < Math.min(ry + rowH, r.y + r.h);
            String rowTex;
            String slotTex;
            if (isTracked) {
                rowTex = "row_selected";
                slotTex = "icon_slot_selected";
            } else if (viewed) {
                rowTex = "row_viewed";
                slotTex = "icon_slot_viewed";
            } else if (hover) {
                rowTex = "row_hover";
                slotTex = "icon_slot";
            } else {
                rowTex = "row";
                slotTex = "icon_slot";
            }
            GuiTheme.draw(g, rowTex, r.x, ry, rowW, rowH);
            if (slotW > 0) {
                GuiTheme.draw(g, slotTex, r.x + rowW, ry, slotW, rowH);
            }
            if (isTracked && viewed) {
                int x0 = r.x + 3, y0 = ry + 3, x1 = r.x + listW - 3, y1 = ry + rowH - 3;
                g.fill(x0, y0, x1, y0 + 1, 0xFFFFFFFF);
                g.fill(x0, y1 - 1, x1, y1, 0xFFFFFFFF);
                g.fill(x0, y0, x0 + 1, y1, 0xFFFFFFFF);
                g.fill(x1 - 1, y0, x1, y1, 0xFFFFFFFF);
            }
            int color = GuiTheme.color(isTracked ? "rowSelectedText" : "rowText");
            int ty = ry + (rowH - 8) / 2;
            g.drawString(this.font, String.valueOf(m.level), r.x + pad, ty, color, false);
            GuiUtil.marquee(g, this.font, Component.literal(m.title),
                    r.x + pad + l.levelColumnWidth, ty,
                    rowW - pad * 2 - l.levelColumnWidth, color, false);
            ItemStack icon = iconFor(m);
            if (!icon.isEmpty() && slotW >= 16) {
                g.renderItem(icon, r.x + rowW + (slotW - 16) / 2, ry + (rowH - 16) / 2);
            }
        }
        g.disableScissor();
        missionScroll.render(g);
    }

    private MissionDef viewed() {
        return findInList(viewedId);
    }

    private void renderSubquests(GuiGraphics g, GuiTheme.Layout l, double lx, double ly) {
        GuiTheme.Rect r = l.subquestList;
        GuiTheme.draw(g, "panel_subquests", r.x, r.y, r.w, r.h);
        MissionDef m = viewed();
        int ix = r.x + 2, iy = r.y + 2, iw = r.w - 4, ih = r.h - 4;
        int rowH = l.subRowHeight;
        int idx = (m != null && file != null && data != null)
                ? MissionLogic.currentIndex(m, file, data) : 0;
        int n = m == null ? 0 : (idx == -1 ? m.subs.size() : idx + 1);
        subScroll.setBounds(ix, iy, iw, ih, l.scrollbarWidth, n * rowH, rowH);
        if (m == null) {
            return;
        }
        int cw = subScroll.contentWidth(l.scrollbarGap);
        int pad = l.textPadding;
        GuiUtil.scissor(g, ix, iy, ix + cw, iy + ih);
        for (int i = 0; i < n; i++) {
            int ry = iy + i * rowH - (int) subScroll.offset;
            if (ry + rowH <= iy || ry >= iy + ih) {
                continue;
            }
            boolean done = idx == -1 || i < idx;
            boolean isSelected = i == selectedSubquest;
            GuiTheme.draw(g, "subquest_row", ix, ry, cw, rowH);
            if (isSelected) {
                int x0 = ix + 2, y0 = ry + 2, x1 = ix + cw - 2, y1 = ry + rowH - 2;
                g.fill(x0, y0, x1, y0 + 1, 0xFFFFFFFF);
                g.fill(x0, y1 - 1, x1, y1, 0xFFFFFFFF);
                g.fill(x0, y0, x0 + 1, y1, 0xFFFFFFFF);
                g.fill(x1 - 1, y0, x1, y1, 0xFFFFFFFF);
            }
            MutableComponent title = Component.literal(m.subs.get(i).title);
            int textX = ix + pad;
            if (done) {
                title.withStyle(ChatFormatting.BOLD);
                GuiUtil.checkMark(g, textX, ry + (rowH - 6) / 2, GuiTheme.color("subquestText"));
                textX += GuiUtil.CHECK_W + 3;
            }
            GuiUtil.marquee(g, this.font, title, textX, ry + (rowH - 8) / 2,
                    ix + cw - pad - textX, GuiTheme.color("subquestText"), false);
        }
        g.disableScissor();
        subScroll.render(g);
    }

    private List<String> descriptionSource() {
        MissionDef m = viewed();
        if (m == null || file == null || data == null) {
            return List.of();
        }
        if (selectedSubquest >= 0 && selectedSubquest < m.subs.size()) {
            return m.subs.get(selectedSubquest).description;
        }
        int idx = MissionLogic.currentIndex(m, file, data);
        if (tab == Tab.MISSIONS && idx >= 0) {
            return m.subs.get(idx).description;
        }
        if (!m.description.isEmpty()) {
            return m.description;
        }
        return m.subs.isEmpty() ? List.of() : m.subs.get(m.subs.size() - 1).description;
    }

    private void renderDescription(GuiGraphics g, GuiTheme.Layout l) {
        GuiTheme.Rect r = l.description;
        GuiTheme.draw(g, "panel_description", r.x, r.y, r.w, r.h);
        int pad = l.textPadding;
        int ix = r.x + pad, iy = r.y + pad, iw = r.w - pad * 2, ih = r.h - pad * 2;
        int wrapW = Math.max(10, iw - l.scrollbarWidth - l.scrollbarGap);
        int lineH = this.font.lineHeight + 1;
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (String s : descriptionSource()) {
            if (s == null || s.isBlank()) {
                lines.add(FormattedCharSequence.EMPTY);
            } else {
                lines.addAll(this.font.split(Component.literal(s), wrapW));
            }
        }
        descScroll.setBounds(ix, iy, iw, ih, l.scrollbarWidth, lines.size() * lineH, lineH * 2);
        int color = GuiTheme.color("descriptionText");
        GuiUtil.scissor(g, ix, iy, ix + iw, iy + ih);
        for (int i = 0; i < lines.size(); i++) {
            int ly = iy + i * lineH - (int) descScroll.offset;
            if (ly + lineH <= iy || ly >= iy + ih) {
                continue;
            }
            g.drawString(this.font, lines.get(i), ix, ly, color, false);
        }
        g.disableScissor();
        descScroll.render(g);
    }

    private enum ButtonMode {TRACK, UNTRACK, DISABLED}

    private ButtonMode buttonMode() {
        MissionDef v = viewed();
        if (v == null || tab != Tab.MISSIONS) {
            return ButtonMode.DISABLED;
        }
        return v.id.equals(ClientJournalState.tracked.missionId) ? ButtonMode.UNTRACK : ButtonMode.TRACK;
    }

    private void renderButton(GuiGraphics g, GuiTheme.Layout l, double lx, double ly) {
        if (tab == Tab.COMPLETED) {
            return;
        }
        GuiTheme.Rect r = l.button;
        ButtonMode mode = buttonMode();
        boolean enabled = mode != ButtonMode.DISABLED;
        boolean hover = enabled && r.contains(lx, ly);
        String tex = !enabled ? "button_disabled" : (hover ? "button_hover" : "button");
        GuiTheme.draw(g, tex, r.x, r.y, r.w, r.h);
        int pad = l.textPadding;
        String key = mode == ButtonMode.UNTRACK ? "gui.fcquests.untrack" : "gui.fcquests.track";
        GuiUtil.marquee(g, this.font, Component.translatable(key), r.x + pad,
                r.y + (r.h - 8) / 2, r.w - pad * 2,
                GuiTheme.color(enabled ? "buttonText" : "buttonDisabledText"), true);
    }

    // ------------------------------------------------------------------ wejscie
    private void switchTab(Tab t) {
        if (tab != t) {
            tab = t;
            viewedId = null;
            selectedSubquest = -1;
            missionScroll.reset();
            subScroll.reset();
            descScroll.reset();
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) {
            return super.mouseClicked(mx, my, button);
        }
        GuiTheme.Layout l = GuiTheme.layout;
        double lx = (mx - ox) / scale;
        double ly = (my - oy) / scale;
        if (l.tabMissions.contains(lx, ly)) {
            switchTab(Tab.MISSIONS);
            return true;
        }
        if (l.tabCompleted.contains(lx, ly)) {
            switchTab(Tab.COMPLETED);
            return true;
        }
        if (tab == Tab.MISSIONS && l.button.contains(lx, ly)) {
            ButtonMode mode = buttonMode();
            MissionDef v = viewed();
            if (mode == ButtonMode.UNTRACK) {
                Net.CHANNEL.sendToServer(new TrackRequestPacket(""));
            } else if (mode == ButtonMode.TRACK && v != null) {
                Net.CHANNEL.sendToServer(new TrackRequestPacket(v.id));
            }
            return true;
        }
        if (missionScroll.startDrag(lx, ly) || subScroll.startDrag(lx, ly) || descScroll.startDrag(lx, ly)) {
            return true;
        }
        if (missionScroll.contains(lx, ly) && lx < missionScroll.x + missionScroll.contentWidth(l.scrollbarGap)) {
            int idx = (int) ((ly - missionScroll.y + missionScroll.offset) / l.rowHeight);
            if (idx >= 0 && idx < list.size()) {
                MissionDef m = list.get(idx);
                long now = Util.getMillis();
                TrackedState tracked = ClientJournalState.tracked;
                if (!m.id.equals(viewedId)) {
                    viewedId = m.id;
                    subScroll.reset();
                    descScroll.reset();
                    autoSelectSubquest();
                }
                if (tab == Tab.MISSIONS && m.id.equals(lastClickId) && now - lastClickTime <= 350) {
                    boolean isTracked = m.id.equals(tracked.missionId);
                    Net.CHANNEL.sendToServer(new TrackRequestPacket(isTracked ? "" : m.id));
                    lastClickId = "";
                    lastClickTime = 0;
                } else {
                    lastClickId = m.id;
                    lastClickTime = now;
                }
                return true;
            }
        }
        GuiTheme.Rect sr = l.subquestList;
        int six = sr.x + 2, siy = sr.y + 2, siw = sr.w - 4, sih = sr.h - 4;
        if (lx >= six && lx < six + siw && ly >= siy && ly < siy + sih) {
            MissionDef m = viewed();
            if (m != null) {
                int rowH = l.subRowHeight;
                int idx = (int) ((ly - siy + subScroll.offset) / rowH);
                int maxIdx = (MissionLogic.currentIndex(m, file, data) == -1)
                        ? m.subs.size() - 1
                        : MissionLogic.currentIndex(m, file, data);
                if (idx >= 0 && idx <= maxIdx) {
                    selectedSubquest = idx;
                    descScroll.reset();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        double ly = (my - oy) / scale;
        missionScroll.drag(ly);
        subScroll.drag(ly);
        descScroll.drag(ly);
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        missionScroll.stopDrag();
        subScroll.stopDrag();
        descScroll.stopDrag();
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        GuiTheme.Layout l = GuiTheme.layout;
        double lx = (mx - ox) / scale;
        double ly = (my - oy) / scale;
        if (missionScroll.contains(lx, ly)) {
            missionScroll.scrollNotches(delta);
            return true;
        }
        if (subScroll.contains(lx, ly) || l.subquestList.contains(lx, ly)) {
            subScroll.scrollNotches(delta);
            return true;
        }
        if (l.description.contains(lx, ly)) {
            descScroll.scrollNotches(delta);
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ClientModEvents.OPEN_KEY.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
