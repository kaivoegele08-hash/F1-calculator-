package de.treemarker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.*;

/** Findet Bäume (zusammenhängende Stämme mit anliegenden Blättern) in einem Bereich. */
public final class TreeScanner {
    private static final int MAX_LOGS_PER_TREE = 600;

    private TreeScanner() {}

    public static final int MAX_COLUMNS = 40_000;
    private static final int SCAN_DEPTH = 64; // so tief unter der Oberfläche wird nach Stämmen gesucht

    public static List<AABB> scan(Level world, BlockPos a, BlockPos b, boolean fullHeight) {
        int minX = Math.min(a.getX(), b.getX()), maxX = Math.max(a.getX(), b.getX());
        int minZ = Math.min(a.getZ(), b.getZ()), maxZ = Math.max(a.getZ(), b.getZ());
        int selMinY = Math.min(a.getY(), b.getY()), selMaxY = Math.max(a.getY(), b.getY());
        List<AABB> result = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        for (int x = minX; x <= maxX; x++)
            for (int z = minZ; z <= maxZ; z++) {
                int yMin, yMax;
                if (fullHeight) {
                    int top = world.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                    yMax = top;
                    yMin = Math.max(world.getMinY(), top - SCAN_DEPTH);
                } else {
                    yMin = selMinY;
                    yMax = selMaxY;
                }
                for (int y = yMin; y <= yMax; y++) {
                    p.set(x, y, z);
                    if (!isLog(world.getBlockState(p)) || visited.contains(p)) continue;
                    AABB tree = floodTree(world, p.immutable(), visited);
                    if (tree != null) result.add(tree);
                }
            }
        return result;
    }

    private static AABB floodTree(Level world, BlockPos start, Set<BlockPos> visited) {
        Deque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        visited.add(start);
        int logs = 0, leaves = 0;
        double x1 = Double.MAX_VALUE, y1 = Double.MAX_VALUE, z1 = Double.MAX_VALUE;
        double x2 = -Double.MAX_VALUE, y2 = -Double.MAX_VALUE, z2 = -Double.MAX_VALUE;

        while (!queue.isEmpty() && logs < MAX_LOGS_PER_TREE) {
            BlockPos cur = queue.poll();
            logs++;
            for (Direction d : Direction.values()) {
                BlockPos n = cur.relative(d);
                if (isLeaves(world.getBlockState(n))) {
                    leaves++;
                    x1 = Math.min(x1, n.getX()); y1 = Math.min(y1, n.getY()); z1 = Math.min(z1, n.getZ());
                    x2 = Math.max(x2, n.getX() + 1); y2 = Math.max(y2, n.getY() + 1); z2 = Math.max(z2, n.getZ() + 1);
                }
            }
            x1 = Math.min(x1, cur.getX()); y1 = Math.min(y1, cur.getY()); z1 = Math.min(z1, cur.getZ());
            x2 = Math.max(x2, cur.getX() + 1); y2 = Math.max(y2, cur.getY() + 1); z2 = Math.max(z2, cur.getZ() + 1);
            // Stamm/Äste: auch diagonal verbunden
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos n = cur.offset(dx, dy, dz);
                        if (!visited.contains(n) && isLog(world.getBlockState(n))) {
                            visited.add(n);
                            queue.add(n);
                        }
                    }
        }
        if (leaves == 0) return null; // Holzstapel / Gebäude, kein Baum
        return new AABB(x1, y1, z1, x2, y2, z2);
    }

    private static boolean isLog(BlockState s) { return s.is(BlockTags.LOGS); }

    private static boolean isLeaves(BlockState s) {
        // persistent=true wären vom Spieler gebaut; natürliche Blätter zählen immer
        return s.is(BlockTags.LEAVES);
    }
}
