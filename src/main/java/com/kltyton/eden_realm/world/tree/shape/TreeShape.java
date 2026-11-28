package com.kltyton.eden_realm.world.tree.shape;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

/** A connected tree plan built before any world blocks are changed. */
public final class TreeShape {
    public enum Part { LEAF, LOG_X, LOG_Y, LOG_Z, BARK, ROOT }

    private final Map<BlockPos, Part> blocks = new LinkedHashMap<>();

    public void log(int x, int y, int z, Part part) {
        blocks.put(new BlockPos(x, y, z), part);
    }

    public void leaf(int x, int y, int z) {
        blocks.putIfAbsent(new BlockPos(x, y, z), Part.LEAF);
    }

    public void trunk(int x, int y, int z, int radius) {
        brush(x, y, z, radius, Part.LOG_Y);
    }

    public void branch(BlockPos start, BlockPos end, int radius) {
        line(start, end, radius, radius, false);
    }

    public void taperedBranch(BlockPos start, BlockPos end, int startRadius, int endRadius) {
        line(start, end, startRadius, endRadius, false);
    }

    public void curvedBranch(BlockPos start, BlockPos control, BlockPos end, int startRadius, int endRadius) {
        int steps = Math.max(1, 2 * Math.max(Math.abs(end.getX() - start.getX()),
                Math.max(Math.abs(end.getY() - start.getY()), Math.abs(end.getZ() - start.getZ()))));
        BlockPos previous = start;
        int previousRadius = startRadius;
        for (int step = 1; step <= steps; step++) {
            double t = step / (double) steps;
            BlockPos point = curvePoint(start, control, end, t);
            int radius = (int) Math.floor(startRadius + (endRadius - startRadius) * t + .25);
            line(previous, point, previousRadius, radius, false);
            previous = point;
            previousRadius = radius;
        }
    }

    public static BlockPos curvePoint(BlockPos start, BlockPos control, BlockPos end, double t) {
        double s = 1 - t;
        return new BlockPos(
                (int) Math.round(s * s * start.getX() + 2 * s * t * control.getX() + t * t * end.getX()),
                (int) Math.round(s * s * start.getY() + 2 * s * t * control.getY() + t * t * end.getY()),
                (int) Math.round(s * s * start.getZ() + 2 * s * t * control.getZ() + t * t * end.getZ()));
    }

    private void line(BlockPos start, BlockPos end, int startRadius, int endRadius, boolean root) {
        int dx = end.getX() - start.getX(), dy = end.getY() - start.getY(), dz = end.getZ() - start.getZ();
        int count = Math.max(1, Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))));
        int x = start.getX(), y = start.getY(), z = start.getZ();
        brush(x, y, z, startRadius, root ? Part.ROOT : Part.LOG_Y);
        for (int step = 1; step <= count; step++) {
            int radius = (int) Math.round(startRadius + (endRadius - startRadius) * step / (double) count);
            int tx = start.getX() + (int) Math.round(dx * step / (double) count);
            int ty = start.getY() + (int) Math.round(dy * step / (double) count);
            int tz = start.getZ() + (int) Math.round(dz * step / (double) count);
            while (y != ty) { y += Integer.signum(ty - y); brush(x, y, z, radius, root ? Part.ROOT : Part.LOG_Y); }
            while (x != tx) { x += Integer.signum(tx - x); brush(x, y, z, radius, root ? Part.ROOT : Part.LOG_X); }
            while (z != tz) { z += Integer.signum(tz - z); brush(x, y, z, radius, root ? Part.ROOT : Part.LOG_Z); }
        }
    }

    private void brush(int x, int y, int z, int radius, Part part) {
        int extent = Math.max(0, radius - 1);
        double limit = Math.max(.5, radius - .5);
        for (int a = -extent; a <= extent; a++) {
            for (int b = -extent; b <= extent; b++) {
                if (a * a + b * b > limit * limit) continue;
                BlockPos pos = part == Part.LOG_X ? new BlockPos(x, y + a, z + b)
                        : part == Part.LOG_Z ? new BlockPos(x + a, y + b, z) : new BlockPos(x + a, y, z + b);
                if (part == Part.ROOT) blocks.putIfAbsent(pos, part);
                else if (pos.getY() >= 0) blocks.put(pos, part);
            }
        }
    }

    public void leafPath(BlockPos start, BlockPos end) {
        int dx = end.getX() - start.getX(), dy = end.getY() - start.getY(), dz = end.getZ() - start.getZ();
        int count = Math.max(1, Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))));
        BlockPos previous = start;
        leaf(start.getX(), start.getY(), start.getZ());
        for (int step = 1; step <= count; step++) {
            BlockPos next = start.offset((int) Math.round(dx * step / (double) count),
                    (int) Math.round(dy * step / (double) count), (int) Math.round(dz * step / (double) count));
            int x = previous.getX(), y = previous.getY(), z = previous.getZ();
            while (y != next.getY()) { y += Integer.signum(next.getY() - y); leaf(x, y, z); }
            while (x != next.getX()) { x += Integer.signum(next.getX() - x); leaf(x, y, z); }
            while (z != next.getZ()) { z += Integer.signum(next.getZ() - z); leaf(x, y, z); }
            previous = next;
        }
    }

    public void buttress(int trunkRadius, int reach, int rise, RandomSource random) {
        for (int y = 0; y <= rise; y++) {
            double fraction = 1 - y / (double) (rise + 1);
            double radius = Math.max(.5, trunkRadius - .5) + reach * .15 * fraction * fraction;
            int bound = (int) Math.ceil(radius);
            for (int x = -bound; x <= bound; x++) for (int z = -bound; z <= bound; z++) {
                if (x * x + z * z <= radius * radius)
                    blocks.putIfAbsent(new BlockPos(x, y, z), y == 0 ? Part.ROOT : Part.BARK);
            }
        }
        double phase = random.nextDouble() * Math.PI * 2;
        int count = trunkRadius < 2 ? 5 : 6;
        for (int ray = 0; ray < count; ray++) {
            double angle = phase + (ray + random.nextDouble() * .35) * Math.PI * 2 / count;
            int length = Math.max(2, (int) Math.round(reach * (.65 + random.nextDouble() * .35)));
            double dx = Math.cos(angle), dz = Math.sin(angle);
            BlockPos foot = new BlockPos((int) Math.round(Math.cos(angle) * length), 0,
                    (int) Math.round(Math.sin(angle) * length));
            line(BlockPos.ZERO, foot, 0, 0, true);
            for (int step = 0; step <= length; step++) {
                double t = step / (double) length;
                int top = (int) Math.floor(rise * Math.pow(1 - t, 1.7));
                int width = (int) Math.floor(Math.max(0, trunkRadius - .5) * (1 - t));
                for (int side = -width; side <= width; side++) {
                    int x = (int) Math.round(dx * step - dz * side);
                    int z = (int) Math.round(dz * step + dx * side);
                    for (int y = 0; y <= top; y++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        blocks.putIfAbsent(pos, y == 0 ? Part.ROOT : Part.BARK);
                    }
                }
            }
        }
    }

    public void roots(int length, RandomSource random) {
        for (int ray = 0; ray < 8; ray++) {
            double angle = ray * Math.PI / 4;
            int reach = Math.max(2, length - random.nextInt(3));
            BlockPos end = new BlockPos((int) Math.round(Math.cos(angle) * reach), 0,
                    (int) Math.round(Math.sin(angle) * reach));
            line(BlockPos.ZERO, end, 0, 0, true);
        }
    }

    /** Keep only foliage supported within the native six-block leaf distance. */
    public Map<BlockPos, Part> finish() {
        Map<BlockPos, Integer> distances = new HashMap<>();
        var queue = new ArrayDeque<BlockPos>();
        blocks.forEach((pos, part) -> {
            if (part != Part.LEAF) { distances.put(pos, 0); queue.add(pos); }
        });
        while (!queue.isEmpty()) {
            BlockPos pos = queue.removeFirst();
            int distance = distances.get(pos);
            if (distance == 6) continue;
            for (Direction direction : Direction.values()) {
                BlockPos neighbor = pos.relative(direction);
                if (blocks.get(neighbor) == Part.LEAF && !distances.containsKey(neighbor)) {
                    distances.put(neighbor, distance + 1);
                    queue.addLast(neighbor);
                }
            }
        }
        blocks.entrySet().removeIf(entry -> entry.getValue() == Part.LEAF && !distances.containsKey(entry.getKey()));
        return Collections.unmodifiableMap(new LinkedHashMap<>(blocks));
    }
}
