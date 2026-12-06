package com.mythicarms.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mythicarms.MythicArms;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A bone hierarchy of textured quads with animations baked at 20 frames per second. */
public final class MeshModel {
    private static final Map<String, MeshModel> CACHE = new HashMap<>();

    private static final class Bone {
        String name;
        float[] t, r, s;
        final List<float[][]> quads = new ArrayList<>();
        final List<float[]> normals = new ArrayList<>();
        final List<Integer> children = new ArrayList<>();
    }

    private static final class Track {
        float[][] t, r, s;
    }

    private static final class Animation {
        float length;
        final Map<Integer, Track> tracks = new HashMap<>();
    }

    /** Extra rotation (radians, around X) added by code, looked up by bone name. */
    public interface Extra {
        float xRot(String bone);
    }

    private final List<Bone> bones = new ArrayList<>();
    private final List<Integer> roots = new ArrayList<>();
    private final Map<String, Animation> animations = new HashMap<>();

    public static MeshModel get(String name) {
        return CACHE.computeIfAbsent(name, MeshModel::load);
    }

    private static MeshModel load(String name) {
        ResourceLocation id = new ResourceLocation(MythicArms.MODID, "bossmodels/" + name + ".json");
        try (Reader reader = Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).openAsReader()) {
            return new MeshModel(JsonParser.parseReader(reader).getAsJsonObject());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static float[] floats(JsonArray array) {
        float[] out = new float[array.size()];
        for (int i = 0; i < out.length; i++) out[i] = array.get(i).getAsFloat();
        return out;
    }

    private static float[][] frames(JsonObject track, String key) {
        if (!track.has(key)) return null;
        JsonArray array = track.getAsJsonArray(key);
        float[][] out = new float[array.size()][];
        for (int i = 0; i < out.length; i++) out[i] = floats(array.get(i).getAsJsonArray());
        return out;
    }

    private MeshModel(JsonObject json) {
        for (JsonElement element : json.getAsJsonArray("bones")) {
            JsonObject o = element.getAsJsonObject();
            Bone bone = new Bone();
            bone.name = o.get("name").getAsString();
            bone.t = floats(o.getAsJsonArray("t"));
            bone.r = floats(o.getAsJsonArray("r"));
            bone.s = floats(o.getAsJsonArray("s"));
            for (JsonElement q : o.getAsJsonArray("quads")) {
                float[][] quad = new float[4][];
                for (int i = 0; i < 4; i++) quad[i] = floats(q.getAsJsonArray().get(i).getAsJsonArray());
                Vector3f a = new Vector3f(quad[2][0] - quad[0][0], quad[2][1] - quad[0][1], quad[2][2] - quad[0][2]);
                Vector3f b = new Vector3f(quad[3][0] - quad[1][0], quad[3][1] - quad[1][1], quad[3][2] - quad[1][2]);
                a.cross(b);
                if (a.lengthSquared() > 1.0E-12F) a.normalize();
                else a.set(0, 1, 0);
                bone.quads.add(quad);
                bone.normals.add(new float[]{a.x, a.y, a.z});
            }
            int parent = o.get("parent").getAsInt();
            if (parent < 0) roots.add(bones.size());
            else bones.get(parent).children.add(bones.size());
            bones.add(bone);
        }
        for (var entry : json.getAsJsonObject("anims").entrySet()) {
            JsonObject o = entry.getValue().getAsJsonObject();
            Animation animation = new Animation();
            animation.length = o.get("length").getAsFloat();
            for (var b : o.getAsJsonObject("bones").entrySet()) {
                Track track = new Track();
                track.t = frames(b.getValue().getAsJsonObject(), "t");
                track.r = frames(b.getValue().getAsJsonObject(), "r");
                track.s = frames(b.getValue().getAsJsonObject(), "s");
                animation.tracks.put(Integer.parseInt(b.getKey()), track);
            }
            animations.put(entry.getKey(), animation);
        }
    }

    public float length(String animation) {
        Animation a = animations.get(animation);
        return a == null ? 0 : a.length;
    }

    public void render(PoseStack poseStack, VertexConsumer buffer, int light, int overlay,
                       String animation, float seconds, Extra extra) {
        Animation a = animation == null ? null : animations.get(animation);
        for (int root : roots) renderBone(root, poseStack, buffer, light, overlay, a, seconds * 20.0F, extra);
    }

    private static float[] sample(float[][] frames, float frame, float[] rest, float[] out) {
        if (frames == null) return rest;
        int i = Math.max(0, Math.min(frames.length - 1, (int) frame));
        int j = Math.min(frames.length - 1, i + 1);
        float f = Math.max(0, Math.min(1, frame - i));
        float sign = 1;
        if (out.length == 4) { // quaternions: take the short way round
            float dot = 0;
            for (int k = 0; k < 4; k++) dot += frames[i][k] * frames[j][k];
            if (dot < 0) sign = -1;
        }
        for (int k = 0; k < out.length; k++) out[k] = frames[i][k] * (1 - f) + frames[j][k] * sign * f;
        return out;
    }

    private void renderBone(int index, PoseStack poseStack, VertexConsumer buffer, int light, int overlay,
                            Animation animation, float frame, Extra extra) {
        Bone bone = bones.get(index);
        Track track = animation == null ? null : animation.tracks.get(index);
        float[] t = bone.t;
        float[] r = bone.r;
        float[] s = bone.s;
        if (track != null) {
            t = sample(track.t, frame, bone.t, new float[3]);
            r = sample(track.r, frame, bone.r, new float[4]);
            s = sample(track.s, frame, bone.s, new float[3]);
        }
        poseStack.pushPose();
        poseStack.translate(t[0], t[1], t[2]);
        float added = extra == null ? 0 : extra.xRot(bone.name);
        if (added != 0) poseStack.mulPose(new Quaternionf().rotationX(added));
        poseStack.mulPose(new Quaternionf(r[0], r[1], r[2], r[3]).normalize());
        poseStack.scale(s[0], s[1], s[2]);

        Matrix4f pose = poseStack.last().pose();
        Matrix3f normalMatrix = poseStack.last().normal();
        for (int q = 0; q < bone.quads.size(); q++) {
            float[] n = bone.normals.get(q);
            for (float[] v : bone.quads.get(q)) {
                buffer.vertex(pose, v[0], v[1], v[2]).color(255, 255, 255, 255).uv(v[3], v[4])
                        .overlayCoords(overlay).uv2(light).normal(normalMatrix, n[0], n[1], n[2]).endVertex();
            }
        }
        for (int child : bone.children) {
            renderBone(child, poseStack, buffer, light, overlay, animation, frame, extra);
        }
        poseStack.popPose();
    }
}
