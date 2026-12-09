package dev.aurora.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.lwjgl.glfw.GLFW;

import dev.aurora.AuroraClient;
import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.module.impl.Interface;
import dev.aurora.render.Animation;
import dev.aurora.render.Lang;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

/**
 * ClickGUI в виде одного окна: шапка, поиск, вкладки категорий и сетка карточек модулей.
 * ЛКМ по карточке — вкл/выкл, ПКМ — настройки, СКМ — назначить клавишу.
 */
public class ClickGuiScreen extends Screen {
    private static final int CARD_H = 36, GAP = 8;
    private static final int[][] PRESETS = {
            {0, 0}, {0xFF7B86F0, 0xFF5C6BD8}, {0xFFA78BFA, 0xFF7C5CE0}, {0xFF4ADE80, 0xFF22A55B}, {0xFF9CA3AF, 0xFF6B7280}};
    private static int[] last = new int[]{0, 0, 0, 0};
    private static Category tab = Category.HUD;

    private final Animation open = new Animation(0, 12);
    private final Map<Module, Animation> hover = new HashMap<>();
    private final List<Hit> hits = new ArrayList<>();

    private Module binding;
    private Setting.Num dragging;
    private int dragX, dragW;
    private Setting.ColorPick dragColor;
    private int dragPart, colX, colY, colW;
    private boolean closing, finished;
    private double scroll;
    private int contentH;
    private String query = "";
    private boolean searching;
    private int cx0, cy0, cw, ch;

    private static final class Hit {
        final int x, y, w, h, type; // 0 карточка, 1 настройка, 2 вкладка, 4 пресет цвета, 5 поиск
        final Module module;
        final Setting setting;
        final Category category;
        final boolean clipped;
        final int index;

        Hit(int x, int y, int w, int h, int type, Module m, Setting s, Category c, boolean clipped, int index) {
            this.x = x; this.y = y; this.w = w; this.h = h; this.type = type;
            this.module = m; this.setting = s; this.category = c; this.clipped = clipped; this.index = index;
        }

        boolean in(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    public ClickGuiScreen() {
        super(Text.literal(AuroraClient.NAME));
        open.setTarget(1);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // свой фон рисуется в render()
    }

    /** Находится ли курсор над окном GUI (чтобы не перетаскивать HUD под ним). */
    public static boolean overPanel(double mx, double my) {
        return mx >= last[0] && mx < last[0] + last[2] && my >= last[1] && my < last[1] + last[3];
    }

    @Override
    public void close() {
        if (!closing) {
            closing = true;
            open.setTarget(0f);
        }
    }

    @Override
    public void removed() {
        dev.aurora.config.ConfigManager.save("autosave");
        super.removed();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll -= vertical * 24;
        return true;
    }

    private static String clip(String s, int max) {
        if (Render2D.textWidth(s) <= max) return s;
        while (s.length() > 1 && Render2D.textWidth(s + "…") > max) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    // ─────────────────────────── отрисовка ───────────────────────────

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        hits.clear();
        Theme t = Theme.current();
        float o = open.get();
        if (closing && o < 0.04f && !finished) {
            finished = true;
            super.close();
            return;
        }
        if (Interface.dim) ctx.fill(0, 0, width, height, Render2D.alpha(0x000000, (int) (130 * o)));
        if (dragging != null) updateSlider(mx);
        if (dragColor != null) updateColor(mx, my);

        int W = Math.min(440, width - 16), H = Math.min(310, height - 16);
        int x0 = (width - W) / 2, y0 = (height - H) / 2;
        last = new int[]{x0, y0, W, H};

        ctx.getMatrices().pushMatrix();
        float s = 0.95f + 0.05f * o;
        ctx.getMatrices().translate(width / 2f, height / 2f + (1 - o) * (1 - o) * 16);
        ctx.getMatrices().scale(s, s);
        ctx.getMatrices().translate(-width / 2f, -height / 2f);

        Render2D.shadow(ctx, x0, y0, W, H, 14, 0xFF000000, 10);
        Render2D.roundRect(ctx, x0, y0, W, H, 14, t.bg);
        Render2D.roundOutline(ctx, x0, y0, W, H, 14, 0x22FFFFFF);

        int accent = Theme.accent(0f);
        drawHeader(ctx, x0, y0, W, mx, my, accent);
        drawTabs(ctx, x0, y0 + 62, W, mx, my, accent);

        cx0 = x0 + 14;
        cy0 = y0 + 100;
        cw = W - 28;
        ch = H - 100 - 34;
        drawContent(ctx, t, mx, my);
        drawFooter(ctx, x0, y0, W, H, mx, my, accent);

        ctx.getMatrices().popMatrix();
    }

    private void drawHeader(DrawContext ctx, int x0, int y0, int W, int mx, int my, int accent) {
        Render2D.roundRect(ctx, x0 + 14, y0 + 14, 34, 34, 9, Render2D.alpha(accent, 70));
        Render2D.roundOutline(ctx, x0 + 14, y0 + 14, 34, 34, 9, Render2D.alpha(accent, 160));
        dev.aurora.render.Logo.draw(ctx, x0 + 17, y0 + 17, 28);

        String[] parts = AuroraClient.NAME.split(" ", 2);
        int tx = x0 + 58;
        Render2D.text(ctx, parts[0] + " ", tx, y0 + 16, Theme.TEXT);
        if (parts.length > 1) Render2D.text(ctx, parts[1], tx + Render2D.textWidth(parts[0] + " "), y0 + 16, accent);
        Render2D.text(ctx, "v1.0  ·  by ", tx, y0 + 30, Theme.DIM_DARK);
        Render2D.text(ctx, "nickoneway", tx + Render2D.textWidth("v1.0  ·  by "), y0 + 30, accent);

        int sw = Math.min(170, W - 220), sx = x0 + W - 14 - sw, sy = y0 + 20;
        Render2D.roundRect(ctx, sx, sy, sw, 22, 11, searching ? 0x28FFFFFF : 0x16FFFFFF);
        Render2D.roundOutline(ctx, sx, sy, sw, 22, 11, searching ? Render2D.alpha(accent, 150) : 0x1AFFFFFF);
        Render2D.roundOutline(ctx, sx + 9, sy + 6, 7, 7, 3, Theme.DIM_DARK);
        ctx.fill(sx + 15, sy + 13, sx + 17, sy + 15, Theme.DIM_DARK);
        String shown = query.isEmpty() && !searching ? "Поиск" : query + (searching && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "");
        Render2D.text(ctx, clip(shown, sw - 34), sx + 22, sy + 7, query.isEmpty() ? Theme.DIM_DARK : Theme.TEXT);
        hits.add(new Hit(sx, sy, sw, 22, 5, null, null, null, false, 0));
    }

    private void drawTabs(DrawContext ctx, int x0, int y, int W, int mx, int my, int accent) {
        int bx = x0 + 14, bw = W - 28, bh = 28;
        Render2D.roundRect(ctx, bx, y, bw, bh, 14, 0x12FFFFFF);
        Render2D.roundOutline(ctx, bx, y, bw, bh, 14, 0x16FFFFFF);
        Category[] cats = Category.values();
        int tw = (bw - 8) / cats.length;
        for (int i = 0; i < cats.length; i++) {
            Category c = cats[i];
            int tx = bx + 4 + i * tw;
            boolean sel = c == tab && query.isEmpty();
            boolean hov = mx >= tx && mx < tx + tw && my >= y && my < y + bh;
            if (sel) {
                Render2D.roundRectGradient(ctx, tx, y + 3, tw, bh - 6, 11, accent, Render2D.lerp(accent, Theme.accent(0.6f), 0.5f), true);
            }
            int col = sel ? 0xFFFFFFFF : (hov ? Theme.TEXT : Theme.DIM_DARK);
            int cw2 = Render2D.textWidth(c.title) + 14;
            int ix = tx + (tw - cw2) / 2;
            drawTabIcon(ctx, i, ix, y + 10, col);
            Render2D.text(ctx, c.title, ix + 14, y + 10, col);
            hits.add(new Hit(tx, y, tw, bh, 2, null, null, c, false, 0));
        }
    }

    private void drawTabIcon(DrawContext ctx, int i, int x, int y, int col) {
        switch (i) {
            case 0 -> { Render2D.roundOutline(ctx, x, y, 9, 8, 2, col); ctx.fill(x + 2, y + 3, x + 7, y + 4, col); }
            case 1 -> { Render2D.roundOutline(ctx, x, y + 1, 9, 6, 3, col); ctx.fill(x + 3, y + 3, x + 6, y + 5, col); }
            case 2 -> { Render2D.roundOutline(ctx, x, y, 9, 9, 4, col); ctx.fill(x + 4, y, x + 5, y + 9, col); }
            case 3 -> { Render2D.roundOutline(ctx, x, y, 9, 9, 4, col); ctx.fill(x + 4, y + 4, x + 5, y + 7, col); ctx.fill(x + 4, y + 2, x + 5, y + 3, col); }
            default -> { Render2D.roundOutline(ctx, x, y, 9, 7, 2, col); ctx.fill(x + 3, y + 8, x + 6, y + 9, col); }
        }
    }

    private List<Module> visibleModules() {
        if (query.isEmpty()) return ModuleManager.byCategory(tab);
        String q = query.toLowerCase(Locale.ROOT);
        List<Module> out = new ArrayList<>();
        for (Module m : ModuleManager.all()) {
            if (m.name.toLowerCase(Locale.ROOT).contains(q) || m.description.toLowerCase(Locale.ROOT).contains(q)) out.add(m);
        }
        return out;
    }

    private void drawContent(DrawContext ctx, Theme t, int mx, int my) {
        List<Module> mods = visibleModules();
        int colW2 = (cw - GAP) / 2;
        int[] colY2 = {0, 0};

        ctx.enableScissor(cx0 - 2, cy0, cx0 + cw + 2, cy0 + ch);
        // сначала высота, чтобы ограничить прокрутку
        int[] heights = {0, 0};
        for (Module m : mods) {
            int c = heights[0] <= heights[1] ? 0 : 1;
            heights[c] += cardHeight(m) + GAP;
        }
        contentH = Math.max(heights[0], heights[1]);
        scroll = Math.max(0, Math.min(Math.max(0, contentH - ch), scroll));

        for (Module m : mods) {
            int c = colY2[0] <= colY2[1] ? 0 : 1;
            int x = cx0 + c * (colW2 + GAP);
            int y = cy0 + colY2[c] - (int) scroll;
            int h = drawCard(ctx, t, m, x, y, colW2, mx, my);
            colY2[c] += h + GAP;
        }
        if (mods.isEmpty()) Render2D.textCentered(ctx, "Ничего не найдено", cx0 + cw / 2, cy0 + 20, Theme.DIM_DARK);
        ctx.disableScissor();
    }

    private int settingsHeight(Module m) {
        int h = 0;
        for (Setting s : m.settings) if (s.isVisible()) h += rowHeight(s);
        return h > 0 ? h + 8 : 0;
    }

    private int cardHeight(Module m) {
        return CARD_H + (int) (settingsHeight(m) * m.expandAnim.get());
    }

    private int rowHeight(Setting s) {
        if (s instanceof Setting.ColorPick) return 66;
        return s instanceof Setting.Num ? 26 : 18;
    }

    private int drawCard(DrawContext ctx, Theme t, Module m, int x, int y, int w, int mx, int my) {
        float ta = m.toggleAnim.get();
        float ea = m.expandAnim.get();
        int sh = (int) (settingsHeight(m) * ea);
        int h = CARD_H + sh;
        int accent = Theme.accent(x * 0.004f);

        boolean inView = my >= cy0 && my < cy0 + ch;
        boolean hov = binding == null && inView && mx >= x && mx < x + w && my >= y && my < y + CARD_H;
        Animation ha = hover.computeIfAbsent(m, k -> new Animation(0, 16));
        ha.setTarget(hov ? 1 : 0);
        float hv = ha.get();

        int bg = Render2D.lerp(Render2D.lerp(t.card, 0xFFFFFFFF, 0.04f * hv), accent, 0.17f * ta);
        Render2D.roundRect(ctx, x, y, w, h, 10, bg);
        Render2D.roundOutline(ctx, x, y, w, h, 10, Render2D.lerp(0x16FFFFFF, Render2D.alpha(accent, 170), ta));

        int tx = x + 14;
        Render2D.text(ctx, m.name, tx, y + 8, Render2D.lerp(0xFFE2E4EC, Theme.TEXT, ta));
        Render2D.text(ctx, clip(m.description, w - 74), tx, y + 21, Theme.DIM_DARK);

        // переключатель
        int sx = x + w - 14 - 28, sy = y + 11;
        Render2D.roundRect(ctx, sx, sy, 28, 14, 7, Render2D.lerp(0xFF2E2D36, accent, ta));
        int kx = sx + 2 + (int) (14 * ta);
        Render2D.roundRect(ctx, kx, sy + 2, 10, 10, 5, 0xFFFFFFFF);

        // стрелка настроек и бинд
        int rx = sx - 14;
        if (!m.settings.isEmpty()) {
            chevron(ctx, rx, y + 16, ea > 0.5f, Theme.DIM_DARK);
            rx -= 12;
        }
        if (binding == m || m.bind != GLFW.GLFW_KEY_UNKNOWN) {
            String b = binding == m ? "..." : m.getBindName();
            Render2D.text(ctx, b, rx - Render2D.textWidth(b), y + 8, Theme.DIM_DARK);
        }
        hits.add(new Hit(x, y, w, CARD_H, 0, m, null, null, true, 0));

        if (ea > 0.02f && sh > 1) {
            ctx.enableScissor(x, Math.max(y + CARD_H, cy0), x + w, Math.min(y + h, cy0 + ch));
            Render2D.gradientH(ctx, x + 12, y + CARD_H - 1, w - 24, 1, 0x14FFFFFF, 0x14FFFFFF);
            int sy2 = y + CARD_H + 4;
            for (Setting s : m.settings) {
                if (!s.isVisible()) continue;
                sy2 += drawSetting(ctx, m, s, x + 10, sy2, w - 20, ea);
            }
            ctx.disableScissor();
        }
        return h;
    }

    private void chevron(DrawContext ctx, int x, int y, boolean up, int col) {
        for (int i = 0; i < 4; i++) {
            int yy = up ? y + 3 - i : y + i;
            ctx.fill(x + i, yy, x + i + 1, yy + 1, col);
            ctx.fill(x + 7 - i, yy, x + 8 - i, yy + 1, col);
        }
    }

    private int drawSetting(DrawContext ctx, Module m, Setting s, int x, int y, int w, float ea) {
        boolean active = ea > 0.9f;
        int accent = Theme.accent(y * 0.004f);
        String name = Lang.t(s.name);

        if (s instanceof Setting.Bool b) {
            b.anim.setTarget(b.get() ? 1 : 0);
            float a = b.anim.get();
            Render2D.text(ctx, name, x, y + 5, 0xFFC4C8D6);
            int sx = x + w - 24;
            Render2D.roundRect(ctx, sx, y + 3, 24, 12, 6, Render2D.lerp(0xFF2E2D36, accent, a));
            Render2D.roundRect(ctx, sx + 2 + (int) (12 * a), y + 5, 8, 8, 4, 0xFFFFFFFF);
            if (active) hits.add(new Hit(x, y, w, 18, 1, m, s, null, true, 0));
            return 18;
        }

        if (s instanceof Setting.Num n) {
            Render2D.text(ctx, name, x, y + 3, 0xFFC4C8D6);
            String val = n.step >= 1 ? String.valueOf((int) n.get()) : String.format(Locale.ROOT, "%.2f", n.get());
            Render2D.text(ctx, val, x + w - Render2D.textWidth(val), y + 3, Theme.DIM);
            int ty = y + 18;
            Render2D.roundRect(ctx, x, ty, w, 4, 2, 0xFF2E2D36);
            float p = (float) ((n.get() - n.min) / (n.max - n.min));
            int fw = (int) (w * p);
            if (fw > 0) Render2D.roundRectGradient(ctx, x, ty, Math.max(fw, 3), 4, 2, accent, Theme.accent(0.6f), true);
            int kx = Math.max(x, Math.min(x + w - 8, x + fw - 4));
            Render2D.roundRect(ctx, kx, ty - 2, 8, 8, 4, 0xFFFFFFFF);
            if (active) hits.add(new Hit(x, y + 12, w, 14, 1, m, s, null, true, 0));
            return 26;
        }

        if (s instanceof Setting.ColorPick cp) {
            Render2D.text(ctx, name, x, y + 3, 0xFFC4C8D6);
            Render2D.roundRect(ctx, x + w - 26, y + 2, 26, 9, 4, cp.get());
            Render2D.roundOutline(ctx, x + w - 26, y + 2, 26, 9, 4, 0x40FFFFFF);
            int hy = y + 15, sy = y + 26, shh = 36;
            for (int i = 0; i < w; i += 2) ctx.fill(x + i, hy, x + Math.min(w, i + 2), hy + 7, Theme.hsv(i * 360f / w, 1f, 1f));
            int hx = x + (int) (cp.h / 360f * (w - 1));
            ctx.fill(hx - 1, hy - 1, hx + 1, hy + 8, 0xFFFFFFFF);
            for (int i = 0; i < w; i += 2) {
                for (int j = 0; j < shh; j += 3) {
                    ctx.fill(x + i, sy + j, x + Math.min(w, i + 2), sy + Math.min(shh, j + 3),
                            Theme.hsv(cp.h, i / (float) (w - 1), 1f - j / (float) (shh - 1)));
                }
            }
            int mxp = x + (int) (cp.s * (w - 1)), myp = sy + (int) ((1f - cp.v) * (shh - 1));
            ctx.fill(mxp - 2, myp - 2, mxp + 3, myp + 3, 0xFF000000);
            ctx.fill(mxp - 1, myp - 1, mxp + 2, myp + 2, 0xFFFFFFFF);
            if (active) hits.add(new Hit(x, y + 14, w, 50, 1, m, s, null, true, 0));
            return 66;
        }

        if (s instanceof Setting.Button) {
            Render2D.roundRect(ctx, x, y + 1, w, 16, 6, 0x22FFFFFF);
            Render2D.textCentered(ctx, name, x + w / 2, y + 5, Theme.TEXT);
            if (active) hits.add(new Hit(x, y, w, 18, 1, m, s, null, true, 0));
            return 18;
        }

        if (s instanceof Setting.Mode md) {
            Render2D.text(ctx, name, x, y + 5, 0xFFC4C8D6);
            String val = Lang.t(md.get());
            int vw = Render2D.textWidth(val) + 12;
            Render2D.roundRect(ctx, x + w - vw, y + 1, vw, 16, 8, Render2D.alpha(accent, 50));
            Render2D.text(ctx, val, x + w - vw + 6, y + 5, accent);
            if (active) hits.add(new Hit(x, y, w, 18, 1, m, s, null, true, 0));
            return 18;
        }
        return 0;
    }

    private void drawFooter(DrawContext ctx, int x0, int y0, int W, int H, int mx, int my, int accent) {
        int fy = y0 + H - 26;
        ctx.fill(x0 + 14, fy - 6, x0 + W - 14, fy - 5, 0x14FFFFFF);
        int x = x0 + 14;
        if (binding != null) {
            Render2D.text(ctx, "Нажмите клавишу для «" + binding.name + "»  (ESC — отмена, DEL — убрать)", x, fy + 3, Theme.DIM);
        } else {
            String[][] chips = {{"ЛКМ", "вкл / выкл"}, {"ПКМ", "настройки"}, {"СКМ", "клавиша"}};
            for (String[] c : chips) {
                int cw2 = Render2D.textWidth(c[0]) + 10;
                Render2D.roundRect(ctx, x, fy, cw2, 14, 4, 0x1EFFFFFF);
                Render2D.text(ctx, c[0], x + 5, fy + 3, Theme.DIM);
                x += cw2 + 5;
                Render2D.text(ctx, c[1], x, fy + 3, Theme.DIM_DARK);
                x += Render2D.textWidth(c[1]) + 12;
            }
        }
        Interface itf = ModuleManager.get(Interface.class);
        int dx = x0 + W - 14 - PRESETS.length * 16;
        int[] dotColors = {Theme.current().a, PRESETS[1][0], PRESETS[2][0], PRESETS[3][0], PRESETS[4][0]};
        for (int i = 0; i < PRESETS.length; i++) {
            int cx = dx + i * 16 + 6, cy = fy + 7;
            boolean sel = itf != null && itf.presetActive(PRESETS[i][0]);
            if (sel) Render2D.roundOutline(ctx, cx - 6, cy - 6, 12, 12, 6, Render2D.alpha(0xFFFFFFFF, 200));
            Render2D.roundRect(ctx, cx - 4, cy - 4, 8, 8, 4, dotColors[i]);
            hits.add(new Hit(cx - 7, cy - 7, 14, 14, 4, null, null, null, false, i));
        }
    }

    // ─────────────────────────── ввод ───────────────────────────

    private void updateSlider(double mx) {
        double pct = Math.max(0, Math.min(1, (mx - dragX) / (double) dragW));
        dragging.set(dragging.min + pct * (dragging.max - dragging.min));
    }

    private void updateColor(double mx, double my) {
        double px = Math.max(0, Math.min(1, (mx - colX) / (double) Math.max(1, colW - 1)));
        if (dragPart == 1) {
            dragColor.h = (float) Math.min(359.9, px * 360.0);
        } else {
            double py = Math.max(0, Math.min(1, (my - (colY + 12)) / 35.0));
            dragColor.s = (float) px;
            dragColor.v = (float) (1.0 - py);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int button = click.button();
        if (binding != null) {
            binding = null;
            return true;
        }
        searching = false;
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!h.in(mx, my)) continue;
            if (h.clipped && (my < cy0 || my >= cy0 + ch)) continue;

            switch (h.type) {
                case 0 -> {
                    Module m = h.module;
                    if (button == 0) m.toggle();
                    else if (button == 1) {
                        if (!m.settings.isEmpty()) {
                            m.expanded = !m.expanded;
                            m.expandAnim.setTarget(m.expanded ? 1 : 0);
                        }
                    } else if (button == 2) binding = m;
                }
                case 1 -> {
                    Setting s = h.setting;
                    if (s instanceof Setting.Bool b && button == 0) b.toggle();
                    else if (s instanceof Setting.ColorPick cp && button == 0) {
                        dragColor = cp;
                        colX = h.x;
                        colY = h.y;
                        colW = h.w;
                        dragPart = (my - h.y) < 11 ? 1 : 2;
                        updateColor(mx, my);
                    } else if (s instanceof Setting.Button bt) {
                        if (button == 0) bt.run();
                    } else if (s instanceof Setting.Mode md) {
                        if (button == 0) md.next();
                        else if (button == 1) md.prev();
                    } else if (s instanceof Setting.Num n && button == 0) {
                        dragging = n;
                        dragX = h.x;
                        dragW = h.w;
                        updateSlider(mx);
                    }
                }
                case 2 -> {
                    if (button == 0) {
                        tab = h.category;
                        query = "";
                        scroll = 0;
                    }
                }
                case 4 -> {
                    Interface itf = ModuleManager.get(Interface.class);
                    if (itf != null && button == 0) itf.preset(PRESETS[h.index][0], PRESETS[h.index][1]);
                }
                case 5 -> searching = true;
            }
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging != null) {
            updateSlider(click.x());
            return true;
        }
        if (dragColor != null) {
            updateColor(click.x(), click.y());
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        dragColor = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean charTyped(CharInput in) {
        if (searching && query.length() < 24) {
            int cp = in.codepoint();
            if (cp >= 32 && cp != 127) {
                query += new String(Character.toChars(cp));
                scroll = 0;
                return true;
            }
        }
        return super.charTyped(in);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int keyCode = input.key();
        if (binding != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                // отмена
            } else if (keyCode == GLFW.GLFW_KEY_DELETE || keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                binding.bind = GLFW.GLFW_KEY_UNKNOWN;
            } else {
                binding.bind = keyCode;
            }
            binding = null;
            return true;
        }
        if (searching) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!query.isEmpty()) query = query.substring(0, query.length() - 1);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER) {
                searching = false;
                return true;
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }
}
