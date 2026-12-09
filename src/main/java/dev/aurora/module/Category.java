package dev.aurora.module;

public enum Category {
    HUD("HUD"),
    VISUALS("Visuals"),
    INFO("Info"),
    CLIENT("Client");

    public final String title;

    Category(String title) {
        this.title = title;
    }
}
