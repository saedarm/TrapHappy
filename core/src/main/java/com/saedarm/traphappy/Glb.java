package com.saedarm.traphappy;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.ObjectMap;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * Minimal .glb reader for static meshes exported from Blender: positions, normals, indices and
 * each material's base colour. Builds a plain libGDX Model so it is lit by the same shader as
 * everything built in Art. No textures, skins or animation.
 */
final class Glb {
    private Glb() {}

    /** Picks the libGDX material for a glTF material name and its base colour (already sRGB). */
    interface Materials { Material get(String name, Color srgb); }

    static Model load(FileHandle file, Matrix4 fix, Materials mats, long attrs) {
        ByteBuffer buf = ByteBuffer.wrap(file.readBytes()).order(ByteOrder.LITTLE_ENDIAN);
        if (buf.getInt(0) != 0x46546C67) throw new IllegalArgumentException(file + " is not a .glb");
        int jsonLen = buf.getInt(12);
        JsonValue gltf = new JsonReader().parse(new String(buf.array(), 20, jsonLen, StandardCharsets.UTF_8));
        int binStart = 20 + jsonLen + 8;

        ModelBuilder mb = new ModelBuilder();
        mb.begin();
        ObjectMap<Integer, Material> matCache = new ObjectMap<>();
        Vector3 p = new Vector3(), n = new Vector3();
        Matrix4 node = new Matrix4(), nodeN = new Matrix4();
        int partNo = 0;
        for (JsonValue nd : gltf.get("nodes")) {
            if (!nd.has("mesh")) continue;
            node.set(fix).mul(nodeMatrix(nd));
            nodeN.set(node).inv().tra();
            JsonValue mesh = gltf.get("meshes").get(nd.getInt("mesh"));
            for (JsonValue prim : mesh.get("primitives")) {
                JsonValue at = prim.get("attributes");
                float[] pos = floats(gltf, buf, binStart, at.getInt("POSITION"));
                float[] nor = at.has("NORMAL") ? floats(gltf, buf, binStart, at.getInt("NORMAL")) : null;
                int[] idx = prim.has("indices") ? ints(gltf, buf, binStart, prim.getInt("indices")) : null;
                int mi = prim.getInt("material", -1);
                Material mat = matCache.get(mi);
                if (mat == null) { mat = material(gltf, mi, mats); matCache.put(mi, mat); }
                MeshPartBuilder part = mb.part("p" + partNo++, GL20.GL_TRIANGLES, attrs, mat);
                int vc = pos.length / 3;
                short[] remap = new short[vc];
                for (int i = 0; i < vc; i++) {
                    p.set(pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2]).mul(node);
                    if (nor != null) n.set(nor[i * 3], nor[i * 3 + 1], nor[i * 3 + 2]).rot(nodeN).nor();
                    else n.set(0, 1, 0);
                    remap[i] = part.vertex(p, n, null, null);
                }
                if (idx != null) for (int i = 0; i < idx.length; i += 3) part.triangle(remap[idx[i]], remap[idx[i + 1]], remap[idx[i + 2]]);
                else for (int i = 0; i + 2 < vc; i += 3) part.triangle(remap[i], remap[i + 1], remap[i + 2]);
            }
        }
        return mb.end();
    }

    private static Matrix4 nodeMatrix(JsonValue nd) {
        Matrix4 m = new Matrix4();
        if (nd.has("matrix")) { m.set(nd.get("matrix").asFloatArray()); return m; }
        float[] t = nd.has("translation") ? nd.get("translation").asFloatArray() : new float[]{0, 0, 0};
        float[] r = nd.has("rotation") ? nd.get("rotation").asFloatArray() : new float[]{0, 0, 0, 1};
        float[] s = nd.has("scale") ? nd.get("scale").asFloatArray() : new float[]{1, 1, 1};
        return m.set(t[0], t[1], t[2], r[0], r[1], r[2], r[3], s[0], s[1], s[2]);
    }

    private static Material material(JsonValue gltf, int mi, Materials mats) {
        Color c = new Color(1, 1, 1, 1);
        String name = "";
        if (mi >= 0 && gltf.has("materials")) {
            JsonValue m = gltf.get("materials").get(mi);
            name = m.getString("name", "");
            JsonValue pbr = m.get("pbrMetallicRoughness");
            if (pbr != null && pbr.has("baseColorFactor")) {
                float[] f = pbr.get("baseColorFactor").asFloatArray();
                c.set(srgb(f[0]), srgb(f[1]), srgb(f[2]), f[3]);   // glTF colours are linear
            }
        }
        return mats.get(name, c);
    }

    private static float srgb(float lin) { return lin <= 0.0031308f ? lin * 12.92f : 1.055f * (float) Math.pow(lin, 1 / 2.4) - 0.055f; }

    private static int[] view(JsonValue gltf, int accessor) {
        JsonValue acc = gltf.get("accessors").get(accessor);
        JsonValue bv = gltf.get("bufferViews").get(acc.getInt("bufferView"));
        int comps = switch (acc.getString("type")) { case "SCALAR" -> 1; case "VEC2" -> 2; case "VEC3" -> 3; case "VEC4" -> 4; default -> 16; };
        int ct = acc.getInt("componentType");
        int size = ct == 5126 || ct == 5125 ? 4 : ct == 5123 || ct == 5122 ? 2 : 1;
        int stride = bv.getInt("byteStride", comps * size);
        return new int[]{bv.getInt("byteOffset", 0) + acc.getInt("byteOffset", 0), acc.getInt("count"), comps, ct, stride, size};
    }

    private static float[] floats(JsonValue gltf, ByteBuffer buf, int bin, int accessor) {
        int[] v = view(gltf, accessor);
        float[] out = new float[v[1] * v[2]];
        for (int i = 0; i < v[1]; i++)
            for (int k = 0; k < v[2]; k++) out[i * v[2] + k] = buf.getFloat(bin + v[0] + i * v[4] + k * 4);
        return out;
    }

    private static int[] ints(JsonValue gltf, ByteBuffer buf, int bin, int accessor) {
        int[] v = view(gltf, accessor);
        int[] out = new int[v[1]];
        for (int i = 0; i < v[1]; i++) {
            int o = bin + v[0] + i * v[4];
            out[i] = v[3] == 5125 ? buf.getInt(o) : v[3] == 5123 ? buf.getShort(o) & 0xFFFF : buf.get(o) & 0xFF;
        }
        return out;
    }
}
