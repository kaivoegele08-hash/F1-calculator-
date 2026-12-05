package de.treemarker;

import net.minecraft.block.BlockState;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.*;

/** Findet Bäume (zusammenhängende Stämme mit anliegenden Blättern) in einem Bereich. */
public final class TreeScanner {
    public static final int MAX_VOLUME = 400_000;
    private static final int MAX_LOGS_PER_TREE = 600;

    private TreeScanner() {}

    public static List<Box> scan(World world, BlockPos a, BlockPos b) {
        int minX = Math.min(a.getX(), b.getX()), maxX = Math.max(a.getX(), b.getX());
        int minY = Math.min(a.getY(), b.getY()), maxY = Math.max(a.getY(), b.getY());
        int minZ = Math.min(a.getZ(), b.getZ()), maxZ = Math.max(a.getZ(), b.getZ());
        List<Box> result = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        BlockPos.Mutable p = new BlockPos.Mutable();

        for (int x = minX; x <= maxX; x++)
            for (int y = minY; y <= maxY; y++)
                for (int z = minZ; z <= maxZ; z++) {
                    p.set(x, y, z);
                    if (!isLog(world.getBlockState(p)) || visited.contains(p)) continue;
                    Box tree = floodTree(world, p.toImmutable(), visited);
                    if (tree != null) result.add(tree);
                }
        return result;
    }

    private static Box floodTree(World world, BlockPos start, Set<BlockPos> visited) {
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
                BlockPos n = cur.offset(d);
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
                        BlockPos n = cur.add(dx, dy, dz);
                        if (!visited.contains(n) && isLog(world.getBlockState(n))) {
                            visited.add(n);
                            queue.add(n);
                        }
                    }
        }
        if (leaves == 0) return null; // Holzstapel / Gebäude, kein Baum
        return new Box(x1, y1, z1, x2, y2, z2);
    }

    private static boolean isLog(BlockState s) { return s.isIn(BlockTags.LOGS); }

    private static boolean isLeaves(BlockState s) {
        // persistent=true wären vom Spieler gebaut; natürliche Blätter zählen immer
        return s.isIn(BlockTags.LEAVES);
    }
}
