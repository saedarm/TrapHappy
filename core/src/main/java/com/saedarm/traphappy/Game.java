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
    public static final int SPACES = 40, WIN_CHEESE = 18, MAX_ROUNDS = 30, MAX_PIECES = 12, WHISKERS = 3;
    public static final float CARD_TIME = 2.6f, HOP_TIME = 0.2f, ROLL_TIME = 0.9f, RESOLVE_TIME = 0.9f, BOT_THINK = 0.7f;
    public static final float G = 22f;            // gravity along the track
    public static final float DRAG = 0.019f;      // quadratic air drag
    public static final float DRAG_TUCK = 0.008f; // ducking = tucked = faster
    public static final float FRICTION = 0.5f;
    public static final float MIN_SPEED = 7f, LIFT_SPEED = 7f, BOOST_V = 22.5f;
    public static final float JUMP_V = 7.5f, JUMP_G = 24f, LANE_SPEED = 7f;
    public static final float LAUNCH_MIN = 7f, LAUNCH_MAX = 22f;
    public static final float HIT_SLOW = 0.6f, STUN = 0.45f;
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
            E_LOSE = 39, E_DROP = 40;
    public static final int SPLAT_WHISKERS = 0, SPLAT_GAP = 1, SPLAT_LOOP = 2;
    public static final String[] SPLAT_WORD = {"Out of whiskers", "Fell in the gap", "Fell off the loop"};

    public final List<Event> events = new ArrayList<>();

    // ---------------------------------------------------------------- players
    public static final class Player {
        public final int id; public String name; public boolean bot; public float skill;
        public int pos, cheese, rides, survived, splats, chickens;
        public int hopFrom; // space before the current hop (for animation)
        public final boolean[] items = new boolean[ITEMS];
        public int cardsDrawn, bumps, itemsBought;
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

    public void rebuildTrack() { track = Track.build(pieces, pieceCount, seed * 31 + pieceCount); }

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
        if (current().items[GREASE]) { current().items[GREASE] = false; ride.v *= 1.2f; events.add(new Event(E_ITEM, GREASE, current().id, 0)); }
        events.add(new Event(E_KICK, current().id, 0, power));
        setPhase(RIDING);
        if (current().bot && skipBotRides) {
            int guard = 0;
            while (!ride.done && guard++ < 60 * 120) { Bot.fillRide(this, current(), inputs[turn]); ride.tick(this, inputs[turn]); inputs[turn].presses = 0; }
            if (!ride.done) { ride.done = true; ride.splat = true; ride.cause = SPLAT_WHISKERS; }
            setPhase(RIDE_OVER);
            phaseT = 4f;
        }
    }

    /** Reward for surviving a ride right now. */
    public int rideReward() { return 2 + pieceCount / 2; }

    private void finishRide(Player p) {
        if (ride.splat && ride.cause != SPLAT_WHISKERS && p.items[PARACHUTE]) {
            p.items[PARACHUTE] = false;
            p.splats++;
            events.add(new Event(E_ITEM, PARACHUTE, p.id, 0));
            events.add(new Event(E_RESULT, p.id, 0, ride.cause));
            setPhase(RESOLVE);
        } else if (ride.splat) {
            int loss = Math.min(SPLAT_LOSS, p.cheese);
            p.cheese -= loss; p.splats++;
            p.hopFrom = p.pos;
            p.pos = 0;
            events.add(new Event(E_RESULT, p.id, -loss, ride.cause));
            setPhase(RESOLVE);
        } else {
            p.survived++;
            int r = rideReward();
            if (p.items[MAGNET]) { p.items[MAGNET] = false; r *= 2; events.add(new Event(E_ITEM, MAGNET, p.id, 0)); }
            p.cheese += r;
            events.add(new Event(E_RESULT, p.id, r, -1));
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

    // ================================================================ ride
    public static final class Ride {
        public float s, v, laneX, h, vy, stun, meter, power, t, clackT;
        public int lane, hits, maxHits = WHISKERS, cause, warned = -1, seg = -1;
        public boolean ducking, done, splat, falling, wasAirborne;
        public int[] decided = new int[64]; // bot: per obstacle, 0 = undecided, 1 = handle, 2 = botch

        void reset(Game g) {
            s = 0; v = 0; laneX = 0; lane = 0; h = 0; vy = 0; stun = 0; t = 0; hits = 0; maxHits = WHISKERS; cause = 0; warned = -1; seg = -1;
            ducking = false; done = false; splat = false; falling = false; wasAirborne = false; clackT = 0;
            java.util.Arrays.fill(decided, 0);
        }

        public boolean airborne() { return h > 0.02f || vy > 0; }

        void tick(Game g, Input in) {
            if (done) return;
            Track tr = g.track;
            t += DT;
            int i = tr.at(s);
            Track.Seg sg = tr.segAt(s);
            int segIdx = tr.segs.indexOf(sg);
            if (segIdx != seg) { seg = segIdx; g.events.add(new Event(E_PIECE, sg.type, segIdx, 0)); }
            boolean inLoop = sg.type == Track.LOOP || sg.type == Track.CORKSCREW;

            // controls
            if (stun > 0) stun -= DT;
            else {
                if (in.has(Input.LEFT) && lane > -1) { lane--; g.events.add(new Event(E_LANE, -1, 0, 0)); }
                if (in.has(Input.RIGHT) && lane < 1) { lane++; g.events.add(new Event(E_LANE, 1, 0, 0)); }
            }
            boolean duckNow = in.duck && !airborne();
            if (duckNow && !ducking) g.events.add(new Event(E_DUCK, 0, 0, 0));
            ducking = duckNow;
            if (in.has(Input.JUMP) && !airborne() && !ducking && !inLoop && !falling) {
                vy = JUMP_V;
                g.events.add(new Event(E_JUMP, 0, 0, v));
            }
            float dl = lane - laneX, step = LANE_SPEED * DT;
            laneX += Math.abs(dl) < step ? dl : Math.signum(dl) * step;

            // speed along the track
            float slope = tr.ty[i];
            if (sg.type == Track.LIFT && slope > 0.1f && v < LIFT_SPEED) {
                v = LIFT_SPEED;
                clackT -= DT;
                if (clackT <= 0) { clackT = 0.22f; g.events.add(new Event(E_CLACK, 0, 0, 0)); }
            } else {
                float a = -G * slope - (ducking ? DRAG_TUCK : DRAG) * v * v - FRICTION;
                v += a * DT;
                if (!inLoop) v = Math.max(v, MIN_SPEED);
                else v = Math.max(v, 0.5f);
            }

            // vertical (jump)
            if (vy != 0 || h > 0) {
                h += vy * DT;
                vy -= JUMP_G * DT;
                if (h <= 0) {
                    h = 0; vy = 0;
                    if (!tr.solid[tr.at(s)]) { falling = true; }
                    else g.events.add(new Event(E_LANDED, 0, 0, v));
                }
            }

            float prev = s;
            s += v * DT;

            // a hole under you while on the ground: fall
            if (!airborne() && !tr.solid[tr.at(s)] && !falling) falling = true;
            if (falling) { splat(g, SPLAT_GAP); return; }

            // loop: not fast enough when upside down
            if (sg.type == Track.LOOP && tr.uy[i] < -0.25f && v * v < G * Track.LOOP_R * -tr.uy[i] * 0.92f) { splat(g, SPLAT_LOOP); return; }
            if (sg.type == Track.LOOP && tr.uy[i] < -0.97f && (prev % 1f) < 0.5f) g.events.add(new Event(E_LOOP_TOP, 0, 0, v));

            // obstacles crossed this tick
            int laneIdx = Math.round(laneX);
            for (int k = 0; k < tr.obs.size(); k++) {
                Track.Obstacle o = tr.obs.get(k);
                if (o.s <= prev || o.s > s) continue;
                boolean hit = false;
                switch (o.kind) {
                    case Track.LOW: hit = o.inLane(laneIdx) && h < 0.45f; break;
                    case Track.HIGH: hit = o.inLane(laneIdx) && !ducking; break;
                    case Track.BLOCK: hit = o.inLane(laneIdx); break;
                    case Track.SPLASH: v *= 0.8f; g.events.add(new Event(E_SPLASH, 0, 0, v)); break;
                    case Track.BOOST: v = Math.max(v, BOOST_V); g.events.add(new Event(E_BOOST, 0, 0, v)); break;
                    default: break;
                }
                if (hit) {
                    hits++;
                    v = Math.max(MIN_SPEED, v * HIT_SLOW);
                    stun = STUN;
                    g.events.add(new Event(E_HIT, o.kind, o.pieceType, hits));
                    if (hits >= maxHits) { splat(g, SPLAT_WHISKERS); return; }
                }
            }

            // warnings: the next obstacle within ~1.1 s
            int nx = tr.nextObstacle(s);
            if (nx >= 0 && nx != warned) {
                Track.Obstacle o = tr.obs.get(nx);
                if (o.kind != Track.SPLASH && (o.s - s) / Math.max(v, 1f) < 1.1f) {
                    warned = nx;
                    g.events.add(new Event(E_WARN, o.kind, o.lanes, (o.s - s) / Math.max(v, 1f)));
                }
            }

            if (s >= tr.length) { s = tr.length; done = true; g.events.add(new Event(E_FINISH, 0, 0, v)); }
        }

        private void splat(Game g, int why) {
            done = true; splat = true; cause = why;
            g.events.add(new Event(E_SPLAT, why, 0, v));
        }
    }
}
