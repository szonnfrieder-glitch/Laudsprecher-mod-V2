package de.speaker;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Consumer;

/** Steuert die Spotify-App unter Windows ueber ein PowerShell-Hilfsskript. Kein Login. */
public class Spotify {
    private final Consumer<String> say;
    private PrintWriter out;

    public Spotify(Consumer<String> say) { this.say = say; }

    private synchronized void send(String command) {
        try {
            if (out == null || out.checkError()) {
                if (!System.getProperty("os.name").startsWith("Windows")) {
                    say.accept("Diese Version funktioniert nur unter Windows.");
                    return;
                }
                Path script = Files.createTempFile("speaker", ".ps1");
                script.toFile().deleteOnExit();
                try (InputStream in = Spotify.class.getResourceAsStream("/speaker.ps1")) {
                    Files.copy(in, script, StandardCopyOption.REPLACE_EXISTING);
                }
                Process p = new ProcessBuilder("powershell", "-NoProfile", "-ExecutionPolicy", "Bypass",
                        "-File", script.toString())
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                        .start();
                out = new PrintWriter(p.getOutputStream(), true, StandardCharsets.US_ASCII);
            }
            out.println(command);
        } catch (IOException e) {
            say.accept("Spotify-Steuerung fehlgeschlagen: " + e.getMessage());
        }
    }

    public void toggle() { send("toggle"); }
    public void pause() { send("pause"); }
    public void next() { send("next"); }
    public void previous() { send("prev"); }

    /** Oeffnet einen Spotify-Link in der App. */
    public void open(String link) {
        var m = java.util.regex.Pattern.compile("(track|album|playlist|artist)[/:]([A-Za-z0-9]{22})").matcher(link);
        if (!m.find()) { say.accept("Das ist kein Spotify-Link."); return; }
        try {
            new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler",
                    "spotify:" + m.group(1) + ":" + m.group(2)).start();
        } catch (IOException e) {
            say.accept("Konnte Spotify nicht oeffnen.");
        }
    }

    /** Bass und Hoehen ueber Equalizer APO (wirkt auf den ganzen PC-Ton). */
    public static boolean equalizer(int bass, int treble) {
        String programs = System.getenv("ProgramFiles");
        if (programs == null) return false;
        Path dir = Path.of(programs, "EqualizerAPO", "config");
        if (!Files.isDirectory(dir)) return false;
        try {
            Files.writeString(dir.resolve("speaker.txt"),
                    "Preamp: " + -Math.max(0, Math.max(bass, treble)) + " dB\n"
                    + "Filter: ON LSC Fc 100 Hz Gain " + bass + " dB\n"
                    + "Filter: ON HSC Fc 8000 Hz Gain " + treble + " dB\n");
            return true;
        } catch (IOException e) {
            return false;
        }
    }
    public void volume(int percent) { send("volume " + percent); }
}
