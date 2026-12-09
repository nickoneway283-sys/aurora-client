package dev.aurora.setting;

import java.util.List;
import java.util.function.BooleanSupplier;

import dev.aurora.render.Animation;

public abstract class Setting {
    public final String name;
    public BooleanSupplier visible = () -> true;

    protected Setting(String name) {
        this.name = name;
    }

    public boolean isVisible() {
        return visible.getAsBoolean();
    }

    // ───────────── галочка ─────────────
    public static final class Bool extends Setting {
        private boolean value;
        public final Animation anim;

        public Bool(String name, boolean def) {
            super(name);
            this.value = def;
            this.anim = new Animation(def ? 1 : 0, 16);
        }

        public boolean get() {
            return value;
        }

        public void set(boolean v) {
            this.value = v;
        }

        public void toggle() {
            this.value = !value;
        }
    }

    // ───────────── слайдер ─────────────
    public static final class Num extends Setting {
        public final double min, max, step;
        private double value;

        public Num(String name, double def, double min, double max, double step) {
            super(name);
            this.min = min;
            this.max = max;
            this.step = step;
            this.value = def;
        }

        public double get() {
            return value;
        }

        public void set(double v) {
            v = Math.max(min, Math.min(max, v));
            if (step > 0) v = Math.round((v - min) / step) * step + min;
            this.value = Math.max(min, Math.min(max, v));
        }
    }

    // ───────────── выбор режима ─────────────
    public static final class Mode extends Setting {
        private final List<String> modes;
        private int index;

        public Mode(String name, int def, String... modes) {
            super(name);
            this.modes = List.of(modes);
            this.index = def;
        }

        public String get() {
            return modes.get(index);
        }

        public int index() {
            return index;
        }

        public void setIndex(int i) {
            if (i >= 0 && i < modes.size()) index = i;
        }

        public void next() {
            index = (index + 1) % modes.size();
        }

        public void prev() {
            index = (index - 1 + modes.size()) % modes.size();
        }
    }

    // ───────────── кнопка ─────────────
    public static final class Button extends Setting {
        private final Runnable action;

        public Button(String name, Runnable action) {
            super(name);
            this.action = action;
        }

        public void run() {
            action.run();
        }
    }

    // ───────────── палитра цвета ─────────────
    public static final class ColorPick extends Setting {
        public float h, s, v;

        public ColorPick(String name, int argb) {
            super(name);
            setColor(argb);
        }

        public void setColor(int argb) {
            float[] hsv = dev.aurora.render.Theme.toHsv(argb);
            h = hsv[0];
            s = hsv[1];
            v = hsv[2];
        }

        public int get() {
            return dev.aurora.render.Theme.hsv(h, s, v);
        }
    }
}
