package com.kltyton.eden_realm.world.terrain;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.zip.GZIPInputStream;
import com.kltyton.eden_realm.world.terrain.sky.SkyIslandRelief;

/** Reference outlines with a central inverted mountain and connected subordinate rock peaks. */
public final class SkyIslandShape {
    private static volatile List<Reference> references;
    private static final double ROCK_DEPTH = 0.50;
    private static final double WARP_AMPLITUDE = .055;
    private final Reference reference;
    private final long seed;
    private final double sin, cos;
    private final boolean mirrored;
    private final List<Ridge> ridges;

    public static void loadReferences() {
        try {
            references = List.of(read("broad_meadow.bin.gz"), read("linked_rock.bin.gz"));
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot load Eden island structure references", exception);
        }
    }

    public SkyIslandShape(long seed, double rotation) {
        long variant = mix(seed);
        this.seed = variant;
        reference = references.get((int) (variant & 1));
        mirrored = (variant & 2) != 0;
        sin = Math.sin(rotation);
        cos = Math.cos(rotation);
        ridges = reference.ridges(variant);
    }

    public double maxDepth() { return ROCK_DEPTH; }
    public double diameter() { return reference.diameter / reference.radius; }
    public double diameterBound() { return diameter() + 2 * (Math.sqrt(2) / reference.radius + Math.sqrt(2) * WARP_AMPLITUDE); }
    public double boundingRadius() { return 1 + Math.sqrt(2) / reference.radius + Math.sqrt(2) * WARP_AMPLITUDE; }

    public static double maximumReach(double diameter) {
        double ratio = 0;
        for (Reference ref : references) ratio = Math.max(ratio,
                (ref.radius + Math.sqrt(2) + Math.sqrt(2) * WARP_AMPLITUDE * ref.radius) / ref.diameter);
        return diameter * ratio;
    }

    public double inset(double x, double z) {
        Coordinates point = sampleCoordinates(x, z);
        double px = point.x * reference.radius + reference.width * 0.5;
        double pz = point.z * reference.radius + reference.depth * 0.5;
        return reference.inset(px, pz) / reference.radius;
    }

    public double rockDepth(double x, double z) {
        Coordinates point = sampleCoordinates(x, z);
        return ROCK_DEPTH * reference.rockDepth(point.x * reference.radius + reference.width * 0.5,
                point.z * reference.radius + reference.depth * 0.5);
    }

    /** The main peak spans region boundaries; side peaks remain shallower than its fixed anchor. */
    public double ridgeDepth(double x, double z) {
        Coordinates point = sampleCoordinates(x, z);
        double px = point.x * reference.radius + reference.width * .5;
        double pz = point.z * reference.radius + reference.depth * .5;
        double inset = reference.inset(px, pz);
        if (inset <= 0) return 0;
        double distortion = noise(point.x * 2.4, point.z * 2.4, seed + 181);
        double depth = reference.mainPeakDepth(px, pz, inset, distortion);
        for (Ridge ridge : ridges) depth = Math.max(depth, ridge.depth(px, pz, inset));
        double rockVariation = .75 * noise(point.x * 3.7, point.z * 3.7, seed + 211)
                + .25 * noise(point.x * 8.0, point.z * 8.0, seed + 223);
        return depth + .5 * depth * (1 - depth) * rockVariation;
    }

    public record Coordinates(double x, double z) { }

    public Coordinates localCoordinates(double x, double z) {
        Coordinates point = new Coordinates(x * cos + z * sin, z * cos - x * sin);
        return mirrored ? new Coordinates(-point.x, point.z) : point;
    }

    public Coordinates worldCoordinates(double x, double z) {
        double px = mirrored ? -x : x;
        return new Coordinates(px * cos - z * sin, px * sin + z * cos);
    }

    private Coordinates sampleCoordinates(double x, double z) {
        Coordinates point = localCoordinates(x, z);
        double dx = .035 * noise(point.x * 1.1, point.z * 1.1, seed)
                + .020 * noise(point.x * 2.7, point.z * 2.7, seed + 17);
        double dz = .035 * noise(point.x * 1.1, point.z * 1.1, seed + 37)
                + .020 * noise(point.x * 2.7, point.z * 2.7, seed + 53);
        return new Coordinates(point.x + dx, point.z + dz);
    }

    private static double noise(double x, double z, long seed) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double tx = x - ix, tz = z - iz;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        double near = value(ix, iz, seed) * (1 - tx) + value(ix + 1, iz, seed) * tx;
        double far = value(ix, iz + 1, seed) * (1 - tx) + value(ix + 1, iz + 1, seed) * tx;
        return near * (1 - tz) + far * tz;
    }

    private static double value(int x, int z, long seed) {
        return (mix(seed ^ x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL) >>> 11) * 0x1.0p-52 - 1;
    }

    private record Point(double x, double z) { }
    private record Segment(double x0, double z0, double x1, double z1) {
        double distanceSquared(double x, double z) {
            double dx = x1 - x0, dz = z1 - z0;
            double lengthSquared = dx * dx + dz * dz;
            double fraction = lengthSquared == 0 ? 0
                    : Math.clamp(((x - x0) * dx + (z - z0) * dz) / lengthSquared, 0, 1);
            double rx = x - x0 - dx * fraction, rz = z - z0 - dz * fraction;
            return rx * rx + rz * rz;
        }

        double rockDistanceSquared(double x, double z) {
            double dx = x1 - x0, dz = z1 - z0;
            double length = Math.hypot(dx, dz);
            if (length == 0) return distanceSquared(x, z);
            double px = x - (x0 + x1) * .5, pz = z - (z0 + z1) * .5;
            double across = Math.abs(px * dz - pz * dx) / length;
            double end = Math.max(0, Math.abs(px * dx + pz * dz) / length - length * .5);
            double bevel = Math.max(Math.max(across, end), (across + end) * Math.sqrt(.5));
            return bevel * bevel;
        }

        double ridgeDistanceSquared(double x, double z, double width) {
            double dx = x1 - x0, dz = z1 - z0;
            double length = Math.hypot(dx, dz);
            if (length == 0) return distanceSquared(x, z);
            double along = ((x - (x0 + x1) * .5) * dx + (z - (z0 + z1) * .5) * dz) / length;
            double taper = .35 * width / Math.max(width, length * .5);
            return rockDistanceSquared(x, z) + along * along * taper * taper;
        }
    }

    private record Ridge(Segment shoulder, double width, Segment toe, double toeWidth,
                         Segment connector, double amplitude, double shoulderFraction, double edgeWidth) {
        double depth(double x, double z, double inset) {
            double root = shoulder.ridgeDistanceSquared(x, z, width) / (width * width);
            double toeDistance = Math.sqrt(toe.ridgeDistanceSquared(x, z, toeWidth)) / toeWidth;
            double toe = SkyIslandRelief.crestDistance(toeDistance);
            double deep = .18 * (1 - toe) + .41 * (1 - toe * toe)
                    + .41 * (1 - SkyIslandRelief.roundedSlope(toe));
            double peak = root >= 1 ? 0 : SkyIslandRelief.ridgeProfile(
                    root, deep, amplitude, shoulderFraction, inset / edgeWidth);
            double bridgeWidth = width * .8;
            double bridge = Math.max(0, 1 - Math.sqrt(connector.ridgeDistanceSquared(x, z, bridgeWidth)) / bridgeWidth);
            return Math.max(peak, amplitude * .85 * bridge * Math.clamp(inset / edgeWidth, 0, 1));
        }
    }

    private record Region(Segment axis, double width) { }
    private record Step(int index, double distance) { }

    private static final class Reference {
        private static final int[] DEPTH_FILTER = {1, 4, 6, 4, 1};
        private final int width, height, depth;
        private final int[] bottoms;
        private final double[] rockDepths;
        private final double[] distances;
        private final List<Segment> boundary;
        private final double radius, diameter;
        private final double upperWallDepth;
        private final List<Region> regions;
        private final int mainAnchor;
        private final double[] mainDistances;
        private final double mainDistanceRange, mainInset;

        private Reference(int width, int height, int depth, int[] bottoms) {
            this.width = width;
            this.height = height;
            this.depth = depth;
            this.bottoms = bottoms;
            var edges = new ArrayList<Segment>();
            for (int x = 0; x <= width; x++) {
                int start = -1;
                for (int z = 0; z <= depth; z++) {
                    boolean exposed = z < depth && contains(x - 1, z) != contains(x, z);
                    if (exposed && start < 0) start = z;
                    else if (!exposed && start >= 0) {
                        edges.add(new Segment(x, start, x, z));
                        start = -1;
                    }
                }
            }
            for (int z = 0; z <= depth; z++) {
                int start = -1;
                for (int x = 0; x <= width; x++) {
                    boolean exposed = x < width && contains(x, z - 1) != contains(x, z);
                    if (exposed && start < 0) start = x;
                    else if (!exposed && start >= 0) {
                        edges.add(new Segment(start, z, x, z));
                        start = -1;
                    }
                }
            }
            boundary = List.copyOf(edges);
            var corners = new ArrayList<Point>();
            double bound = 0;
            for (Segment edge : boundary) {
                corners.add(new Point(edge.x0, edge.z0));
                corners.add(new Point(edge.x1, edge.z1));
            }
            double span = 0;
            for (Point first : corners) {
                bound = Math.max(bound, Math.hypot(first.x - width * 0.5, first.z - depth * 0.5));
                for (Point second : corners) span = Math.max(span,
                        Math.hypot(first.x - second.x, first.z - second.z));
            }
            radius = bound;
            diameter = span;
            int commonWallDepth = height;
            for (int z = 0; z < depth; z++) for (int x = 0; x < width; x++) {
                if (contains(x, z) && (!contains(x - 1, z) || !contains(x + 1, z)
                        || !contains(x, z - 1) || !contains(x, z + 1)))
                    commonWallDepth = Math.min(commonWallDepth, height - bottoms[z * width + x]);
            }
            // The structural diagram's common upper wall is replaced by the actual surface strata.
            upperWallDepth = commonWallDepth * 0.80;
            rockDepths = smoothRockDepths();
            distances = new double[(width + 2) * (depth + 2)];
            for (int z = -1; z <= depth; z++) for (int x = -1; x <= width; x++)
                distances[(z + 1) * (width + 2) + x + 1] = signedDistance(x + 0.5, z + 0.5);
            mainAnchor = mainAnchor();
            mainInset = inset(mainAnchor % width + .5, mainAnchor / width + .5);
            mainDistances = new double[bottoms.length];
            Arrays.fill(mainDistances, Double.POSITIVE_INFINITY);
            fillDistances(mainAnchor, mainDistances, null, 0);
            double longest = 0;
            for (int i = 0; i < bottoms.length; i++) if (bottoms[i] >= 0)
                longest = Math.max(longest, mainDistances[i]);
            mainDistanceRange = longest;
            regions = partitionRidges();
        }

        private int mainAnchor() {
            double cx = 0, cz = 0, maximumInset = 0;
            int occupied = 0;
            for (int i = 0; i < bottoms.length; i++) if (bottoms[i] >= 0) {
                cx += i % width + .5;
                cz += i / width + .5;
                occupied++;
                maximumInset = Math.max(maximumInset, inset(i % width + .5, i / width + .5));
            }
            cx /= occupied; cz /= occupied;
            int anchor = -1;
            double nearest = Double.POSITIVE_INFINITY;
            for (int i = 0; i < bottoms.length; i++) if (bottoms[i] >= 0) {
                double x = i % width + .5, z = i / width + .5;
                if (inset(x, z) < maximumInset * .6) continue;
                double distance = (x - cx) * (x - cx) + (z - cz) * (z - cz);
                if (distance < nearest) { nearest = distance; anchor = i; }
            }
            return anchor;
        }

        private double mainPeakDepth(double x, double z, double inset, double distortion) {
            int ix = (int) Math.floor(x - .5), iz = (int) Math.floor(z - .5);
            double tx = x - .5 - ix, tz = z - .5 - iz;
            double total = 0, weight = 0;
            for (int dz = 0; dz <= 1; dz++) for (int dx = 0; dx <= 1; dx++) {
                if (!contains(ix + dx, iz + dz)) continue;
                double part = (dx == 0 ? 1 - tx : tx) * (dz == 0 ? 1 - tz : tz);
                total += mainDistances[(iz + dz) * width + ix + dx] * part;
                weight += part;
            }
            double distance = weight == 0 ? 1 : total / weight / mainDistanceRange;
            double warpedDistance = distance + .5 * distortion * distance * (1 - distance);
            return SkyIslandRelief.mainPeakProfile(warpedDistance, inset / (mainInset * .35));
        }

        /** Optional region labels are needed only by the multi-source partition. */
        private void fillDistances(int source, double[] nearest, int[] owners, int group) {
            var queue = new PriorityQueue<Step>(Comparator.comparingDouble(Step::distance));
            nearest[source] = 0;
            if (owners != null) owners[source] = group;
            queue.add(new Step(source, 0));
            while (!queue.isEmpty()) {
                Step step = queue.remove();
                if (step.distance > nearest[step.index]) continue;
                int x = step.index % width, z = step.index / width;
                for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                    if ((dx == 0 && dz == 0) || !contains(x + dx, z + dz)) continue;
                    if (dx != 0 && dz != 0 && (!contains(x + dx, z) || !contains(x, z + dz))) continue;
                    int next = (z + dz) * width + x + dx;
                    double distance = step.distance + (dx == 0 || dz == 0 ? 1 : Math.sqrt(2));
                    if (distance < nearest[next]) {
                        nearest[next] = distance;
                        if (owners != null) owners[next] = group;
                        queue.add(new Step(next, distance));
                    }
                }
            }
        }

        /** Geodesic regions retain side arms instead of clustering all deep parts at the centre. */
        private List<Region> partitionRidges() {
            double[] nearest = new double[bottoms.length];
            Arrays.fill(nearest, Double.POSITIVE_INFINITY);
            int[] owners = new int[bottoms.length];
            Arrays.fill(owners, -1);
            double deepestInset = 0;
            for (int i = 0; i < bottoms.length; i++) if (bottoms[i] >= 0) {
                double inside = inset(i % width + .5, i / width + .5);
                deepestInset = Math.max(deepestInset, inside);
            }
            int count = 9;
            int centre = mainAnchor;
            for (int group = 0; group < count; group++) {
                fillDistances(centre, nearest, owners, group);
                double farthest = -1;
                for (int i = 0; i < bottoms.length; i++) if (bottoms[i] >= 0) {
                    double inside = inset(i % width + .5, i / width + .5);
                    double score = nearest[i] * (.45 + .55 * Math.sqrt(inside / deepestInset));
                    if (score > farthest) { farthest = score; centre = i; }
                }
            }
            var result = new ArrayList<Region>(count);
            for (int group = 0; group < count; group++) {
                double cx = 0, cz = 0;
                int cells = 0;
                for (int i = 0; i < owners.length; i++) if (owners[i] == group) {
                    cx += i % width + .5; cz += i / width + .5; cells++;
                }
                cx /= cells; cz /= cells;
                // A concave region's arithmetic centroid may lie outside its own rock.
                double closest = Double.POSITIVE_INFINITY;
                int anchor = -1;
                for (int i = 0; i < owners.length; i++) if (owners[i] == group) {
                    double distance = Math.pow(i % width + .5 - cx, 2) + Math.pow(i / width + .5 - cz, 2);
                    if (distance < closest) { closest = distance; anchor = i; }
                }
                cx = anchor % width + .5; cz = anchor / width + .5;
                double xx = 0, zz = 0, xz = 0;
                for (int i = 0; i < owners.length; i++) if (owners[i] == group) {
                    double dx = i % width + .5 - cx, dz = i / width + .5 - cz;
                    xx += dx * dx; zz += dz * dz; xz += dx * dz;
                }
                double angle = .5 * Math.atan2(2 * xz, xx - zz);
                double ux = Math.cos(angle), uz = Math.sin(angle);
                double low = 0, high = 0;
                for (int i = 0; i < owners.length; i++) if (owners[i] == group) {
                    double along = (i % width + .5 - cx) * ux + (i / width + .5 - cz) * uz;
                    low = Math.min(low, along); high = Math.max(high, along);
                }
                Point first = interiorEnd(cx, cz, ux * low * .55, uz * low * .55);
                Point last = interiorEnd(cx, cz, ux * high * .55, uz * high * .55);
                Segment axis = new Segment(first.x, first.z, last.x, last.z);
                double breadth = 0;
                for (int i = 0; i < owners.length; i++) if (owners[i] == group) {
                    int x = i % width, z = i / width;
                    for (int dz = 0; dz <= 1; dz++) for (int dx = 0; dx <= 1; dx++)
                        breadth = Math.max(breadth, axis.distanceSquared(x + dx, z + dz));
                }
                result.add(new Region(axis, Math.sqrt(breadth) / .82));
            }
            return List.copyOf(result);
        }

        private Point interiorEnd(double x, double z, double dx, double dz) {
            int steps = Math.max(1, (int) Math.ceil(Math.hypot(dx, dz) * 2));
            double fraction = 0;
            for (int step = 1; step <= steps; step++) {
                double next = step / (double) steps;
                if (inset(x + dx * next, z + dz * next) <= 0) break;
                fraction = next;
            }
            return new Point(x + dx * fraction, z + dz * fraction);
        }

        private List<Ridge> ridges(long seed) {
            var result = new ArrayList<Ridge>(regions.size());
            double mainX = mainAnchor % width + .5, mainZ = mainAnchor / width + .5;
            for (int i = 1; i < regions.size(); i++) {
                Region region = regions.get(i);
                Segment axis = region.axis;
                long part = mix(seed + 173L * i + 197);
                double cx = (axis.x0 + axis.x1) * .5, cz = (axis.z0 + axis.z1) * .5;
                double angle = Math.atan2(axis.z1 - axis.z0, axis.x1 - axis.x0)
                        + value(i, 0, part) * .45;
                double length = Math.hypot(axis.x1 - axis.x0, axis.z1 - axis.z0)
                        * (.18 + .13 * SkyIslandRelief.unit(mix(part + 1)));
                Point shifted = interiorEnd(cx, cz, value(i, 1, part) * region.width * .28,
                        value(i, 2, part) * region.width * .28);
                Point first = interiorEnd(shifted.x, shifted.z, -Math.cos(angle) * length, -Math.sin(angle) * length);
                Point last = interiorEnd(shifted.x, shifted.z, Math.cos(angle) * length, Math.sin(angle) * length);
                result.add(new Ridge(axis, region.width, new Segment(first.x, first.z, last.x, last.z),
                        region.width * (.70 + .20 * SkyIslandRelief.unit(mix(part + 2))),
                        new Segment(mainX, mainZ, shifted.x, shifted.z),
                        .48 + .24 * SkyIslandRelief.unit(mix(part + 3)),
                        .18 + .16 * SkyIslandRelief.unit(mix(part + 4)),
                        region.width * (.09 + .12 * SkyIslandRelief.unit(mix(part + 5)))));
            }
            return List.copyOf(result);
        }

        private boolean contains(int x, int z) {
            return x >= 0 && z >= 0 && x < width && z < depth && bottoms[z * width + x] >= 0;
        }

        private double signedDistance(double x, double z) {
            double distance = Double.POSITIVE_INFINITY;
            for (Segment edge : boundary) distance = Math.min(distance, edge.distanceSquared(x, z));
            return (contains((int) Math.floor(x), (int) Math.floor(z)) ? 1 : -1) * Math.sqrt(distance);
        }

        private double inset(double x, double z) {
            int ix = (int) Math.floor(x - 0.5), iz = (int) Math.floor(z - 0.5);
            if (ix < -1 || iz < -1 || ix >= width || iz >= depth) return signedDistance(x, z);
            double tx = x - 0.5 - ix, tz = z - 0.5 - iz;
            int index = (iz + 1) * (width + 2) + ix + 1;
            double near = distances[index] * (1 - tx) + distances[index + 1] * tx;
            double far = distances[index + width + 2] * (1 - tx) + distances[index + width + 3] * tx;
            return near * (1 - tz) + far * tz;
        }

        private double rockDepth(double x, double z) {
            int ix = (int) Math.floor(x - 0.5), iz = (int) Math.floor(z - 0.5);
            double tx = x - 0.5 - ix, tz = z - 0.5 - iz;
            double total = 0, weight = 0;
            for (int dz = -1; dz <= 2; dz++) {
                double zWeight = cubicWeight(dz - tz);
                for (int dx = -1; dx <= 2; dx++) {
                    if (!contains(ix + dx, iz + dz)) continue;
                    double part = cubicWeight(dx - tx) * zWeight;
                    total += rockDepths[(iz + dz) * width + ix + dx] * part;
                    weight += part;
                }
            }
            return weight == 0 ? 0 : total / weight;
        }

        private double[] smoothRockDepths() {
            double[] result = new double[bottoms.length];
            for (int z = 0; z < depth; z++) for (int x = 0; x < width; x++) {
                if (!contains(x, z)) continue;
                double total = 0, weight = 0;
                for (int dz = -2; dz <= 2; dz++) for (int dx = -2; dx <= 2; dx++) {
                    if (!contains(x + dx, z + dz)) continue;
                    int part = DEPTH_FILTER[dx + 2] * DEPTH_FILTER[dz + 2];
                    total += (height - bottoms[(z + dz) * width + x + dx]) * part;
                    weight += part;
                }
                result[z * width + x] = Math.max(0,
                        (total / weight - upperWallDepth) / (height - upperWallDepth));
            }
            return result;
        }

        // Positive cubic B-spline weights smooth voxel boundaries without overshooting the reference depths.
        private static double cubicWeight(double distance) {
            double t = Math.abs(distance);
            if (t < 1) return 2.0 / 3 - t * t + t * t * t * .5;
            double edge = Math.max(0, 2 - t);
            return edge * edge * edge / 6;
        }
    }

    private static Reference read(String name) throws IOException {
        String path = "/data/eden_realm/terrain/shape/" + name;
        InputStream resource = SkyIslandShape.class.getResourceAsStream(path);
        if (resource == null) throw new IOException("Missing island structure resource " + path);
        try (resource; var input = new DataInputStream(new GZIPInputStream(resource))) {
            if (input.readInt() != 0x45525348) throw new IOException("Invalid island structure header " + path);
            int width = input.readUnsignedShort(), height = input.readUnsignedShort(), depth = input.readUnsignedShort();
            if (width == 0 || depth == 0 || height == 0 || height > 255)
                throw new IOException("Invalid island structure dimensions " + path);
            int[] bottoms = new int[Math.multiplyExact(width, depth)];
            int occupied = 0;
            for (int index = 0; index < bottoms.length; index++) {
                int count = input.readUnsignedByte();
                if (count > 1) throw new IOException("Island structure contains a split solid column " + path);
                bottoms[index] = -1;
                if (count == 1) {
                    int from = input.readUnsignedByte(), to = input.readUnsignedByte();
                    if (from >= to || to > height) throw new IOException("Invalid island structure column " + path);
                    bottoms[index] = from;
                    occupied++;
                }
            }
            if (occupied == 0 || input.read() != -1) throw new IOException("Invalid island structure payload " + path);
            return new Reference(width, height, depth, bottoms);
        }
    }

    private static long mix(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }

}
