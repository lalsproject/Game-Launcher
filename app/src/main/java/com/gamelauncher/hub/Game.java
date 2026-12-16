package com.gamelauncher.hub;

/** Satu entri game di katalog (games.json). */
final class Game {
    final String id;
    final String title;
    final String thumb;       // path asset, mis. "thumbs/chess.png" (boleh null)
    final String orientation; // "portrait" | "landscape" | "any"

    Game(String id, String title, String thumb, String orientation) {
        this.id = id;
        this.title = title;
        this.thumb = thumb;
        this.orientation = orientation;
    }
}
