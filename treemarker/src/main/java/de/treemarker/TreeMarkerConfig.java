package de.treemarker;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Einstellungen, gespeichert in config/treemarker.json */
public class TreeMarkerConfig {
    public static final String[] COLOR_NAMES = {"Rot", "Orange", "Grün", "Blau", "Magenta", "Weiß"};
    public static final int[] COLORS = {0xFFFF0000, 0xFFFF8000, 0xFF00FF00, 0xFF3080FF, 0xFFFF00FF, 0xFFFFFFFF};

    public boolean markingEnabled = true;
    public boolean showSelectionBox = false; // gelbe Auswahl-Linie
    public boolean includeLeaves = false;   // Blätter mitmarkieren
    public boolean fullHeight = true;        // Bereich gilt über die gesamte Höhe
    public int colorIndex = 0;
    public int lineWidth = 3;                // 1..8

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("treemarker.json");
    private static TreeMarkerConfig instance;

    public static TreeMarkerConfig get() {
        if (instance == null) {
            try {
                instance = Files.exists(FILE) ? GSON.fromJson(Files.readString(FILE), TreeMarkerConfig.class) : new TreeMarkerConfig();
            } catch (Exception e) {
                instance = new TreeMarkerConfig();
            }
            if (instance == null) instance = new TreeMarkerConfig();
            instance.colorIndex = Math.floorMod(instance.colorIndex, COLORS.length);
            instance.lineWidth = Math.max(1, Math.min(8, instance.lineWidth));
        }
        return instance;
    }

    public void save() {
        try { Files.writeString(FILE, GSON.toJson(this)); } catch (Exception ignored) {}
    }

    public int color() { return COLORS[colorIndex]; }
}
