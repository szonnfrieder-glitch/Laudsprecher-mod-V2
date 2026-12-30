package de.speaker;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    public static class Desk {
        public int volume = 80, bass, treble, range = 32;
        public Set<Long> speakers = new HashSet<>();
    }
    public record Song(String name, String link) {}

    public Map<String, Desk> desks = new HashMap<>();
    public List<Song> songs = new ArrayList<>();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("speaker-dj.json");
    }

    public static Config load() {
        try {
            if (Files.exists(file())) return new Gson().fromJson(Files.readString(file()), Config.class);
        } catch (Exception e) {
            System.err.println("speaker-dj.json unlesbar: " + e);
        }
        return new Config();
    }

    public void save() {
        try {
            Files.writeString(file(), new Gson().toJson(this));
        } catch (IOException e) {
            System.err.println("Speichern fehlgeschlagen: " + e);
        }
    }
}
