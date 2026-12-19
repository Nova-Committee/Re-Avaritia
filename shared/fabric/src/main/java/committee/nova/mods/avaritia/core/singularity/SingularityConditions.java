package committee.nova.mods.avaritia.core.singularity;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Normalize legacy singularity gates before both the reload check and recipe generation. */
final class SingularityConditions {
    private SingularityConditions() {}

    static JsonObject normalize(JsonObject definition) {
        JsonElement conditions = definition.get("conditions");
        if (conditions == null || !conditions.isJsonArray() || conditions.getAsJsonArray().size() == 0) {
            return definition;
        }
        JsonObject copy = definition.deepCopy();
        copy.getAsJsonArray("conditions").forEach(SingularityConditions::normalizeGate);
        return copy;
    }

    private static void normalizeGate(JsonElement element) {
        if (element == null || !element.isJsonObject()) return;
        JsonObject gate = element.getAsJsonObject();
        JsonElement type = gate.get("type");
        if (type == null || !type.isJsonPrimitive()) return;
        switch (type.getAsString()) {
            case "forge:mod_loaded" -> gate.addProperty("type", "avaritia:mod_loaded");
            case "avaritia:not" -> normalizeGate(gate.get("value"));
            case "avaritia:and", "avaritia:or" -> {
                JsonElement values = gate.get("values");
                if (values != null && values.isJsonArray()) values.getAsJsonArray().forEach(SingularityConditions::normalizeGate);
            }
        }
    }
}
