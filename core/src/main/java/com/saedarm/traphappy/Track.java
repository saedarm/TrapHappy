package com.saedarm.traphappy;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The surf course. Launches off the tower on the board, plunges off the table edge and spirals
 * round the kitchen floor. A base course (launch, countertop run, cereal slalom, cage) is always
 * there; every built contraption piece adds its own section in the middle.
 * Sampled every STEP units: position, forward/up/right frame, half-width, curbs, holes, water.
 * Plain Java, no gdx, so the headless sim can use it.
 */
public final class Track {
    // ---------------------------------------------------------------- sections
    public static final int LAUNCH = 0, DROP = 1, LOOP = 2, CORKSCREW = 3, STAIRS = 4, BOOT = 5, GAP = 6, GEARS = 7,
            BATHTUB = 8, MARBLES = 9, DIVE = 10, TRAPS = 11, BOWLING = 12, COUNTER = 13, CEREAL = 14, CAGE = 15;
    public static final String[] NAMES = {"Launch Plunge", "Big Drop", "Loop-the-Loop", "Corkscrew", "Marble Stairs",
            "Swinging Boots", "Gap Jump", "Gear Grinder", "Bathtub Dive", "Marble Alley", "Diving Board", "Mousetrap Field",
            "Bowling Ball Chute", "Countertop Run", "Cereal Slalom", "The Cage"};
    /** The 12 pieces Build spaces add, one of each, in shuffled order. */
    public static final int[] BUILDABLE = {DROP, LOOP, CORKSCREW, STAIRS, BOOT, GAP, GEARS, BATHTUB, MARBLES, DIVE, TRAPS, BOWLING};

    public static final float STEP = 0.5f;
    public static final float FLOOR_Y = -39.4f, TABLE_Y = 0.6f;
    public static final float HW = 5.5f;
    public static final float LOOP_R = 5f;
    public static final float START_X = -17f, START_Y = 30f, START_Z = 16f;

    // ---------------------------------------------------------------- features
    public static final int CRUMB = 0, RAMP = 1, RAIL = 2, BLOCK = 3, LOW = 4, HIGH = 5, TRAP = 6, HOLE = 7, BOOST = 8;
    public static final int STATIC = 0, SWEEP = 1, ROLL = 2;
    /** What a feature looks like (the renderer picks a model by this). */
    public static final int V_CRUMB = 0, V_RAMP = 1, V_RAIL = 2, V_CEREAL = 3, V_MARBLE = 4, V_GEAR = 5, V_BOOT = 6, V_TRAP = 7,
            V_BALL = 8, V_DUCK = 9, V_SPRING = 10, V_HOLE = 11, V_PEPPER = 12;
    public static final String[] WARN = {"", "RAMP", "RAIL", "DODGE!", "JUMP!", "DUCK!", "MOUSETRAP!", "JUMP THE GAP!", "TUCK FOR THE LOOP!"};

    public static final class Feature {
        public int kind, motion, vis, seg, owner = -1;
        /** Centre along the track, lateral offset, half-length along, half-width across. */
        public float s, x, ls, lx;
        /** Height of the top (LOW/BLOCK/TRAP), underside (HIGH), or height above the surface (CRUMB). */
        public float top, bottom, y;
        /** SWEEP: amplitude and angular speed across the track. ROLL: distance travelled toward the rider and speed. */
        public float amp, freq, phase, travel, speed;

        public float xAt(float t) { return motion == SWEEP ? x + amp * (float) Math.sin(freq * t + phase) : x; }

        public float sAt(float t) {
            if (motion != ROLL) return s;
            float period = travel / speed;
            float k = (float) (((t + phase) % period + period) % period);
            return s + travel / 2 - k * speed; // rolls from s+travel/2 down to s-travel/2, then starts again
        }

        public boolean hazard() { return kind == BLOCK || kind == LOW || kind == HIGH || kind == TRAP; }
    }

    public static final class Seg {
        public final int type, owner; public final float s0, s1; public final boolean built, lift;
        Seg(int type, float s0, float s1, boolean built, int owner, boolean lift) { this.type = type; this.s0 = s0; this.s1 = s1; this.built = built; this.owner = owner; this.lift = lift; }
    }

    public final int n;
    public final float length;
    public final float[] px, py, pz, tx, ty, tz, ux, uy, uz, rx, ry, rz, hw;
    public final boolean[] solid, curb, water, liftAt;
    public final List<Seg> segs = new ArrayList<>();
    public final List<Feature> feats = new ArrayList<>();

    // ---- builder state
    private final List<float[]> samples = new ArrayList<>();
    private final List<boolean[]> flags = new ArrayList<>();
    private double Px = START_X, Py = START_Y, Pz = START_Z;
    private double Tx, Ty = 0, Tz, Ux = 0, Uy = 1, Uz = 0, Rx, Ry, Rz;
    private float s, curHw = HW;
    private boolean curCurb = true, hole, wet, lift;
    private int segNo, owner = -1;
    private final Random rng;
    private float spiralGrow;

    private Track(int[] pieces, int[] owners, int count, long seed) {
        rng = new Random(seed);
        // start heading outward from the board centre
        double l = Math.sqrt(START_X * START_X + START_Z * START_Z);
        Tx = START_X / l; Tz = START_Z / l;
        fixFrame();
        spiralGrow = 55f / Math.max(1, 640 + count * 95);
        emit();
        section(LAUNCH, false, -1);
        section(COUNTER, false, -1);
        for (int i = 0; i < count; i++) section(pieces[i], true, owners == null ? -1 : owners[i]);
        section(CEREAL, false, -1);
        section(CAGE, false, -1);

        n = samples.size();
        length = (n - 1) * STEP;
        px = new float[n]; py = new float[n]; pz = new float[n]; tx = new float[n]; ty = new float[n]; tz = new float[n];
        ux = new float[n]; uy = new float[n]; uz = new float[n]; rx = new float[n]; ry = new float[n]; rz = new float[n]; hw = new float[n];
        solid = new boolean[n]; curb = new boolean[n]; water = new boolean[n]; liftAt = new boolean[n];
        for (int i = 0; i < n; i++) {
            float[] a = samples.get(i);
            px[i] = a[0]; py[i] = a[1]; pz[i] = a[2]; tx[i] = a[3]; ty[i] = a[4]; tz[i] = a[5];
            ux[i] = a[6]; uy[i] = a[7]; uz[i] = a[8]; rx[i] = a[9]; ry[i] = a[10]; rz[i] = a[11]; hw[i] = a[12];
            boolean[] f = flags.get(i);
            solid[i] = f[0]; curb[i] = f[1]; water[i] = f[2]; liftAt[i] = f[3];
        }
        feats.sort((p, q) -> Float.compare(p.s, q.s));
    }

    public static Track build(int[] pieces, int[] owners, int count, long seed) { return new Track(pieces, owners, count, seed); }

    public int at(float dist) { return Math.max(0, Math.min(n - 1, Math.round(dist / STEP))); }

    public Seg segAt(float dist) {
        for (Seg g : segs) if (dist < g.s1) return g;
        return segs.get(segs.size() - 1);
    }

    public int segIndex(float dist) {
        for (int i = 0; i < segs.size(); i++) if (dist < segs.get(i).s1) return i;
        return segs.size() - 1;
    }

    public int builtCount() { int c = 0; for (Seg g : segs) if (g.built) c++; return c; }

    // ================================================================ sections

    private void section(int type, boolean built, int own) {
        float s0 = s;
        owner = own;
        int fBefore = feats.size();
        switch (type) {
            case LAUNCH: launch(); break;
            case COUNTER: counter(); break;
            case CEREAL: cereal(); break;
            case CAGE: width(HW, true); floorRun(10); crumbLine(s0 + 4, 30, 0, 0, 1.5f); floorRun(30); break;
            case DROP: {
                width(HW, true);
                floorRun(6);
                liftTo(FLOOR_Y + 22, 40);
                floorRunAt(4);
                float a = s; dropTo(FLOOR_Y + 0.6f, 58);
                crumbLine(a + 2, s - a - 4, 0, 1.6f, 1.4f);
                floorRun(10);
                ramp(s, 0, 3.5f);
                floorRun(18);
                crumbArc(s - 16, 10, 0, 2.5f);
                break;
            }
            case LOOP: {
                width(HW, true);
                floorRun(8);
                width(3.2f, true);
                floorRun(6);
                boost(s - 3, 0, 2.6f);
                loop();
                width(HW, true);
                floorRun(18);
                crumbLine(s - 16, 12, 0, 2f, 0.8f);
                break;
            }
            case CORKSCREW: {
                width(HW, true);
                floorRun(8);
                width(3.6f, true);
                liftTo(FLOOR_Y + 10, 20);
                corkscrew();
                dropTo(FLOOR_Y + 0.6f, 30);
                width(HW, true);
                floorRun(14);
                crumbLine(s - 40, 30, 0, 2.4f, 0.5f);
                break;
            }
            case STAIRS: {
                width(HW, true);
                floorRun(6);
                liftTo(FLOOR_Y + 14, 26);
                float a = s;
                dropTo(FLOOR_Y + 0.6f, 50, 22);
                for (int k = 0; k < 5; k++) roll(V_MARBLE, LOW, a + 10 + k * 6, -4 + rng.nextFloat() * 8, 0.5f, 0.55f, 14, 7 + rng.nextFloat() * 3, rng.nextFloat() * 4);
                crumbLine(a + 4, s - a - 6, 0, 3.2f, 1.6f);
                floorRun(18);
                break;
            }
            case BOOT: {
                width(HW, true);
                float a = s;
                floorRun(74);
                for (int k = 0; k < 3; k++) {
                    Feature f = feat(HIGH, V_BOOT, a + 16 + k * 20, 0, 0.8f, 1.1f);
                    f.motion = SWEEP; f.amp = 3.6f; f.freq = 1.6f + k * 0.25f; f.phase = k * 2.1f; f.bottom = 0.8f; f.top = 3.5f;
                }
                crumbLine(a + 6, 64, 0, 2.6f, 0.9f);
                break;
            }
            case GAP: {
                width(HW, true);
                floorRun(12);
                float a = s;
                boost(a - 8, 0, 5f);
                ramp(a, 0, 5.2f);
                hole(6);
                crumbArc(a + 1, 10, 0, 0);
                floorRun(26);
                crumbLine(s - 22, 18, 0, 3, 0.4f);
                break;
            }
            case GEARS: {
                width(HW, true);
                float a = s;
                floorRun(78);
                for (int k = 0; k < 4; k++) {
                    Feature f = feat(BLOCK, V_GEAR, a + 14 + k * 15, 0, 0.45f, 1.1f);
                    f.motion = SWEEP; f.amp = 3.4f; f.freq = 1.2f + 0.3f * k; f.phase = k * 1.7f; f.top = 2.2f;
                }
                crumbLine(a + 6, 70, 0, 3.6f, 0.6f);
                break;
            }
            case BATHTUB: {
                width(HW, true);
                floorRun(6);
                liftTo(FLOOR_Y + 12, 24);
                dropTo(FLOOR_Y + 0.6f, 20);
                float a = s;
                wet = true; floorRun(40); wet = false;
                for (int k = 0; k < 3; k++) {
                    Feature f = feat(BLOCK, V_DUCK, a + 8 + k * 11, -3 + k * 3, 0.6f, 0.7f);
                    f.motion = SWEEP; f.amp = 2.2f; f.freq = 0.9f; f.phase = k; f.top = 1.4f;
                }
                crumbLine(a + 2, 36, 0, 3.8f, 0.5f);
                floorRun(14);
                break;
            }
            case MARBLES: {
                width(HW, true);
                float a = s;
                floorRun(86);
                for (int k = 0; k < 7; k++) roll(V_MARBLE, LOW, a + 20 + k * 9, -4 + rng.nextFloat() * 8, 0.5f, 0.55f, 26, 9 + rng.nextFloat() * 4, rng.nextFloat() * 5);
                rail(a + 30, 0, 18);
                crumbLine(a + 4, 80, 0, 4, 0.7f);
                break;
            }
            case DIVE: {
                width(HW, true);
                floorRun(6);
                width(2.7f, true);
                liftTo(FLOOR_Y + 12, 24);
                boost(s + 1, 0, 2.7f);
                width(2.7f, false);
                floorRunAt(16);
                float edge = s;
                hole(6);
                width(HW, true);
                dropTo(FLOOR_Y + 0.6f, 40);
                floorRun(20);
                ramp(edge - 0.6f, 0, 2f);
                crumbArc(edge, 6, 0, 2f);
                feat(BLOCK, V_DUCK, s - 10, rng.nextFloat() * 4 - 2, 0.6f, 0.7f).top = 1.4f;
                break;
            }
            case TRAPS: {
                width(HW, true);
                float a = s;
                floorRun(76);
                for (int k = 0; k < 11; k++) {
                    float fs = a + 8 + k * 6, fx = -4.2f + rng.nextFloat() * 8.4f;
                    Feature f = feat(TRAP, V_TRAP, fs, fx, 0.6f, 0.8f);
                    f.top = 0.55f;
                    if (rng.nextFloat() < 0.6f) crumb(fs, fx, 0.6f); // bait
                }
                crumbLine(a + 4, 70, 0, 4.4f, 0.4f);
                break;
            }
            case BOWLING: {
                width(HW, true);
                floorRun(6);
                width(4.6f, true);
                float a = s;
                floorRun(60);
                for (int k = 0; k < 2; k++) roll(V_BALL, BLOCK, a + 30, k == 0 ? -2.3f : 2.3f, 1.2f, 1.2f, 56, 10, k * 2.8f).top = 2.8f;
                crumbLine(a + 4, 52, 0, 2.6f, 0.5f);
                width(HW, true);
                floorRun(10);
                ramp(s - 4, 0, 3.6f);
                floorRun(12);
                break;
            }
            default: floorRun(30);
        }
        for (int k = fBefore; k < feats.size(); k++) { feats.get(k).seg = segNo; feats.get(k).owner = own; }
        segs.add(new Seg(type, s0, s, built, own, type == DROP || type == STAIRS || type == BATHTUB || type == DIVE || type == CORKSCREW));
        segNo++;
    }

    private void launch() {
        width(4f, true);
        run(5, 0, 0);
        // descend across the board toward the table edge
        float guard = 0;
        while (onTable() && guard < 120) { heightStep(TABLE_Y + 2f, 32, 20); steerOutward(); guard += STEP; }
        // plunge off the table to the kitchen floor
        float a = s;
        width(HW, true);
        while (Py > FLOOR_Y + 0.7 && guard < 260) { heightStep(FLOOR_Y + 0.6f, 56, 30); steerSpiral(0.6f); guard += STEP; }
        crumbLine(a, s - a, 0, 0.8f, 1.2f);
        floorRun(10);
        boost(s - 6, 0, 3f);
    }

    private void counter() {
        width(HW, true);
        float a = s;
        for (int i = 0; i < 520; i++) { // 260 units of gentle rolling hills
            float k = (s - a);
            heightStep(FLOOR_Y + 1.6f + 1.6f * (float) Math.sin(k / 14f), 14, 14);
            steerSpiral(1f);
        }
        crumbLine(a + 6, 60, 0, 3.2f, 0.9f);
        ramp(a + 70, -2, 2.4f);
        crumbArc(a + 71, 8, -2, 0);
        rail(a + 100, 3, 14);
        crumbLine(a + 120, 60, 0, 3.6f, 1.2f);
        ramp(a + 150, 2, 2.4f);
        crumbArc(a + 151, 8, 2, 0);
        rail(a + 205, -3, 14);
        crumbLine(a + 190, 60, 0, 3f, 1.2f);
        ramp(a + 245, 0, 3f);
        crumbArc(a + 246, 9, 0, 0);
        for (int k = 0; k < 5; k++) feat(BLOCK, V_PEPPER, a + 40 + k * 40, (k % 2 == 0 ? -1 : 1) * (1.5f + rng.nextFloat() * 2.5f), 0.7f, 0.7f).top = 2.6f;
    }

    private void cereal() {
        width(HW, true);
        float a = s;
        floorRun(180);
        for (int k = 0; k < 18; k++) {
            float fs = a + 10 + k * 8.5f, fx = -4.3f + rng.nextFloat() * 8.6f;
            feat(BLOCK, V_CEREAL, fs, fx, 0.55f, 0.55f).top = 0.9f;
        }
        crumbLine(a + 6, 160, 0, 3.8f, 1.6f);
        ramp(a + 168, 0, 3f);
    }

    // ---------------------------------------------------------------- feature helpers

    private Feature feat(int kind, int vis, float fs, float fx, float ls, float lx) {
        Feature f = new Feature();
        f.kind = kind; f.vis = vis; f.s = fs; f.x = fx; f.ls = ls; f.lx = lx;
        feats.add(f);
        return f;
    }

    private Feature crumb(float fs, float fx, float y) { Feature f = feat(CRUMB, V_CRUMB, fs, fx, 0.6f, 0.6f); f.y = y; return f; }

    /** A line of crumbs weaving side to side (amp) every `gap` units. */
    private void crumbLine(float from, float len, float x0, float amp, float gap) {
        float ph = rng.nextFloat() * 6;
        for (float d = 0; d < len; d += Math.max(1.4f, gap * 2.5f)) crumb(from + d, clampX(x0 + amp * (float) Math.sin(d / 9f + ph)), 0.5f);
    }

    /** Crumbs hanging in the air along a jump arc. */
    private void crumbArc(float from, float len, float x0, float base) {
        for (int k = 0; k < 7; k++) {
            float u = k / 6f;
            crumb(from + len * u, x0, base + 0.8f + 3.2f * (float) Math.sin(u * Math.PI));
        }
    }

    private void ramp(float fs, float fx, float halfWidth) { Feature f = feat(RAMP, V_RAMP, fs, fx, 0.6f, halfWidth); f.top = 0.9f; }
    private void boost(float fs, float fx, float halfWidth) { feat(BOOST, V_SPRING, fs, fx, 0.6f, halfWidth); }
    private void rail(float fs, float fx, float halfLen) { Feature f = feat(RAIL, V_RAIL, fs, fx, halfLen, 0.6f); f.top = 0.5f; }

    private Feature roll(int vis, int kind, float fs, float fx, float ls, float lx, float travel, float speed, float phase) {
        Feature f = feat(kind, vis, fs, fx, ls, lx);
        f.motion = ROLL; f.travel = travel; f.speed = speed; f.phase = phase; f.top = vis == V_BALL ? 2.8f : 0.75f;
        return f;
    }

    private float clampX(float x) { return Math.max(-curHw + 0.8f, Math.min(curHw - 0.8f, x)); }

    private void width(float h, boolean curbs) { curHw = h; curCurb = curbs; }

    private void hole(float len) {
        Feature f = feat(HOLE, V_HOLE, s + len / 2, 0, len / 2, curHw);
        f.top = 0;
        hole = true;
        floorRunAt(len);
        hole = false;
    }

    // ---------------------------------------------------------------- turtle

    private boolean onTable() { return Math.abs(Px) < 56 && Math.abs(Pz) < 46; }

    /** Turn gently toward the outward direction from the table centre. */
    private void steerOutward() {
        double want = Math.atan2(Pz, Px);
        turnToward(want, 0.6);
    }

    /** Counter-clockwise spiral round the table, slowly widening. */
    private void steerSpiral(float strength) {
        double r = Math.sqrt(Px * Px + Pz * Pz);
        double rT = 82 + spiralGrow * s;
        double tanx = -Pz / r, tanz = Px / r; // ccw tangent
        double radx = Px / r, radz = Pz / r;
        double k = Math.max(-1.2, Math.min(1.2, (rT - r) * 0.05));
        double want = Math.atan2(tanz + radz * k, tanx + radx * k);
        turnToward(want, 1.1 * strength);
    }

    private void turnToward(double want, double maxDegPerUnit) {
        double cur = Math.atan2(Tz, Tx);
        double d = want - cur;
        while (d > Math.PI) d -= 2 * Math.PI;
        while (d < -Math.PI) d += 2 * Math.PI;
        double lim = Math.toRadians(maxDegPerUnit) * STEP;
        d = Math.max(-lim, Math.min(lim, d));
        yawWorld(-d); // yawWorld(+) decreases the heading angle
    }

    /** One step that pitches toward a target height (max angles in degrees). */
    private void heightStep(float targetY, float maxDown, float maxUp) {
        double pitchNow = Math.asin(Math.max(-1, Math.min(1, Ty)));
        double want = Math.atan2(targetY - Py, 8);
        want = Math.max(-Math.toRadians(maxDown), Math.min(Math.toRadians(maxUp), want));
        double d = want - pitchNow, lim = Math.toRadians(2.6);
        d = Math.max(-lim, Math.min(lim, d));
        pitch(d);
        advance(STEP);
        fixFrame();
    }

    private void floorRun(float len) {
        for (float d = 0; d < len; d += STEP) { heightStep(FLOOR_Y + 0.6f, 20, 20); steerSpiral(1f); }
    }

    /** Run keeping the current height. */
    private void floorRunAt(float len) {
        float y = (float) Py;
        for (float d = 0; d < len; d += STEP) { heightStep(y, 10, 10); steerSpiral(0.5f); }
    }

    private void liftTo(float y, float len) {
        lift = true;
        for (float d = 0; d < len || Py < y - 0.5; d += STEP) { heightStep(y, 10, 30); steerSpiral(0.6f); if (d > len * 3) break; }
        lift = false;
    }

    private void dropTo(float y, float maxDown) { dropTo(y, maxDown, 0); }

    private void dropTo(float y, float maxDown, float minLen) {
        float a = s;
        for (int i = 0; i < 400 && (Py > y + 0.4 || s - a < minLen); i++) { heightStep(y, maxDown, 8); steerSpiral(0.6f); }
    }

    private void run(float len, float pitchDeg, float yawDeg) {
        int steps = Math.max(1, Math.round(len / STEP));
        for (int i = 0; i < steps; i++) { pitch(Math.toRadians(pitchDeg) / steps); yawWorld(Math.toRadians(yawDeg) / steps); advance(STEP); }
        fixFrame();
    }

    private void loop() {
        float circ = (float) (2 * Math.PI * LOOP_R);
        int steps = Math.round(circ / STEP);
        double side = 6.0 / steps, da = Math.toRadians(360.0 / steps);
        for (int i = 0; i < steps; i++) {
            pitch(da);
            advance(STEP);
            double hx = Rx, hz = Rz, hl = Math.sqrt(hx * hx + hz * hz);
            if (hl > 1e-6) { Px += hx / hl * side; Pz += hz / hl * side; }
        }
        fixFrame();
        // level out exactly
        Ty = 0; Uy = 1; Ux = 0; Uz = 0;
        fixFrame();
    }

    private void corkscrew() {
        int steps = Math.round(36 / STEP);
        for (int i = 0; i < steps; i++) { roll(Math.toRadians(360.0 / steps)); yawWorld(-Math.toRadians(80.0 / steps)); advance(STEP); }
        fixFrame();
        Uy = 1; Ux = 0; Uz = 0; Ty = 0;
        fixFrame();
    }

    private void advance(float d) {
        Px += Tx * d; Py += Ty * d; Pz += Tz * d;
        s += d;
        emit();
    }

    private void emit() {
        samples.add(new float[]{(float) Px, (float) Py, (float) Pz, (float) Tx, (float) Ty, (float) Tz,
                (float) Ux, (float) Uy, (float) Uz, (float) Rx, (float) Ry, (float) Rz, curHw});
        flags.add(new boolean[]{!hole, curCurb, wet, lift});
    }

    private void pitch(double a) {
        double c = Math.cos(a), si = Math.sin(a);
        double nTx = Tx * c + Ux * si, nTy = Ty * c + Uy * si, nTz = Tz * c + Uz * si;
        double nUx = Ux * c - Tx * si, nUy = Uy * c - Ty * si, nUz = Uz * c - Tz * si;
        Tx = nTx; Ty = nTy; Tz = nTz; Ux = nUx; Uy = nUy; Uz = nUz;
    }

    private void yawWorld(double a) {
        double c = Math.cos(a), si = Math.sin(a);
        double t0 = Tx * c + Tz * si, t2 = -Tx * si + Tz * c;
        double u0 = Ux * c + Uz * si, u2 = -Ux * si + Uz * c;
        double r0 = Rx * c + Rz * si, r2 = -Rx * si + Rz * c;
        Tx = t0; Tz = t2; Ux = u0; Uz = u2; Rx = r0; Rz = r2;
    }

    private void roll(double a) {
        double c = Math.cos(a), si = Math.sin(a);
        double nUx = Ux * c + Rx * si, nUy = Uy * c + Ry * si, nUz = Uz * c + Rz * si;
        double nRx = Rx * c - Ux * si, nRy = Ry * c - Uy * si, nRz = Rz * c - Uz * si;
        Ux = nUx; Uy = nUy; Uz = nUz; Rx = nRx; Ry = nRy; Rz = nRz;
    }

    private void fixFrame() {
        double l = Math.sqrt(Tx * Tx + Ty * Ty + Tz * Tz); Tx /= l; Ty /= l; Tz /= l;
        Rx = Ty * Uz - Tz * Uy; Ry = Tz * Ux - Tx * Uz; Rz = Tx * Uy - Ty * Ux;
        l = Math.sqrt(Rx * Rx + Ry * Ry + Rz * Rz);
        if (l < 1e-6) { Ux = 0; Uy = 1; Uz = 0; Rx = Ty * Uz - Tz * Uy; Ry = Tz * Ux - Tx * Uz; Rz = Tx * Uy - Ty * Ux; l = Math.sqrt(Rx * Rx + Ry * Ry + Rz * Rz); }
        Rx /= l; Ry /= l; Rz /= l;
        Ux = Ry * Tz - Rz * Ty; Uy = Rz * Tx - Rx * Tz; Uz = Rx * Ty - Ry * Tx;
    }
}
