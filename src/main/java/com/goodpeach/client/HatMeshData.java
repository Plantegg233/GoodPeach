package com.goodpeach.client;

import java.util.List;

/**
 * Loads the worn pea-inted hat mesh, exported from the Blockbench project by
 * {@code export_hat_mesh.py}. It shares the geometry format of the peach mesh.
 */
public final class HatMeshData {
    private static List<GoodPeachMeshData.Part> parts;

    public static List<GoodPeachMeshData.Part> get() {
        if (parts == null) {
            parts = GoodPeachMeshData.load("pea_inted_hat.json");
        }
        return parts;
    }

    private HatMeshData() {
    }
}
