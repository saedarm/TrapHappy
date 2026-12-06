package com.saedarm.traphappy;

import java.util.Locale;

/** Headless balance run: whole games between bots, then ride survival by contraption size. */
public final class Sim {
    static final int RIDES = 60;
    public static void main(String[] args) {
        int runs = args.length > 0 ? Integer.parseInt(args[0]) : 300;
        float[] skills = {0.95f, 0.75f, 0.55f, 0.3f};
        int[] wins = new int[4];
        long rounds = 0, rides = 0, survived = 0, chickens = 0, timeouts = 0, pieces = 0, cards = 0, bought = 0, bumps = 0;
        int[] causes = new int[4];
        for (int r = 0; r < runs; r++) {
            Game g = new Game(1000 + r, new String[]{"A", "B", "C", "D"}, new boolean[]{true, true, true, true}, skills);
            g.skipBotRides = true;
            int guard = 0;
            int lastPhase = -1;
            while (g.phase != Game.GAME_OVER && guard++ < 60 * 60 * 60) {
                if (g.phase == Game.RIDE_OVER && lastPhase != Game.RIDE_OVER && g.ride.splat) causes[g.ride.cause]++;
                lastPhase = g.phase;
                g.tick();
                g.events.clear();
            }
            if (g.phase != Game.GAME_OVER) { timeouts++; continue; }
            wins[g.winner]++;
            rounds += g.round;
            pieces += g.pieceCount;
            for (Game.Player p : g.players) { rides += p.rides; survived += p.survived; chickens += p.chickens; cards += p.cardsDrawn; bought += p.itemsBought; bumps += p.bumps; }
        }
        int done = runs - (int) timeouts;
        System.out.printf(Locale.US, "games %d (timeouts %d), avg rounds %.1f, avg pieces built %.1f%n", done, timeouts, rounds / (float) done, pieces / (float) done);
        for (int i = 0; i < 4; i++) System.out.printf(Locale.US, "  bot skill %.2f wins %5.1f%%%n", skills[i], 100f * wins[i] / done);
        System.out.printf(Locale.US, "rides %d, survived %.1f%%, chickened out %d times%n", rides, 100f * survived / Math.max(1, rides), chickens);
        System.out.printf(Locale.US, "per game: %.1f cards drawn, %.1f items bought, %.1f bumps%n", cards / (float) done, bought / (float) done, bumps / (float) done);
        System.out.printf(Locale.US, "splats: whiskers %d, gap %d, loop %d, edge %d%n%n", causes[0], causes[1], causes[2], causes[3]);

        System.out.println("ride survival by contraption size (60 rides each):");
        System.out.println("pieces   skill1.0  skill0.7  skill0.4  no-input   avg length  avg time  avg points(1.0/0.7)");
        for (int pc : new int[]{0, 3, 6, 9, 12}) {
            StringBuilder sb = new StringBuilder(String.format(Locale.US, "%4d   ", pc));
            float len = 0, time = 0; int timed = 0; long pts1 = 0, pts7 = 0;
            for (float sk : new float[]{1f, 0.7f, 0.4f, -1f}) {
                int ok = 0;
                for (int k = 0; k < RIDES; k++) {
                    boolean bot = sk >= 0;
                    Game g = new Game(5000 + k * 7 + pc, new String[]{"R"}, new boolean[]{bot}, new float[]{Math.max(sk, 0)});
                    for (int q = 0; q < pc; q++) { g.pieces[q] = Track.BUILDABLE[(k + q * 5) % Track.BUILDABLE.length]; g.pieceOwner[q] = -1; }
                    g.pieceCount = pc;
                    g.rebuildTrack();
                    g.startLaunch();
                    int guard = 0;
                    while ((g.phase == Game.LAUNCHING || g.phase == Game.RIDING) && guard++ < 60 * 200) { g.tick(); g.events.clear(); }
                    if (!g.ride.splat) { ok++; if (sk == 1f) { time += g.ride.t; timed++; } }
                    if (sk == 1f) pts1 += g.ride.points;
                    if (sk == 0.7f) pts7 += g.ride.points;
                    if (sk == 1f) len += g.track.length;
                }
                sb.append(String.format(Locale.US, "  %6.1f%%  ", 100f * ok / RIDES));
            }
            sb.append(String.format(Locale.US, "  %6.0f   %6.1fs   %5d / %5d", len / RIDES, timed > 0 ? time / timed : 0, pts1 / RIDES, pts7 / RIDES));
            System.out.println(sb);
        }
    }
}
