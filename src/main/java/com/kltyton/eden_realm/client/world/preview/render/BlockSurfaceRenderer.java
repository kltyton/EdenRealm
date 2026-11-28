package com.kltyton.eden_realm.client.world.preview.render;

import io.github.kltyton.kltytonui.chunkmap.ChunkMapSnapshot;
import io.github.kltyton.kltytonui.chunkmap.KuiChunkMeshBaker;
import io.github.kltyton.kltytonui.chunkmap.KuiNativeMesh;
import io.github.kltyton.kltytonui.chunkmap.KuiNativeTerrainRenderer;
import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.DynamicUniformStorage;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.FluidStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

/** Block-resolved surface columns rendered from bounded native snapshots and the current block atlas. */
public final class BlockSurfaceRenderer implements AutoCloseable {
    public record ModelTile(int x, int z, byte[] mesh) { }
    public record Tile(int x, int z, int width, int depth, float[] heights, int[] ranges, int[] runs, int[] owners,
                       float minY, float maxY, List<ModelTile> modelTiles) { }
    public record Surface(long revision, int x, int z, int width, int depth, List<Tile> tiles, float[] palette) { }
    public record Statistics(long revision, int uploaded, int total, long columns, int drawn, int geometryStep) { }
    private static final Direction[] FACES = {Direction.UP, Direction.EAST, Direction.WEST, Direction.SOUTH, Direction.NORTH};
    private static final int PALETTE_WIDTH = 30, RUN_WIDTH = 1024;
    public static final int HALO = 4;
    private static final BindGroupLayout PARAMETERS = BindGroupLayout.builder()
            .withUniform("BlockSurfaceParams", UniformType.UNIFORM_BUFFER).withSampler("ColumnHeight")
            .withSampler("ColumnRanges").withSampler("ColumnRuns").withSampler("ColumnOwners").withSampler("Materials").withSampler("Sampler0").build();
    private static final RenderPipeline OPAQUE = pipeline(false), TRANSPARENT = pipeline(true);
    private final ProjectionMatrixBuffer projection = new ProjectionMatrixBuffer("Eden block surface projection");
    private final DynamicUniformStorage<Parameters> parameters = new DynamicUniformStorage<>("Eden block surface parameters", 64, 512);
    private final List<GpuTile> uploaded = new ArrayList<>();
    private final KuiNativeTerrainRenderer modelRenderer = new KuiNativeTerrainRenderer();
    private final List<ModelTile> modelTiles = new ArrayList<>();
    private final List<GpuModelTile> uploadedModels = new ArrayList<>();
    private Surface surface;
    private GpuTexture palette;
    private GpuTextureView paletteView;
    private ByteBuffer transfer;
    private GpuBuffer transferBuffer;
    private long columns;
    private Statistics statistics = new Statistics(-1, 0, 0, 0, 0, 1);

    private static RenderPipeline pipeline(boolean transparent) {
        return RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION).withBindGroupLayout(PARAMETERS)
                .withLocation(Identifier.fromNamespaceAndPath("eden_realm", transparent ? "native_block_surface_transparent" : "native_block_surface"))
                .withVertexShader(Identifier.fromNamespaceAndPath("eden_realm", "core/native_block_surface"))
                .withFragmentShader(Identifier.fromNamespaceAndPath("eden_realm", "core/native_block_surface"))
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES).withCull(false)
                .withDepthStencilState(DepthStencilState.DEFAULT)
                .withColorTargetState(new ColorTargetState(transparent ? Optional.of(com.mojang.blaze3d.pipeline.BlendFunction.TRANSLUCENT)
                        : Optional.empty(), GpuFormat.RGBA8_UNORM, 15)).build();
    }

    public Statistics statistics() { return statistics; }

    /** The immutable surface may be reused across camera changes; uploads are limited to one region per frame. */
    public void update(Surface next) {
        requireRenderThread();
        if (next != surface) {
            reset();
            surface = next;
            if (next != null) {
                for (Tile tile : next.tiles()) modelTiles.addAll(tile.modelTiles());
                int rows = next.palette().length / (PALETTE_WIDTH * 4);
                palette = texture("Eden block surface materials", GpuFormat.RGBA32_FLOAT, PALETTE_WIDTH, rows);
                paletteView = RenderSystem.getDevice().createTextureView(palette);
                floats(palette, next.palette());
            }
        }
        if (next == null) return;
        if (uploaded.size() == next.tiles().size()) {
            if (uploadedModels.size() < modelTiles.size()) {
                ModelTile model = modelTiles.get(uploadedModels.size());
                try (var mesh = KuiNativeMesh.decode(model.mesh())) {
                    uploadedModels.add(new GpuModelTile(model, modelRenderer.upload(mesh)));
                } catch (java.io.IOException failure) {
                    throw new java.io.UncheckedIOException("Cannot decode terrain model tile", failure);
                }
            }
            statistics = new Statistics(next.revision(), uploaded.size() + uploadedModels.size(),
                    next.tiles().size() + modelTiles.size(), columns, 0, 1);
            return;
        }
        Tile tile = next.tiles().get(uploaded.size());
        int width = tile.width() + HALO * 2, depth = tile.depth() + HALO * 2;
        GpuTexture heights = texture("Eden block column heights", GpuFormat.RGBA32_FLOAT, width, depth);
        GpuTexture ranges = texture("Eden block column ranges", GpuFormat.RG32_UINT, width, depth);
        GpuTexture owners = texture("Eden block column owners", GpuFormat.RG32_UINT,
                tile.owners().length == 2 ? 1 : width, tile.owners().length == 2 ? 1 : depth);
        int rows = Math.max(1, Math.ceilDiv(tile.runs().length / 4, RUN_WIDTH));
        GpuTexture runs = texture("Eden block column runs", GpuFormat.RGBA32_UINT, RUN_WIDTH, rows);
        floats(heights, tile.heights());
        integers(ranges, tile.ranges(), tile.ranges().length);
        integers(owners, tile.owners(), tile.owners().length);
        integers(runs, tile.runs(), RUN_WIDTH * rows * 4);
        uploaded.add(new GpuTile(tile, heights, ranges, runs, owners));
        columns += (long) tile.width() * tile.depth();
        statistics = new Statistics(next.revision(), uploaded.size() + uploadedModels.size(),
                next.tiles().size() + modelTiles.size(), columns, 0, 1);
    }

    public boolean draw(MapCamera camera, RenderTarget target, float brightness) {
        requireRenderThread();
        if (surface == null || uploaded.size() != surface.tiles().size() || uploadedModels.size() != modelTiles.size()) return false;
        double pixelsPerBlock = camera.pixelsPerBlock() * target.width / camera.width();
        int step = Math.clamp(Integer.highestOneBit(Math.max(1, (int) (1.0 / pixelsPerBlock))), 1, 4);
        var frustum = new FrustumIntersection(new Matrix4f(camera.projectionMatrix()).mul(camera.viewMatrix()));
        List<GpuTile> visible = uploaded.stream().filter(tile -> frustum.testAab(
                (float) (tile.data.x() - camera.x()), tile.data.minY() - (float) camera.y(), (float) (tile.data.z() - camera.z()),
                (float) (tile.data.x() + tile.data.width() - camera.x()), tile.data.maxY() - (float) camera.y(),
                (float) (tile.data.z() + tile.data.depth() - camera.z()))).toList();
        if (visible.isEmpty()) return false;
        var modelDraws = new ArrayList<KuiNativeTerrainRenderer.Draw>();
        for (GpuModelTile model : uploadedModels) {
            float x = (float) (model.data.x() - camera.x()), z = (float) (model.data.z() - camera.z());
            if (frustum.testAab(x, model.mesh.minY() - (float) camera.y(), z,
                    x + 32, model.mesh.maxY() - (float) camera.y(), z + 32)) {
                var modelView = new Matrix4f(camera.viewMatrix()).translate(x, (float) -camera.y(), z);
                modelDraws.add(new KuiNativeTerrainRenderer.Draw(model.mesh, modelView, 15, brightness));
            }
        }
        parameters.endFrame();
        var transform = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(camera.viewMatrix()),
                new Vector4f(1, 1, 1, 1), new Vector3f(), new Matrix4f());
        var oldProjection = RenderSystem.getProjectionMatrixBuffer();
        var oldType = RenderSystem.getProjectionType();
        RenderSystem.setProjectionMatrix(projection.getBuffer(camera.nativeProjectionMatrix(RenderSystem.getDevice().getDeviceInfo().isZZeroToOne())),
                camera.mode().equals("street") ? ProjectionType.PERSPECTIVE : ProjectionType.ORTHOGRAPHIC);
        var atlas = Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS);
        try {
            for (int layer : new int[]{0, 2, 1}) {
                try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Eden block resolved surface",
                        target.getColorTextureView(), layer == 0 ? Optional.of(new Vector4f(0.46f, 0.67f, 0.82f, 1)) : Optional.empty(),
                        target.getDepthTextureView(), layer == 0 ? OptionalDouble.of(0) : OptionalDouble.empty())) {
                    pass.setPipeline(layer == 0 ? OPAQUE : TRANSPARENT);
                    RenderSystem.bindDefaultUniforms(pass);
                    pass.setUniform("DynamicTransforms", transform);
                    pass.bindTexture("Sampler0", atlas.getTextureView(), atlas.getSampler());
                    var nearest = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
                    pass.bindTexture("Materials", paletteView, nearest);
                    for (GpuTile tile : visible) {
                        var values = parameters.writeUniform(new Parameters(tile.data.width(), tile.data.depth(), step, layer,
                                (float) (tile.data.x() - camera.x()), (float) -camera.y(), (float) (tile.data.z() - camera.z()), brightness,
                                Math.sin(camera.yaw()) > 0 ? -1 : 1, Math.cos(camera.yaw()) > 0 ? 1 : -1));
                        pass.setUniform("BlockSurfaceParams", values);
                        pass.bindTexture("ColumnHeight", tile.heightView, nearest);
                        pass.bindTexture("ColumnRanges", tile.rangeView, nearest);
                        pass.bindTexture("ColumnRuns", tile.runView, nearest);
                        pass.bindTexture("ColumnOwners", tile.ownerView, nearest);
                        int vertices = layer == 0 ? 24 : layer == 2 ? 6 : 18;
                        pass.draw(Math.multiplyExact(Math.ceilDiv(tile.data.width(), step) * Math.ceilDiv(tile.data.depth(), step), vertices), 1, 0, 0);
                    }
                }
                if (layer == 0 && !modelDraws.isEmpty()) modelRenderer.drawOpaque(target,
                        camera.nativeProjectionMatrix(RenderSystem.getDevice().getDeviceInfo().isZZeroToOne()),
                        camera.mode().equals("street"), modelDraws);
            }
            if (!modelDraws.isEmpty()) modelRenderer.drawTransparent(target,
                    camera.nativeProjectionMatrix(RenderSystem.getDevice().getDeviceInfo().isZZeroToOne()),
                    camera.mode().equals("street"), modelDraws);
        } finally { RenderSystem.setProjectionMatrix(oldProjection, oldType); }
        statistics = new Statistics(surface.revision(), uploaded.size() + uploadedModels.size(),
                surface.tiles().size() + modelTiles.size(), columns, visible.size(), step);
        return true;
    }

    private GpuTexture texture(String name, GpuFormat format, int width, int height) {
        return RenderSystem.getDevice().createTexture(() -> name, GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST,
                format, width, height, 1, 1);
    }
    private void floats(GpuTexture texture, float[] values) {
        prepare(values.length * 4);
        for (float value : values) transfer.putFloat(value);
        upload(texture);
    }
    private void integers(GpuTexture texture, int[] values, int length) {
        prepare(length * 4);
        for (int value : values) transfer.putInt(value);
        while (transfer.position() < length * 4) transfer.putInt(0);
        upload(texture);
    }
    private void prepare(int bytes) {
        if (transfer == null || transfer.capacity() < bytes) {
            if (transfer != null) MemoryUtil.memFree(transfer);
            transfer = MemoryUtil.memAlloc(bytes).order(ByteOrder.nativeOrder());
        }
        if (transferBuffer == null || transferBuffer.size() < bytes) {
            if (transferBuffer != null) transferBuffer.close();
            transferBuffer = RenderSystem.getDevice().createBuffer(() -> "Eden block surface transfer", GpuBuffer.USAGE_COPY_SRC | GpuBuffer.USAGE_COPY_DST, bytes);
        }
        transfer.clear().limit(bytes);
    }
    private void upload(GpuTexture texture) {
        transfer.flip();
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        var slice = transferBuffer.slice(0, transfer.remaining());
        encoder.writeToBuffer(slice, transfer);
        encoder.copyBufferToTexture(slice, 0, 0, texture.getWidth(0), texture.getHeight(0), texture,
                0, 0, texture.getWidth(0), texture.getHeight(0), 0, 0);
    }
    public void reset() {
        requireRenderThread();
        uploaded.forEach(GpuTile::close); uploaded.clear(); columns = 0; surface = null;
        uploadedModels.forEach(model -> model.mesh.close()); uploadedModels.clear(); modelTiles.clear();
        if (paletteView != null) { paletteView.close(); paletteView = null; }
        if (palette != null) { palette.close(); palette = null; }
        statistics = new Statistics(-1, 0, 0, 0, 0, 1);
    }
    @Override public void close() {
        reset(); projection.close(); parameters.close(); modelRenderer.close();
        if (transfer != null) { MemoryUtil.memFree(transfer); transfer = null; }
        if (transferBuffer != null) { transferBuffer.close(); transferBuffer = null; }
    }
    private static void requireRenderThread() {
        if (!Minecraft.getInstance().isSameThread()) throw new IllegalStateException("Block surface GPU work requires the client thread");
    }
    private static final class GpuTile implements AutoCloseable {
        final Tile data; final GpuTexture height, range, run, owner; final GpuTextureView heightView, rangeView, runView, ownerView;
        GpuTile(Tile data, GpuTexture height, GpuTexture range, GpuTexture run, GpuTexture owner) {
            this.data = data; this.height = height; this.range = range; this.run = run; this.owner = owner;
            var device = RenderSystem.getDevice(); heightView = device.createTextureView(height);
            rangeView = device.createTextureView(range); runView = device.createTextureView(run); ownerView = device.createTextureView(owner);
        }
        @Override public void close() { heightView.close(); rangeView.close(); runView.close(); ownerView.close(); height.close(); range.close(); run.close(); owner.close(); }
    }
    private record GpuModelTile(ModelTile data, KuiNativeTerrainRenderer.GpuMesh mesh) { }
    private record Parameters(float width, float depth, float step, float layer, float x, float y, float z, float brightness,
                              float directionX, float directionZ) implements DynamicUniformStorage.DynamicUniform {
        @Override public void write(ByteBuffer buffer) {
            buffer.putFloat(width).putFloat(depth).putFloat(step).putFloat(layer);
            buffer.putFloat(x).putFloat(y).putFloat(z).putFloat(brightness);
            buffer.putFloat(directionX).putFloat(directionZ).putFloat(0).putFloat(0);
            buffer.putFloat(RUN_WIDTH).putFloat(0).putFloat(0).putFloat(0);
        }
    }

    /** Captures immutable model resources on the client thread; encoding then uses detached snapshots only. */
    public static final class Capture {
        private final BlockStateModelSet blocks;
        private final FluidStateModelSet fluids;
        private final KuiChunkMeshBaker modelBaker;
        private final Map<MaterialKey, Integer> materialIds = new HashMap<>();
        private final List<Material> materials = new ArrayList<>();
        private final ThreadLocal<Encoding> encoding = ThreadLocal.withInitial(Encoding::new);
        public Capture() {
            requireRenderThread();
            var models = Minecraft.getInstance().getModelManager(); blocks = models.getBlockStateModelSet(); fluids = models.getFluidStateModelSet();
            modelBaker = new KuiChunkMeshBaker();
            materials.add(new Material(new float[PALETTE_WIDTH * 4], 1, false));
        }
        public boolean resourcesCurrent() { return blocks == Minecraft.getInstance().getModelManager().getBlockStateModelSet(); }
        public synchronized float[] palette() {
            float[] result = new float[materials.size() * PALETTE_WIDTH * 4];
            for (int i = 0; i < materials.size(); i++) System.arraycopy(materials.get(i).data, 0, result, i * PALETTE_WIDTH * 4, PALETTE_WIDTH * 4);
            return result;
        }
        public Tile encode(ChunkMapSnapshot snapshot, int x, int z, int width, int depth, BooleanSupplier cancelled) {
            if (snapshot.step() != 1 || snapshot.verticalStep() != 1) throw new IllegalArgumentException("Block surface input must resolve individual blocks");
            int cells = (width + HALO * 2) * (depth + HALO * 2);
            float[] heights = new float[cells * 4]; int[] ranges = new int[cells * 2];
            var runs = new Ints(); float minY = Float.POSITIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
            int modelColumns = Math.ceilDiv(width, 32), modelRows = Math.ceilDiv(depth, 32);
            boolean[] needsModels = new boolean[modelColumns * modelRows];
            Encoding local = encoding.get();
            for (int dz = -HALO; dz < depth + HALO; dz++) {
                if (cancelled.getAsBoolean()) throw new CancellationException();
                for (int dx = -HALO; dx < width + HALO; dx++) {
                    int sx = x + dx - snapshot.originX(), sz = z + dz - snapshot.originZ();
                    if (sx < 0 || sz < 0 || sx >= snapshot.width() || sz >= snapshot.depth()) throw new IllegalArgumentException("Missing native column halo");
                    int index = (dz + HALO) * (width + HALO * 2) + dx + HALO;
                    var column = snapshot.column(sx, sz); var tint = snapshot.biome(sx, sz);
                    int visibleBottom = snapshot.minY();
                    if (sx > 0 && sz > 0 && sx + 1 < snapshot.width() && sz + 1 < snapshot.depth()) {
                        visibleBottom = Math.min(solidTop(snapshot, sx, sz), Math.min(Math.min(solidTop(snapshot, sx - 1, sz), solidTop(snapshot, sx + 1, sz)),
                                Math.min(solidTop(snapshot, sx, sz - 1), solidTop(snapshot, sx, sz + 1)))) - 1;
                    }
                    heights[index * 4] = snapshot.minY();
                    heights[index * 4 + 1] = heights[index * 4 + 2] = heights[index * 4 + 3] = -8192;
                    ranges[index * 2] = runs.size / 4;
                    for (var run : column) {
                        boolean hiddenModel = !run.state().canOcclude()
                                && (run.state().getFluidState().isEmpty()
                                || run.state().getRenderShape() == net.minecraft.world.level.block.RenderShape.MODEL);
                        if (run.toY() <= visibleBottom && !hiddenModel) continue;
                        for (int y = hiddenModel ? run.fromY() : Math.max(run.fromY(), visibleBottom); y < run.toY(); y++) {
                        local.random.setSeed(run.state().getSeed(local.pos.set(x + dx, y, z + dz)));
                        local.parts.clear();
                        boolean fluid = !run.state().getFluidState().isEmpty();
                        if (fluid && run.state().getRenderShape() == net.minecraft.world.level.block.RenderShape.MODEL)
                            markModelTiles(needsModels, modelColumns, modelRows, dx, dz);
                        if (!fluid) blocks.get(run.state()).collectParts(local.random, local.parts);
                        int color = tint == null ? 0xffffff : fluid ? tint.water() : tint.grass();
                        MaterialKey key = new MaterialKey(run.state(), List.copyOf(local.parts), color);
                        int id; Material material;
                        synchronized (this) {
                            Integer known = materialIds.get(key);
                            if (known == null) {
                                material = material(key);
                                id = material == null ? -1 : materials.size();
                                if (material != null) materials.add(material);
                                materialIds.put(key, id);
                            } else { id = known; material = id < 0 ? null : materials.get(id); }
                        }
                        if (material == null) {
                            markModelTiles(needsModels, modelColumns, modelRows, dx, dz);
                            continue;
                        }
                        if (y < visibleBottom) continue;
                        int flags = material.transparent ? 1 : 0;
                        boolean merged = ranges[index * 2 + 1] > 0 && runs.data[runs.size - 3] == y + 32768
                                && runs.data[runs.size - 2] == id && runs.data[runs.size - 1] == flags;
                        if (merged) runs.data[runs.size - 3] = y + 1 + 32768;
                        else { runs.add(y + 32768, y + 1 + 32768, id, flags); ranges[index * 2 + 1]++; }
                        minY = Math.min(minY, y);
                        }
                    }
                    int first = ranges[index * 2], count = ranges[index * 2 + 1];
                    for (int r = 0; r < count; r++) {
                        int at = (first + r) * 4; Material material;
                        synchronized (this) { material = materials.get(runs.data[at + 2]); }
                        float top = runs.data[at + 1] - 32769 + material.height;
                        boolean exposed = r + 1 == count || runs.data[at + 1] != runs.data[at + 4]
                                || runs.data[at + 3] != runs.data[at + 7]
                                || runs.data[at + 3] == 1 && runs.data[at + 2] != runs.data[at + 6];
                        if (runs.data[at + 3] == 0) {
                            if (exposed) { heights[index * 4 + 3] = heights[index * 4]; heights[index * 4] = top; }
                        } else if (exposed) { heights[index * 4 + 2] = heights[index * 4 + 1]; heights[index * 4 + 1] = top; }
                        maxY = Math.max(maxY, top);
                    }
                }
            }
            var modelTiles = new ArrayList<ModelTile>();
            var bakedModels = new ArrayList<ModelBake>();
            var modelBatch = new ArrayList<java.util.concurrent.CompletableFuture<ModelBake>>();
            int[] owners = null;
            boolean[] knownColumns = null;
            for (int mz = 0; mz < modelRows; mz++) for (int mx = 0; mx < modelColumns; mx++) {
                if (!needsModels[mz * modelColumns + mx]) continue;
                if (owners == null) owners = new int[cells * 2];
                if (knownColumns == null) {
                    knownColumns = new boolean[snapshot.width() * snapshot.depth()];
                    java.util.Arrays.fill(knownColumns, true);
                }
                for (int dz = mz * 32; dz < Math.min(depth, (mz + 1) * 32); dz++)
                    for (int dx = mx * 32; dx < Math.min(width, (mx + 1) * 32); dx++)
                        owners[((dz + HALO) * (width + HALO * 2) + dx + HALO) * 2] = 1;
                int modelX = x + mx * 32, modelZ = z + mz * 32;
                boolean[] known = knownColumns;
                modelBatch.add(java.util.concurrent.CompletableFuture.supplyAsync(() -> {
                    try (var mesh = modelBaker.bake(snapshot, known, modelX, modelZ, cancelled)) {
                        return new ModelBake(new ModelTile(modelX, modelZ, KuiNativeMesh.encode(mesh)), mesh.minY(), mesh.maxY());
                    }
                }, net.minecraft.util.Util.backgroundExecutor().forName("eden_block_surface_models")));
                if (modelBatch.size() == 8) drainModelBatch(modelBatch, bakedModels);
            }
            drainModelBatch(modelBatch, bakedModels);
            for (ModelBake model : bakedModels) {
                minY = Math.min(minY, model.minY()); maxY = Math.max(maxY, model.maxY());
                modelTiles.add(model.tile());
            }
            return new Tile(x, z, width, depth, heights, ranges, runs.array(),
                    owners == null ? new int[2] : owners, minY, maxY, List.copyOf(modelTiles));
        }
        private record ModelBake(ModelTile tile, float minY, float maxY) { }
        private static void drainModelBatch(List<java.util.concurrent.CompletableFuture<ModelBake>> batch,
                                            List<ModelBake> result) {
            if (batch.isEmpty()) return;
            java.util.concurrent.CompletableFuture.allOf(batch.toArray(java.util.concurrent.CompletableFuture[]::new)).join();
            for (var task : batch) result.add(task.join());
            batch.clear();
        }
        private static void markModelTiles(boolean[] tiles, int columns, int rows, int x, int z) {
            int firstX = Math.max(0, Math.floorDiv(x - HALO, 32));
            int lastX = Math.min(columns - 1, Math.floorDiv(x + HALO, 32));
            int firstZ = Math.max(0, Math.floorDiv(z - HALO, 32));
            int lastZ = Math.min(rows - 1, Math.floorDiv(z + HALO, 32));
            for (int tz = firstZ; tz <= lastZ; tz++) for (int tx = firstX; tx <= lastX; tx++)
                tiles[tz * columns + tx] = true;
        }
        private int solidTop(ChunkMapSnapshot snapshot, int x, int z) {
            var column = snapshot.column(x, z);
            for (int i = column.size() - 1; i >= 0; i--) {
                var run = column.get(i);
                if (run.state().getFluidState().isEmpty() && !blocks.get(run.state()).hasMaterialFlag(BakedQuad.FLAG_TRANSLUCENT)) return run.toY();
            }
            return snapshot.minY();
        }
        private Material material(MaterialKey key) {
            float[] data = new float[PALETTE_WIDTH * 4]; float height = 1; boolean transparent = false;
            if (!key.state.getFluidState().isEmpty()) {
                var model = fluids.get(key.state.getFluidState());
                for (int face = 0; face < FACES.length; face++) {
                    sprite(data, face * 24, face == 0 ? model.stillMaterial().sprite() : model.flowingMaterial().sprite(), key.color, 0.75f);
                    if (face != 0) { data[face * 24 + 2] *= 0.5f; data[face * 24 + 1] += data[face * 24 + 5] * 0.5f; data[face * 24 + 5] *= -0.5f; }
                }
                data[10] = 8f / 9f;
                return new Material(data, 8f / 9f, true);
            }
            for (int face = 0; face < FACES.length; face++) {
                List<BakedQuad> quads = new ArrayList<>();
                for (var part : key.parts) { quads.addAll(part.getQuads(FACES[face])); for (var quad : part.getQuads(null)) if (quad.direction() == FACES[face]) quads.add(quad); }
                if (quads.isEmpty() || quads.size() > 2) return null;
                for (int q = 0; q < quads.size(); q++) {
                    var quad = quads.get(q); if (!face(data, face * 24 + q * 12, quad, key.color)) return null;
                    transparent |= quad.materialInfo().layer().translucent();
                    if (face == 0) for (int v = 0; v < 4; v++) height = q == 0 && v == 0 ? quad.position(v).y() : Math.max(height, quad.position(v).y());
                }
            }
            data[10] = height;
            return new Material(data, height, transparent);
        }
        private static boolean face(float[] output, int at, BakedQuad quad, int tint) {
            int[] corners = new int[3]; float[] best = {Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY};
            for (int i = 0; i < 4; i++) {
                var p = quad.position(i); boolean top = quad.direction() == Direction.UP;
                float a = top || quad.direction().getAxis() == Direction.Axis.Z ? p.x() : p.z(); float b = top ? p.z() : p.y();
                for (int c = 0; c < 3; c++) { float d = Math.abs(a - (c == 1 ? 1 : 0)) + Math.abs(b - (c == 2 ? 1 : 0)); if (d < best[c]) { best[c] = d; corners[c] = i; } }
            }
            float u = UVPair.unpackU(quad.packedUV(corners[0])), v = UVPair.unpackV(quad.packedUV(corners[0]));
            output[at] = u; output[at + 1] = v;
            output[at + 2] = UVPair.unpackU(quad.packedUV(corners[1])) - u; output[at + 3] = UVPair.unpackV(quad.packedUV(corners[1])) - v;
            output[at + 4] = UVPair.unpackU(quad.packedUV(corners[2])) - u; output[at + 5] = UVPair.unpackV(quad.packedUV(corners[2])) - v;
            boolean top = quad.direction() == Direction.UP;
            var a = quad.position(corners[0]); var b = quad.position(corners[1]); var c = quad.position(corners[2]);
            float width = top || quad.direction().getAxis() == Direction.Axis.Z ? b.x() - a.x() : b.z() - a.z();
            float height = top ? c.z() - a.z() : c.y() - a.y();
            if (Math.abs(width) < 0.000001f || Math.abs(height) < 0.000001f) return false;
            output[at + 2] /= width; output[at + 3] /= width; output[at + 4] /= height; output[at + 5] /= height;
            color(output, at + 6, quad.materialInfo().isTinted() ? tint : 0xffffff, 1);
            return true;
        }
        private static void sprite(float[] output, int at, TextureAtlasSprite sprite, int tint, float alpha) {
            output[at] = sprite.getU0(); output[at + 1] = sprite.getV0(); output[at + 2] = sprite.getU1() - sprite.getU0();
            output[at + 5] = sprite.getV1() - sprite.getV0(); color(output, at + 6, tint, alpha);
        }
        private static void color(float[] output, int at, int color, float alpha) {
            output[at] = (color >> 16 & 255) / 255f; output[at + 1] = (color >> 8 & 255) / 255f; output[at + 2] = (color & 255) / 255f; output[at + 3] = alpha;
        }
        private record MaterialKey(BlockState state, List<BlockStateModelPart> parts, int color) { }
        private record Material(float[] data, float height, boolean transparent) { }
        private static final class Encoding { final RandomSource random = RandomSource.create(0); final List<BlockStateModelPart> parts = new ArrayList<>(); final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(); }
        private static final class Ints {
            int[] data = new int[16384]; int size;
            void add(int a, int b, int c, int d) { if (size + 4 > data.length) data = java.util.Arrays.copyOf(data, data.length * 2); data[size++] = a; data[size++] = b; data[size++] = c; data[size++] = d; }
            int[] array() { return java.util.Arrays.copyOf(data, size); }
        }
    }
}
