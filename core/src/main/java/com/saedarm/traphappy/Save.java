package com.saedarm.traphappy;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/** Settings, the player's mouse, and best results, in libGDX Preferences. */
public final class Save {
    /** What a mouse looks like. Indexes into the Art name arrays. */
    public static final class Look {
        public int fur, ears = 1, tail = 1, hat, eyewear, scream;
        public String name = "Squeaky";
        public Look copy() { Look l = new Look(); l.fur = fur; l.ears = ears; l.tail = tail; l.hat = hat; l.eyewear = eyewear; l.scream = scream; l.name = name; return l; }
    }

    private final Preferences p;
    public float master = 0.8f, music = 0.6f, sfx = 0.9f, ui = 0.7f, shake = 1f, mouseSens = 0.5f;
    public boolean fullscreen, screams = true, reduceMotion, vsync = true, flashes = true, duckToggle, startChase, muteUnfocused;
    public int replays; // 0 all splats, 1 only mine, 2 off
    public int botWatch = 1; // 0 watch, 1 fast, 2 skip
    public int bots = 3;
    public final Look look = new Look();
    public int bestCheese, ridesSurvived, gamesWon;

    public Save() {
        Preferences pr = null;
        try { pr = Gdx.app.getPreferences("trap-happy"); } catch (Exception ignored) { }
        p = pr;
        if (p == null) return;
        master = p.getFloat("master", master); mouseSens = p.getFloat("mouseSens", mouseSens); shake = p.getFloat("shake", shake); music = p.getFloat("music", music); sfx = p.getFloat("sfx", sfx); ui = p.getFloat("ui", ui);
        fullscreen = p.getBoolean("fullscreen", false); screams = p.getBoolean("screams", true); reduceMotion = p.getBoolean("reduceMotion", false);
        botWatch = p.getInteger("botWatch", 1); replays = p.getInteger("replays", 0);
        vsync = p.getBoolean("vsync", true); flashes = p.getBoolean("flashes", true); duckToggle = p.getBoolean("duckToggle", false); startChase = p.getBoolean("startChase", false); muteUnfocused = p.getBoolean("muteUnfocused", false); bots = p.getInteger("bots", 3);
        look.fur = p.getInteger("fur", 1); look.ears = p.getInteger("ears", 1); look.tail = p.getInteger("tail", 1);
        look.hat = p.getInteger("hat", 2); look.eyewear = p.getInteger("eyewear", 1); look.scream = p.getInteger("scream", 0);
        look.name = p.getString("name", "Squeaky");
        bestCheese = p.getInteger("bestCheese", 0); ridesSurvived = p.getInteger("ridesSurvived", 0); gamesWon = p.getInteger("gamesWon", 0);
    }

    /** Back to factory settings (keeps the mouse and stats). */
    public void resetSettings() {
        master = 0.8f; music = 0.6f; sfx = 0.9f; ui = 0.7f; shake = 1f; mouseSens = 0.5f;
        fullscreen = false; screams = true; reduceMotion = false; vsync = true; flashes = true; duckToggle = false; startChase = false; muteUnfocused = false;
        botWatch = 1; bots = 3; replays = 0;
    }

    public void flush() {
        if (p == null) return;
        p.putFloat("master", master); p.putFloat("mouseSens", mouseSens); p.putFloat("shake", shake); p.putFloat("music", music); p.putFloat("sfx", sfx); p.putFloat("ui", ui);
        p.putBoolean("fullscreen", fullscreen); p.putBoolean("screams", screams); p.putBoolean("reduceMotion", reduceMotion);
        p.putInteger("botWatch", botWatch); p.putInteger("replays", replays);
        p.putBoolean("vsync", vsync); p.putBoolean("flashes", flashes); p.putBoolean("duckToggle", duckToggle); p.putBoolean("startChase", startChase); p.putBoolean("muteUnfocused", muteUnfocused); p.putInteger("bots", bots);
        p.putInteger("fur", look.fur); p.putInteger("ears", look.ears); p.putInteger("tail", look.tail);
        p.putInteger("hat", look.hat); p.putInteger("eyewear", look.eyewear); p.putInteger("scream", look.scream);
        p.putString("name", look.name);
        p.putInteger("bestCheese", bestCheese); p.putInteger("ridesSurvived", ridesSurvived); p.putInteger("gamesWon", gamesWon);
        p.flush();
    }
}
