package com.saedarm.traphappy;

import com.badlogic.gdx.math.Vector3;

/**
 * Records what the screen showed during a ride (one frame per render) so a splat can be
 * played back from other angles. Presentation only: the rules are paused while it plays.
 */
public final class Replay {
    public static final int CAP = 60 * 10;

    public static final class Frame {
        public float clock, time, s, x, th, spin, rt, h, v, ragAngle, ragSquash, kickAnim;
        public boolean ducking, grab, splat, ragLanded;
        public final Vector3 ragPos = new Vector3(), ragAxis = new Vector3();
    }

    private final Frame[] buf = new Frame[CAP];
    private int head, count;
    private float clock;
    /** Index (into the recording, oldest = 0) of the splat and of the impact. */
    public int splatAt = -1, impactAt = -1;

    // playback
    public boolean playing, frozen;
    public float playT, freezeT;
    public int startIdx, endIdx;
    public float speed = 0.45f;
    public String caption = "", subCaption = "";
    public int rider = -1;

    public Replay() { for (int i = 0; i < CAP; i++) buf[i] = new Frame(); }

    public void clear() { head = 0; count = 0; clock = 0; splatAt = -1; impactAt = -1; playing = false; frozen = false; }

    public Frame record(float dt) {
        clock += dt;
        Frame f = buf[head];
        head = (head + 1) % CAP;
        if (count < CAP) count++;
        else { if (splatAt >= 0) splatAt--; if (impactAt >= 0) impactAt--; }
        f.clock = clock;
        return f;
    }

    public int size() { return count; }

    public Frame get(int i) { return buf[(head - count + i + CAP * 2) % CAP]; }

    public void markSplat() { splatAt = count - 1; }
    public void markImpact() { impactAt = count - 1; }

    /** Start playback from 2.4 s before the splat to 0.7 s after the impact. */
    public boolean start() {
        if (splatAt < 0 || count < 10) return false;
        float t0 = get(splatAt).clock - 2.4f;
        startIdx = 0;
        while (startIdx < splatAt && get(startIdx).clock < t0) startIdx++;
        int end = impactAt >= 0 ? impactAt : count - 1;
        float t1 = get(end).clock + 0.7f;
        endIdx = end;
        while (endIdx < count - 1 && get(endIdx).clock < t1) endIdx++;
        playT = get(startIdx).clock;
        playing = true; frozen = false; freezeT = 0;
        return true;
    }

    /** Advance playback; returns the frame to show. */
    public Frame step(float dt) {
        if (!frozen) {
            float sp = speed;
            // extra slow right around the splat
            float ts = get(splatAt).clock;
            if (Math.abs(playT - ts) < 0.5f) sp *= 0.5f;
            playT += dt * sp;
            if (playT >= get(endIdx).clock) { playT = get(endIdx).clock; frozen = true; }
        } else freezeT += dt;
        int i = startIdx;
        while (i < endIdx && get(i + 1).clock <= playT) i++;
        return get(i);
    }

    /** True once playback has passed the splat moment (switch to the second camera). */
    public boolean afterSplat() { return playT >= get(splatAt).clock; }

    public void skipToEnd() { playT = get(endIdx).clock; frozen = true; freezeT = 0; }

    public void stop() { playing = false; frozen = false; }
}
