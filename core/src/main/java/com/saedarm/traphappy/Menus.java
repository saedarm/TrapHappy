package com.saedarm.traphappy;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;

/** Every menu screen and the in-game HUD, built from the approved mockups (palette #79, bottom-row layout). */
final class Menus {
    private final TrapHappy t;
    int settingsTab, howPage;
    private static final String[] TABS = {"GAME", "VIDEO", "AUDIO", "CONTROLS", "ACCESSIBILITY"};
    private static final String[] HOW_TABS = {"THE BOARD", "THE RIDE", "CARDS & SHOP"};

    Menus(TrapHappy t) { this.t = t; }

    private Ui u() { return t.ui; }

    // ================================================================ main menu
    void title(float W, float H) {
        Ui u = u();
        u.grad(0, 0, W * 0.55f, H, Theme.a(Theme.BG, 0.9f), Theme.a(Theme.BG, 0));
        u.locked = t.modal != null;
        logo(104, H - 96, 150);
        u.text(u.body, "The board game where you are the mouse", 104, H - 440, Theme.MUTED, -1);
        u.text(u.body, "and the contraption wants you dead.", 104, H - 482, Theme.MUTED, -1);
        String best = "Best: " + t.save.bestCheese + " cheese  ·  " + t.save.ridesSurvived + " rides survived  ·  " + t.save.gamesWon + " wins";
        float cw = u.width(u.small, best) + 76;
        u.rect(104, H - 600, cw, 46, 23, Theme.a(Color.BLACK, 0.25f));
        u.wedge(132, H - 577, 11, Theme.ACCENT);
        u.text(u.small, best, 156, H - 564, Theme.MUTED, -1);

        u.defaultFocus("play");
        float y = 150;
        if (u.button("play", "PLAY", 96, y, 420, 130, Ui.HERO, u.hero)) t.startGame();
        if (u.button("custom", "CUSTOMIZE MOUSE", 96 + 420 + 32, y, 390, 96, Ui.NORMAL, u.button)) { t.screen = TrapHappy.Screen.CUSTOMIZE; u.forceFocus("name"); }
        if (u.button("how", "HOW TO PLAY", 96 + 420 + 32 + 390 + 32, y, 280, 96, Ui.NORMAL, u.button)) { t.returnTo = TrapHappy.Screen.TITLE; t.screen = TrapHappy.Screen.HOWTO; }
        if (u.button("settings", "SETTINGS", 96 + 420 + 32 + 390 + 32 + 280 + 32, y, 240, 96, Ui.NORMAL, u.button)) { t.returnTo = TrapHappy.Screen.TITLE; t.screen = TrapHappy.Screen.SETTINGS; }
        if (u.button("quit", "QUIT", W - 96 - 170, y, 170, 96, Ui.GHOST, u.button)) openModal("quit", "cancel");
        if (u.back && t.modal == null) openModal("quit", "cancel");
        u.text(u.small, "v0.2  ·  you + " + t.save.bots + " bot" + (t.save.bots == 1 ? "" : "s"), 96, 74, Theme.a(Theme.MUTED, 0.7f), -1);
        u.prompts(W - 96, 64, "A", "Select", "B", "Back");
        u.locked = false;
        if ("quit".equals(t.modal)) {
            int r = modal(W, H, "QUIT TRAP HAPPY?", "Your mouse will be saved. The contraption will miss you.", "QUIT");
            if (r == 2) Gdx.app.exit();
        }
    }

    /** Big tilted logo with the toy-box layered shadow from the mockup. */
    void logo(float x, float y, float size) {
        Ui u = u();
        float bob = MathUtils.sin(u.time * 1.6f) * 4;
        float sc = size / Theme.LOGO;
        String[] lines = {"TRAP", "HAPPY"};
        for (int i = 0; i < 2; i++) {
            float ly = y - i * 128 * sc + bob, lx = x + i * 10 * sc;
            u.textScaled(u.logo, lines[i], lx, ly - 12 * sc, Theme.INK, -1, sc, 4);
            u.textScaled(u.logo, lines[i], lx, ly - 6 * sc, Theme.PRIMARY, -1, sc, 4);
            u.textScaled(u.logo, lines[i], lx, ly, Theme.ACCENT, -1, sc, 4);
        }
    }

    void openModal(String which, String focus) { t.modal = which; u().forceFocus(focus); }

    /** Centred confirm dialog. 0 = still open, 1 = cancelled, 2 = confirmed. Cancel has default focus. */
    int modal(float W, float H, String title, String body, String action) {
        Ui u = u();
        u.rect(0, 0, W, H, 0, Theme.a(Theme.BG, 0.72f));
        float pw = 820, ph = 330, px = W / 2 - pw / 2, py = H / 2 - ph / 2;
        u.panel(px, py, pw, ph);
        u.text(u.h1, title, px + 48, py + ph - 44, Theme.TEXT, -1);
        u.textWrap(u.body, body, px + 48, py + ph - 140, pw - 96, Theme.MUTED);
        int r = 0;
        if (u.button("cancel", "CANCEL", px + pw - 48 - 240 - 24 - 240, py + 48, 240, 84, Ui.NORMAL, u.button) || u.back) r = 1;
        if (u.button("confirm", action, px + pw - 48 - 240, py + 48, 240, 84, Ui.DANGER, u.button)) r = 2;
        if (r != 0) { t.modal = null; if (r == 1) t.sfx.play("ui_back"); }
        return r;
    }

    // ================================================================ customize
    void customize(float W, float H) {
        Ui u = u();
        Save.Look l = t.save.look;
        u.grad(0, 0, W * 0.5f, H, Theme.a(Theme.BG, 0.85f), Theme.a(Theme.BG, 0));
        u.text(u.h1, "CUSTOMIZE YOUR MOUSE", 96, H - 64, Theme.TEXT, -1);
        u.text(u.body, "Player 1 · everything here is cosmetic. Dignity not included.", 100, H - 150, Theme.MUTED, -1);
        float px = 96, pw = 760, rh = 70, gap = 8, top = H - 200;
        float ph = 48 + 7 * rh + 6 * gap;
        u.panel(px, top - ph, pw, ph);
        float x = px + 24, w = pw - 48, y = top - 24 - rh;
        u.defaultFocus("name");
        l.name = u.textField("name", "Name", l.name, 14, x, y, w, rh); y -= rh + gap;
        l.fur = u.swatches("fur", "Fur", l.fur, Art.FUR, x, y, w, rh); y -= rh + gap;
        l.ears = u.stepper("ears", "Ears", l.ears, Art.EARS, x, y, w, rh); y -= rh + gap;
        l.tail = u.stepper("tail", "Tail", l.tail, Art.TAILS, x, y, w, rh); y -= rh + gap;
        l.hat = u.stepper("hat", "Hat", l.hat, Art.HATS, x, y, w, rh); y -= rh + gap;
        l.eyewear = u.stepper("eyes", "Eyewear", l.eyewear, Art.EYEWEAR, x, y, w, rh); y -= rh + gap;
        int sc = u.stepper("scream", "Scream", l.scream, Art.SCREAMS, x, y, w, rh);
        if (sc != l.scream) { l.scream = sc; t.sfx.play("scream" + sc); }
        if (u.alt) t.sfx.play("scream" + l.scream);
        if (u.button("random", "RANDOMIZE", 96, 110, 360, 84, Ui.NORMAL, u.button)) {
            l.fur = MathUtils.random(Art.FUR.length - 1); l.ears = MathUtils.random(2); l.tail = MathUtils.random(2);
            l.hat = MathUtils.random(Art.HATS.length - 1); l.eyewear = MathUtils.random(Art.EYEWEAR.length - 1); l.scream = MathUtils.random(3);
            t.sfx.play("scream" + l.scream);
        }
        boolean done = u.button("done", "DONE", 488, 110, 368, 84, Ui.HERO, u.h2) || u.back;
        String summary = Art.FUR_NAME[l.fur] + "  ·  " + Art.HATS[l.hat] + "  ·  " + Art.EYEWEAR[l.eyewear];
        float sw = u.width(u.small, summary) + 60;
        u.rect(W * 0.72f - sw / 2, 150, sw, 84, 16, Theme.a(Theme.INK, 0.72f));
        u.text(u.small, summary, W * 0.72f, 210, Theme.MUTED, 0);
        u.text(u.small, "drag or right stick to spin", W * 0.72f, 170, Theme.a(Theme.MUTED, 0.7f), 0);
        u.prompts(W - 96, 64, "Y", "Hear scream", "A", "Change", "B", "Done");
        if (done) {
            if (l.name.trim().isEmpty()) l.name = "Squeaky";
            t.save.flush();
            t.screen = TrapHappy.Screen.TITLE;
            u.forceFocus("custom");
        }
    }

    // ================================================================ settings
    private String help = "", helpTitle = "";

    void settings(float W, float H) {
        Ui u = u();
        Save s = t.save;
        u.rect(0, 0, W, H, 0, Theme.a(Theme.BG, t.returnTo == TrapHappy.Screen.PAUSE ? 0.8f : 0.55f));
        u.locked = t.modal != null;
        u.text(u.h1, "SETTINGS", 96, H - 64, Theme.TEXT, -1);
        float tx = 96;
        u.rect(tx, H - 196, 44, 38, 19, Color.valueOf("D8E3EE"));
        u.textC(u.small, u.padActive ? "LB" : "Q", tx + 22, H - 177, Theme.INK);
        tx += 56;
        for (int i = 0; i < TABS.length; i++) {
            float w = u.width(u.button, TABS[i]) + 60;
            if (u.tabLabel(TABS[i], i == settingsTab, tx, H - 206, w, 58)) settingsTab = i;
            tx += w + 12;
        }
        u.rect(tx, H - 196, 44, 38, 19, Color.valueOf("D8E3EE"));
        u.textC(u.small, u.padActive ? "RB" : "E", tx + 22, H - 177, Theme.INK);
        if (!u.locked) {
            if (u.tabPrev) { settingsTab = (settingsTab + TABS.length - 1) % TABS.length; t.sfx.play("ui_move"); u.forceFocus("none"); }
            if (u.tabNext) { settingsTab = (settingsTab + 1) % TABS.length; t.sfx.play("ui_move"); u.forceFocus("none"); }
        }
        float px = 96, pw = 1100, rh = 80, top = H - 270;
        int rows = settingsTab == 0 ? 4 : settingsTab == 1 ? 2 : settingsTab == 2 ? 5 : settingsTab == 3 ? 9 : 4;
        float ph = 48 + rows * (rh + 6) - 6;
        if (settingsTab == 3) ph = 40 + 12 * 40;
        u.panel(px, top - ph, pw, ph);
        float x = px + 24, w = pw - 48, y = top - 24 - rh;
        switch (settingsTab) {
            case 0: {
                u.defaultFocus("bots");
                s.bots = 1 + u.stepper("bots", "Bots", s.bots - 1, new String[]{"1 bot", "2 bots", "3 bots"}, x, y, w, rh); helpFor("bots", "BOTS", "How many computer mice play against you. Takes effect next game."); y -= rh + 6;
                s.botWatch = u.stepper("watch", "Bot rides", s.botWatch, new String[]{"Watch", "Fast-forward", "Skip"}, x, y, w, rh); helpFor("watch", "BOT RIDES", "Watch bot rides in real time, fast-forward them, or skip straight to the result."); y -= rh + 6;
                s.replays = u.stepper("replays", "Splat replays", s.replays, new String[]{"Every splat", "Only mine", "Off"}, x, y, w, rh); helpFor("replays", "SPLAT REPLAYS", "After a splat, an instant replay shows it again from trackside in slow motion. You can save the last frame as a photo."); y -= rh + 6;
                s.startChase = u.stepper("cam", "Ride camera", s.startChase ? 1 : 0, new String[]{"First person", "Chase"}, x, y, w, rh) == 1; helpFor("cam", "RIDE CAMERA", "Where the camera starts on your rides. Press C (or Y) during a ride to switch.");
                if (t.game != null) t.game.skipBotRides = s.botWatch == 2;
                break;
            }
            case 1: {
                u.defaultFocus("full");
                boolean fs = u.toggle("full", "Fullscreen", s.fullscreen, x, y, w, rh); helpFor("full", "FULLSCREEN", "Fill the screen at your desktop resolution."); y -= rh + 6;
                if (fs != s.fullscreen) { s.fullscreen = fs; t.applyVideo(); }
                boolean vs = u.toggle("vsync", "VSync", s.vsync, x, y, w, rh); helpFor("vsync", "VSYNC", "Lock frame rate to your monitor to stop tearing.");
                if (vs != s.vsync) { s.vsync = vs; t.applyVideo(); }
                break;
            }
            case 2: {
                u.defaultFocus("master");
                s.master = u.slider("master", "Master", s.master, x, y, w, rh); helpFor("master", "MASTER", "Overall volume."); y -= rh + 6;
                s.music = u.slider("music", "Music", s.music, x, y, w, rh); helpFor("music", "MUSIC", "Volume of the menu tune, board music and ride music. Changes apply right away."); y -= rh + 6;
                s.sfx = u.slider("sfx", "Sound effects", s.sfx, x, y, w, rh); helpFor("sfx", "SOUND EFFECTS", "Boots, bonks, splats, clangs and wind."); y -= rh + 6;
                s.ui = u.slider("uivol", "Menu sounds", s.ui, x, y, w, rh); helpFor("uivol", "MENU SOUNDS", "Clicks and blips in menus."); y -= rh + 6;
                s.screams = u.toggle("screams", "Mouse screams", s.screams, x, y, w, rh); helpFor("screams", "MOUSE SCREAMS", "Mice scream on kicks, hits and loops. Turn off for a quieter game.");
                break;
            }
            case 3: {
                String[][] keys = {{"Roll / launch / kick / buy", "Enter, Space or click"}, {"Chicken out / leave shop", "X or Backspace"},
                        {"Carve left / right", "Move the mouse, or A / D"}, {"Pump for speed", "W (uses stamina)"},
                        {"Tuck / duck", "S, Shift or Ctrl"}, {"Jump", "Hold Space to charge, release to jump"},
                        {"Spin in the air", "Mouse or A / D while airborne"}, {"Grab trick", "Hold left click (let go before landing)"},
                        {"Switch ride camera", "C"}, {"Bot rides: watch / fast / skip", "F"}, {"Save splat photo", "Y or P"}, {"Pause", "Esc"}};
                u.text(u.small, "ACTION", x + 28, top - 30, Theme.ACCENT, -1);
                u.text(u.small, "MOUSE + KEYBOARD", x + 470, top - 30, Theme.ACCENT, -1);
                for (int i = 0; i < keys.length; i++) {
                    float ry = top - 72 - i * 40;
                    u.text(u.small, keys[i][0], x + 28, ry, Theme.TEXT, -1);
                    u.text(u.small, keys[i][1], x + 470, ry, Theme.MUTED, -1);
                }
                u.defaultFocus("sens");
                s.mouseSens = u.slider("sens", "Mouse sensitivity", s.mouseSens, x, top - ph - 100, w, rh);
                helpFor("sens", "MOUSE SENSITIVITY", "How hard a mouse movement carves. Raise it if you run out of desk.");
                s.duckToggle = u.stepper("duckmode", "Duck button", s.duckToggle ? 1 : 0, new String[]{"Hold", "Toggle"}, x, top - ph - 186, w, rh) == 1;
                helpFor("duckmode", "DUCK BUTTON", "Hold to stay ducked, or press once to duck and again to stand.");
                break;
            }
            default: {
                u.defaultFocus("motion");
                s.reduceMotion = u.toggle("motion", "Reduce motion", s.reduceMotion, x, y, w, rh); helpFor("motion", "REDUCE MOTION", "Turns off slow motion, head bob and speed lines, and calms the camera."); y -= rh + 6;
                s.flashes = u.toggle("flashes", "Screen flashes", s.flashes, x, y, w, rh); helpFor("flashes", "SCREEN FLASHES", "Red flash when you get hit and white flash on photos."); y -= rh + 6;
                s.shake = u.slider("shake", "Screen shake", s.shake, x, y, w, rh); helpFor("shake", "SCREEN SHAKE", "How hard the camera shakes on hits, kicks and splats."); y -= rh + 6;
                s.screams = u.toggle("screams2", "Mouse screams", s.screams, x, y, w, rh); helpFor("screams2", "MOUSE SCREAMS", "Some screams are loud and high-pitched. Turn off if they bother you.");
            }
        }
        {
            u.panel(1260, top - 250, W - 96 - 1260, 250);
            u.text(u.small, helpTitle, 1292, top - 34, Theme.ACCENT, -1);
            u.textWrap(u.body, help, 1292, top - 74, W - 96 - 1260 - 64, Theme.MUTED);
        }
        if (u.button("reset", "RESET TO DEFAULTS", 96, 110, 360, 80, Ui.GHOST, u.small)) openModal("reset", "cancel");
        u.prompts(W - 96, 64, "LB", "Tab", "Y", "Reset", "B", "Back");
        boolean leave = u.back && t.modal == null;
        if (u.alt && t.modal == null) openModal("reset", "cancel");
        u.locked = false;
        if ("reset".equals(t.modal)) {
            int r = modal(W, H, "RESET SETTINGS?", "Volume, video, camera and accessibility go back to defaults. Your mouse and stats stay.", "RESET");
            if (r == 2) { s.resetSettings(); t.applyVideo(); t.sfx.play("ui_back"); }
        }
        if (leave) { s.flush(); t.screen = t.returnTo; u.forceFocus(t.returnTo == TrapHappy.Screen.PAUSE ? "p_settings" : "settings"); }
    }

    private void helpFor(String id, String title, String text) {
        if (u().focused(id)) { helpTitle = title; help = text; }
    }

    // ================================================================ how to play
    void howTo(float W, float H) {
        Ui u = u();
        u.rect(0, 0, W, H, 0, Theme.a(Theme.BG, 0.8f));
        u.text(u.h1, "HOW TO PLAY", 96, H - 64, Theme.TEXT, -1);
        float tx = 96;
        for (int i = 0; i < HOW_TABS.length; i++) {
            float w = u.width(u.button, HOW_TABS[i]) + 60;
            if (u.tabLabel(HOW_TABS[i], i == howPage, tx, H - 206, w, 58)) howPage = i;
            tx += w + 12;
        }
        if (u.tabPrev || u.left) { howPage = (howPage + 2) % 3; t.sfx.play("ui_move"); }
        if (u.tabNext || u.right) { howPage = (howPage + 1) % 3; t.sfx.play("ui_move"); }
        float px = 96, top = H - 270, pw = W - 192, ph = top - 230;
        u.panel(px, top - ph, pw, ph);
        String[][] pages = {
                {"Roll and hop around the 40-space loop. First mouse to " + Game.WIN_CHEESE + " cheese wins.",
                        "Cheese spaces pay 1. Build spaces add a piece to the contraption in the middle of the board and pay 1. Passing the Mouse Hole pays 2.",
                        "Launch Pads: surf the course or chicken out for -1 cheese. Finish and the cage drops on every other mouse standing in a Cage Zone: each loses 2 cheese to you.",
                        "Build spaces add a section to the course and it's yours, in your colour. Every time a rival crashes on your piece they pay you 1 cheese, and 2 more if it wipes them out.",
                        "Land on another mouse and you bump it 2 spaces back and take 1 cheese."},
                {"A giant boot kicks you off the launch tower on your cheese-slice surfboard. Kick in the green for a fast start. The course plunges off the table and spirals round the kitchen floor.",
                        "Move the mouse to carve. W pumps for speed (watch the stamina bar). S tucks you low: faster, and it gets you under the swinging boots. Hold Space to charge a jump, let go to launch.",
                        "Score points for crumbs, ramps, grinding rails, spins (mouse in the air), grabs (hold click, let go before you land) and near misses. Chain them for a x2 or x3 multiplier. Crash and the multiplier resets.",
                        "Finish = 2 cheese + 1 per " + Game.POINTS_PER_CHEESE + " points. 3 whiskers: each hit costs one. Lose them all or fall off a gap, the loop or an unrailed edge and you wipe out: half pay, lose 2 cheese, go home."},
                {"Mousetrap Card spaces draw from a 12-card deck: steal from the leader, roll again, swap places, free gear, a free build, the cat waking up on the cage zones, and a few banana peels.",
                        "Cheese Shop spaces sell one item per visit, kept until your next ride:",
                        "Crash Helmet (2): +1 whisker.   Axle Grease (2): 20% faster kick.   Parachute (3): fall off the track and float down, keeping your cheese and your space.   Cheese Magnet (4): your next survived ride pays double.",
                        "Butterfingers drops 2 of your cheese on the space. The next mouse to land there picks it up."}};
        float y = top - 40;
        for (String para : pages[howPage]) {
            u.textWrap(u.body, para, px + 40, y, pw - 80, Theme.TEXT);
            y -= 34 * (1 + (int) (u.width(u.body, para) / (pw - 80))) + 26;
        }
        u.defaultFocus("howback");
        boolean back = u.button("howback", "BACK", 96, 110, 240, 80, Ui.NORMAL, u.button) || u.back;
        u.prompts(W - 96, 64, "LB", "Page", "B", "Back");
        if (back) { t.screen = t.returnTo; u.forceFocus(t.returnTo == TrapHappy.Screen.PAUSE ? "p_how" : "how"); }
    }

    // ================================================================ pause
    void pause(float W, float H) {
        Ui u = u();
        u.rect(0, 0, W, H, 0, Theme.a(Theme.BG, 0.72f));
        u.locked = t.modal != null;
        float pw = 640, ph = 560, px = W / 2 - pw / 2, py = H / 2 - ph / 2;
        u.panel(px, py, pw, ph);
        u.text(u.h1, "PAUSED", W / 2, py + ph - 44, Theme.TEXT, 0);
        u.defaultFocus("resume");
        float bx = px + 60, bw = pw - 120;
        boolean resume = u.button("resume", "RESUME", bx, py + ph - 230, bw, 100, Ui.HERO, u.h2);
        if (u.button("p_settings", "SETTINGS", bx, py + ph - 340, bw, 80, Ui.NORMAL, u.button)) { t.returnTo = TrapHappy.Screen.PAUSE; t.screen = TrapHappy.Screen.SETTINGS; }
        if (u.button("p_how", "HOW TO PLAY", bx, py + ph - 440, bw, 80, Ui.NORMAL, u.button)) { t.returnTo = TrapHappy.Screen.PAUSE; t.screen = TrapHappy.Screen.HOWTO; }
        if (u.button("p_quit", "QUIT TO MENU", bx, py + 40, bw, 80, Ui.GHOST, u.button)) openModal("leave", "cancel");
        if ((u.back) && t.modal == null) resume = true;
        u.prompts(W - 96, 64, "A", "Select", "B", "Resume");
        u.locked = false;
        if (resume && t.modal == null) { t.screen = TrapHappy.Screen.GAME; t.sfx.play("ui_back"); }
        if ("leave".equals(t.modal)) {
            int r = modal(W, H, "QUIT TO MENU?", "This game ends here. Cheese does not carry over.", "QUIT");
            if (r == 2) t.toTitle();
        }
    }

    // ================================================================ HUD
    void hud(Game g, float W, float H) {
        Ui u = u();
        boolean ride = g.phase == Game.RIDING || g.phase == Game.LAUNCHING || g.phase == Game.RIDE_OVER;
        if (t.flash > 0 && t.save.flashes) u.rect(0, 0, W, H, 0, new Color(1, 0.2f, 0.25f, t.flash * 0.35f));
        if (t.replay.playing) { replayOverlay(g, W, H); return; }
        if (!ride || g.phase == Game.RIDE_OVER && g.ride.splat) boardHud(g, W, H);
        else rideHud(g, W, H);
        banners(W, H);
        if (g.phase == Game.GAME_OVER && g.phaseT > 1.2f) results(g, W, H);
    }

    private void boardHud(Game g, float W, float H) {
        Ui u = u();
        Game.Player cur = g.current();
        boolean me = !cur.bot && g.turn == 0;
        // players panel
        float pw = 470, rowH = 56, ph = 74 + g.players.size() * rowH;
        float px = 64, py = H - 56 - ph;
        u.panel(px, py, pw, ph);
        u.text(u.small, "ROUND " + g.round + "  ·  FIRST TO " + Game.WIN_CHEESE, px + 24, py + ph - 20, Theme.SECONDARY, -1);
        for (int i = 0; i < g.players.size(); i++) {
            Game.Player p = g.players.get(i);
            float ry = py + ph - 68 - i * rowH - rowH / 2 + 6;
            if (i == g.turn) { u.rect(px + 14, ry - 24, pw - 28, 50, 10, Theme.a(Color.BLACK, 0.25f)); u.ring(px + 14, ry - 24, pw - 28, 50, 10, 3, Theme.ACCENT); }
            u.circle(px + 42, ry + 1, 11, Art.PLAYER[i % 4]);
            u.text(u.body, p.name, px + 64, ry + 14, i == g.turn ? Theme.TEXT : Theme.MUTED, -1);
            float ix = px + 64 + u.width(u.body, p.name) + 18;
            for (int it = 0; it < Game.ITEMS; it++) if (p.items[it]) { u.circle(ix + 13, ry + 1, 13, ITEM_COL[it]); u.textC(u.small, ITEM_LETTER[it], ix + 13, ry + 1, Theme.INK); ix += 32; }
            int owned = 0;
            for (int q = 0; q < g.pieceCount; q++) if (g.pieceOwner[q] == p.id) owned++;
            if (owned > 0) { u.rect(px + pw - 150, ry - 15, 54, 32, 10, Art.PLAYER[i % 4]); u.textC(u.small, owned + "pc", px + pw - 123, ry + 1, Theme.INK); }
            u.wedge(px + pw - 74, ry, 10, Theme.ACCENT);
            u.text(u.body, "" + p.cheese, px + pw - 30, ry + 14, Theme.TEXT, 1);
        }
        u.rect(px, py - 62, u.width(u.small, "Contraption " + g.pieceCount + "/" + Game.MAX_PIECES + "  ·  a ride pays " + g.rideReward()) + 36, 44, 12, Theme.a(Theme.INK, 0.72f));
        u.text(u.small, "Contraption " + g.pieceCount + "/" + Game.MAX_PIECES + "  ·  a ride pays " + g.rideReward(), px + 18, py - 28, Theme.TEXT, -1);

        // landed-on panel
        int st = g.spaces[cur.pos];
        float lw = 470, lh = 196, lx = W - 64 - lw, ly = H - 56 - lh;
        u.panel(lx, ly, lw, lh);
        u.text(u.small, me ? "YOU LANDED ON" : cur.name.toUpperCase() + " IS ON", lx + 28, ly + lh - 22, Theme.ACCENT, -1);
        u.text(u.h2, Game.SPACE_NAME[st].toUpperCase(), lx + 28, ly + lh - 62, Theme.TEXT, -1);
        u.textWrap(u.small, Game.SPACE_TEXT[st], lx + 28, ly + lh - 118, lw - 56, Theme.MUTED);

        // dice
        if (t.dieT < 4) {
            float k = Math.min(1, t.dieT / 0.25f);
            u.rect(96, 150 - 8, 110, 110, 20, Theme.INK);
            u.rect(96, 150 + (1 - k) * 30, 110, 110, 20, Color.WHITE);
            u.textC(u.huge, "" + t.dieVal, 151, 205 + (1 - k) * 30, Theme.INK);
        }

        // phase buttons
        if (me && g.phase == Game.ROLL && !g.rolled) {
            u.defaultFocus("roll");
            if (u.button("roll", "ROLL", W - 96 - 340, 140, 340, 120, Ui.HERO, u.hero)) g.inputs[0].presses |= Input.CONFIRM;
            u.prompts(W - 96, 64, "A", "Roll", "START", "Pause");
        } else if (me && g.phase == Game.DECIDE) {
            u.defaultFocus("launch");
            if (u.button("chicken", "CHICKEN OUT", W - 96 - 340 - 28 - 270, 140, 270, 92, Ui.NORMAL, u.button)) g.inputs[0].presses |= Input.DECLINE;
            if (u.button("launch", "LAUNCH!", W - 96 - 340, 140, 340, 120, Ui.HERO, u.hero)) g.inputs[0].presses |= Input.CONFIRM;
            int rivals = 0;
            for (int q = 0; q < g.pieceCount; q++) if (g.pieceOwner[q] != cur.id) rivals++;
            String info = "Finish: " + Game.FINISH_BONUS + " + 1 cheese per " + Game.POINTS_PER_CHEESE + " points" + (cur.items[Game.MAGNET] ? " (x2)" : "") + "  ·  wipeout: half pay, -" + Game.SPLAT_LOSS + ", home  ·  chicken: -" + Game.CHICKEN_LOSS;
            float iw = u.width(u.small, info) + 40;
            u.rect(W - 96 - iw, 276, iw, 80, 12, Theme.a(Theme.INK, 0.8f));
            u.text(u.small, info, W - 116, 342, Theme.TEXT, 1);
            u.text(u.small, rivals + " of " + g.pieceCount + " pieces belong to rivals: every crash on one pays its owner", W - 116, 304, Theme.ACCENT, 1);
            u.prompts(W - 96, 64, "A", "Launch", "X", "Chicken out", "START", "Pause");
        } else if (g.phase == Game.CARD_SHOW) {
            card(g, W, H, me);
        } else if (g.phase == Game.SHOPPING) {
            shop(g, W, H, me);
        } else if (cur.bot) {
            u.prompts(W - 96, 64, "F", new String[]{"Bots: watch", "Bots: fast", "Bots: skip"}[t.save.botWatch], "START", "Pause");
        }
    }

    static final String[] ITEM_LETTER = {"H", "G", "P", "M"};
    static final Color[] ITEM_COL = {Color.valueOf("FF5A6A"), Color.valueOf("7AC7FF"), Color.valueOf("F7C548"), Color.valueOf("4FD17A")};

    private void card(Game g, float W, float H, boolean me) {
        Ui u = u();
        float k = Interpolation.swingOut.apply(Math.min(1, g.phaseT / 0.35f));
        float cw = 560 * k, ch = 640, cx = W / 2 - cw / 2, cy = H / 2 - ch / 2 + 20;
        u.rect(cx, cy - 12, cw, ch, 24, Theme.INK);
        u.rect(cx, cy, cw, ch, 24, Theme.PURPLE);
        if (k < 0.6f) return;
        u.rect(cx + 24, cy + 24, cw - 48, ch - 48, 16, Color.valueOf("FFF7E8"));
        u.text(u.small, "MOUSETRAP CARD", W / 2, cy + ch - 56, Theme.PURPLE, 0);
        u.textFit(u.hero, Game.CARD_NAME[g.lastCard].toUpperCase(), W / 2, cy + ch - 150, cw - 100, Theme.INK);
        u.textWrap(u.body, Game.CARD_TEXT[g.lastCard], cx + 64, cy + ch / 2 + 20, cw - 128, Theme.INK);
        u.text(u.small, "drawn by " + g.current().name, W / 2, cy + 80, Theme.a(Theme.INK, 0.6f), 0);
        if (me) {
            u.defaultFocus("cardok");
            if (u.button("cardok", "OK", W / 2 - 120, cy - 130, 240, 84, Ui.HERO, u.button)) g.inputs[0].presses |= Input.CONFIRM;
        }
    }

    private void shop(Game g, float W, float H, boolean me) {
        Ui u = u();
        Game.Player p = g.current();
        u.rect(0, 0, W, H, 0, Theme.a(Theme.BG, 0.6f));
        float pw = 1420, ph = 640, px = W / 2 - pw / 2, py = H / 2 - ph / 2;
        u.panel(px, py, pw, ph);
        u.text(u.h1, "CHEESE SHOP", px + 48, py + ph - 40, Theme.TEXT, -1);
        u.text(u.body, (me ? "You have " : p.name + " has ") + p.cheese + " cheese  ·  one item per visit  ·  items last until your next ride", px + 52, py + ph - 124, Theme.MUTED, -1);
        float tw = 300, th = 330, gap = (pw - 96 - 4 * tw) / 3, ty = py + 130;
        if (me) u.defaultFocus("item" + g.shopSel);
        for (int i = 0; i < Game.ITEMS; i++) {
            float tx = px + 48 + i * (tw + gap);
            boolean owned = p.items[i], afford = p.cheese >= Game.ITEM_COST[i];
            Color fill = owned ? Theme.a(Theme.SUCCESS, 0.35f) : afford ? Theme.SURFACE : Theme.a(Theme.SURFACE, 0.5f);
            boolean act;
            if (me) {
                act = u.tile("item" + i, tx, ty, tw, th, fill);
                if (u.focused("item" + i) && g.shopSel != i) g.shopSel = i;
            } else {
                act = false;
                u.rect(tx, ty - 8, tw, th, Theme.R, Theme.INK);
                u.rect(tx, ty, tw, th, Theme.R, fill);
                if (g.shopSel == i && g.phaseT > 0.5f) u.ring(tx - 5, ty - 5, tw + 10, th + 10, Theme.R + 5, 5, Theme.ACCENT);
            }
            u.circle(tx + tw / 2, ty + th - 64, 34, ITEM_COL[i]);
            u.textC(u.h2, ITEM_LETTER[i], tx + tw / 2, ty + th - 64, Theme.INK);
            u.textC(u.button, Game.ITEM_NAME[i].toUpperCase(), tx + tw / 2, ty + th - 136, Theme.TEXT);
            u.textWrap(u.small, Game.ITEM_TEXT[i], tx + 24, ty + th - 170, tw - 48, Theme.MUTED);
            String price = owned ? "OWNED" : Game.ITEM_COST[i] + " CHEESE";
            u.rect(tx + 24, ty + 20, tw - 48, 44, 22, owned ? Theme.SUCCESS : afford ? Theme.ACCENT : Theme.a(Color.BLACK, 0.3f));
            u.textC(u.small, price, tx + tw / 2, ty + 42, owned || afford ? Theme.INK : Theme.MUTED);
            if (act) g.inputs[0].presses |= Input.CONFIRM;
        }
        if (me) {
            if (u.button("leave", "LEAVE", px + pw - 48 - 220, py + 34, 220, 72, Ui.GHOST, u.button)) g.inputs[0].presses |= Input.DECLINE;
            u.prompts(W - 96, 40, "A", "Buy", "X", "Leave");
        }
    }

    private void rideHud(Game g, float W, float H) {
        Ui u = u();
        Game.Ride r = g.ride;
        Game.Player cur = g.current();
        if (g.phase == Game.LAUNCHING) {
            float bw = 760, bx = W / 2 - bw / 2, by = 150;
            u.text(u.h1, cur.bot ? cur.name.toUpperCase() + " IS LAUNCHING" : "KICK POWER", W / 2, 360, Theme.TEXT, 0);
            u.panel(bx - 30, by - 30, bw + 60, 120);
            u.rect(bx, by + 20, bw, 34, 17, Theme.a(Color.BLACK, 0.35f));
            u.rect(bx + bw * 0.85f, by + 20, bw * 0.15f, 34, 8, Theme.SUCCESS);
            u.rect(bx, by + 20, Math.max(34, bw * r.meter), 34, 17, Theme.PRIMARY);
            if (cur.items[Game.GREASE]) u.text(u.small, "AXLE GREASE: +20% kick", W / 2, by + 80, Theme.SECONDARY, 0);
            if (!cur.bot) u.prompts(W / 2 + 160, 70, "A", "Kick  ·  green = perfect");
            return;
        }
        // progress + who built this section
        Track tr = g.track;
        int segIdx = tr.segIndex(r.s);
        Track.Seg sg = tr.segs.get(segIdx);
        float pw = 620, ph = 104, px = 64, py = H - 56 - ph;
        u.panel(px, py, pw, ph);
        String owner = sg.owner >= 0 ? g.players.get(sg.owner).name + "'s " : "";
        u.text(u.small, (segIdx + 1) + " / " + tr.segs.size() + "  ·  " + (owner + Track.NAMES[sg.type]).toUpperCase(), px + 24, py + ph - 18, sg.owner >= 0 ? Art.PLAYER[sg.owner % 4] : Theme.MUTED, -1);
        u.text(u.small, "CAGE", px + pw - 24, py + ph - 18, Theme.MUTED, 1);
        float prog = MathUtils.clamp(r.s / tr.length, 0, 1);
        u.rect(px + 24, py + 24, pw - 48, 16, 8, Theme.a(Color.BLACK, 0.3f));
        for (Track.Seg q : tr.segs) if (q.owner >= 0) u.rect(px + 24 + (pw - 48) * q.s0 / tr.length, py + 24, (pw - 48) * (q.s1 - q.s0) / tr.length, 16, 4, Theme.a(Art.PLAYER[q.owner % 4], 0.55f));
        u.rect(px + 24, py + 24, Math.max(16, (pw - 48) * prog), 16, 8, Theme.ACCENT);
        u.circle(px + 24 + (pw - 48) * prog, py + 32, 19, Theme.INK);
        u.circle(px + 24 + (pw - 48) * prog, py + 32, 14, Art.FUR[t.looks[g.turn].fur]);
        // score + combo
        u.textC(u.huge, "" + r.points, W / 2, H - 100, Theme.TEXT);
        if (r.mult() > 1) {
            float bx = W / 2 + u.width(u.huge, "" + r.points) / 2 + 20;
            u.rect(bx, H - 128, 84, 56, 14, Theme.PRIMARY);
            u.textC(u.h2, "x" + r.mult(), bx + 42, H - 100, Theme.TEXT);
        }
        String stats = r.crumbs + (r.crumbs == 1 ? " crumb" : " crumbs") + "  ·  " + r.tricks + (r.tricks == 1 ? " trick" : " tricks") + "  ·  " + r.nearMisses + (r.nearMisses == 1 ? " near miss" : " near misses");
        float sw = u.width(u.small, stats) + 40;
        u.rect(W / 2 - sw / 2, H - 196, sw, 44, 22, Theme.a(Theme.INK, 0.7f));
        u.text(u.small, stats, W / 2, H - 166, Theme.TEXT, 0);
        // whiskers + stamina
        float ww = 320, wx = W - 64 - ww, wy = H - 56 - 120;
        u.panel(wx, wy, ww, 120);
        u.text(u.small, "WHISKERS", wx + 24, wy + 96, Theme.MUTED, -1);
        for (int i = 0; i < r.maxHits; i++) {
            boolean alive = i < r.maxHits - r.hits;
            float cx = wx + ww - 40 - i * 44, cy = wy + 84;
            Color c = alive ? (i >= Game.WHISKERS ? Theme.SECONDARY : Theme.TEXT) : Theme.a(Theme.MUTED, 0.25f);
            for (int k = -1; k <= 1; k++) u.line(cx - 16, cy + k * 9 - k * 3, cx + 16, cy + k * 9 + k * 3, 4, c);
        }
        u.text(u.small, "PUMP", wx + 24, wy + 42, Theme.MUTED, -1);
        u.rect(wx + 100, wy + 22, ww - 124, 16, 8, Theme.a(Color.BLACK, 0.3f));
        u.rect(wx + 100, wy + 22, Math.max(16, (ww - 124) * r.stamina), 16, 8, r.pumping ? Theme.ACCENT : Theme.SUCCESS);
        // speedometer
        float cx = W - 210, cy = 230;
        u.circle(cx, cy, 136, Theme.INK);
        u.circle(cx, cy, 128, Theme.a(Theme.INK, 0.75f));
        float frac = MathUtils.clamp(r.v / 35f, 0, 1);
        for (int k = 0; k < 40; k++) {
            float a = MathUtils.degreesToRadians * (220 - k * 6.5f);
            Color c = k < 40 * frac ? Theme.ACCENT : Theme.a(Theme.MUTED, 0.15f);
            u.line(cx + MathUtils.cos(a) * 100, cy + MathUtils.sin(a) * 100, cx + MathUtils.cos(a) * 118, cy + MathUtils.sin(a) * 118, 7, c);
        }
        u.textC(u.huge, "" + Math.round(r.v * 2), cx, cy + 14, Theme.TEXT);
        u.text(u.small, "SQUEAKS/S", cx, cy - 52, Theme.MUTED, 0);
        if (r.crouch) u.text(u.small, "TUCKED", cx, cy - 84, Theme.SECONDARY, 0);
        // jump charge
        if (r.charge > 0.02f && !r.airborne()) {
            u.rect(W / 2 - 120, H * 0.3f, 240, 18, 9, Theme.a(Color.BLACK, 0.4f));
            u.rect(W / 2 - 120, H * 0.3f, 240 * r.charge, 18, 9, Theme.ACCENT);
            u.text(u.small, "JUMP CHARGE", W / 2, H * 0.3f + 48, Theme.TEXT, 0);
        }
        // air spin readout
        if (r.airborne() && Math.abs(r.spin) > 60) u.textC(u.h1, Math.round(Math.abs(r.spin) / 10f) * 10 + "°", W / 2, H * 0.36f, Theme.SECONDARY);
        // warnings
        if (t.warnT > 0 && t.warnKind >= 0 && g.phase == Game.RIDING) {
            float pop = 1 + 0.25f * Math.max(0, (t.warnT - 0.9f) * 5);
            u.textScaled(u.huge, Track.WARN[t.warnKind], W / 2, H * 0.68f, Theme.ACCENT, 0, pop, 0);
        }
        // popups (tricks, near misses, crumbs)
        for (TrapHappy.Popup p : t.popups) {
            float a = Math.min(1, (p.life - p.t) * 3);
            u.textScaled(p.big ? u.h1 : u.h2, p.text, W / 2 + p.x, H * 0.42f + p.t * 90, Theme.a(p.color, a), 0, p.big ? 1 + Math.max(0, 0.3f - p.t) : 1, 0);
        }
        if (!cur.bot && g.turn == 0) u.promptsLeft(64, 64, "MOUSE", "Carve", "W", "Pump", "S", "Tuck/duck", "SPACE", "Hold+release jump", "CLICK", "Grab", "C", "Camera");
        else u.promptsLeft(64, 64, "F", cur.name + " is riding  ·  watch / fast / skip");
    }

    private void banners(float W, float H) {
        Ui u = u();
        for (TrapHappy.Banner b : t.banners) {
            float a = Math.min(1, Math.min(b.t * 6, (b.life - b.t) * 4));
            float pop = 1 + 0.3f * Math.max(0, 1 - b.t * 6);
            float y = b.size == 0 ? H * 0.62f : b.size == 1 ? H * 0.42f : H * 0.52f;
            u.textScaled(b.size == 0 ? u.huge : b.size == 1 ? u.h1 : u.h2, b.text, W / 2, y, Theme.a(b.color, a), 0, pop, 0);
            if (b.sub != null) u.text(u.body, b.sub, W / 2, y - (b.size == 0 ? 130 : 84), Theme.a(Theme.TEXT, a), 0);
        }
        if (t.toastT > 0) {
            float a = Math.min(1, t.toastT * 3);
            float tw = u.width(u.small, t.toast) + 60;
            u.rect(W - 64 - tw, H - 300, tw, 50, 12, Theme.a(Theme.INK, 0.9f * a));
            u.rect(W - 64 - tw, H - 300, 8, 50, 4, Theme.a(Theme.SUCCESS, a));
            u.text(u.small, t.toast, W - 64 - tw + 30, H - 262, Theme.a(Theme.TEXT, a), -1);
        }
    }

    // ================================================================ replay
    private void replayOverlay(Game g, float W, float H) {
        Ui u = u();
        Replay rp = t.replay;
        float bar = 96;
        u.rect(0, H - bar, W, bar, 0, Color.BLACK);
        u.rect(0, 0, W, bar, 0, Color.BLACK);
        if ((u.time % 1f) < 0.6f) u.circle(80, H - bar / 2, 13, Theme.DANGER);
        u.text(u.h2, "INSTANT REPLAY", 108, H - bar / 2 + 18, Theme.TEXT, -1);
        u.text(u.body, rp.frozen ? "FREEZE FRAME" : String.format("%.2fx", rp.speed * (Math.abs(rp.playT - rp.get(rp.splatAt).clock) < 0.5f ? 0.5f : 1)), W - 64, H - bar / 2 + 14, Theme.MUTED, 1);
        u.text(u.button, rp.caption, 64, bar / 2 + 16, Theme.ACCENT, -1);
        u.text(u.body, rp.subCaption, 64 + u.width(u.button, rp.caption) + 24, bar / 2 + 13, Theme.MUTED, -1);
        if (rp.frozen) {
            float k = Math.max(0, 1 - rp.freezeT * 2.5f);
            if (k > 0 && t.save.flashes) u.rect(0, bar, W, H - 2 * bar, 0, new Color(1, 1, 1, k * 0.8f));
            u.textScaled(u.huge, "SPLAT CAM", W / 2, H / 2 + 250, Theme.ACCENT, 0, 1, -3);
            boolean mine = !g.players.get(rp.rider).bot;
            if (mine) {
                u.defaultFocus("rp_go");
                if (u.button("rp_photo", "SAVE PHOTO", W / 2 - 300 - 14, bar + 40, 300, 84, Ui.NORMAL, u.button) || u.alt) t.photoRequested = true;
                if (u.button("rp_go", "CONTINUE", W / 2 + 14, bar + 40, 300, 84, Ui.HERO, u.button)) t.endReplay();
            }
        }
        u.prompts(W - 64, bar / 2, "Y", "Save photo", "A", rp.frozen ? "Continue" : "Skip");
    }

    // ================================================================ results
    private void results(Game g, float W, float H) {
        Ui u = u();
        u.rect(0, 0, W, H, 0, Theme.a(Theme.BG, 0.6f));
        Game.Player w = g.players.get(g.winner);
        float pw = 1100, ph = 640, px = W / 2 - pw / 2, py = H / 2 - ph / 2 - 30;
        u.panel(px, py, pw, ph);
        u.text(u.h1, w.bot ? w.name.toUpperCase() + " WINS" : "YOU WIN!", px + 48, py + ph - 40, Theme.ACCENT, -1);
        u.text(u.body, "after " + g.round + (g.round == 1 ? " round" : " rounds") + " and a " + g.pieceCount + "-piece contraption", px + 52, py + ph - 124, Theme.MUTED, -1);
        String[] head = {"MOUSE", "CHEESE", "RIDES", "SURVIVED", "BEST RUN", "TOLLS"};
        float[] cols = {px + 52, px + 430, px + 590, px + 730, px + 890, px + 1010};
        for (int i = 0; i < head.length; i++) u.text(u.small, head[i], cols[i], py + ph - 180, Theme.SECONDARY, i == 0 ? -1 : 0);
        java.util.List<Game.Player> order = new java.util.ArrayList<>(g.players);
        order.sort((a, b) -> b.cheese - a.cheese);
        for (int i = 0; i < order.size(); i++) {
            Game.Player p = order.get(i);
            float ry = py + ph - 234 - i * 58;
            u.circle(cols[0] + 10, ry - 12, 10, Art.PLAYER[p.id % 4]);
            u.text(u.body, (i + 1) + ".  " + p.name, cols[0] + 32, ry, p == w ? Theme.ACCENT : Theme.TEXT, -1);
            String[] vals = {"" + p.cheese, "" + p.rides, "" + p.survived, "" + p.bestScore, "" + p.tollsEarned};
            for (int k = 0; k < vals.length; k++) u.text(u.body, vals[k], cols[k + 1], ry, Theme.TEXT, 0);
        }
        u.defaultFocus("again");
        if (u.button("menu", "MAIN MENU", px + pw - 48 - 340 - 24 - 260, py + 40, 260, 84, Ui.NORMAL, u.button)) t.toTitle();
        if (u.button("again", "PLAY AGAIN", px + pw - 48 - 340, py + 40, 340, 100, Ui.HERO, u.h2)) t.startGame();
    }
}
