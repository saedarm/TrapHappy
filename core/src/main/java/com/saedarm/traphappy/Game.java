package com.saedarm.traphappy;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * All the rules: the board loop, building the contraption, and the ride itself.
 * Plain Java, fixed 60 Hz tick, never draws or plays sound: it appends Events.
 */
public final class Game {
    // ---------------------------------------------------------------- tuning
    public static final float DT = 1 / 60f;
    public static final int SPACES = 40, WIN_CHEESE = 25, MAX_ROUNDS = 30, MAX_PIECES = 12, WHISKERS = 3;
    public static final float CARD_TIME = 2.6f, HOP_TIME = 0.2f, ROLL_TIME = 0.9f, RESOLVE_TIME = 0.9f, BOT_THINK = 0.7f;
    // surf physics
    public static final float G = 22f;            // gravity along the track
    public static final float AIR_G = 24f;        // gravity while airborne
    public static final float DRAG = 0.0135f;     // quadratic air drag standing up
    public static final float DRAG_TUCK = 0.006f; // tucked (S held)
    public static final float FRICTION = 0.35f, CARVE_DRAG = 0.9f, WATER_DRAG = 0.9f;
    public static final float PUMP = 7.5f, PUMP_DRAIN = 0.45f, PUMP_REGEN = 0.22f;
    public static final float MIN_SPEED = 6.5f, LIFT_SPEED = 8f, LOOP_BOOST = 27f, BOOST_ADD = 7f;
    public static final float TURN = 2.8f, MAX_HEADING = 1.1f, SPIN_RATE = 620f;
    public static final float JUMP_MIN = 6.6f, JUMP_MAX = 10f, CHARGE_RATE = 1.8f;
    public static final float LAUNCH_MIN = 8f, LAUNCH_MAX = 20f;
    public static final float HIT_SLOW = 0.62f, STUN = 0.5f, BODY = 1.15f, BODY_TUCK = 0.6f, RADIUS = 0.45f;
    /** Score points per cheese at the finish (half rate after a wipeout). */
    public static final int POINTS_PER_CHEESE = 40, FINISH_BONUS = 2, HIT_TOLL = 1, WIPE_TOLL = 2;
    public static final int LAP_BONUS = 2, SPLAT_LOSS = 2, CHICKEN_LOSS = 1, CAGE_STEAL = 2, BUMP_STEAL = 1, BUMP_BACK = 2;

    // ---------------------------------------------------------------- board
    public static final int NORMAL = 0, CHEESE = 1, BUILD = 2, LAUNCH = 3, CAGE = 4, SLIDE = 5, TRAPDOOR = 6, HOLE = 7, CARD = 8, SHOP = 9;
    public static final String[] SPACE_NAME = {"Nothing happens", "Cheese", "Build", "Launch Pad", "Cage Zone", "Slide", "Trapdoor", "Mouse Hole", "Mousetrap Card", "Cheese Shop"};
    public static final String[] SPACE_TEXT = {
            "A rare moment of peace.",
            "+1 cheese.",
            "Add the next piece to the contraption. +1 cheese.",
            "Ride the contraption. Survive for cheese, splat and go home.",
            "If someone survives a ride while you stand here, the cage drops on you.",
            "Slide 3 spaces forward.",
            "Fall back 4 spaces.",
            "Home. Passing it pays +2 cheese.",
            "Draw a card. Could be great, could be a banana peel.",
            "Spend cheese on gear for your next ride."};

    // ---------------------------------------------------------------- items (held until your next ride)
    public static final int HELMET = 0, GREASE = 1, PARACHUTE = 2, MAGNET = 3, ITEMS = 4;
    public static final String[] ITEM_NAME = {"Crash Helmet", "Axle Grease", "Parachute", "Cheese Magnet"};
    public static final String[] ITEM_TEXT = {"+1 whisker on your next ride.", "Your next kick launches 20% faster.",
            "Fall off the track? Float down and keep your cheese.", "Your next survived ride pays double."};
    public static final int[] ITEM_COST = {2, 2, 3, 4};

    // ---------------------------------------------------------------- cards
    public static final String[] CARD_NAME = {"Cheese Heist", "Banana Peel", "Spring Shoes", "Duct Tape", "Moving Day", "Cheese Tax",
            "Express Elevator", "Free Build", "The Cat Woke Up", "Greased Up", "Parachute Drop", "Butterfingers"};
    public static final String[] CARD_TEXT = {"Steal 2 cheese from the leader.", "Slip back 3 spaces.", "Roll again.",
            "Free Crash Helmet: +1 whisker next ride.", "Swap places with a random mouse.", "Every other mouse pays you 1 cheese.",
            "Go straight to the next Launch Pad.", "Add a piece to the contraption. +1 cheese.", "Every mouse in a Cage Zone loses 1 cheese.",
            "Free Axle Grease: faster next kick.", "Free Parachute.", "Drop 2 cheese here. Next mouse to land here keeps it."};
    public static final int CARD_HEIST = 0, CARD_BANANA = 1, CARD_SPRING = 2, CARD_TAPE = 3, CARD_MOVING = 4, CARD_TAX = 5,
            CARD_EXPRESS = 6, CARD_BUILD = 7, CARD_CAT = 8, CARD_GREASE = 9, CARD_CHUTE = 10, CARD_BUTTER = 11;
    private final int[] cardDeck = new int[CARD_NAME.length];
    private int cardNext = CARD_NAME.length;
    public int lastCard = -1;
    public int shopSel;
    /** Cheese dropped on each space (Butterfingers). */
    public final int[] pile = new int[SPACES];
    public final int[] spaces = new int[SPACES];

    // ---------------------------------------------------------------- events
    public static final int E_TURN = 1, E_ROLL = 2, E_HOP = 3, E_LAND = 4, E_CHEESE = 5, E_BUILD = 6, E_DECIDE = 7,
            E_CHICKEN = 8, E_LAUNCH_READY = 9, E_KICK = 10, E_PIECE = 11, E_WARN = 12, E_JUMP = 13, E_LANDED = 14,
            E_HIT = 15, E_SPLAT = 16, E_SPLASH = 17, E_CLACK = 18, E_FINISH = 19, E_CAGE = 20, E_LAP = 21,
            E_SLIDE = 22, E_TRAPDOOR = 23, E_WIN = 24, E_DUCK = 25, E_LANE = 26, E_LOOP_TOP = 27, E_RESULT = 28, E_BOOST = 29,
            E_CARD = 30, E_SHOP = 31, E_BUY = 32, E_BUMP = 33, E_ITEM = 34, E_PILE = 35, E_SWAP = 36, E_SHOP_MOVE = 37, E_TELEPORT = 38,
            E_LOSE = 39, E_DROP = 40,
            E_CRUMB = 41, E_TRICK = 42, E_NEAR = 43, E_RAMP = 44, E_GRIND = 45, E_BONK = 46, E_PAY = 47, E_SKETCHY = 48, E_SNAP = 49;
    public static final int SPLAT_WHISKERS = 0, SPLAT_GAP = 1, SPLAT_LOOP = 2, SPLAT_EDGE = 3;
    public static final String[] SPLAT_WORD = {"Out of whiskers", "Fell in the gap", "Fell off the loop", "Fell off the edge"};

    public final List<Event> events = new ArrayList<>();

    // ---------------------------------------------------------------- players
    public static final class Player {
        public final int id; public String name; public boolean bot; public float skill;
        public int pos, cheese, rides, survived, splats, chickens;
        public int hopFrom; // space before the current hop (for animation)
        public final boolean[] items = new boolean[ITEMS];
        public int cardsDrawn, bumps, itemsBought, bestScore, tollsEarned;
        Player(int id, String name, boolean bot, float skill) { this.id = id; this.name = name; this.bot = bot; this.skill = skill; }
    }
    public final List<Player> players = new ArrayList<>();
    public final Input[] inputs;

    // ---------------------------------------------------------------- state
    public static final int ROLL = 0, MOVING = 1, DECIDE = 2, LAUNCHING = 3, RIDING = 4, RIDE_OVER = 5, CAGE_DROP = 6, RESOLVE = 7, GAME_OVER = 8, CARD_SHOW = 9, SHOPPING = 10;
    public int phase = ROLL;
    public float phaseT;
    public int turn, round = 1, die, movesLeft, winner = -1;
    public boolean rolled;
    public final int[] pieces = new int[MAX_PIECES];
    public int pieceCount;
    /** Who built each piece (they get paid when rivals crash on it). */
    public final int[] pieceOwner = new int[MAX_PIECES];
    private final int[] deck = new int[MAX_PIECES];
    public Track track;
    public final Ride ride = new Ride();
    public final List<Integer> cageVictims = new ArrayList<>();
    public final long seed;
    public final Random rng;
    /** When true, a bot's ride is simulated in one go instead of in real time. */
    public boolean skipBotRides;

    public Game(long seed, String[] names, boolean[] bots, float[] skills) {
        this.seed = seed;
        rng = new Random(seed);
        for (int i = 0; i < names.length; i++) players.add(new Player(i, names[i], bots[i], skills[i]));
        inputs = new Input[names.length];
        for (int i = 0; i < inputs.length; i++) inputs[i] = new Input();
        layBoard();
        for (int i = 0; i < MAX_PIECES; i++) deck[i] = Track.BUILDABLE[i % Track.BUILDABLE.length];
        for (int i = MAX_PIECES - 1; i > 0; i--) { int j = rng.nextInt(i + 1); int t = deck[i]; deck[i] = deck[j]; deck[j] = t; }
        rebuildTrack();
        events.add(new Event(E_TURN, 0, 0, 0));
    }

    private void layBoard() {
        // fixed layout so players learn it: 5 launch pads, 8 builds, 9 cheese, 5 cage zones, 4 cards, 2 shops
        int[] layout = {HOLE, NORMAL, CHEESE, BUILD, CARD, CAGE, LAUNCH, CHEESE, SHOP, BUILD,
                SLIDE, CHEESE, BUILD, CAGE, CARD, LAUNCH, CHEESE, BUILD, CAGE, NORMAL,
                CHEESE, BUILD, CARD, TRAPDOOR, LAUNCH, CAGE, CHEESE, BUILD, SHOP, SLIDE,
                CHEESE, BUILD, LAUNCH, CAGE, CARD, CHEESE, BUILD, TRAPDOOR, LAUNCH, CHEESE};
        System.arraycopy(layout, 0, spaces, 0, SPACES);
    }

    public void rebuildTrack() { track = Track.build(pieces, pieceOwner, pieceCount, seed * 31 + pieceCount); }

    public Player current() { return players.get(turn); }

    // ---------------------------------------------------------------- tick
    public void tick() {
        phaseT += DT;
        Player p = current();
        Input in = inputs[turn];
        switch (phase) {
            case ROLL:
                if (!rolled && (in.has(Input.CONFIRM) || (p.bot && phaseT > BOT_THINK))) {
                    rolled = true;
                    die = 1 + rng.nextInt(6);
                    movesLeft = die;
                    phaseT = 0;
                    events.add(new Event(E_ROLL, die, p.id, 0));
                }
                if (rolled && phaseT > ROLL_TIME) setPhase(MOVING);
                break;
            case MOVING:
                if (phaseT >= HOP_TIME) {
                    phaseT = 0;
                    p.hopFrom = p.pos;
                    p.pos = (p.pos + 1) % SPACES;
                    movesLeft--;
                    events.add(new Event(E_HOP, p.id, p.pos, 0));
                    if (p.pos == 0) { p.cheese += LAP_BONUS; events.add(new Event(E_LAP, p.id, LAP_BONUS, 0)); }
                    if (movesLeft <= 0) land(p);
                }
                break;
            case DECIDE:
                boolean go = in.has(Input.CONFIRM), no = in.has(Input.DECLINE);
                if (p.bot && phaseT > BOT_THINK * 1.4f) { go = Bot.wantsToRide(this, p); no = !go; }
                if (go) startLaunch();
                else if (no) {
                    int loss = Math.min(CHICKEN_LOSS, p.cheese);
                    p.cheese -= loss; p.chickens++;
                    events.add(new Event(E_CHICKEN, p.id, loss, 0));
                    setPhase(RESOLVE);
                }
                break;
            case LAUNCHING:
                ride.meter = 0.5f - 0.5f * (float) Math.cos(phaseT * 3.4f);
                if (p.bot) Bot.fillLaunch(this, p, in);
                if (in.has(Input.CONFIRM) || phaseT > 7f) kick(ride.meter);
                break;
            case RIDING:
                if (p.bot) Bot.fillRide(this, p, in);
                ride.tick(this, in);
                if (ride.done) setPhase(RIDE_OVER);
                break;
            case RIDE_OVER:
                if (phaseT > (ride.splat ? 3.6f : 1.6f)) finishRide(p);
                break;
            case CAGE_DROP:
                if (phaseT > 2.6f) setPhase(RESOLVE);
                break;
            case CARD_SHOW:
                if (phaseT > CARD_TIME || (!p.bot && phaseT > 0.8f && in.has(Input.CONFIRM))) applyCard(p);
                break;
            case SHOPPING:
                if (p.bot) {
                    if (phaseT > BOT_THINK * 1.5f) { int b = Bot.shopChoice(this, p); if (b >= 0) buy(p, b); else leaveShop(p); }
                } else {
                    if (in.has(Input.LEFT)) { shopSel = (shopSel + ITEMS - 1) % ITEMS; events.add(new Event(E_SHOP_MOVE, shopSel, 0, 0)); }
                    if (in.has(Input.RIGHT)) { shopSel = (shopSel + 1) % ITEMS; events.add(new Event(E_SHOP_MOVE, shopSel, 0, 0)); }
                    if (in.has(Input.CONFIRM)) { if (canBuy(p, shopSel)) buy(p, shopSel); else events.add(new Event(E_BUY, p.id, -1, 0)); }
                    else if (in.has(Input.DECLINE)) leaveShop(p);
                }
                break;
            case RESOLVE:
                if (phaseT > RESOLVE_TIME) nextTurn();
                break;
            default:
                break;
        }
        in.presses = 0;
    }

    private void setPhase(int ph) { phase = ph; phaseT = 0; }

    private void land(Player p) {
        int t = spaces[p.pos];
        // bump anyone already standing here (not at home): they slide back 2 and drop 1 cheese to you
        if (p.pos != 0) {
            for (Player o : players) {
                if (o == p || o.pos != p.pos) continue;
                int steal = Math.min(BUMP_STEAL, o.cheese);
                o.cheese -= steal; p.cheese += steal; p.bumps++;
                o.hopFrom = o.pos;
                o.pos = (o.pos - BUMP_BACK + SPACES) % SPACES;
                events.add(new Event(E_BUMP, p.id, o.id, steal));
            }
        }
        if (pile[p.pos] > 0) { int n = pile[p.pos]; pile[p.pos] = 0; p.cheese += n; events.add(new Event(E_PILE, p.id, n, 0)); }
        events.add(new Event(E_LAND, p.id, t, 0));
        switch (t) {
            case CHEESE: give(p, 1); setPhase(RESOLVE); break;
            case BUILD: build(p); setPhase(RESOLVE); break;
            case CARD: drawCard(p); break;
            case SHOP: shopSel = Bot.firstAffordable(this, p); setPhase(SHOPPING); events.add(new Event(E_SHOP, p.id, 0, 0)); break;
            case LAUNCH: setPhase(DECIDE); events.add(new Event(E_DECIDE, p.id, 0, 0)); break;
            case SLIDE: movesLeft = 3; events.add(new Event(E_SLIDE, p.id, 3, 0)); setPhase(MOVING); break;
            case TRAPDOOR:
                p.hopFrom = p.pos;
                p.pos = (p.pos - 4 + SPACES) % SPACES;
                events.add(new Event(E_TRAPDOOR, p.id, p.pos, 0));
                setPhase(RESOLVE);
                break;
            default: setPhase(RESOLVE);
        }
    }

    private void build(Player p) {
        if (pieceCount < MAX_PIECES) {
            pieces[pieceCount] = deck[pieceCount];
            pieceOwner[pieceCount] = p.id;
            pieceCount++;
            rebuildTrack();
            events.add(new Event(E_BUILD, p.id, pieces[pieceCount - 1], pieceCount));
        }
        give(p, 1);
    }

    // ---------------------------------------------------------------- cards
    private void drawCard(Player p) {
        if (cardNext >= cardDeck.length) {
            for (int i = 0; i < cardDeck.length; i++) cardDeck[i] = i;
            for (int i = cardDeck.length - 1; i > 0; i--) { int j = rng.nextInt(i + 1); int x = cardDeck[i]; cardDeck[i] = cardDeck[j]; cardDeck[j] = x; }
            cardNext = 0;
        }
        lastCard = cardDeck[cardNext++];
        p.cardsDrawn++;
        setPhase(CARD_SHOW);
        events.add(new Event(E_CARD, p.id, lastCard, 0));
    }

    private void applyCard(Player p) {
        setPhase(RESOLVE);
        switch (lastCard) {
            case CARD_HEIST: {
                Player victim = null;
                for (Player o : players) if (o != p && (victim == null || o.cheese > victim.cheese)) victim = o;
                if (victim != null) { int n = Math.min(2, victim.cheese); victim.cheese -= n; p.cheese += n; events.add(new Event(E_LOSE, victim.id, n, p.id)); events.add(new Event(E_CHEESE, p.id, n, 0)); }
                break;
            }
            case CARD_BANANA:
                p.hopFrom = p.pos;
                p.pos = (p.pos - 3 + SPACES) % SPACES;
                events.add(new Event(E_TRAPDOOR, p.id, p.pos, 0));
                break;
            case CARD_SPRING:
                rolled = false;
                setPhase(ROLL);
                events.add(new Event(E_TURN, p.id, round, 1));
                break;
            case CARD_TAPE: grant(p, HELMET); break;
            case CARD_GREASE: grant(p, GREASE); break;
            case CARD_CHUTE: grant(p, PARACHUTE); break;
            case CARD_MOVING: {
                if (players.size() < 2) break;
                Player o;
                do { o = players.get(rng.nextInt(players.size())); } while (o == p);
                int a = p.pos; p.hopFrom = p.pos; o.hopFrom = o.pos; p.pos = o.pos; o.pos = a;
                events.add(new Event(E_SWAP, p.id, o.id, 0));
                break;
            }
            case CARD_TAX: {
                int total = 0;
                for (Player o : players) if (o != p && o.cheese > 0) { o.cheese--; total++; events.add(new Event(E_LOSE, o.id, 1, p.id)); }
                if (total > 0) give(p, total);
                break;
            }
            case CARD_EXPRESS: {
                int k = p.pos;
                for (int i = 1; i <= SPACES; i++) { int q = (p.pos + i) % SPACES; if (spaces[q] == LAUNCH) { k = q; break; } }
                p.hopFrom = p.pos;
                if (k < p.pos) { p.cheese += LAP_BONUS; events.add(new Event(E_LAP, p.id, LAP_BONUS, 0)); }
                p.pos = k;
                events.add(new Event(E_TELEPORT, p.id, k, 0));
                setPhase(DECIDE);
                events.add(new Event(E_DECIDE, p.id, 0, 0));
                break;
            }
            case CARD_BUILD: build(p); break;
            case CARD_CAT:
                for (Player o : players) if (spaces[o.pos] == CAGE && o.cheese > 0) { o.cheese--; events.add(new Event(E_LOSE, o.id, 1, -1)); }
                break;
            case CARD_BUTTER: {
                int n = Math.min(2, p.cheese);
                p.cheese -= n; pile[p.pos] += n;
                events.add(new Event(E_DROP, p.id, n, p.pos));
                break;
            }
            default:
        }
    }

    private void grant(Player p, int item) {
        p.items[item] = true;
        events.add(new Event(E_BUY, p.id, item, 0));
    }

    // ---------------------------------------------------------------- shop
    public boolean canBuy(Player p, int item) { return !p.items[item] && p.cheese >= ITEM_COST[item]; }

    private void buy(Player p, int item) {
        p.cheese -= ITEM_COST[item];
        p.items[item] = true;
        p.itemsBought++;
        events.add(new Event(E_BUY, p.id, item, ITEM_COST[item]));
        setPhase(RESOLVE);
    }

    private void leaveShop(Player p) { setPhase(RESOLVE); events.add(new Event(E_SHOP, p.id, 1, 0)); }

    /** Debug: put the current player on a space and resolve it. */
    public void debugLand(int pos, int cheese) { current().pos = pos; current().cheese = cheese; land(current()); }

    private void give(Player p, int n) { p.cheese += n; events.add(new Event(E_CHEESE, p.id, n, 0)); }

    public void startLaunch() {
        Player p = current();
        p.rides++;
        ride.reset(this);
        if (p.items[HELMET]) { p.items[HELMET] = false; ride.maxHits++; events.add(new Event(E_ITEM, HELMET, p.id, 0)); }
        setPhase(LAUNCHING);
        events.add(new Event(E_LAUNCH_READY, p.id, 0, 0));
    }

    private void kick(float power) {
        ride.power = power;
        ride.v = LAUNCH_MIN + (LAUNCH_MAX - LAUNCH_MIN) * power;
        ride.rider = current().id;
        if (current().items[GREASE]) { current().items[GREASE] = false; ride.v *= 1.2f; events.add(new Event(E_ITEM, GREASE, current().id, 0)); }
        events.add(new Event(E_KICK, current().id, 0, power));
        setPhase(RIDING);
        if (current().bot && skipBotRides) {
            int guard = 0;
            while (!ride.done && guard++ < 60 * 120) { Bot.fillRide(this, current(), inputs[turn]); ride.tick(this, inputs[turn]); inputs[turn].presses = 0; }
            if (!ride.done) { ride.done = true; ride.splat = true; ride.cause = SPLAT_WHISKERS; ride.wipeOwner = -1; }
            setPhase(RIDE_OVER);
            phaseT = 4f;
        }
    }

    /** Rough finish pay for the HUD: bonus plus what a decent run scores per section. */
    public int rideReward() { return FINISH_BONUS + Math.round(track.length * 0.13f / POINTS_PER_CHEESE); }

    private void finishRide(Player p) {
        Ride r = ride;
        p.bestScore = Math.max(p.bestScore, r.points);
        // owners of pieces the rider crashed on get paid first, from the rider's stash
        for (int o = 0; o < players.size(); o++) {
            int owed = r.ownerHits[o] * HIT_TOLL + (r.splat && r.wipeOwner == o ? WIPE_TOLL : 0);
            if (owed <= 0 || o == p.id) continue;
            owed = Math.min(owed, p.cheese + r.points / POINTS_PER_CHEESE);
            if (owed <= 0) continue;
            players.get(o).cheese += owed; players.get(o).tollsEarned += owed;
            p.cheese -= owed;
            events.add(new Event(E_PAY, o, owed, p.id));
        }
        if (r.splat && r.cause != SPLAT_WHISKERS && p.items[PARACHUTE]) {
            p.items[PARACHUTE] = false;
            p.splats++;
            int gain = r.points / (POINTS_PER_CHEESE * 2);
            p.cheese = Math.max(0, p.cheese + gain);
            events.add(new Event(E_ITEM, PARACHUTE, p.id, 0));
            events.add(new Event(E_RESULT, p.id, gain, r.cause));
            setPhase(RESOLVE);
        } else if (r.splat) {
            int gain = r.points / (POINTS_PER_CHEESE * 2);
            p.cheese += gain;
            int loss = Math.min(SPLAT_LOSS, p.cheese);
            p.cheese -= loss; p.splats++;
            p.hopFrom = p.pos;
            p.pos = 0;
            events.add(new Event(E_RESULT, p.id, gain - loss, r.cause));
            setPhase(RESOLVE);
        } else {
            p.survived++;
            int pay = FINISH_BONUS + r.points / POINTS_PER_CHEESE;
            if (p.items[MAGNET]) { p.items[MAGNET] = false; pay *= 2; events.add(new Event(E_ITEM, MAGNET, p.id, 0)); }
            p.cheese += pay;
            p.cheese = Math.max(0, p.cheese);
            events.add(new Event(E_RESULT, p.id, pay, -1));
            cageVictims.clear();
            for (Player o : players) {
                if (o == p || spaces[o.pos] != CAGE) continue;
                int steal = Math.min(CAGE_STEAL, o.cheese);
                o.cheese -= steal; p.cheese += steal;
                cageVictims.add(o.id);
                events.add(new Event(E_CAGE, o.id, steal, p.id));
            }
            setPhase(CAGE_DROP);
            if (cageVictims.isEmpty()) phaseT = 1.6f; // shorter when nobody is caught
        }
        p.cheese = Math.max(0, p.cheese);
    }

    private void nextTurn() {
        for (Player p : players) if (p.cheese >= WIN_CHEESE) { win(p); return; }
        turn = (turn + 1) % players.size();
        if (turn == 0) {
            round++;
            if (round > MAX_ROUNDS) {
                Player best = players.get(0);
                for (Player p : players) if (p.cheese > best.cheese) best = p;
                win(best);
                return;
            }
        }
        rolled = false;
        setPhase(ROLL);
        events.add(new Event(E_TURN, turn, round, 0));
    }

    private void win(Player p) { winner = p.id; setPhase(GAME_OVER); events.add(new Event(E_WIN, p.id, 0, 0)); }

    /** Small helper shared with Bot. */
    public static final class Ride0 { public static int first(Track tr, float from) { return Ride.firstFeature(tr, from); } }

    // ================================================================ ride
    public static final class Ride {
        // position on the course: distance along, sideways offset, heading relative to the track (radians)
        public float s, x, th, v, h, vy, spin, stun, meter, power, t, charge, stamina = 1, grabT, airT, clackT, railEnd, comboT;
        public int hits, maxHits = WHISKERS, cause, combo, points, crumbs, tricks, nearMisses, seg = -1, warned = -1, rider, wipeOwner = -1;
        public boolean crouch, done, splat, onRail, grabbing, pumping;
        public final int[] ownerHits = new int[8];
        /** Per feature: crumb taken / hazard already passed or hit. */
        public boolean[] taken = new boolean[0];
        public float[] cool = new float[0];
        public int[] decided = new int[0]; // bot: 0 undecided, 1 handle, 2 botch

        void reset(Game g) {
            s = 0; x = 0; th = 0; v = 0; h = 0; vy = 0; spin = 0; stun = 0; t = 0; charge = 0; stamina = 1; grabT = 0; airT = 0; clackT = 0; comboT = 0;
            hits = 0; maxHits = WHISKERS; cause = 0; combo = 0; points = 0; crumbs = 0; tricks = 0; nearMisses = 0; seg = -1; warned = -1; wipeOwner = -1;
            crouch = false; done = false; splat = false; onRail = false; grabbing = false; pumping = false;
            java.util.Arrays.fill(ownerHits, 0);
            int nf = g.track.feats.size();
            taken = new boolean[nf]; cool = new float[nf]; decided = new int[nf];
        }

        public boolean airborne() { return !onRail && (h > 0.001f || vy > 0); }
        public int mult() { return 1 + Math.min(2, combo / 12); }

        private void score(Game g, int base, int kind) {
            int p = base * mult();
            points += p;
            g.events.add(new Event(kind, p, mult(), x));
        }

        void tick(Game g, Input in) {
            if (done) return;
            Track tr = g.track;
            t += DT;
            int i = tr.at(s);
            int segIdx = tr.segIndex(s);
            Track.Seg sg = tr.segs.get(segIdx);
            if (segIdx != seg) { seg = segIdx; g.events.add(new Event(E_PIECE, sg.type, segIdx, sg.owner)); }
            boolean inLoop = sg.type == Track.LOOP && tr.uy[i] < 0.9f || sg.type == Track.CORKSCREW && tr.uy[i] < 0.9f;
            boolean grounded = !airborne();

            // ---- controls
            float steer = Math.max(-1, Math.min(1, in.steer));
            if (stun > 0) { stun -= DT; steer = 0; }
            crouch = in.duck;
            if (grounded) {
                th += steer * TURN * DT;
                if (!in.duck && Math.abs(steer) < 0.05f) th *= 1 - 0.6f * DT; // drift back toward straight
                th = Math.max(-MAX_HEADING, Math.min(MAX_HEADING, th));
                if (onRail) th *= 1 - 6 * DT;
                if (in.jumpHeld && !inLoop) charge = Math.min(1, charge + DT * CHARGE_RATE);
                if (in.has(Input.JUMP) && !inLoop) {
                    vy = JUMP_MIN + (JUMP_MAX - JUMP_MIN) * charge;
                    charge = 0; onRail = false; airT = 0; spin = 0; grabT = 0;
                    g.events.add(new Event(E_JUMP, 0, 0, v));
                }
            } else {
                spin += steer * SPIN_RATE * DT;
                grabbing = in.grab;
                if (grabbing) grabT += DT;
            }

            // ---- speed
            float slope = tr.ty[i];
            pumping = in.pump && grounded && stamina > 0.02f && !onRail;
            if (tr.liftAt[i] && slope > 0.1f && v < LIFT_SPEED) {
                v = LIFT_SPEED;
                clackT -= DT;
                if (clackT <= 0) { clackT = 0.22f; g.events.add(new Event(E_CLACK, 0, 0, 0)); }
            } else {
                float a = -G * slope - (crouch ? DRAG_TUCK : DRAG) * v * v - FRICTION;
                if (grounded && !onRail) a -= CARVE_DRAG * Math.abs((float) Math.sin(th)) * v * 0.25f;
                if (tr.water[i] && grounded) a -= WATER_DRAG * v * 0.5f;
                if (onRail) a = -G * slope * 0.6f - 0.002f * v * v;
                if (pumping) a += PUMP;
                v += a * DT;
                v = Math.max(v, inLoop ? 0.5f : MIN_SPEED);
            }
            stamina = pumping ? Math.max(0, stamina - PUMP_DRAIN * DT) : Math.min(1, stamina + PUMP_REGEN * DT);

            // ---- move
            float prevS = s;
            s += v * (float) Math.cos(th) * DT;
            x += v * (float) Math.sin(th) * DT;
            if (onRail) {
                if (s > railEnd) { onRail = false; vy = 3; g.events.add(new Event(E_JUMP, 1, 0, v)); }
                else if (((int) (t * 4)) != ((int) ((t - DT) * 4))) score(g, 1, E_GRIND);
            }
            if (!grounded && !onRail) {
                h += vy * DT;
                vy -= AIR_G * DT;
                airT += DT;
                if (h <= 0) { h = 0; vy = 0; if (land(g, tr)) return; }
            }
            i = tr.at(s);

            if (tr.water[i] && !tr.water[tr.at(prevS)] && !airborne()) g.events.add(new Event(E_SPLASH, 0, 0, v));

            // ---- edges
            float hwNow = tr.hw[i];
            if (Math.abs(x) > hwNow - RADIUS) {
                if (tr.curb[i] && h < 0.45f) {
                    x = Math.signum(x) * (hwNow - RADIUS);
                    th = -th * 0.4f;
                    v *= 0.88f;
                    g.events.add(new Event(E_BONK, 0, 0, v));
                } else if (!airborne() && Math.abs(x) > hwNow) { splat(g, SPLAT_EDGE, sg.owner); return; }
            }
            if (sg.type == Track.LOOP && tr.uy[i] < -0.25f && v * v < G * Track.LOOP_R * -tr.uy[i] * 0.92f) { splat(g, SPLAT_LOOP, sg.owner); return; }
            if (sg.type == Track.LOOP && tr.uy[i] < -0.97f && (prevS % 1f) < 0.5f) g.events.add(new Event(E_LOOP_TOP, 0, 0, v));

            // ---- features near the rider
            float body = crouch ? BODY_TUCK : BODY;
            for (int k = firstFeature(tr, s - 6); k < tr.feats.size(); k++) {
                Track.Feature f = tr.feats.get(k);
                if (f.s - f.ls > s + 6 && f.motion != Track.ROLL) break;
                if (f.motion == Track.ROLL && f.s - f.travel > s + 6) break;
                float fs = f.sAt(t), fx = f.xAt(t);
                float ds = Math.abs(s - fs), dx = Math.abs(x - fx);
                switch (f.kind) {
                    case Track.CRUMB:
                        if (!taken[k] && ds < 0.9f && dx < 0.95f && Math.abs(h - f.y) < 1.1f) { taken[k] = true; crumbs++; combo++; comboT = 2.5f; score(g, 1, E_CRUMB); }
                        break;
                    case Track.RAMP:
                        if (h < 0.8f && !onRail && prevS < fs && s >= fs && dx < f.lx) {
                            vy = Math.max(vy, 3 + v * 0.42f); if (h <= 0.001f) { airT = 0; spin = 0; grabT = 0; }
                            g.events.add(new Event(E_RAMP, 0, 0, v));
                        }
                        break;
                    case Track.BOOST:
                        if (prevS < fs && s >= fs && dx < f.lx + 0.5f) {
                            v = sg.type == Track.LOOP ? Math.max(v, LOOP_BOOST) : v + BOOST_ADD;
                            g.events.add(new Event(E_BOOST, 0, 0, v));
                        }
                        break;
                    case Track.RAIL:
                        break; // handled on landing
                    case Track.HOLE:
                        break; // solid[] handles it
                    default: { // hazards
                        boolean overlapS = ds < f.ls + RADIUS, overlapX = dx < f.lx + RADIUS;
                        boolean blocked;
                        if (f.kind == Track.HIGH) blocked = h + body > f.bottom && h < f.top;
                        else blocked = h < f.top;
                        if (overlapS && overlapX && blocked && t >= cool[k]) {
                            cool[k] = t + 1.2f;
                            taken[k] = true;
                            hit(g, f, k);
                            if (done) return;
                        } else if (!taken[k] && prevS < fs && s >= fs && !overlapX && dx < f.lx + RADIUS + 1.3f) {
                            taken[k] = true;
                            nearMisses++; combo += 2; comboT = 2.5f;
                            score(g, 3, E_NEAR);
                        } else if (!taken[k] && s > fs + f.ls + 1) taken[k] = true;
                        if (f.kind == Track.TRAP && !taken[k] && ds < 2.2f && dx < 2.2f && cool[k] == 0) { cool[k] = 0.0001f; g.events.add(new Event(E_SNAP, k, 0, 0)); }
                    }
                }
            }
            comboT -= DT;
            if (comboT <= 0 && combo > 0) combo = Math.max(0, combo - 1);
            if (!airborne() && !tr.solid[tr.at(s)]) { splat(g, SPLAT_GAP, sg.owner); return; }

            // ---- warnings: next hazard in front of me within ~1.1 s
            for (int k = firstFeature(tr, s); k < tr.feats.size(); k++) {
                Track.Feature f = tr.feats.get(k);
                float tta = (f.sAt(t) - s) / Math.max(v, 1);
                if (tta > 1.1f) { if (f.motion != Track.ROLL) break; else continue; }
                if (tta < 0 || k == warned || taken[k]) continue;
                boolean danger = f.kind == Track.HOLE || f.kind == Track.BOOST && sg.type == Track.LOOP
                        || f.hazard() && Math.abs(f.xAt(t + tta) - (x + v * (float) Math.sin(th) * tta)) < f.lx + 1.2f;
                if (danger) { warned = k; g.events.add(new Event(E_WARN, f.kind == Track.BOOST ? 8 : f.kind, k, tta)); break; }
            }

            if (s >= tr.length) { s = tr.length; done = true; g.events.add(new Event(E_FINISH, 0, 0, v)); }
        }

        /** Touchdown: score the trick or eat it. Returns true if the ride ended. */
        private boolean land(Game g, Track tr) {
            int i = tr.at(s);
            Track.Seg sg = tr.segAt(s);
            if (!tr.solid[i]) { splat(g, SPLAT_GAP, sg.owner); return true; }
            if (Math.abs(x) > tr.hw[i]) { splat(g, SPLAT_EDGE, sg.owner); return true; }
            float a = Math.abs(spin) % 360f;
            boolean clean = a < 55 || a > 305;
            int turns = Math.round(Math.abs(spin) / 360f);
            if (grabbing) clean = false;
            if (!clean && Math.abs(spin) > 100 || grabbing) {
                g.events.add(new Event(E_SKETCHY, 0, 0, spin));
                hits++; combo = 0; stun = STUN; v *= 0.8f;
                g.events.add(new Event(E_HIT, -1, -1, hits));
                if (hits >= maxHits) { splat(g, SPLAT_WHISKERS, sg.owner); return true; }
            } else {
                int base = 0;
                if (turns >= 1) base += turns == 1 ? 8 : turns == 2 ? 20 : 35;
                if (grabT > 0.3f) base += Math.round(grabT * 6);
                if (airT > 1.0f) base += 2;
                if (base > 0) { tricks++; combo += 5; comboT = 3f; score(g, base, E_TRICK); g.events.get(g.events.size() - 1).b2 = turns * 1000 + Math.round(grabT * 10); }
            }
            spin = 0; grabT = 0; grabbing = false; airT = 0;
            // rails
            for (Track.Feature f : tr.feats) {
                if (f.kind != Track.RAIL) continue;
                if (Math.abs(s - f.s) < f.ls && Math.abs(x - f.x) < 0.9f) {
                    onRail = true; x = f.x; th = 0; railEnd = f.s + f.ls; h = 0;
                    g.events.add(new Event(E_GRIND, 0, 0, 0));
                    break;
                }
            }
            g.events.add(new Event(E_LANDED, 0, 0, v));
            return false;
        }

        private void hit(Game g, Track.Feature f, int k) {
            hits++;
            combo = 0;
            v = Math.max(MIN_SPEED, v * HIT_SLOW);
            stun = STUN;
            th = 0;
            x += (x > f.xAt(t) ? 1 : -1) * 0.8f;
            if (f.owner >= 0 && f.owner != rider) ownerHits[f.owner]++;
            g.events.add(new Event(E_HIT, f.kind, f.vis, hits));
            if (hits >= maxHits) splat(g, SPLAT_WHISKERS, f.owner);
        }

        static int firstFeature(Track tr, float from) {
            int lo = 0, hi = tr.feats.size();
            while (lo < hi) { int mid = (lo + hi) >>> 1; if (tr.feats.get(mid).s + 30 < from) lo = mid + 1; else hi = mid; }
            return lo;
        }

        private void splat(Game g, int why, int owner) {
            done = true; splat = true; cause = why;
            wipeOwner = owner != rider ? owner : -1;
            g.events.add(new Event(E_SPLAT, why, owner, v));
        }
    }
}
