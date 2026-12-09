package dev.aurora.gui;

import java.util.Random;

import org.lwjgl.glfw.GLFW;

import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

/** Менеджер офлайн-аккаунтов: ввод ника, список, Select/Delete, Create / Clear all / Random. */
public class AltManagerScreen extends Screen {
    private final Screen parent;
    private Backdrop backdrop;
    private final StringBuilder input = new StringBuilder();
    private boolean typing;
    private float scroll, targetScroll;
    private int selected = -1;
    private boolean confirm;
    private String status = "";
    private UiButton create, clear, random, back, yes, no;

    private static final int ROW = 26, LIST_H = 150, LIST_W = 240;

    public AltManagerScreen(Screen parent) {
        super(Text.literal("AltManager"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        AccountManager.load();
        backdrop = new Backdrop(width, height);
        create = new UiButton("Создать", 76, 20);
        clear = new UiButton("Очистить", 76, 20);
        random = new UiButton("Случайный", 76, 20);
        back = new UiButton("Назад", 60, 20);
        yes = new UiButton("Да", 80, 22);
        no = new UiButton("Нет", 80, 22);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {}

    @Override
    public void close() {
        client.setScreen(parent);
    }

    private int listX() { return width / 2 - LIST_W / 2; }
    private int inputY() { return height / 2 - 100; }
    private int listY() { return height / 2 - 70; }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        scroll += (targetScroll - scroll) * 0.25f;
        backdrop.draw(ctx, width, height, false);

        Render2D.textCentered(ctx, "AltManager", width / 2, height / 2 - 130, Theme.accent(0f));

        int lx = listX();
        // поле ввода
        Render2D.roundRect(ctx, lx, inputY(), LIST_W, 20, 5, 0x78191919);
        if (typing) Render2D.roundOutline(ctx, lx, inputY(), LIST_W, 20, 5, Render2D.alpha(Theme.accent(0f), 160));
        String shown = typing ? input + ((System.currentTimeMillis() / 500 % 2 == 0) ? "_" : "") : "Введите ник" + ".".repeat((int) (System.currentTimeMillis() / 500 % 4));
        Render2D.text(ctx, shown, lx + 8, inputY() + 6, typing ? Theme.TEXT : Theme.DIM);

        // список
        Render2D.roundRect(ctx, lx, listY(), LIST_W, LIST_H, 5, 0x78191919);
        ctx.enableScissor(lx, listY(), lx + LIST_W, listY() + LIST_H);
        for (int i = 0; i < AccountManager.ACCOUNTS.size(); i++) {
            int y = (int) (listY() + 4 - scroll + i * ROW);
            if (y + ROW < listY() || y > listY() + LIST_H) continue;
            boolean sel = i == selected || AccountManager.ACCOUNTS.get(i).equals(AccountManager.last);
            Render2D.roundRect(ctx, lx + 4, y, LIST_W - 8, ROW - 3, 4, sel ? 0xA0322D50 : 0x64171717);
            Render2D.text(ctx, AccountManager.ACCOUNTS.get(i), lx + 12, y + 8, Theme.TEXT);
            boolean hs = hitSel(mx, my, lx, y), hd = hitDel(mx, my, lx, y);
            Render2D.roundRect(ctx, lx + LIST_W - 96, y + 3, 42, 16, 4, hs ? 0xC8383838 : 0x78191919);
            Render2D.textCentered(ctx, "Выбрать", lx + LIST_W - 75, y + 7, Theme.TEXT);
            Render2D.roundRect(ctx, lx + LIST_W - 50, y + 3, 42, 16, 4, hd ? 0xC8503030 : 0x78191919);
            Render2D.textCentered(ctx, "Удалить", lx + LIST_W - 29, y + 7, Theme.TEXT);
        }
        ctx.disableScissor();

        int by = listY() + LIST_H + 8;
        create.x = width / 2 - 120; create.y = by;
        clear.x = width / 2 - 38; clear.y = by;
        random.x = width / 2 + 44; random.y = by;
        back.x = width / 2 - 30; back.y = by + 26;
        create.render(ctx, mx, my, 1f);
        clear.render(ctx, mx, my, 1f);
        random.render(ctx, mx, my, 1f);
        back.render(ctx, mx, my, 1f);

        Render2D.textCentered(ctx, "Текущий аккаунт: " + client.getSession().getUsername(), width / 2, by + 54, Theme.TEXT);
        Render2D.textCentered(ctx, "Аккаунтов: " + AccountManager.ACCOUNTS.size() + (status.isEmpty() ? "" : "  |  " + status), width / 2, by + 66, Theme.DIM);

        if (confirm) {
            ctx.fill(0, 0, width, height, 0x78000000);
            int bw = 260, bh = 90, bx = (width - bw) / 2, bY = (height - bh) / 2;
            Render2D.roundRect(ctx, bx, bY, bw, bh, 6, 0xF0282828);
            Render2D.textCentered(ctx, "Очистить все аккаунты?", width / 2, bY + 20, Theme.TEXT);
            yes.x = bx + 30; yes.y = bY + bh - 36;
            no.x = bx + bw - 30 - 80; no.y = yes.y;
            yes.render(ctx, mx, my, 1f);
            no.render(ctx, mx, my, 1f);
        }
    }

    private boolean hitSel(double mx, double my, int lx, int y) {
        return mx >= lx + LIST_W - 96 && mx <= lx + LIST_W - 54 && my >= y + 3 && my <= y + 19;
    }

    private boolean hitDel(double mx, double my, int lx, int y) {
        return mx >= lx + LIST_W - 50 && mx <= lx + LIST_W - 8 && my >= y + 3 && my <= y + 19;
    }

    private void select(int i) {
        String n = AccountManager.ACCOUNTS.get(i);
        selected = i;
        status = AccountManager.login(n) ? "Вход: " + n : "Не удалось сменить ник";
    }

    private void addTyped() {
        String n = input.toString().trim();
        if (AccountManager.add(n)) {
            input.setLength(0);
            typing = false;
            status = "Добавлен: " + n;
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        if (confirm) {
            if (yes.hit(mx, my)) {
                AccountManager.clear();
                selected = -1;
                confirm = false;
            } else if (no.hit(mx, my)) confirm = false;
            return true;
        }
        int lx = listX();
        typing = mx >= lx && mx <= lx + LIST_W && my >= inputY() && my <= inputY() + 20;
        if (typing) return true;
        if (create.hit(mx, my)) { addTyped(); return true; }
        if (clear.hit(mx, my)) { confirm = true; return true; }
        if (back.hit(mx, my)) { close(); return true; }
        if (random.hit(mx, my)) {
            String n = randomName();
            AccountManager.add(n);
            select(AccountManager.ACCOUNTS.indexOf(n));
            return true;
        }
        if (mx >= lx && mx <= lx + LIST_W && my >= listY() && my <= listY() + LIST_H) {
            for (int i = 0; i < AccountManager.ACCOUNTS.size(); i++) {
                int y = (int) (listY() + 4 - scroll + i * ROW);
                if (hitDel(mx, my, lx, y)) {
                    AccountManager.remove(i);
                    if (selected == i) selected = -1;
                    return true;
                }
                if (hitSel(mx, my, lx, y) || (mx >= lx + 4 && mx < lx + LIST_W - 100 && my >= y && my <= y + ROW - 3)) {
                    select(i);
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    private static String randomName() {
        String[] w = {"Alex", "Silent", "Cat", "Meow", "Ninja", "Shadow", "Fire", "Ice", "Dragon", "Wolf", "Storm", "Blade", "Ghost",
                "Pixel", "Neo", "Cyber", "Volt", "Echo", "Falcon", "Nova", "Orbit", "Phantom", "Spark", "Titan", "Vortex", "Zenith"};
        Random r = new Random();
        StringBuilder sb = new StringBuilder(w[r.nextInt(w.length)]);
        if (r.nextBoolean()) sb.append('_').append(w[r.nextInt(w.length)]);
        int d = r.nextInt(4);
        for (int i = 0; i < d; i++) sb.append(r.nextInt(10));
        return sb.length() > 16 ? sb.substring(0, 16) : sb.toString();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        int max = Math.max(0, AccountManager.ACCOUNTS.size() * ROW - LIST_H + 8);
        targetScroll = Math.max(0, Math.min(max, targetScroll - (float) v * 26));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput in) {
        int k = in.key();
        if (typing) {
            long win = client.getWindow().getHandle();
            boolean ctrl = GLFW.glfwGetKey(win, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
                    || GLFW.glfwGetKey(win, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
            if (ctrl && k == GLFW.GLFW_KEY_V) {
                String clip = GLFW.glfwGetClipboardString(win);
                if (clip != null) {
                    String f = clip.replaceAll("[^\\w]", "");
                    int room = 16 - input.length();
                    if (room > 0) input.append(f, 0, Math.min(room, f.length()));
                }
                return true;
            }
            if (k == GLFW.GLFW_KEY_ENTER || k == GLFW.GLFW_KEY_KP_ENTER) { addTyped(); return true; }
            if (k == GLFW.GLFW_KEY_BACKSPACE && input.length() > 0) { input.deleteCharAt(input.length() - 1); return true; }
            if (k == GLFW.GLFW_KEY_ESCAPE) { typing = false; return true; }
        }
        return super.keyPressed(in);
    }

    @Override
    public boolean charTyped(CharInput in) {
        if (typing) {
            int cp = in.codepoint();
            if (input.length() < 16 && (Character.isLetterOrDigit(cp) || cp == '_')) {
                input.appendCodePoint(cp);
                return true;
            }
        }
        return super.charTyped(in);
    }
}
