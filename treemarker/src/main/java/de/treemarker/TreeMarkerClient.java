package de.treemarker;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;

public class TreeMarkerClient implements ClientModInitializer {
    private static final int YELLOW = 0xFFFFFF00, WHITE = 0xFFFFFFFF;
    private static BlockPos pos1, pos2;
    private static boolean nextIsFirst = true;
    private static List<AABB> trees = new ArrayList<>();
    private static int tick;
    private static boolean rescanRequested;

    public static void requestRescan() { rescanRequested = true; }

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("treemarker", "main"));
        KeyMapping setKey = reg("set", 82, category);
        KeyMapping clearKey = reg("clear", 67, category);
        KeyMapping toggleKey = reg("toggle", 86, category);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || mc.level == null) return;
            while (setKey.consumeClick()) setCorner(mc, null);
            while (clearKey.consumeClick()) clear(mc);
            while (toggleKey.consumeClick()) {
                toggle(mc);
            }
            // Bereich regelmäßig neu scannen (Bäume wachsen / werden gefällt)
            if (TreeMarkerConfig.get().markingEnabled && pos1 != null && pos2 != null && (rescanRequested || ++tick % 100 == 0)) {
                rescanRequested = false;
                rescan(mc, false);
            }
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommands.literal("treemark")
                .then(ClientCommands.literal("pos1").executes(c -> { setCorner(c.getSource().getClient(), true); return Command.SINGLE_SUCCESS; }))
                .then(ClientCommands.literal("pos2").executes(c -> { setCorner(c.getSource().getClient(), false); return Command.SINGLE_SUCCESS; }))
                .then(ClientCommands.literal("clear").executes(c -> { clear(c.getSource().getClient()); return Command.SINGLE_SUCCESS; }))
                .then(ClientCommands.literal("toggle").executes(c -> { toggle(c.getSource().getClient()); return Command.SINGLE_SUCCESS; }))));

        // Wird jeden Frame aufgerufen; Gizmos werden dabei direkt mitgezeichnet.
        LevelRenderEvents.BEFORE_GIZMOS.register(ctx -> {
            TreeMarkerConfig cfg = TreeMarkerConfig.get();
            if (!cfg.markingEnabled) return;
            for (AABB b : trees)
                Gizmos.cuboid(b, GizmoStyle.stroke(cfg.color(), cfg.lineWidth)).setAlwaysOnTop();
            if (pos1 != null && pos2 != null) {
                if (cfg.showSelectionBox)
                    Gizmos.cuboid(selectionBox(), GizmoStyle.stroke(YELLOW, 2f)).setAlwaysOnTop();
            } else if (pos1 != null)
                Gizmos.cuboid(new AABB(pos1), GizmoStyle.stroke(WHITE, 2f)).setAlwaysOnTop();
        });
    }

    private static KeyMapping reg(String name, int key, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.treemarker." + name, key, category));
    }

    /** first: true=pos1, false=pos2, null=abwechselnd */
    private static void setCorner(Minecraft mc, Boolean first) {
        HitResult hit = mc.player.pick(128, 0f, false);
        if (!(hit instanceof BlockHitResult bhr) || hit.getType() != HitResult.Type.BLOCK) {
            msg(mc, "Kein Block im Fadenkreuz.");
            return;
        }
        BlockPos p = bhr.getBlockPos();
        boolean one = first != null ? first : nextIsFirst;
        if (one) { pos1 = p; nextIsFirst = false; } else { pos2 = p; nextIsFirst = true; }
        msg(mc, (one ? "Ecke 1" : "Ecke 2") + " gesetzt: " + p.toShortString());
        if (pos1 != null && pos2 != null) rescan(mc, true);
    }

    private static void clear(Minecraft mc) {
        pos1 = pos2 = null;
        nextIsFirst = true;
        trees = new ArrayList<>();
        msg(mc, "Auswahl gelöscht.");
    }

    private static void toggle(Minecraft mc) {
        TreeMarkerConfig cfg = TreeMarkerConfig.get();
        cfg.markingEnabled = !cfg.markingEnabled;
        cfg.save();
        msg(mc, cfg.markingEnabled ? "Baum-Markierung AN" : "Baum-Markierung AUS");
    }

    private static void rescan(Minecraft mc, boolean announce) {
        long columns = (long) (Math.abs(pos1.getX() - pos2.getX()) + 1) * (Math.abs(pos1.getZ() - pos2.getZ()) + 1);
        if (columns > TreeScanner.MAX_COLUMNS) {
            trees = new ArrayList<>();
            if (announce) msg(mc, "Bereich zu groß (max. " + TreeScanner.MAX_COLUMNS + " Blöcke Grundfläche, z.B. 200x200).");
            return;
        }
        trees = TreeScanner.scan(mc.level, pos1, pos2, TreeMarkerConfig.get().fullHeight, TreeMarkerConfig.get().includeLeaves);
        if (announce) msg(mc, trees.size() + " Baum/Bäume markiert.");
    }

    private static AABB selectionBox() {
        return new AABB(Math.min(pos1.getX(), pos2.getX()), Math.min(pos1.getY(), pos2.getY()), Math.min(pos1.getZ(), pos2.getZ()),
                Math.max(pos1.getX(), pos2.getX()) + 1, Math.max(pos1.getY(), pos2.getY()) + 1, Math.max(pos1.getZ(), pos2.getZ()) + 1);
    }

    private static void msg(Minecraft mc, String s) {
        if (mc.player != null) mc.player.sendSystemMessage(Component.literal("[TreeMarker] " + s));
    }
}
