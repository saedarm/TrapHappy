package com.saedarm.traphappy;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The contraption as a rollercoaster: a list of pieces turned into a sampled centreline
 * (position + forward/up/right frame every STEP units) plus the obstacles on it.
 * Plain Java, no gdx, so the headless sim can use it.
 */
public final class Track {
    public static final int LAUNCH = 0, DROP = 1, LOOP = 2, CORKSCREW = 3, STAIRS = 4, BOOT = 5, GAP = 6,
            GEARS = 7, BATHTUB = 8, MARBLES = 9, DIVE = 10, LIFT = 11, CAGE = 12;
    public static final String[] NAMES = {"Launch Boot", "Big Drop", "Loop-the-Loop", "Corkscrew", "Marble Stairs",
            "Swinging Boot", "Gap Jump", "Gear Grinder", "Bathtub Dive", "Marble Alley", "Diving Board", "Chain Lift", "The Cage"};
    /** Pieces that Build spaces can add, in deck order before shuffling. */
    public static final int[] BUILDABLE = {DROP, LOOP, CORKSCREW, STAIRS, BOOT, GAP, GEARS, BATHTUB, MARBLES, DIVE, BOOT, MARBLES};

    public static final float STEP = 0.25f;
    public static final float LANE_W = 1.15f;
    public static final float LOOP_R = 3.5f;
    /** Where the launch tower stands on the board, and how high. */
    public static final float START_X = -17f, START_Y = 30f, START_Z = 16f;

    // obstacle kinds
    public static final int LOW = 0, HIGH = 1, BLOCK = 2, HOLE = 3, SPLASH = 4, BOOST = 5;
    public static final String[] KIND_WORD = {"JUMP!", "DUCK!", "DODGE!", "JUMP THE GAP!", "SPLASH!", "TUCK FOR THE LOOP!"};

    public static final class Obstacle {
        public float s, len;
        public int kind, lanes, pieceType, piece; // lanes: bit 1 = left, 2 = middle, 4 = right
        Obstacle(float s, float len, int kind, int lanes, int pieceType, int piece) {
            this.s = s; this.len = len; this.kind = kind; this.lanes = lanes; this.pieceType = pieceType; this.piece = piece;
        }
        public boolean inLane(int lane) { return (lanes & (1 << (lane + 1))) != 0; }
    }

    public static final class Seg {
        public final int type; public final float s0, s1; public final boolean built;
        Seg(int type, float s0, float s1, boolean built) { this.type = type; this.s0 = s0; this.s1 = s1; this.built = built; }
    }

    public final int n;
    public final float length;
    public final float[] px, py, pz, tx, ty, tz, ux, uy, uz, rx, ry, rz;
    public final boolean[] solid;
    public final List<Seg> segs = new ArrayList<>();
    public final List<Obstacle> obs = new ArrayList<>();

    // ---- builder state (turtle) ----
    private final List<float[]> samples = new ArrayList<>();
    private final List<Boolean> solidList = new ArrayList<>();
    private double Px = START_X, Py = START_Y, Pz = START_Z;
    private double Tx = 1, Ty = 0, Tz = 0, Ux = 0, Uy = 1, Uz = 0, Rx = 0, Ry = 0, Rz = 1;
    private float s;
    private boolean holeNow;

    private Track(int[] pieces, int count, long seed) {
        Random rng = new Random(seed);
        emit();
        addPiece(LAUNCH, false, rng, -1);
        for (int i = 0; i < count; i++) {
            int t = pieces[i];
            boolean dropping = t == DROP || t == STAIRS || t == BATHTUB || t == LOOP || t == CORKSCREW;
            if (Py < (dropping ? 15 : 8)) addPiece(LIFT, false, rng, -1);
            addPiece(t, true, rng, i);
        }
        if (Py < 6) addPiece(LIFT, false, rng, -1);
        addPiece(CAGE, false, rng, -1);

        n = samples.size();
        length = (n - 1) * STEP;
        px = new float[n]; py = new float[n]; pz = new float[n];
        tx = new float[n]; ty = new float[n]; tz = new float[n];
        ux = new float[n]; uy = new float[n]; uz = new float[n];
        rx = new float[n]; ry = new float[n]; rz = new float[n];
        solid = new boolean[n];
        for (int i = 0; i < n; i++) {
            float[] a = samples.get(i);
            px[i] = a[0]; py[i] = a[1]; pz[i] = a[2]; tx[i] = a[3]; ty[i] = a[4]; tz[i] = a[5];
            ux[i] = a[6]; uy[i] = a[7]; uz[i] = a[8]; rx[i] = a[9]; ry[i] = a[10]; rz[i] = a[11];
            solid[i] = solidList.get(i);
        }
    }

    public static Track build(int[] pieces, int count, long seed) { return new Track(pieces, count, seed); }

    /** Index of the sample at distance s (clamped). */
    public int at(float dist) { return Math.max(0, Math.min(n - 1, Math.round(dist / STEP))); }

    public Seg segAt(float dist) {
        for (Seg g : segs) if (dist < g.s1) return g;
        return segs.get(segs.size() - 1);
    }

    /** First obstacle with s >= dist, or -1. */
    public int nextObstacle(float dist) {
        for (int i = 0; i < obs.size(); i++) if (obs.get(i).s >= dist) return i;
        return -1;
    }

    public int builtCount() { int c = 0; for (Seg g : segs) if (g.built) c++; return c; }

    // ------------------------------------------------------------------ pieces

    private void addPiece(int type, boolean built, Random rng, int piece) {
        float s0 = s;
        float yaw = steerYaw();
        switch (type) {
            case LAUNCH:
                run(3, 0, 0, 0);
                run(4, -18, yaw * 0.5f, 0);
                run(4, 18, yaw * 0.5f, 0);
                break;
            case DROP:
                run(2, 0, 0, 0);
                run(4, -52, 0, 0);
                run(5, 0, 0, 0);
                run(6, 52, yaw, 0);
                run(2, 0, 0, 0);
                break;
            case LOOP: {
                run(3, -32, 0, 0);
                run(3, 32, 0, 0);
                run(3, 0, 0, 0);
                obs.add(new Obstacle(s0 + 6.5f, 0.1f, BOOST, all(), LOOP, piece));
                float circ = (float) (2 * Math.PI * LOOP_R);
                int steps = Math.round(circ / STEP);
                double side = 2.6 / steps; // shift sideways so the exit misses the entry
                double da = Math.toRadians(360.0 / steps);
                for (int i = 0; i < steps; i++) {
                    pitch(da);
                    advance(STEP);
                    double hx = Rx, hz = Rz, hl = Math.sqrt(hx * hx + hz * hz);
                    if (hl > 1e-6) { Px += hx / hl * side; Pz += hz / hl * side; } // world-horizontal, frame unchanged
                }
                fixFrame();
                run(4, 0, yaw * 0.5f, 0);
                break;
            }
            case CORKSCREW: {
                run(2, -10, 0, 0);
                int steps = Math.round(14 / STEP);
                for (int i = 0; i < steps; i++) { roll(Math.toRadians(360.0 / steps)); yawWorld(Math.toRadians(70.0 / steps) * Math.signum(yaw + 0.01f)); advance(STEP); }
                fixFrame();
                run(2, 10, 0, 0);
                break;
            }
            case STAIRS: {
                run(2, -24, 0, 0);
                run(13, 0, yaw * 0.5f, 0);
                run(2, 24, 0, 0);
                run(1, 0, 0, 0);
                int open = rng.nextInt(3) - 1;
                obs.add(new Obstacle(s0 + 6, 0.6f, LOW, all() & ~bit(open), STAIRS, piece));
                obs.add(new Obstacle(s0 + 10, 0.6f, LOW, bit(-open), STAIRS, piece));
                obs.add(new Obstacle(s0 + 14, 0.6f, LOW, all() & ~bit(rng.nextInt(3) - 1), STAIRS, piece));
                break;
            }
            case BOOT:
                run(4, 0, yaw * 0.4f, 0);
                run(10, 0, yaw * 0.6f, 0);
                obs.add(new Obstacle(s0 + 9, 0.8f, HIGH, all(), BOOT, piece));
                break;
            case GAP:
                run(3, 0, 0, 0);
                run(3, 14, 0, 0);
                run(3, -14, 0, 0);
                holeNow = true; run(3.5f, 0, 0, 0); holeNow = false;
                run(4, 0, yaw * 0.6f, 0);
                obs.add(new Obstacle(s0 + 9, 3.5f, HOLE, all(), GAP, piece));
                break;
            case GEARS: {
                run(17, 0, yaw * 0.5f, 0);
                int a = rng.nextInt(3) - 1, b = rng.nextInt(3) - 1;
                if (b == a) b = a == 1 ? -1 : a + 1;
                obs.add(new Obstacle(s0 + 6, 0.8f, BLOCK, all() & ~bit(a), GEARS, piece));
                obs.add(new Obstacle(s0 + 12.5f, 0.8f, BLOCK, all() & ~bit(b), GEARS, piece));
                break;
            }
            case BATHTUB:
                run(2, 0, 0, 0);
                run(3, -60, 0, 0);
                run(5, 0, 0, 0);
                run(5, 60, 0, 0);
                run(7, 0, yaw * 0.5f, 0);
                obs.add(new Obstacle(s0 + 15.5f, 0.8f, BLOCK, bit(-1) | bit(1), BATHTUB, piece));
                obs.add(new Obstacle(s0 + 16f, 0.1f, SPLASH, all(), BATHTUB, piece));
                break;
            case MARBLES: {
                run(19, 0, yaw, 0);
                int[] l = {rng.nextInt(3) - 1, rng.nextInt(3) - 1, rng.nextInt(3) - 1};
                obs.add(new Obstacle(s0 + 4, 0.6f, LOW, bit(l[0]), MARBLES, piece));
                obs.add(new Obstacle(s0 + 8, 0.6f, LOW, bit(l[1]) | bit(-l[1]), MARBLES, piece));
                obs.add(new Obstacle(s0 + 12, 0.6f, LOW, all() & ~bit(l[2]), MARBLES, piece));
                obs.add(new Obstacle(s0 + 16, 0.6f, LOW, bit(l[2]), MARBLES, piece));
                break;
            }
            case DIVE:
                run(3, 0, 0, 0);
                run(3, 16, 0, 0);
                run(2, -16, 0, 0);
                holeNow = true; run(3f, 0, 0, 0); holeNow = false;
                run(6, 0, yaw * 0.6f, 0);
                obs.add(new Obstacle(s0 + 8, 3f, HOLE, all(), DIVE, piece));
                obs.add(new Obstacle(s0 + 15, 0.6f, LOW, bit(0), DIVE, piece)); // rubber duck
                break;
            case LIFT:
                run(2, 30, 0, 0);
                run(11, 0, 0, 0);
                run(2, -30, 0, 0);
                run(1, 0, yaw * 0.3f, 0);
                break;
            case CAGE:
                run(14, 0, 0, 0);
                break;
            default:
                run(8, 0, 0, 0);
        }
        segs.add(new Seg(type, s0, s, built));
    }

    /** Degrees of yaw that turn the track back toward the middle of the board. */
    private float steerYaw() {
        double hx = Tx, hz = Tz, hl = Math.sqrt(hx * hx + hz * hz);
        if (hl < 1e-3) return 0;
        double cur = Math.atan2(hz, hx);
        double dist = Math.sqrt(Px * Px + Pz * Pz);
        double want = dist > 9 ? Math.atan2(-Pz, -Px) : cur + 0.9;
        double d = Math.toDegrees(want - cur);
        while (d > 180) d -= 360;
        while (d < -180) d += 360;
        // yawWorld(+) turns left (T toward -R) which, seen from above with +y up, is counter-clockwise: atan2 decreases
        return (float) Math.max(-95, Math.min(95, -d));
    }

    // ------------------------------------------------------------------ turtle

    /** Run len units, adding pitch and yaw (degrees, spread over the run) and roll. */
    private void run(float len, float pitchDeg, float yawDeg, float rollDeg) {
        int steps = Math.max(1, Math.round(len / STEP));
        double dp = Math.toRadians(pitchDeg) / steps, dy = Math.toRadians(yawDeg) / steps, dr = Math.toRadians(rollDeg) / steps;
        for (int i = 0; i < steps; i++) {
            if (dp != 0) pitch(dp);
            if (dy != 0) yawWorld(dy);
            if (dr != 0) roll(dr);
            advance(STEP);
        }
        fixFrame();
    }

    private void advance(float d) {
        Px += Tx * d; Py += Ty * d; Pz += Tz * d;
        s += d;
        emit();
    }

    private void emit() {
        samples.add(new float[]{(float) Px, (float) Py, (float) Pz, (float) Tx, (float) Ty, (float) Tz,
                (float) Ux, (float) Uy, (float) Uz, (float) Rx, (float) Ry, (float) Rz});
        solidList.add(!holeNow);
    }

    /** Nose up by a (radians) around the right axis. */
    private void pitch(double a) {
        double c = Math.cos(a), si = Math.sin(a);
        double nTx = Tx * c + Ux * si, nTy = Ty * c + Uy * si, nTz = Tz * c + Uz * si;
        double nUx = Ux * c - Tx * si, nUy = Uy * c - Ty * si, nUz = Uz * c - Tz * si;
        Tx = nTx; Ty = nTy; Tz = nTz; Ux = nUx; Uy = nUy; Uz = nUz;
    }

    /** Turn left by a around world up (keeps loops and banks sane). */
    private void yawWorld(double a) {
        double c = Math.cos(a), si = Math.sin(a);
        double[] t = rotY(Tx, Ty, Tz, c, si), u = rotY(Ux, Uy, Uz, c, si), r = rotY(Rx, Ry, Rz, c, si);
        Tx = t[0]; Ty = t[1]; Tz = t[2]; Ux = u[0]; Uy = u[1]; Uz = u[2]; Rx = r[0]; Ry = r[1]; Rz = r[2];
    }

    private static double[] rotY(double x, double y, double z, double c, double s) {
        return new double[]{x * c + z * s, y, -x * s + z * c};
    }

    /** Roll right by a around the forward axis. */
    private void roll(double a) {
        double c = Math.cos(a), si = Math.sin(a);
        double nUx = Ux * c + Rx * si, nUy = Uy * c + Ry * si, nUz = Uz * c + Rz * si;
        double nRx = Rx * c - Ux * si, nRy = Ry * c - Uy * si, nRz = Rz * c - Uz * si;
        Ux = nUx; Uy = nUy; Uz = nUz; Rx = nRx; Ry = nRy; Rz = nRz;
    }

    /** Re-orthonormalise: R = T x U, U = R x T. */
    private void fixFrame() {
        double l = Math.sqrt(Tx * Tx + Ty * Ty + Tz * Tz); Tx /= l; Ty /= l; Tz /= l;
        Rx = Ty * Uz - Tz * Uy; Ry = Tz * Ux - Tx * Uz; Rz = Tx * Uy - Ty * Ux;
        l = Math.sqrt(Rx * Rx + Ry * Ry + Rz * Rz); Rx /= l; Ry /= l; Rz /= l;
        Ux = Ry * Tz - Rz * Ty; Uy = Rz * Tx - Rx * Tz; Uz = Rx * Ty - Ry * Tx;
    }

    private static int bit(int lane) { return 1 << (lane + 1); }
    private static int all() { return 7; }
}
