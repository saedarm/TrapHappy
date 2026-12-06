package com.saedarm.traphappy;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.ObjectLongMap;
import com.badlogic.gdx.utils.ObjectMap;

/** Sound effects with repeat throttling, a looping wind sound, and crossfading music. Survives no audio device. */
public final class Sfx implements Disposable {
    static final String[] NAMES = {"kick", "whoosh", "wind", "clack", "jump", "land", "duck", "lane", "hit", "splat", "splash",
            "boost", "loop", "warn", "finish", "cage", "cheese", "lose", "dice", "hop", "build", "slide", "trapdoor", "chicken",
            "win", "marble", "gear", "card", "buy", "bump", "rewind", "shutter", "scream0", "scream1", "scream2", "scream3", "ui_move", "ui_select", "ui_back", "ui_error"};
    static final String[] SONGS = {"menu", "board", "ride"};

    private final ObjectMap<String, Sound> sounds = new ObjectMap<>();
    private final ObjectLongMap<String> last = new ObjectLongMap<>();
    private final Music[] songs = new Music[SONGS.length];
    private final float[] songVol = new float[SONGS.length];
    private int want = -1;
    private long windId = -1;
    private final Save save;

    public Sfx(Save save) {
        this.save = save;
        for (String n : NAMES) {
            try { sounds.put(n, Gdx.audio.newSound(Gdx.files.internal("sfx/" + n + ".wav"))); } catch (Exception ignored) { }
        }
        for (int i = 0; i < SONGS.length; i++) {
            try { songs[i] = Gdx.audio.newMusic(Gdx.files.internal("music/" + SONGS[i] + ".wav")); songs[i].setLooping(true); songs[i].setVolume(0); } catch (Exception ignored) { }
        }
    }

    public void play(String name) { play(name, 1, 1, 0); }

    public void play(String name, float vol, float pitch, float pan) {
        Sound s = sounds.get(name);
        if (s == null) return;
        long now = System.currentTimeMillis();
        if (now - last.get(name, 0) < 40) return;
        last.put(name, now);
        float base = save.master * (name.startsWith("ui_") ? save.ui : save.sfx);
        try { s.play(MathUtils.clamp(vol * base, 0, 1), pitch * MathUtils.random(0.97f, 1.03f), pan); } catch (Exception ignored) { }
    }

    /** Wind loop whose volume and pitch follow ride speed; speed 0 = silent. */
    public void wind(float speed) {
        Sound s = sounds.get("wind");
        if (s == null) return;
        try {
            if (speed <= 0) { if (windId != -1) { s.stop(windId); windId = -1; } return; }
            if (windId == -1) windId = s.loop(0);
            s.setVolume(windId, MathUtils.clamp(speed / 30f, 0.05f, 0.8f) * save.sfx * save.master);
            s.setPitch(windId, MathUtils.clamp(0.7f + speed / 30f, 0.7f, 1.8f));
        } catch (Exception ignored) { }
    }

    /** 0 menu, 1 board, 2 ride, -1 none. Crossfades over about half a second. */
    public void music(int which) { want = which; }

    public void update(float dt) {
        for (int i = 0; i < songs.length; i++) {
            Music m = songs[i];
            if (m == null) continue;
            float target = i == want ? 1 : 0;
            songVol[i] = songVol[i] < target ? Math.min(target, songVol[i] + dt * 2f) : Math.max(target, songVol[i] - dt * 2f);
            try {
                m.setVolume(songVol[i] * save.music * save.master * 0.7f);
                if (songVol[i] > 0 && !m.isPlaying()) m.play();
                if (songVol[i] == 0 && m.isPlaying()) m.pause();
            } catch (Exception ignored) { }
        }
    }

    @Override public void dispose() {
        for (Sound s : sounds.values()) s.dispose();
        for (Music m : songs) if (m != null) m.dispose();
    }
}
