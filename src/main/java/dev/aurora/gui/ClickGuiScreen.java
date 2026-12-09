package dev.aurora.gui;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.lwjgl.glfw.GLFW;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.module.ModuleManager;
import dev.aurora.module.impl.Interface;
import dev.aurora.render.Animation;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import dev.aurora.setting.Setting;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

/**
 * ClickGUI в виде отдельных панелей по категориям, расположенных в ряд.
 * ЛКМ по модулю — вкл/выкл, ПКМ — раскрыть настройки, СКМ — назначить клавишу.
 * Панели можно перетаскивать за заголовок.
 */
public class ClickGuiScreen extends Screen {
    private static final int HEAD = 22, ROW = 17, GAP = 8;
    private static final List<int[]> LAST_PANELS = new ArrayList<>();
    private int PW = 116;
    private static final EnumMap<Category, double[]> OFFSET = new EnumMap<>(Category.class);

    private final Animation open = new Animation(0, 12);
    private final Map<Module, Animation> hover = new HashMap<>();
    private final List<Hit> hits = new ArrayList<>();

    private Module binding;
    private Setting.Num dragging;
    private int dragX, dragW;
    private Category moving;
    private String hoverDesc;
    private boolean closing, finished;
    private double scrollY;
    private Setting.ColorPick dragColor;
    private int dragPart, colX, colY, colW;

    private static final class Hit {
        final int x, y, w, h, type; // 0 = модуль, 1 = настройка, 3 = заголовок панели
        final Module module;
        final Setting setting;
        final Category category;

        Hit(int x, int y, int w, int h, int type, Module module, Setting setting, Category category) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.type = type;
            this.module = module;
            this.setting = setting;
            this.category = category;
        }

        boolean in(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    public ClickGuiScreen() {
        super(Text.literal("Cat Visuals"));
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

    // ─────────────────────────── отрисовка ───────────────────────────

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        hits.clear();
        LAST_PANELS.clear();
        hoverDesc = null;
        Theme t = Theme.current();
        float o = open.get();
        if (closing && o < 0.04f && !finished) {
            finished = true;
            super.close();
            return;
        }

        if (Interface.dim) ctx.fill(0, 0, width, height, Render2D.alpha(0x000000, (int) (120 * o)));

        if (dragging != null) updateSlider(mx);
        if (dragColor != null) updateColor(mx, my);

        Category[] cats = Category.values();
        PW = Math.max(88, Math.min(116, (width - 24 - (cats.length - 1) * GAP) / cats.length));
        for (int i = 0; i < cats.length; i++) drawPanel(ctx, t, cats[i], i, cats.length, mx, my, o);

        String foot = hoverDesc != null ? hoverDesc
                : "ЛКМ — вкл/выкл   ПКМ — настройки   СКМ — клавиша   тяните заголовок, чтобы двигать   колесо — прокрутка";
        if (binding != null) foot = "Нажмите клавишу для «" + binding.name + "»   (ESC — отмена, DEL — убрать)";
        Render2D.textCentered(ctx, foot, width / 2, height - 16, Render2D.mulAlpha(Theme.DIM, o));
    }

    /** Находится ли курсор над какой-либо панелью GUI (для перетаскивания HUD). */
    public static boolean overPanel(double mx, double my) {
        for (int[] p : LAST_PANELS) {
            if (mx >= p[0] && mx < p[0] + p[2] && my >= p[1] && my < p[1] + p[3]) return true;
        }
        return false;
    }

    @Override
    public void close() {
        if (!closing) {
            closing = true;
            open.setTarget(0f);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scrollY = Math.min(40, Math.max(-600, scrollY + vertical * 22));
        return true;
    }

    @Override
    public void removed() {
        dev.aurora.config.ConfigManager.save("autosave");
        super.removed();
    }

    private int baseX(int index, int n) {
        int total = n * PW + (n - 1) * GAP;
        return (width - total) / 2 + index * (PW + GAP);
    }

    private int baseY() {
        return Math.max(10, height / 7) + (int) scrollY;
    }

    private void drawPanel(DrawContext ctx, Theme t, Category cat, int index, int n, int mx, int my, float o) {
        double[] off = OFFSET.computeIfAbsent(cat, k -> new double[2]);
        int x = baseX(index, n) + (int) off[0];
        float po = Math.max(0f, Math.min(1f, o * 1.4f - index * 0.1f)); // панели выезжают по очереди
        int y = baseY() + (int) off[1] + (int) ((1 - po) * (1 - po) * 26);

        List<Module> mods = ModuleManager.byCategory(cat);
        int h = HEAD + 2;
        for (Module m : mods) h += ROW + 2 + (int) (settingsHeight(m) * m.expandAnim.get());
        h += 4;

        LAST_PANELS.add(new int[]{x, y, PW, h});
        int r = t.radius;
        if (Interface.shadows) Render2D.shadow(ctx, x, y, PW, h, r, 0xFF000000, 8);
        Render2D.roundRect(ctx, x, y, PW, h, r, t.bg);
        if (t.outline) Render2D.roundOutline(ctx, x, y, PW, h, r, Render2D.alpha(Theme.colorA(), 150));

        // заголовок
        Render2D.textCentered(ctx, cat.title, x + PW / 2, y + 7, Theme.TEXT);
        Render2D.gradientH(ctx, x + 12, y + HEAD - 3, PW - 24, 1, Theme.accent(index * 0.5f), Theme.accent(index * 0.5f + 1.6f));
        hits.add(new Hit(x, y, PW, HEAD, 3, null, null, cat));

        int ry = y + HEAD + 2;
        for (Module m : mods) ry += drawModule(ctx, t, m, x + 4, ry, PW - 8, mx, my);
    }

    private int settingsHeight(Module m) {
        int h = 0;
        for (Setting s : m.settings) if (s.isVisible()) h += rowHeight(s);
        return h > 0 ? h + 4 : 0;
    }

    private int rowHeight(Setting s) {
        if (s instanceof Setting.ColorPick) return 64;
        return s instanceof Setting.Num ? 24 : 16;
    }

    private int drawModule(DrawContext ctx, Theme t, Module m, int x, int y, int w, int mx, int my) {
        float ta = m.toggleAnim.get();
        float ea = m.expandAnim.get();
        int sh = (int) (settingsHeight(m) * ea);

        boolean hov = binding == null && mx >= x && mx < x + w && my >= y && my < y + ROW;
        Animation ha = hover.computeIfAbsent(m, k -> new Animation(0, 16));
        ha.setTarget(hov ? 1 : 0);
        float hv = ha.get();
        if (hov) hoverDesc = m.description;

        int accent = Theme.accent(y * 0.006f);
        int base = Render2D.lerp(t.card, 0xFFFFFFFF, 0.05f * hv);
        int bg = Render2D.lerp(base, accent, 0.30f * ta);
        int rr = Math.max(2, t.radius - 2);
        Render2D.roundRect(ctx, x, y, w, ROW + sh, rr, bg);

        Render2D.text(ctx, m.name, x + 6, y + 5, Render2D.lerp(Theme.DIM, Theme.TEXT, Math.max(ta, hv * 0.6f)));

        // стрелка справа (если есть настройки) и бинд
        int rightEdge = x + w - 6;
        if (!m.settings.isEmpty()) {
            String arrow = ea > 0.5f ? "v" : ">";
            Render2D.text(ctx, arrow, rightEdge - Render2D.textWidth(arrow), y + 5, Theme.DIM);
            rightEdge -= Render2D.textWidth(arrow) + 5;
        }
        String bindTxt = binding == m ? "..." : (m.bind == GLFW.GLFW_KEY_UNKNOWN ? null : m.getBindName());
        if (bindTxt != null) {
            Render2D.text(ctx, bindTxt, rightEdge - Render2D.textWidth(bindTxt), y + 5, Theme.DIM_DARK);
        }
        hits.add(new Hit(x, y, w, ROW, 0, m, null, null));

        if (ea > 0.02f && sh > 1) {
            ctx.enableScissor(x, y + ROW, x + w, y + ROW + sh);
            int sy = y + ROW + 2;
            for (Setting s : m.settings) {
                if (!s.isVisible()) continue;
                sy += drawSetting(ctx, t, m, s, x, sy, w, ea);
            }
            ctx.disableScissor();
        }
        return ROW + 2 + sh;
    }

    private int drawSetting(DrawContext ctx, Theme t, Module m, Setting s, int x, int y, int w, float ea) {
        boolean active = ea > 0.9f;

        if (s instanceof Setting.Bool b) {
            b.anim.setTarget(b.get() ? 1 : 0);
            float a = b.anim.get();
            Render2D.text(ctx, s.name, x + 6, y + 4, 0xFFB8BDD0);
            int bx = x + w - 17, by = y + 3;
            Render2D.roundRect(ctx, bx, by, 10, 10, 3, Render2D.lerp(0xFF2C2C3A, Theme.colorA(), a));
            if (a > 0.05f) Render2D.roundRect(ctx, bx + 3, by + 3, 4, 4, 1, Render2D.mulAlpha(0xFFFFFFFF, a));
            if (active) hits.add(new Hit(x, y, w, 16, 1, m, s, null));
            return 16;
        }

        if (s instanceof Setting.Num n) {
            Render2D.text(ctx, s.name, x + 6, y + 3, 0xFFB8BDD0);
            String val = n.step >= 1 ? String.valueOf((int) n.get()) : String.format(Locale.ROOT, "%.2f", n.get());
            Render2D.text(ctx, val, x + w - 6 - Render2D.textWidth(val), y + 3, Theme.DIM);

            int tx = x + 6, tw = w - 12, ty = y + 16;
            Render2D.roundRect(ctx, tx, ty, tw, 3, 1, 0xFF2C2C3A);
            float p = (float) ((n.get() - n.min) / (n.max - n.min));
            int fw = (int) (tw * p);
            if (fw > 0) Render2D.roundRectGradient(ctx, tx, ty, Math.max(fw, 2), 3, 1, Theme.colorA(), Theme.colorB(), true);
            int kx = Math.max(tx, Math.min(tx + tw - 6, tx + fw - 3));
            Render2D.roundRect(ctx, kx, ty - 2, 7, 7, 3, 0xFFFFFFFF);
            if (active) hits.add(new Hit(tx, y + 11, tw, 12, 1, m, s, null));
            return 24;
        }

        if (s instanceof Setting.ColorPick cp) {
            Render2D.text(ctx, s.name, x + 6, y + 3, 0xFFB8BDD0);
            Render2D.roundRect(ctx, x + w - 24, y + 2, 18, 8, 2, cp.get());
            int tx = x + 6, tw = w - 12, hy = y + 14, sy = y + 25, shh = 36;
            for (int i = 0; i < tw; i += 2) {
                ctx.fill(tx + i, hy, tx + Math.min(tw, i + 2), hy + 7, Theme.hsv(i * 360f / tw, 1f, 1f));
            }
            int hx = tx + (int) (cp.h / 360f * (tw - 1));
            ctx.fill(hx - 1, hy - 1, hx + 1, hy + 8, 0xFFFFFFFF);
            for (int i = 0; i < tw; i += 2) {
                for (int j = 0; j < shh; j += 3) {
                    ctx.fill(tx + i, sy + j, tx + Math.min(tw, i + 2), sy + Math.min(shh, j + 3),
                            Theme.hsv(cp.h, i / (float) (tw - 1), 1f - j / (float) (shh - 1)));
                }
            }
            int mxp = tx + (int) (cp.s * (tw - 1)), myp = sy + (int) ((1f - cp.v) * (shh - 1));
            ctx.fill(mxp - 2, myp - 2, mxp + 3, myp + 3, 0xFF000000);
            ctx.fill(mxp - 1, myp - 1, mxp + 2, myp + 2, 0xFFFFFFFF);
            if (active) hits.add(new Hit(tx, y + 13, tw, 50, 1, m, s, null));
            return 64;
        }

        if (s instanceof Setting.Button) {
            Render2D.roundRect(ctx, x + 6, y + 1, w - 12, 14, 3, 0x30FFFFFF);
            Render2D.textCentered(ctx, s.name, x + w / 2, y + 4, Theme.TEXT);
            if (active) hits.add(new Hit(x, y, w, 16, 1, m, s, null));
            return 16;
        }

        if (s instanceof Setting.Mode md) {
            Render2D.text(ctx, s.name, x + 6, y + 4, 0xFFB8BDD0);
            String val = md.get();
            Render2D.text(ctx, val, x + w - 6 - Render2D.textWidth(val), y + 4, Theme.accent(y * 0.01f));
            if (active) hits.add(new Hit(x, y, w, 16, 1, m, s, null));
            return 16;
        }
        return 0;
    }

    // ─────────────────────────── ввод ───────────────────────────

    private void updateSlider(double mx) {
        double pct = Math.max(0, Math.min(1, (mx - dragX - 0.0) / (double) dragW));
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
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!h.in(mx, my)) continue;

            switch (h.type) {
                case 0 -> {
                    Module m = h.module;
                    if (button == 0) {
                        m.toggle();
                    } else if (button == 1) {
                        if (!m.settings.isEmpty()) {
                            m.expanded = !m.expanded;
                            m.expandAnim.setTarget(m.expanded ? 1 : 0);
                        }
                    } else if (button == 2) {
                        binding = m;
                    }
                }
                case 1 -> {
                    Setting s = h.setting;
                    if (s instanceof Setting.Bool b && button == 0) {
                        b.toggle();
                    } else if (s instanceof Setting.ColorPick cp && button == 0) {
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
                case 3 -> {
                    if (button == 0) moving = h.category;
                }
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
        if (moving != null) {
            double[] off = OFFSET.computeIfAbsent(moving, k -> new double[2]);
            off[0] += dx;
            off[1] += dy;
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        dragColor = null;
        moving = null;
        return super.mouseReleased(click);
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
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }
}
