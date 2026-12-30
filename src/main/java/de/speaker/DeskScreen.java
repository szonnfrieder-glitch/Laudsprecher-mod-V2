package de.speaker;

import java.util.function.IntConsumer;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DeskScreen extends Screen {
    private final Config config;
    private final Config.Desk desk;
    private final Spotify spotify;
    private String name = "", link = "";

    public DeskScreen(Config config, Config.Desk desk, Spotify spotify) {
        super(Component.literal("DJ-Pult"));
        this.config = config;
        this.desk = desk;
        this.spotify = spotify;
    }

    @Override
    protected void init() {
        int left = width / 2 - 155, right = width / 2 + 5;
        boolean eq = Spotify.equalizer(desk.bass, desk.treble);
        label(left, 10, "DJ-Pult (" + desk.speakers.size() + " Lautsprecher)");
        slider(left, 30, "Lautstaerke", "%", 0, 100, desk.volume, v -> desk.volume = v);
        slider(left, 52, "Bass", " dB", -12, 12, desk.bass, v -> { desk.bass = v; Spotify.equalizer(v, desk.treble); });
        slider(left, 74, "Hoehen", " dB", -12, 12, desk.treble, v -> { desk.treble = v; Spotify.equalizer(desk.bass, v); });
        slider(left, 96, "Reichweite", " Bloecke", 8, 96, desk.range, v -> desk.range = v);
        button(left, 122, 46, "|<", spotify::previous);
        button(left + 52, 122, 46, ">||", spotify::toggle);
        button(left + 104, 122, 46, ">|", spotify::next);
        if (!eq) label(left, 148, "Bass/Hoehen: Equalizer APO fehlt");

        label(right, 10, "Meine Lieder (Name, Link)");
        EditBox nameBox = box(right, 30, name, "Name");
        nameBox.setResponder(v -> name = v);
        EditBox linkBox = box(right, 52, link, "Spotify-Link");
        linkBox.setResponder(v -> link = v);
        button(right, 74, 150, "Speichern", () -> {
            if (name.isBlank() || link.isBlank() || config.songs.size() >= 5) return;
            config.songs.add(new Config.Song(name, link));
            name = link = "";
            rebuildWidgets();
        });
        for (int i = 0; i < config.songs.size() && i < 5; i++) {
            Config.Song song = config.songs.get(i);
            button(right, 100 + i * 22, 126, song.name(), () -> spotify.open(song.link()));
            button(right + 130, 100 + i * 22, 20, "X", () -> {
                config.songs.remove(song);
                rebuildWidgets();
            });
        }
    }

    private void label(int x, int y, String text) {
        addRenderableWidget(new StringWidget(x, y, 150, 12, Component.literal(text), font));
    }

    private void button(int x, int y, int w, String text, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, 20).build());
    }

    private EditBox box(int x, int y, String value, String hint) {
        EditBox box = new EditBox(font, x, y, 150, 20, Component.literal(hint));
        box.setMaxLength(200);
        box.setValue(value);
        box.setHint(Component.literal(hint));
        return addRenderableWidget(box);
    }

    private void slider(int x, int y, String title, String unit, int min, int max, int start, IntConsumer change) {
        addRenderableWidget(new AbstractSliderButton(x, y, 150, 20, Component.empty(), (start - min) / (double) (max - min)) {
            { updateMessage(); }
            private int number() { return (int) Math.round(min + value * (max - min)); }
            @Override protected void updateMessage() { setMessage(Component.literal(title + ": " + number() + unit)); }
            @Override protected void applyValue() { change.accept(number()); }
        });
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void removed() {
        config.save();
        super.removed();
    }
}
