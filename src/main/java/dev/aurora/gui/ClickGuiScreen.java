package dev.aurora.gui;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;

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
 * Окно ClickGUI: слева сайдбар с категориями, справа карточки модулей в две колонки.
 *  ЛКМ по модулю — вкл/выкл, ПКМ — раскрыть настройки, СКМ — назначить клавишу.
 */
public class ClickGuiScreen extends Screen {
    private static final int W = 560, H = 340, SIDE = 118, PAD = 8, HEADER = 24;

    private static Category selected = Category.HUD;
    private static final EnumMap<Category, Float> SCROLL = new EnumMap<>(Category.class);

    private final Animation open = new Animation(0, 12);
    private final Animation scrollAnim = new Animation(0, 16);
    private final EnumMap<Category, Animation> catAnim = new EnumMap<>(Category.class);
    private final List<Hit> hits = new ArrayList<>();

    private Module binding;
    private Setting.Num dragging;
    private int dragX, dragW;
    private String hoverDesc;
    private int ax, ay, aw, ah; // область контента

    private static final class Hit {
        final int x, y, w, h, type; // 0 = заголовок модуля, 1 = настройка, 2 = категория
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
        super(Text.literal("Aurora"));
        open.setTarget(1);
        for (Category c : Category.values()) catAnim.put(c, new Animation(0, 14));
        scrollAnim.snap(SCROLL.getOrDefault(selected, 0f));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // собственный фон рисуется в render(), ванильный блюр не нужен
    }

    // ─────────────────────────── отрисовка ───────────────────────────

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        hits.clear();
        hoverDesc = null;
        Theme t = Theme.current();
        float o = open.get();

        if (Interface.dim) ctx.fill(0, 0, width, height, Render2D.alpha(0x000000, (int) (130 * o)));

        int wx = (width - W) / 2;
        int wy = (height - H) / 2 + (int) ((1 - o) * 26);
        int r = t.radius + 2;

        if (Interface.shadows) Render2D.shadow(ctx, wx, wy, W, H, r, 0xFF000000, 10);
        Render2D.roundRect(ctx, wx, wy, W, H, r, t.bg);

        // сайдбар (правые углы квадратные)
        Render2D.roundRect(ctx, wx, wy, SIDE, H, r, t.sidebar);
        ctx.fill(wx + SIDE - r, wy, wx + SIDE, wy + H, t.sidebar);

        // логотип
        // с 1.21.6 GUI-матрицы двумерные (Matrix3x2fStack)
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(wx + 16, wy + 13);
        ctx.getMatrices().scale(1.5f, 1.5f);
        Render2D.gradientText(ctx, "AURORA", 0, 0, 0f);
        ctx.getMatrices().popMatrix();
        Render2D.text(ctx, "client", wx + 16, wy + 30, Theme.DIM_DARK);

        // категории
        int by = wy + 52;
        for (Category cat : Category.values()) {
            int bx = wx + 8, bw = SIDE - 16, bh = 22;
            boolean hov = in(mx, my, bx, by, bw, bh);
            Animation an = catAnim.get(cat);
            an.setTarget(cat == selected ? 1f : (hov ? 0.35f : 0f));
            float a = an.get();
            if (a > 0.02f) {
                Render2D.roundRectGradient(ctx, bx, by, bw, bh, Math.max(2, t.radius - 1),
                        Render2D.mulAlpha(t.a, a * 0.85f), Render2D.mulAlpha(t.b, a * 0.85f), true);
            }
            Render2D.text(ctx, cat.title, bx + 10, by + 7, Render2D.lerp(Theme.DIM, Theme.TEXT, a));
            hits.add(new Hit(bx, by, bw, bh, 2, null, null, cat));
            by += 26;
        }

        // ник внизу сайдбара
        Render2D.text(ctx, client.getSession().getUsername(), wx + 16, wy + H - 18, Theme.DIM);

        // область контента
        ax = wx + SIDE + PAD;
        ay = wy + 40;
        aw = W - SIDE - PAD * 2;
        ah = H - 40 - 28;
        int colW = (aw - PAD) / 2;

        // заголовок категории
        Render2D.gradientText(ctx, selected.title, ax, wy + 16, 0.5f);
        List<Module> mods = ModuleManager.byCategory(selected);
        String count = mods.size() + " modules";
        Render2D.text(ctx, count, ax + aw - Render2D.textWidth(count), wy + 16, Theme.DIM_DARK);

        // раскладка по двум колонкам (masonry)
        int[] colH = new int[2];
        int[] colOf = new int[mods.size()];
        int[] yOf = new int[mods.size()];
        for (int i = 0; i < mods.size(); i++) {
            int h = cardHeight(mods.get(i));
            int col = colH[0] <= colH[1] ? 0 : 1;
            colOf[i] = col;
            yOf[i] = colH[col];
            colH[col] += h + 6;
        }
        int total = Math.max(colH[0], colH[1]);
        float max = Math.max(0, total - ah);
        float target = Math.max(0, Math.min(max, SCROLL.getOrDefault(selected, 0f)));
        SCROLL.put(selected, target);
        scrollAnim.setTarget(target);
        int sc = (int) scrollAnim.get();

        // слайдер тянется каждый кадр
        if (dragging != null) updateSlider(mx);

        ctx.enableScissor(ax - 1, ay, ax + aw + 1, ay + ah);
        for (int i = 0; i < mods.size(); i++) {
            Module m = mods.get(i);
            int h = cardHeight(m);
            int x = ax + colOf[i] * (colW + PAD);
            int y = ay + yOf[i] - sc;
            if (y + h < ay || y > ay + ah) continue;
            drawCard(ctx, t, m, x, y, colW, h, mx, my);
        }
        ctx.disableScissor();

        // подвал: описание модуля под курсором или подсказка
        String foot = hoverDesc != null ? hoverDesc : "LMB toggle  |  RMB settings  |  MMB bind";
        if (binding != null) foot = "Press a key for " + binding.name + "  (ESC cancel, DEL clear)";
        Render2D.text(ctx, foot, ax, wy + H - 18, Theme.DIM);

        if (t.outline) Render2D.roundOutline(ctx, wx, wy, W, H, r, Render2D.alpha(t.a, 150));
    }

    private int cardHeight(Module m) {
        return HEADER + (int) (settingsHeight(m) * m.expandAnim.get());
    }

    private int settingsHeight(Module m) {
        int h = 0;
        for (Setting s : m.settings) if (s.isVisible()) h += rowHeight(s);
        return h > 0 ? h + 4 : 0;
    }

    private int rowHeight(Setting s) {
        return s instanceof Setting.Num ? 24 : 16;
    }

    private void drawCard(DrawContext ctx, Theme t, Module m, int x, int y, int w, int h, int mx, int my) {
        float ta = m.toggleAnim.get();
        float ea = m.expandAnim.get();
        boolean hov = inContent(mx, my) && in(mx, my, x, y, w, HEADER);
        if (hov) hoverDesc = m.description;

        int accent = Theme.accent(x * 0.004f);
        int card = hov ? Render2D.lerp(t.card, 0xFFFFFFFF, 0.04f) : t.card;
        Render2D.roundRect(ctx, x, y, w, h, t.radius, card);
        if (ta > 0.02f) {
            Render2D.roundOutline(ctx, x, y, w, h, t.radius, Render2D.mulAlpha(accent, ta * 0.8f));
        } else if (t.outline) {
            Render2D.roundOutline(ctx, x, y, w, h, t.radius, 0x30FFFFFF);
        }

        Render2D.text(ctx, m.name, x + 8, y + 8, Render2D.lerp(0xFFD0D4E4, accent, ta));

        // переключатель
        int sx = x + w - 28, sy = y + 7;
        Render2D.roundRect(ctx, sx, sy, 20, 10, 5, Render2D.lerp(0xFF2C2C3A, t.a, ta));
        Render2D.roundRect(ctx, sx + 1 + (int) (10 * ta), sy + 1, 8, 8, 4, 0xFFFFFFFF);

        // бинд
        String bindTxt = binding == m ? "..." : (m.bind == GLFW.GLFW_KEY_UNKNOWN ? null : "[" + m.getBindName() + "]");
        if (bindTxt != null) {
            Render2D.text(ctx, bindTxt, sx - 6 - Render2D.textWidth(bindTxt), y + 8, Theme.DIM);
        }
        hits.add(new Hit(x, y, w, HEADER, 0, m, null, null));

        // настройки
        if (ea > 0.02f && h > HEADER + 1 && !m.settings.isEmpty()) {
            ctx.enableScissor(x, y + HEADER, x + w, y + h);
            int sy2 = y + HEADER + 2;
            for (Setting s : m.settings) {
                if (!s.isVisible()) continue;
                sy2 += drawSetting(ctx, t, m, s, x, sy2, w, ea);
            }
            ctx.disableScissor();
        }
    }

    private int drawSetting(DrawContext ctx, Theme t, Module m, Setting s, int x, int y, int w, float ea) {
        boolean active = ea > 0.9f;

        if (s instanceof Setting.Bool b) {
            b.anim.setTarget(b.get() ? 1 : 0);
            float a = b.anim.get();
            Render2D.text(ctx, s.name, x + 8, y + 4, 0xFFB8BDD0);
            int bx = x + w - 20, by = y + 3;
            Render2D.roundRect(ctx, bx, by, 10, 10, 3, Render2D.lerp(0xFF2C2C3A, t.a, a));
            if (a > 0.05f) Render2D.roundRect(ctx, bx + 3, by + 3, 4, 4, 1, Render2D.mulAlpha(0xFFFFFFFF, a));
            if (active) hits.add(new Hit(x, y, w, 16, 1, m, s, null));
            return 16;
        }

        if (s instanceof Setting.Num n) {
            Render2D.text(ctx, s.name, x + 8, y + 3, 0xFFB8BDD0);
            String val = n.step >= 1 ? String.valueOf((int) n.get()) : String.format(Locale.ROOT, "%.1f", n.get());
            Render2D.text(ctx, val, x + w - 8 - Render2D.textWidth(val), y + 3, Theme.DIM);

            int tx = x + 8, tw = w - 16, ty = y + 16;
            Render2D.roundRect(ctx, tx, ty, tw, 3, 1, 0xFF2C2C3A);
            float p = (float) ((n.get() - n.min) / (n.max - n.min));
            int fw = (int) (tw * p);
            if (fw > 0) Render2D.roundRectGradient(ctx, tx, ty, Math.max(fw, 2), 3, 1, t.a, t.b, true);
            int kx = Math.max(tx, Math.min(tx + tw - 6, tx + fw - 3));
            Render2D.roundRect(ctx, kx, ty - 2, 7, 7, 3, 0xFFFFFFFF);
            if (active) hits.add(new Hit(tx, y + 11, tw, 12, 1, m, s, null));
            return 24;
        }

        if (s instanceof Setting.Mode md) {
            Render2D.text(ctx, s.name, x + 8, y + 4, 0xFFB8BDD0);
            String val = md.get();
            Render2D.text(ctx, val, x + w - 8 - Render2D.textWidth(val), y + 4, Theme.accent(y * 0.01f));
            if (active) hits.add(new Hit(x, y, w, 16, 1, m, s, null));
            return 16;
        }
        return 0;
    }

    // ─────────────────────────── ввод ───────────────────────────

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private boolean inContent(double mx, double my) {
        return mx >= ax && mx <= ax + aw && my >= ay && my <= ay + ah;
    }

    private void updateSlider(double mx) {
        double pct = Math.max(0, Math.min(1, (mx - dragX) / (double) dragW));
        dragging.set(dragging.min + pct * (dragging.max - dragging.min));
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
            if (h.type != 2 && !inContent(mx, my)) continue;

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
                    selected = h.category;
                    scrollAnim.snap(SCROLL.getOrDefault(selected, 0f));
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
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (inContent(mx, my)) {
            float cur = SCROLL.getOrDefault(selected, 0f);
            SCROLL.put(selected, Math.max(0, cur - (float) vertical * 28f));
            return true;
        }
        return super.mouseScrolled(mx, my, horizontal, vertical);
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
