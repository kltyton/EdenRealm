package com.kltyton.eden_realm.client.renderer.entity.layer;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Clips moving pupils to an authored aperture without changing their texture or rest geometry. */
public final class PupilApertureLayer<T extends GeoAnimatable, O, R extends GeoRenderState> extends GeoRenderLayer<T, O, R> {
    /** Bounds in the anchor bone's unrotated model coordinates, expressed in blocks. */
    public record Aperture(float minX, float maxX, float minY, float maxY, float minZ, float maxZ) {
        public Aperture(float minY, float maxY, float minZ, float maxZ) {
            this(Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY, minY, maxY, minZ, maxZ);
        }

        public static Aperture modelPixels(float minY, float maxY, float minZ, float maxZ) {
            return new Aperture(minY / 16, maxY / 16, minZ / 16, maxZ / 16);
        }

        /** Converts Bedrock model-pixel X/Y bounds into GeckoLib vertex space (where X is negated). */
        public static Aperture frontModelPixels(float minBedrockX, float maxBedrockX, float minY, float maxY) {
            return new Aperture(-maxBedrockX / 16, -minBedrockX / 16, minY / 16, maxY / 16,
                    Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY);
        }

        private Aperture including(List<Face> faces, Matrix4fc toAnchor) {
            float x0 = minX, x1 = maxX, y0 = minY, y1 = maxY, z0 = minZ, z1 = maxZ;
            boolean clipX = Float.isFinite(minX) || Float.isFinite(maxX);
            boolean clipZ = Float.isFinite(minZ) || Float.isFinite(maxZ);
            Vector3f point = new Vector3f();
            for (Face face : faces) {
                for (GeoVertex vertex : face.quad.vertices()) {
                    toAnchor.transformPosition(vertex.posX(), vertex.posY(), vertex.posZ(), point);
                    if (clipX) {
                        x0 = Math.min(x0, point.x);
                        x1 = Math.max(x1, point.x);
                    }
                    y0 = Math.min(y0, point.y);
                    y1 = Math.max(y1, point.y);
                    if (clipZ) {
                        z0 = Math.min(z0, point.z);
                        z1 = Math.max(z1, point.z);
                    }
                }
            }
            return new Aperture(x0, x1, y0, y1, z0, z1);
        }
    }

    private record Face(GeoCube cube, GeoQuad quad) { }
    private record Eye(GeoBone bone, GeoBone anchor, List<Face> faces, Aperture aperture) { }
    private record Plane(float x, float y, float z, float offset) {
        float distance(GeoVertex vertex) {
            return x * vertex.posX() + y * vertex.posY() + z * vertex.posZ() + offset;
        }
    }

    private final String anchorName;
    private final java.util.function.Function<R, Map<String, Aperture>> apertureResolver;
    private @Nullable BakedGeoModel cachedModel;
    private @Nullable Map<String, Aperture> cachedApertures;
    private List<Eye> eyes = List.of();

    public PupilApertureLayer(GeoRenderer<T, O, R> renderer, String anchorName, Map<String, Aperture> apertures) {
        this(renderer, anchorName, ignored -> Map.copyOf(apertures));
    }

    public PupilApertureLayer(GeoRenderer<T, O, R> renderer, String anchorName,
                              java.util.function.Function<R, Map<String, Aperture>> apertureResolver) {
        super(renderer);
        this.anchorName = anchorName;
        this.apertureResolver = apertureResolver;
    }

    @Override
    public void preRender(RenderPassInfo<R> pass, SubmitNodeCollector tasks) {
        if (!pass.willRender()) return;
        Map<String, Aperture> resolved = apertureResolver.apply(pass.renderState());
        if (cachedModel != pass.model() || !resolved.equals(cachedApertures)) {
            eyes = bakeEyes(pass.model(), resolved);
            cachedModel = pass.model();
            cachedApertures = Map.copyOf(resolved);
        }
        for (Eye eye : eyes) {
            boolean[] visible = {false};
            pass.addBoneUpdater((info, bones) -> {
                var snapshot = bones.get(eye.bone);
                visible[0] = !snapshot.isHidden();
                boolean childrenHidden = snapshot.areChildrenHidden();
                snapshot.skipRender(true);
                snapshot.skipChildrenRender(childrenHidden);
            });
            pass.addPerBoneRender(eye.bone, (info, bone, output) -> {
                if (visible[0] && childrenVisible(bone)) submitEye(info, eye, output);
            });
        }
    }

    private List<Eye> bakeEyes(BakedGeoModel model, Map<String, Aperture> apertures) {
        GeoBone anchor = model.getBone(anchorName).orElseThrow();
        List<Eye> result = new ArrayList<>(apertures.size());
        apertures.forEach((name, aperture) -> {
            CuboidGeoBone bone = (CuboidGeoBone) model.getBone(name).orElseThrow();
            List<Face> faces = new ArrayList<>();
            for (GeoCube cube : bone.cubes) {
                PoseStack cubePose = new PoseStack();
                cube.translateToPivotPoint(cubePose);
                cube.rotate(cubePose);
                cube.translateAwayFromPivotPoint(cubePose);
                for (GeoQuad quad : cube.quads()) {
                    if (quad == null) continue;
                    GeoVertex[] vertices = new GeoVertex[quad.vertices().length];
                    Vector3f point = new Vector3f();
                    for (int i = 0; i < vertices.length; i++) {
                        GeoVertex vertex = quad.vertices()[i];
                        cubePose.last().pose().transformPosition(vertex.posX(), vertex.posY(), vertex.posZ(), point);
                        vertices[i] = new GeoVertex(point.x, point.y, point.z, vertex.texU(), vertex.texV());
                    }
                    Vector3f normal = cubePose.last().normal().transform(quad.normalVec());
                    faces.add(new Face(cube, new GeoQuad(vertices, normal.x, normal.y, normal.z, quad.direction())));
                }
            }
            PoseStack rest = new PoseStack();
            relativePose(rest, bone, anchor, false);
            result.add(new Eye(bone, anchor, List.copyOf(faces), aperture.including(faces, rest.last().pose())));
        });
        return List.copyOf(result);
    }

    private void submitEye(RenderPassInfo<R> pass, Eye eye, SubmitNodeCollector output) {
        var renderType = renderer.getRenderType(pass.renderState(), getTextureResource(pass.renderState()));
        if (renderType == null) return;
        PoseStack relative = new PoseStack();
        relativePose(relative, eye.bone, eye.anchor, true);
        List<Face> clipped = new ArrayList<>(eye.faces.size());
        for (Face face : eye.faces) {
            List<GeoVertex> vertices = clip(face.quad.vertices(), relative.last().pose(), eye.aperture);
            if (vertices.size() < 3) continue;
            if (vertices.size() == 4) {
                boolean unchanged = true;
                for (int i = 0; i < 4; i++) unchanged &= vertices.get(i) == face.quad.vertices()[i];
                clipped.add(unchanged ? face : new Face(face.cube, quad(face.quad, vertices.toArray(GeoVertex[]::new))));
            } else {
                // Entity render types consume quads; a repeated final vertex represents one triangle.
                for (int i = 1; i < vertices.size() - 1; i++) {
                    clipped.add(new Face(face.cube, quad(face.quad,
                            new GeoVertex[]{vertices.getFirst(), vertices.get(i), vertices.get(i + 1), vertices.get(i + 1)})));
                }
            }
        }
        if (clipped.isEmpty()) return;
        List<Face> submitted = List.copyOf(clipped);
        PoseStack posed = new PoseStack();
        posed.last().set(pass.poseStack().last());
        eye.bone.translateAwayFromPivotPoint(posed);
        int light = pass.packedLight(), overlay = pass.packedOverlay(), color = pass.renderColor();
        output.submitCustomGeometry(posed, renderType, (pose, buffer) -> {
            for (Face face : submitted) {
                Vector3f normal = pose.normal().transform(face.quad.normalVec());
                RenderUtil.fixInvertedFlatCube(face.cube, normal);
                face.quad.render(pose.pose(), normal, buffer, light, overlay, color);
            }
        });
    }

    private static GeoQuad quad(GeoQuad source, GeoVertex[] vertices) {
        return new GeoQuad(vertices, source.normalX(), source.normalY(), source.normalZ(), source.direction());
    }

    private static boolean childrenVisible(GeoBone bone) {
        for (GeoBone parent = bone.parent(); parent != null; parent = parent.parent()) {
            if (parent.frameSnapshot != null && parent.frameSnapshot.areChildrenHidden()) return false;
        }
        return true;
    }

    private static void relativePose(PoseStack pose, GeoBone bone, GeoBone anchor, boolean animated) {
        if (bone == anchor) return;
        GeoBone parent = bone.parent();
        if (parent == null) throw new IllegalArgumentException(bone.name() + " is not below the eye aperture anchor");
        relativePose(pose, parent, anchor, animated);
        if (animated) {
            RenderUtil.prepMatrixForBone(pose, bone);
        } else {
            bone.translateToPivotPoint(pose);
            pose.mulPose(new Quaternionf().rotationZYX(bone.baseRotZ(), bone.baseRotY(), bone.baseRotX()));
            bone.translateAwayFromPivotPoint(pose);
        }
    }

    /** Clips in the moving bone's coordinates against a fixed window in its anchor's coordinates. */
    public static List<GeoVertex> clip(GeoVertex[] vertices, Matrix4fc toAnchor, Aperture aperture) {
        List<Plane> planes = new ArrayList<>(6);
        if (Float.isFinite(aperture.minX)) planes.add(new Plane(toAnchor.m00(), toAnchor.m10(), toAnchor.m20(), toAnchor.m30() - aperture.minX));
        if (Float.isFinite(aperture.maxX)) planes.add(new Plane(-toAnchor.m00(), -toAnchor.m10(), -toAnchor.m20(), aperture.maxX - toAnchor.m30()));
        if (Float.isFinite(aperture.minY)) planes.add(new Plane(toAnchor.m01(), toAnchor.m11(), toAnchor.m21(), toAnchor.m31() - aperture.minY));
        if (Float.isFinite(aperture.maxY)) planes.add(new Plane(-toAnchor.m01(), -toAnchor.m11(), -toAnchor.m21(), aperture.maxY - toAnchor.m31()));
        if (Float.isFinite(aperture.minZ)) planes.add(new Plane(toAnchor.m02(), toAnchor.m12(), toAnchor.m22(), toAnchor.m32() - aperture.minZ));
        if (Float.isFinite(aperture.maxZ)) planes.add(new Plane(-toAnchor.m02(), -toAnchor.m12(), -toAnchor.m22(), aperture.maxZ - toAnchor.m32()));
        List<GeoVertex> polygon = List.of(vertices);
        for (Plane plane : planes) {
            if (polygon.isEmpty()) break;
            boolean inside = false, outside = false;
            for (GeoVertex vertex : polygon) {
                if (plane.distance(vertex) >= 0) inside = true;
                else outside = true;
            }
            if (!outside) continue;
            if (!inside) return List.of();
            List<GeoVertex> clipped = new ArrayList<>(polygon.size() + 1);
            GeoVertex previous = polygon.getLast();
            float previousDistance = plane.distance(previous);
            for (GeoVertex current : polygon) {
                float distance = plane.distance(current);
                if ((distance >= 0) != (previousDistance >= 0)) {
                    float t = previousDistance / (previousDistance - distance);
                    clipped.add(new GeoVertex(
                            previous.posX() + t * (current.posX() - previous.posX()),
                            previous.posY() + t * (current.posY() - previous.posY()),
                            previous.posZ() + t * (current.posZ() - previous.posZ()),
                            previous.texU() + t * (current.texU() - previous.texU()),
                            previous.texV() + t * (current.texV() - previous.texV())));
                }
                if (distance >= 0) clipped.add(current);
                previous = current;
                previousDistance = distance;
            }
            polygon = clipped;
        }
        return List.copyOf(polygon);
    }
}
