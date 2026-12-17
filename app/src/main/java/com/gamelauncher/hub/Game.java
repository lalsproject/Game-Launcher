package com.gamelauncher.hub;

/** Satu entri game di katalog (games.json). */
public final class Game {
    public final String id;
    public final String title;
    public final String thumb;       // path asset, mis. "thumbs/chess.png" (boleh null)
    public final String orientation; // "portrait" | "landscape" | "any"

    public Game(String id, String title, String thumb, String orientation) {
        this.id = id;
        this.title = title;
        this.thumb = thumb;
        this.orientation = orientation;
    }
}
