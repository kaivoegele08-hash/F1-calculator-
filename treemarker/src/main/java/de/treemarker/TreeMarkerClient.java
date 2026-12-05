package de.treemarker;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class TreeMarkerClient implements ClientModInitializer {
    private static BlockPos pos1, pos2;
    private static boolean nextIsFirst = true;
    private static boolean enabled = true;
    private static List<Box> trees = new ArrayList<>();
    private static int tick;

    @Override
    public void onInitializeClient() {
        KeyBinding setKey = reg("set", GLFW.GLFW_KEY_R);
        KeyBinding clearKey = reg("clear", GLFW.GLFW_KEY_C);
        KeyBinding toggleKey = reg("toggle", GLFW.GLFW_KEY_V);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null || mc.world == null) return;
            while (setKey.wasPressed()) setCorner(mc, null);
            while (clearKey.wasPressed()) clear(mc);
            while (toggleKey.wasPressed()) {
                enabled = !enabled;
                msg(mc, enabled ? "Baum-Markierung AN" : "Baum-Markierung AUS");
            }
            // Bereich regelmäßig neu scannen (Bäume wachsen / werden gefällt)
            if (enabled && pos1 != null && pos2 != null && ++tick % 20 == 0) rescan(mc, false);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("treemark")
                .then(ClientCommandManager.literal("pos1").executes(c -> { setCorner(c.getSource().getClient(), true); return Command.SINGLE_SUCCESS; }))
                .then(ClientCommandManager.literal("pos2").executes(c -> { setCorner(c.getSource().getClient(), false); return Command.SINGLE_SUCCESS; }))
                .then(ClientCommandManager.literal("clear").executes(c -> { clear(c.getSource().getClient()); return Command.SINGLE_SUCCESS; }))
                .then(ClientCommandManager.literal("toggle").executes(c -> { enabled = !enabled; msg(c.getSource().getClient(), enabled ? "AN" : "AUS"); return Command.SINGLE_SUCCESS; }))));

        WorldRenderEvents.AFTER_TRANSLUCENT.register(ctx -> {
            if (!enabled || ctx.consumers() == null) return;
            MatrixStack m = ctx.matrixStack();
            if (m == null) return;
            Vec3d cam = ctx.camera().getPos();
            VertexConsumer vc = ctx.consumers().getBuffer(RenderLayer.getLines());
            m.push();
            m.translate(-cam.x, -cam.y, -cam.z);
            for (Box b : trees)
                VertexRendering.drawBox(m, vc, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, 1f, 0f, 0f, 1f);
            // Auswahl in Gelb / Einzelecke in Weiß
            if (pos1 != null && pos2 != null) {
                Box s = selectionBox();
                VertexRendering.drawBox(m, vc, s.minX, s.minY, s.minZ, s.maxX, s.maxY, s.maxZ, 1f, 1f, 0f, 1f);
            } else if (pos1 != null) {
                VertexRendering.drawBox(m, vc, pos1.getX(), pos1.getY(), pos1.getZ(), pos1.getX() + 1, pos1.getY() + 1, pos1.getZ() + 1, 1f, 1f, 1f, 1f);
            }
            m.pop();
        });
    }

    private static KeyBinding reg(String name, int key) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.treemarker." + name, InputUtil.Type.KEYSYM, key, "category.treemarker"));
    }

    /** first: true=pos1, false=pos2, null=abwechselnd */
    private static void setCorner(MinecraftClient mc, Boolean first) {
        HitResult hit = mc.player.raycast(128, 0f, false);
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

    private static void clear(MinecraftClient mc) {
        pos1 = pos2 = null;
        nextIsFirst = true;
        trees = new ArrayList<>();
        msg(mc, "Auswahl gelöscht.");
    }

    private static void rescan(MinecraftClient mc, boolean announce) {
        Box s = selectionBox();
        double vol = (s.maxX - s.minX) * (s.maxY - s.minY) * (s.maxZ - s.minZ);
        if (vol > TreeScanner.MAX_VOLUME) {
            trees = new ArrayList<>();
            if (announce) msg(mc, "Bereich zu groß (max. " + TreeScanner.MAX_VOLUME + " Blöcke).");
            return;
        }
        trees = TreeScanner.scan(mc.world, pos1, pos2);
        if (announce) msg(mc, trees.size() + " Baum/Bäume markiert.");
    }

    private static Box selectionBox() {
        return new Box(Math.min(pos1.getX(), pos2.getX()), Math.min(pos1.getY(), pos2.getY()), Math.min(pos1.getZ(), pos2.getZ()),
                Math.max(pos1.getX(), pos2.getX()) + 1, Math.max(pos1.getY(), pos2.getY()) + 1, Math.max(pos1.getZ(), pos2.getZ()) + 1);
    }

    private static void msg(MinecraftClient mc, String s) {
        if (mc.player != null) mc.player.sendMessage(Text.literal("[TreeMarker] " + s), false);
    }
}
