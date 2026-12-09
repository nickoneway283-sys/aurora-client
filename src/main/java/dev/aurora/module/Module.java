package dev.aurora.module;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.glfw.GLFW;

import dev.aurora.gui.Notifications;
import dev.aurora.render.Animation;
import dev.aurora.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public abstract class Module {
    protected static final MinecraftClient mc = MinecraftClient.getInstance();

    public final String name;
    public final String description;
    public final Category category;
    public final List<Setting> settings = new ArrayList<>();

    public final Animation toggleAnim = new Animation(0, 12);
    public final Animation expandAnim = new Animation(0, 14);

    public int bind = GLFW.GLFW_KEY_UNKNOWN;
    public boolean visibleInList = true;
    public boolean expanded;
    public boolean keyDown;

    private boolean enabled;

    protected Module(String name, String description, Category category, boolean enabledByDefault) {
        this.name = name;
        this.description = description;
        this.category = category;
        if (enabledByDefault) {
            this.enabled = true;
            this.toggleAnim.snap(1);
        }
    }

    protected <T extends Setting> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean value) {
        if (enabled == value) return;
        enabled = value;
        toggleAnim.setTarget(value ? 1 : 0);
        if (value) onEnable();
        else onDisable();
        Notifications.push(name + (value ? " enabled" : " disabled"), value);
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    /** Имя клавиши через GLFW — не зависит от изменений InputUtil между версиями. */
    public String getBindName() {
        if (bind == GLFW.GLFW_KEY_UNKNOWN) return "None";
        String n = GLFW.glfwGetKeyName(bind, 0);
        if (n != null) return n.toUpperCase();
        return switch (bind) {
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "RALT";
            case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
            case GLFW.GLFW_KEY_SPACE -> "SPACE";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_KEY_ENTER -> "ENTER";
            case GLFW.GLFW_KEY_UP -> "UP";
            case GLFW.GLFW_KEY_DOWN -> "DOWN";
            case GLFW.GLFW_KEY_LEFT -> "LEFT";
            case GLFW.GLFW_KEY_RIGHT -> "RIGHT";
            default -> (bind >= GLFW.GLFW_KEY_F1 && bind <= GLFW.GLFW_KEY_F12)
                    ? "F" + (bind - GLFW.GLFW_KEY_F1 + 1) : "KEY" + bind;
        };
    }

    public void onEnable() {}

    public void onDisable() {}

    public void onTick() {}

    public void onRender(DrawContext ctx) {}
}
