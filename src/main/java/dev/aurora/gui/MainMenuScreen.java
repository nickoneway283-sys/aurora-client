package dev.aurora.gui;

import java.time.LocalTime;

import dev.aurora.AuroraClient;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

/** Главное меню Open Visual: анимированный фон, часы, кнопки (по мотивам VortexCore MainMenu). */
public class MainMenuScreen extends Screen {
    private Backdrop backdrop;
    private UiButton single, multi, alt, options, quit;
    private long opened;
    private int shake;

    public MainMenuScreen() {
        super(Text.literal("Open Visual"));
    }

    @Override
    protected void init() {
        opened = System.currentTimeMillis();
        backdrop = new Backdrop(width, height);
        single = new UiButton("Одиночная игра", 200, 28);
        multi = new UiButton("Сетевая игра", 200, 28);
        alt = new UiButton("AltManager", 200, 28);
        options = new UiButton("Настройки", 97, 28);
        quit = new UiButton("Выход", 97, 28);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        // свой фон
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        backdrop.draw(ctx, width, height, true);
        float fade = Math.min(1f, (System.currentTimeMillis() - opened) / 700f);

        float off = 0;
        if (shake > 0) {
            shake--;
            off = (float) Math.sin(shake * 0.5) * 3;
        }
        // заголовок ×3
        String title = AuroraClient.NAME;
        int tw = Render2D.textWidth(title);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(width / 2f, height / 5f + off);
        ctx.getMatrices().scale(3f, 3f);
        Render2D.gradientText(ctx, title, -tw / 2, 0, 0.4f);
        ctx.getMatrices().popMatrix();

        LocalTime now = LocalTime.now();
        String clock = String.format("%02d:%02d:%02d", now.getHour(), now.getMinute(), now.getSecond());
        Render2D.textCentered(ctx, clock, width / 2, height / 5 + 34, Render2D.alpha(0xFFFFFFFF, 190));

        int startY = height / 5 + 56;
        int cx = width / 2 - 100;
        float slide = (1f - fade) * 20f;
        single.x = cx; single.y = (int) (startY + slide);
        multi.x = cx; multi.y = (int) (startY + 36 + slide);
        alt.x = cx; alt.y = (int) (startY + 72 + slide);
        options.x = cx; options.y = (int) (startY + 108 + slide);
        quit.x = cx + 103; quit.y = options.y;
        single.render(ctx, mx, my, fade);
        multi.render(ctx, mx, my, fade);
        alt.render(ctx, mx, my, fade);
        options.render(ctx, mx, my, fade);
        quit.render(ctx, mx, my, fade);

        String v = "v1.0";
        Render2D.text(ctx, v, width - Render2D.textWidth(v) - 8, height - 14, Render2D.alpha(0xFFFFFFFF, 120));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        int tw = Render2D.textWidth(AuroraClient.NAME) * 3;
        if (Math.abs(mx - width / 2.0) < tw / 2.0 && my > height / 5.0 && my < height / 5.0 + 30) {
            shake = 20;
            return true;
        }
        if (single.hit(mx, my)) client.setScreen(new SelectWorldScreen(this));
        else if (multi.hit(mx, my)) client.setScreen(new MultiplayerScreen(this));
        else if (alt.hit(mx, my)) client.setScreen(new AltManagerScreen(this));
        else if (options.hit(mx, my)) client.setScreen(new OptionsScreen(this, client.options));
        else if (quit.hit(mx, my)) client.scheduleStop();
        else return super.mouseClicked(click, doubled);
        return true;
    }
}
