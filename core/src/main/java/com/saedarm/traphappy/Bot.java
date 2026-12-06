package com.saedarm.traphappy;

import java.util.List;

/** Fills an Input the same way a person would. skill 0..1 decides how often it misreads a hazard. */
public final class Bot {
    private Bot() {}

    /** Ride or chicken out? Rough expected value with some nerve thrown in. */
    public static boolean wantsToRide(Game g, Game.Player p) {
        float survive = Math.max(0.15f, 0.55f + 0.45f * p.skill - 0.035f * g.pieceCount + (p.items[Game.HELMET] ? 0.08f : 0) + (p.items[Game.PARACHUTE] ? 0.1f : 0));
        float gain = g.rideReward() * (p.items[Game.MAGNET] ? 2 : 1) * survive;
        float lose = (Game.SPLAT_LOSS + 1.5f * Math.min(p.pos, 12) / 12f) * (1 - survive); // getting sent home hurts
        float nerve = (g.rng.nextFloat() - 0.5f) * 1.2f;
        return gain - lose + nerve > -Game.CHICKEN_LOSS;
    }

    /** Index of the first item this player could buy, or 0. */
    public static int firstAffordable(Game g, Game.Player p) {
        for (int i = 0; i < Game.ITEMS; i++) if (g.canBuy(p, i)) return i;
        return 0;
    }

    /** Which shop item to buy, or -1 to leave. Keeps a cushion of cheese. */
    public static int shopChoice(Game g, Game.Player p) {
        int[] pref = g.pieceCount >= 5 ? new int[]{Game.PARACHUTE, Game.HELMET, Game.MAGNET, Game.GREASE}
                : new int[]{Game.HELMET, Game.GREASE, Game.MAGNET, Game.PARACHUTE};
        if (p.skill > 0.75f && g.pieceCount >= 6) pref = new int[]{Game.MAGNET, Game.PARACHUTE, Game.HELMET, Game.GREASE};
        for (int it : pref) if (g.canBuy(p, it) && p.cheese - Game.ITEM_COST[it] >= 2 && g.rng.nextFloat() < 0.8f) return it;
        return -1;
    }

    /** Kick when the power meter is near this bot's aim. */
    public static void fillLaunch(Game g, Game.Player p, Input in) {
        float aim = 0.62f + 0.33f * p.skill;
        float wobble = (1 - p.skill) * 0.25f;
        if (g.phaseT > 0.6f && Math.abs(g.ride.meter - aim) < 0.04f + wobble && g.rng.nextFloat() < 0.25f) in.presses |= Input.CONFIRM;
    }

    public static void fillRide(Game g, Game.Player p, Input in) {
        Game.Ride r = g.ride;
        Track tr = g.track;
        List<Track.Obstacle> obs = tr.obs;
        float v = Math.max(r.v, 1f);
        in.duck = false;

        // decide once per obstacle whether this bot will botch it
        for (int k = 0; k < obs.size() && k < r.decided.length; k++) {
            Track.Obstacle o = obs.get(k);
            if (o.s < r.s || r.decided[k] != 0) continue;
            if ((o.s - r.s) / v > 1.5f) break;
            float miss = (1 - p.skill) * 0.45f;
            r.decided[k] = g.rng.nextFloat() < miss ? 2 : 1;
        }

        // pick the lane that stays clear of BLOCK/LOW obstacles over the next ~1.3 s
        int best = r.lane, bestCost = Integer.MAX_VALUE;
        for (int lane = -1; lane <= 1; lane++) {
            int cost = Math.abs(lane - r.lane);
            for (int k = 0; k < obs.size(); k++) {
                Track.Obstacle o = obs.get(k);
                float dt = (o.s - r.s) / v;
                if (dt < 0.05f || dt > 1.3f) continue;
                if (k < r.decided.length && r.decided[k] == 2) continue; // botched: doesn't see it
                if ((o.kind == Track.BLOCK || o.kind == Track.LOW) && o.inLane(lane)) cost += o.kind == Track.BLOCK ? 10 : 4;
            }
            if (cost < bestCost) { bestCost = cost; best = lane; }
        }
        if (best < r.lane) in.presses |= Input.LEFT;
        else if (best > r.lane) in.presses |= Input.RIGHT;

        // react to the next obstacle
        boolean danger = false;
        for (int k = 0; k < obs.size(); k++) {
            Track.Obstacle o = obs.get(k);
            float d = o.s - r.s;
            if (d < -0.5f) continue;
            if (d / v > 1.2f) break;
            danger = true;
            boolean botch = k < r.decided.length && r.decided[k] == 2;
            if (botch) continue;
            int myLane = Math.round(r.laneX);
            switch (o.kind) {
                case Track.HOLE:
                    if (d < v * 0.06f + 0.35f && d > -0.2f) in.presses |= Input.JUMP;
                    break;
                case Track.LOW:
                    if (o.inLane(myLane) && o.inLane(best) && d < v * 0.2f + 0.3f && d > 0) in.presses |= Input.JUMP;
                    break;
                case Track.HIGH:
                    if (d / v < 0.55f) in.duck = true;
                    break;
                case Track.BOOST:
                    danger = false;
                    break;
                default:
                    break;
            }
        }
        // tuck for speed when the coast is clear, and before loops
        Track.Seg sg = tr.segAt(r.s);
        if (!danger && r.h <= 0 && p.skill > 0.3f && sg.type != Track.LIFT) in.duck = true;
    }
}
