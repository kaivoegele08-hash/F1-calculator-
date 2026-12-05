package de.treemarker;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class TreeMarkerConfigScreen extends Screen {
    private final Screen parent;
    private final TreeMarkerConfig cfg = TreeMarkerConfig.get();

    public TreeMarkerConfigScreen(Screen parent) {
        super(Component.literal("Tree Marker – Einstellungen"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int w = 220, x = this.width / 2 - w / 2, y = this.height / 4, step = 24;
        Button b1 = addRenderableWidget(Button.builder(Component.empty(), btn -> { cfg.markingEnabled = !cfg.markingEnabled; cfg.save(); refresh(btn, 0); }).bounds(x, y, w, 20).build());
        Button b2 = addRenderableWidget(Button.builder(Component.empty(), btn -> { cfg.showSelectionBox = !cfg.showSelectionBox; cfg.save(); refresh(btn, 1); }).bounds(x, y + step, w, 20).build());
        Button b3 = addRenderableWidget(Button.builder(Component.empty(), btn -> { cfg.fullHeight = !cfg.fullHeight; cfg.save(); refresh(btn, 2); }).bounds(x, y + step * 2, w, 20).build());
        Button b4 = addRenderableWidget(Button.builder(Component.empty(), btn -> { cfg.colorIndex = (cfg.colorIndex + 1) % TreeMarkerConfig.COLORS.length; cfg.save(); refresh(btn, 3); }).bounds(x, y + step * 3, w, 20).build());
        Button b5 = addRenderableWidget(Button.builder(Component.empty(), btn -> { cfg.lineWidth = cfg.lineWidth % 8 + 1; cfg.save(); refresh(btn, 4); }).bounds(x, y + step * 4, w, 20).build());
        Button b6 = addRenderableWidget(Button.builder(Component.empty(), btn -> { cfg.includeLeaves = !cfg.includeLeaves; cfg.save(); refresh(btn, 5); }).bounds(x, y + step * 5, w, 20).build());
        refresh(b1, 0); refresh(b2, 1); refresh(b3, 2); refresh(b4, 3); refresh(b5, 4); refresh(b6, 5);
        addRenderableWidget(Button.builder(Component.literal("Fertig"), btn -> onClose()).bounds(x, y + step * 6 + 10, w, 20).build());
    }

    private void refresh(Button b, int which) {
        String t = switch (which) {
            case 0 -> "Baum-Markierung: " + onOff(cfg.markingEnabled);
            case 1 -> "Gelbe Auswahl-Linie: " + onOff(cfg.showSelectionBox);
            case 2 -> "Bereich über volle Höhe: " + onOff(cfg.fullHeight);
            case 3 -> "Farbe: " + TreeMarkerConfig.COLOR_NAMES[cfg.colorIndex];
            case 5 -> "Blätter mitmarkieren: " + onOff(cfg.includeLeaves);
            default -> "Linienstärke: " + cfg.lineWidth;
        };
        b.setMessage(Component.literal(t));
    }

    private static String onOff(boolean v) { return v ? "AN" : "AUS"; }

    @Override
    public void onClose() {
        cfg.save();
        TreeMarkerClient.requestRescan();
        this.minecraft.setScreenAndShow(parent);
    }
}
