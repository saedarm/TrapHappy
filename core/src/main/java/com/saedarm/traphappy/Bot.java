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

    /** Surf like a person: pick a line through the next ~1.5 s, jump, duck, tuck, pump and throw tricks. */
    public static void fillRide(Game g, Game.Player p, Input in) {
        Game.Ride r = g.ride;
        Track tr = g.track;
        float v = Math.max(r.v, 1f);
        in.steer = 0; in.duck = false; in.pump = false; in.grab = false; in.jumpHeld = false;
        int i = tr.at(r.s);
        float hw = tr.hw[i];
        Track.Seg sg = tr.segAt(r.s);

        // decide once per hazard whether this bot will botch it
        for (int k = 0; k < tr.feats.size(); k++) {
            Track.Feature f = tr.feats.get(k);
            if (f.s < r.s - 2 && f.motion != Track.ROLL) continue;
            if (f.s - r.s > v * 2 + 30) break;
            if (r.decided[k] != 0 || !f.hazard() && f.kind != Track.HOLE) continue;
            r.decided[k] = g.rng.nextFloat() < (1 - p.skill) * 0.4f ? 2 : 1;
        }

        if (r.airborne()) {
            // tricks: spin a full turn if there is time, then straighten out
            float left = (r.vy + (float) Math.sqrt(Math.max(0, r.vy * r.vy + 2 * Game.AIR_G * r.h))) / Game.AIR_G;
            if (r.airT < 0.05f) r.charge = 0;
            float target = p.skill > 0.5f && r.airT + left > 0.75f ? 360 : 0;
            if (p.skill > 0.8f && r.airT + left > 1.4f) target = 720;
            float need = target - Math.abs(r.spin);
            if (need > 20 && left > 0.15f) in.steer = 1;
            else {
                float a = Math.abs(r.spin) % 360;
                if (a > 30 && a < 330) in.steer = r.spin > 0 ? 1 : -1; // finish the rotation
            }
            in.grab = p.skill > 0.7f && left > 0.45f && r.airT > 0.15f;
            in.duck = true;
            return;
        }

        // candidate lines across the track
        float bestX = r.x, bestCost = Float.MAX_VALUE;
        for (int c = 0; c <= 10; c++) {
            float cx = -hw + 0.9f + (2 * hw - 1.8f) * c / 10f;
            float cost = Math.abs(cx - r.x) * 0.25f;
            float lat = Math.max(2f, v * 0.7f); // lateral speed while carving over
            float reach = Math.abs(cx - r.x) / lat;
            for (int k = Game.Ride0.first(tr, r.s); k < tr.feats.size(); k++) {
                Track.Feature f = tr.feats.get(k);
                float fs = f.sAt(r.t);
                if (fs - r.s > v * 1.6f + 3) { if (f.motion == Track.ROLL) continue; else break; }
                if (fs < r.s - 1) continue;
                float tta = (fs - r.s) / v;
                float fx = f.xAt(r.t + tta);
                if (f.motion == Track.ROLL) { tta = (fs - r.s) / (v + f.speed); fx = f.x; }
                // where this line has me when I get there (sweeping across from my current x)
                float px = reach < 0.01f ? cx : r.x + (cx - r.x) * Math.min(1, tta / reach);
                boolean near = Math.abs(px - fx) < f.lx + 0.95f;
                if (f.kind == Track.CRUMB) { if (!r.taken[k] && Math.abs(px - fx) < 0.9f && f.y < 1.5f) cost -= 0.35f * p.skill; continue; }
                if (f.kind == Track.RAMP && near && p.skill > 0.5f) { cost -= 1.5f; continue; }
                if (f.kind == Track.RAIL && Math.abs(cx - f.x) < 0.6f && p.skill > 0.6f) { cost -= 1f; continue; }
                if (!f.hazard() || r.decided[k] == 2 || r.taken[k]) continue;
                if (near) cost += f.kind == Track.BLOCK ? 12 : f.kind == Track.TRAP ? 8 : 5;
            }
            if (cost < bestCost) { bestCost = cost; bestX = cx; }
        }
        float look = Math.max(4, v * 0.55f);
        float want = (float) Math.atan2(bestX - r.x, look);
        want = Math.max(-0.9f, Math.min(0.9f, want));
        in.steer = Math.max(-1, Math.min(1, (want - r.th) * 3f));

        // react to what is right in front
        boolean clear = true;
        for (int k = Game.Ride0.first(tr, r.s); k < tr.feats.size(); k++) {
            Track.Feature f = tr.feats.get(k);
            float fs = f.sAt(r.t), d = fs - r.s;
            if (d > v * 1.2f + 2) { if (f.motion == Track.ROLL) continue; else break; }
            if (d < -0.5f || r.decided[k] == 2) continue;
            float close = v + (f.motion == Track.ROLL ? f.speed : 0); // closing speed
            float tt = d / close;
            float fx = f.motion == Track.ROLL ? f.x : f.xAt(r.t + tt);
            boolean inPath = Math.abs(r.x - fx) < f.lx + 0.7f;
            switch (f.kind) {
                case Track.HOLE: {
                    clear = false;
                    boolean ramped = false;
                    for (Track.Feature q : tr.feats) if (q.kind == Track.RAMP && Math.abs(q.s - (f.s - f.ls)) < 2f) { ramped = true; break; }
                    if (ramped) break; // let the ramp throw us
                    if (d - f.ls < v * 0.07f + 0.6f) in.presses |= Input.JUMP;
                    else in.jumpHeld = true;
                    break;
                }
                case Track.LOW: case Track.TRAP:
                    if (inPath) {
                        clear = false;
                        if (tt < 0.2f && d > 0) in.presses |= Input.JUMP;
                        else if (tt < 0.7f) in.jumpHeld = true;
                    }
                    break;
                case Track.HIGH:
                    if (tt < 0.6f) { in.duck = true; clear = false; }
                    break;
                case Track.BOOST:
                    if (sg.type == Track.LOOP || d < 10) clear = false;
                    break;
                default:
            }
        }
        if (sg.type == Track.LOOP) in.duck = true;
        else if (clear && p.skill > 0.3f && tr.ty[tr.at(r.s)] < -0.05f) in.duck = true; // tuck downhill
        if (r.v < 12 && r.stamina > 0.3f && !in.duck && p.skill > 0.2f) in.pump = true;
    }
}
