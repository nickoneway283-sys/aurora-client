package dev.aurora.gui;

import dev.aurora.render.Animation;
import dev.aurora.render.Render2D;
import dev.aurora.render.Theme;
import net.minecraft.client.gui.DrawContext;

/** Кнопка с плавной подсветкой для собственных экранов. */
public final class UiButton {
    public int x, y, w, h;
    public String label;
    private final Animation hover = new Animation(0, 14);

    public UiButton(String label, int w, int h) {
        this.label = label;
        this.w = w;
        this.h = h;
    }

    public boolean hit(double mx, double my) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    public void render(DrawContext ctx, int mx, int my, float alpha) {
        hover.setTarget(hit(mx, my) ? 1f : 0f);
        float hv = hover.get();
        if (hv > 0.01f) Render2D.roundRect(ctx, x - 2, y - 2, w + 4, h + 4, 8, Render2D.mulAlpha(Render2D.alpha(Theme.accent(0f), 70), hv * alpha));
        int base = Render2D.mulAlpha(0xFF19191F, 0.6f * alpha + 0.2f);
        int hot = Render2D.mulAlpha(0xFF32232A, alpha);
        Render2D.roundRect(ctx, x, y, w, h, 6, Render2D.lerp(base, hot, hv));
        if (hv > 0.01f) Render2D.roundOutline(ctx, x, y, w, h, 6, Render2D.mulAlpha(Theme.accent(0f), hv * 0.6f * alpha));
        Render2D.textCentered(ctx, label, x + w / 2, y + h / 2 - 4, Render2D.mulAlpha(Theme.TEXT, alpha));
    }
}
