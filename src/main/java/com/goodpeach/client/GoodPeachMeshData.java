package com.goodpeach.client;

import com.goodpeach.GoodPeachMod;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class GoodPeachMeshData {
    private static final Logger LOGGER = LoggerFactory.getLogger("goodpeach-mesh");
    private static List<Part> parts;

    public record Face(int[] v, float[][] uv, float[] n) {
    }

    public record Part(String name, String texture, float[][] vertices, List<Face> faces) {
    }

    public static List<Part> get() {
        if (parts == null) {
            parts = load("good_peach_mesh.json");
        }
        return parts;
    }

    public static List<Part> load(String fileName) {
        List<Part> result = new ArrayList<>();
        ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(GoodPeachMod.MODID, "geo/" + fileName);
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(loc);
        if (resource.isEmpty()) {
            LOGGER.error("Missing mesh resource {}", loc);
            return result;
        }
        try (Reader reader = resource.get().openAsReader()) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            for (JsonElement element : root.getAsJsonArray("parts")) {
                JsonObject part = element.getAsJsonObject();
                String name = part.get("name").getAsString();
                String texture = part.get("texture").getAsString();

                JsonArray vArray = part.getAsJsonArray("vertices");
                float[][] vertices = new float[vArray.size()][3];
                for (int i = 0; i < vArray.size(); i++) {
                    JsonArray v = vArray.get(i).getAsJsonArray();
                    vertices[i][0] = v.get(0).getAsFloat();
                    vertices[i][1] = v.get(1).getAsFloat();
                    vertices[i][2] = v.get(2).getAsFloat();
                }

                List<Face> faces = new ArrayList<>();
                for (JsonElement faceElement : part.getAsJsonArray("faces")) {
                    JsonObject face = faceElement.getAsJsonObject();
                    JsonArray v = face.getAsJsonArray("v");
                    int[] indices = new int[v.size()];
                    for (int i = 0; i < v.size(); i++) {
                        indices[i] = v.get(i).getAsInt();
                    }
                    JsonArray uvArray = face.getAsJsonArray("uv");
                    float[][] uvs = new float[uvArray.size()][2];
                    for (int i = 0; i < uvArray.size(); i++) {
                        JsonArray uv = uvArray.get(i).getAsJsonArray();
                        uvs[i][0] = uv.get(0).getAsFloat();
                        uvs[i][1] = uv.get(1).getAsFloat();
                    }
                    JsonArray n = face.getAsJsonArray("n");
                    float[] normal = new float[]{n.get(0).getAsFloat(), n.get(1).getAsFloat(), n.get(2).getAsFloat()};
                    faces.add(new Face(indices, uvs, normal));
                }
                result.add(new Part(name, texture, vertices, faces));
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load mesh", e);
        }
        return result;
    }

    private GoodPeachMeshData() {
    }
}
