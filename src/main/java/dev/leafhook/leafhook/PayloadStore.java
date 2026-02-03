package dev.leafhook.leafhook;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Simple JSON persistence for named payloads.
 */
public class PayloadStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<Payload>>() {}.getType();

    private final Path file;
    private final Map<String, Payload> payloads = new LinkedHashMap<>();

    public PayloadStore() {
        Path dir = FabricLoader.getInstance().getConfigDir().resolve("leafhook");
        this.file = dir.resolve("payloads.json");
        load();
    }

    public synchronized void load() {
        payloads.clear();

        try {
            if (!Files.exists(file)) return;
            try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                List<Payload> list = GSON.fromJson(reader, LIST_TYPE);
                if (list == null) return;
                for (Payload p : list) {
                    if (p == null || p.name == null || p.name.isBlank()) continue;
                    // Keep last definition if duplicates exist.
                    payloads.put(p.name, p);
                }
            }
        } catch (Throwable ignored) {
            // If JSON is malformed, we just start with an empty store.
        }
    }

    public synchronized void save() {
        try {
            Files.createDirectories(file.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(new ArrayList<>(payloads.values()), LIST_TYPE, writer);
            }
        } catch (Throwable ignored) {
        }
    }

    public synchronized List<String> getNames() {
        if (payloads.isEmpty()) return Collections.emptyList();
        return new ArrayList<>(payloads.keySet());
    }

    public synchronized Payload get(String name) {
        if (name == null) return null;
        Payload p = payloads.get(name);
        if (p == null) return null;
        // Defensive copy so UI edits don't mutate the stored object until saved.
        return new Payload(p.name, p.token);
    }

    public synchronized void upsert(Payload payload) {
        Objects.requireNonNull(payload, "payload");
        if (payload.name == null || payload.name.isBlank()) throw new IllegalArgumentException("name is required");
        payloads.put(payload.name, new Payload(payload.name, payload.token));
        save();
    }

    public synchronized void delete(String name) {
        if (name == null) return;
        payloads.remove(name);
        save();
    }
}
