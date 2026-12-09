package dev.aurora.module;

public enum Category {
    HUD("HUD"),
    VISUALS("Visuals"),
    WORLD("World"),
    INFO("Info"),
    CLIENT("Client");

    public final String title;

    Category(String title) {
        this.title = title;
    }
}
