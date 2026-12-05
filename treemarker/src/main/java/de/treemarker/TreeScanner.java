package de.treemarker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.*;

/** Findet Bäume (zusammenhängende Stämme mit anliegenden Blättern) in einem Bereich. */
public final class TreeScanner {
    private static final int MAX_LOGS_PER_TREE = 600;
    private static final int MAX_LEAVES_PER_TREE = 3000;

    private TreeScanner() {}

    public static final int MAX_COLUMNS = 40_000;
    private static final int SCAN_DEPTH = 64; // so tief unter der Oberfläche wird nach Stämmen gesucht

    public static List<AABB> scan(Level world, BlockPos a, BlockPos b, boolean fullHeight, boolean includeLeaves) {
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
                    List<AABB> tree = floodTree(world, p.immutable(), visited, includeLeaves);
                    if (tree != null) result.addAll(tree);
                }
            }
        return result;
    }

    private static List<AABB> floodTree(Level world, BlockPos start, Set<BlockPos> visited, boolean includeLeaves) {
        Deque<BlockPos> queue = new ArrayDeque<>();
        List<BlockPos> logs = new ArrayList<>();
        queue.add(start);
        visited.add(start);
        boolean hasLeaves = false;

        while (!queue.isEmpty() && logs.size() < MAX_LOGS_PER_TREE) {
            BlockPos cur = queue.poll();
            logs.add(cur);
            if (!hasLeaves)
                for (Direction d : Direction.values())
                    if (isLeaves(world.getBlockState(cur.relative(d)))) { hasLeaves = true; break; }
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
        if (!hasLeaves) return null; // Holzstapel / Gebäude, kein Baum

        List<AABB> boxes = columns(logs);
        if (includeLeaves) boxes.addAll(columns(collectLeaves(world, logs)));
        return boxes;
    }

    /** Blätter, die zu diesen Stämmen gehören: Abstand 1,2,3... (wie im Spiel, Blockstate "distance"). */
    private static List<BlockPos> collectLeaves(Level world, List<BlockPos> logs) {
        List<BlockPos> leaves = new ArrayList<>();
        Map<BlockPos, Integer> dist = new HashMap<>();
        Deque<BlockPos> queue = new ArrayDeque<>(logs);
        for (BlockPos l : logs) dist.put(l, 0);
        while (!queue.isEmpty() && leaves.size() < MAX_LEAVES_PER_TREE) {
            BlockPos cur = queue.poll();
            int d = dist.get(cur);
            if (d >= 7) continue;
            for (Direction dir : Direction.values()) {
                BlockPos n = cur.relative(dir);
                if (dist.containsKey(n)) continue;
                BlockState st = world.getBlockState(n);
                if (!isLeaves(st)) continue;
                if (st.hasProperty(LeavesBlock.DISTANCE) && st.getValue(LeavesBlock.DISTANCE) != d + 1) continue;
                dist.put(n, d + 1);
                leaves.add(n);
                queue.add(n);
            }
        }
        return leaves;
    }

    /** Fasst senkrecht übereinanderliegende Blöcke zu je einer Box zusammen. */
    private static List<AABB> columns(Collection<BlockPos> blocks) {
        Map<Long, TreeSet<Integer>> cols = new HashMap<>();
        for (BlockPos p : blocks)
            cols.computeIfAbsent(((long) p.getX() << 32) ^ (p.getZ() & 0xffffffffL), k -> new TreeSet<>()).add(p.getY());
        List<AABB> out = new ArrayList<>();
        for (Map.Entry<Long, TreeSet<Integer>> e : cols.entrySet()) {
            int x = (int) (e.getKey() >> 32), z = (int) (long) e.getKey();
            Integer runStart = null, prev = null;
            for (int y : e.getValue()) {
                if (runStart == null) { runStart = y; }
                else if (y != prev + 1) { out.add(new AABB(x, runStart, z, x + 1, prev + 1, z + 1)); runStart = y; }
                prev = y;
            }
            if (runStart != null) out.add(new AABB(x, runStart, z, x + 1, prev + 1, z + 1));
        }
        return out;
    }

    private static boolean isLog(BlockState s) { return s.is(BlockTags.LOGS); }

    private static boolean isLeaves(BlockState s) {
        // persistent=true wären vom Spieler gebaut; natürliche Blätter zählen immer
        return s.is(BlockTags.LEAVES);
    }
}
