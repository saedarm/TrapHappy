package com.saedarm.traphappy;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalShadowLight;
import com.badlogic.gdx.graphics.g3d.utils.DepthShaderProvider;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectMap;
import com.badlogic.gdx.utils.viewport.ExtendViewport;

import java.util.zip.Deflater;

/**
 * Screens, cameras, drawing and effects. Rules live in Game; this class turns its Events into
 * sound, particles, banners, shake and slow motion.
 */
public class TrapHappy extends ApplicationAdapter {
    // ---------------------------------------------------------------- flags
    final boolean solo, autoplay;
    final String shotFile;
    final float shotSecs;
    final int ridePieces;
    final boolean cageTest;
    final String viewFlag;
    final String menuShot, stage;

    enum Screen { TITLE, CUSTOMIZE, SETTINGS, HOWTO, GAME, PAUSE }
    Screen screen = Screen.TITLE;

    // ---------------------------------------------------------------- systems
    Save save;
    Sfx sfx;
    Art art;
    Game game, titleGame;
    Save.Look[] looks;

    PerspectiveCamera cam, vmCam;
    ModelBatch batch, shadowBatch;
    Environment env, vmEnv;
    DirectionalShadowLight sun;
    final Array<ModelInstance> draw = new Array<>();
    final ObjectMap<Model, Art.Pool> pools = new ObjectMap<>();
    ModelInstance roomI, boardI, trackI;
    Model trackModelShown;

    SpriteBatch sb;
    ShapeRenderer shapes;
    OrthographicCamera uiCam;
    ExtendViewport uiView;
    Ui ui;
    Menus menus;
    final Replay replay = new Replay();
    Replay.Frame showFrame;
    final Replay.Frame live = new Replay.Frame();
    int livePhase;
    boolean replayDone, photoRequested, duckOn;
    float landedT, toastT, previewSpin;
    String toast = "", modal;
    Screen returnTo = Screen.TITLE;
    float fontScale = 1;
    int fontBucket = -1;
    final GlyphLayout gl = new GlyphLayout();

    // ---------------------------------------------------------------- presentation state
    float acc, time, timeScale = 1, slowmoT, shake, flash, fovPunch, kickAnim, warnT, finishT;
    int warnKind = -1, warnLanes;
    boolean fpView = true;
    final Vector3 camPos = new Vector3(0, 60, 80), camLook = new Vector3(), camUp = new Vector3(0, 1, 0);
    final Vector3 tmp = new Vector3(), tmp2 = new Vector3(), P = new Vector3(), T = new Vector3(), U = new Vector3(), R = new Vector3();
    final Matrix4 m4 = new Matrix4(), m5 = new Matrix4(), base = new Matrix4();
    float camLookSmooth = 4f;
    static final Vector3 PED = new Vector3(-44, 0, 34);
    final Vector3 dir = new Vector3(), side = new Vector3();
    float lean;
    int lastItem = -1;
    final com.badlogic.gdx.utils.IntFloatMap snapT = new com.badlogic.gdx.utils.IntFloatMap();
    // ragdoll after a splat
    final Vector3 ragPos = new Vector3(), ragVel = new Vector3(), ragAxis = new Vector3(1, 0, 0);
    float ragAngle, ragSpin, ragSquash = 1;
    boolean ragLanded;
    // dice
    float dieT = 99;
    int dieVal = 1;
    final Vector3 diePos = new Vector3();
    // cage drops on the board
    float cageT = -1;
    boolean cageSounded;
    // banners
    final Array<Banner> banners = new Array<>();
    String pieceName = "";
    float pieceT;
    // particles
    final Particle[] parts = new Particle[500];
    int partNext;
    float shotTimer;
    boolean shotDone;
    int lastMusic = -2;

    static final class Banner { String text, sub; Color color; float t, life; int size; }
    static final class Popup { String text; Color color; float t, life, x; boolean big; }
    final Array<Popup> popups = new Array<>();

    void popup(String text, Color c, boolean big) {
        Popup p = new Popup(); p.text = text; p.color = c; p.life = big ? 1.4f : 0.8f; p.big = big; p.x = MathUtils.random(-60, 60);
        popups.add(p);
        if (popups.size > 6) popups.removeIndex(0);
    }
    static final class Particle { final Vector3 p = new Vector3(), v = new Vector3(); float life, max, size; int col; boolean grav, alive; }

    public TrapHappy(String[] args) {
        boolean so = false, au = false, ct = false; String ms = null, st = null; String sf = null; float ss = 6; int rp = -1; String vf = null;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--solo": so = true; break;
                case "--autoplay": au = true; break;
                case "--shot": sf = args[++i]; ss = Float.parseFloat(args[++i]); break;
                case "--ride": rp = Integer.parseInt(args[++i]); so = true; break;
                case "--view": vf = args[++i]; break;
                case "--cage": ct = true; rp = 0; so = true; au = true; break;
                case "--menu": ms = args[++i].toUpperCase(); break;
                case "--stage": st = args[++i]; so = true; break;
                default:
            }
        }
        solo = so; autoplay = au; cageTest = ct; menuShot = ms; stage = st; shotFile = sf; shotSecs = ss; ridePieces = rp; viewFlag = vf;
    }

    // ================================================================ setup
    @Override public void create() {
        save = new Save();
        sfx = new Sfx(save);
        art = new Art();
        for (int i = 0; i < parts.length; i++) parts[i] = new Particle();

        cam = new PerspectiveCamera(65, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        cam.near = 0.15f; cam.far = 900;
        vmCam = new PerspectiveCamera(60, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        vmCam.near = 0.05f; vmCam.far = 10; vmCam.position.set(0, 0, 0); vmCam.lookAt(0, 0, -1); vmCam.update();
        batch = new ModelBatch();
        shadowBatch = new ModelBatch(new DepthShaderProvider());
        env = new Environment();
        env.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.52f, 0.5f, 0.55f, 1f));
        sun = new DirectionalShadowLight(4096, 4096, 120, 120, 1f, 400f);
        sun.set(0.85f, 0.8f, 0.7f, -0.45f, -1f, -0.35f);
        env.add(sun);
        env.shadowMap = sun;
        env.add(new DirectionalLight().set(0.25f, 0.3f, 0.42f, 0.6f, -0.4f, 0.7f));
        vmEnv = new Environment();
        vmEnv.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.6f, 0.6f, 0.62f, 1f));
        vmEnv.add(new DirectionalLight().set(0.7f, 0.68f, 0.6f, -0.3f, -0.8f, -0.6f));
        roomI = new ModelInstance(art.room);
        boardI = new ModelInstance(art.board);

        sb = new SpriteBatch();
        shapes = new ShapeRenderer();
        ui = new Ui(shapes, sb, sfx);
        menus = new Menus(this);
        Gdx.input.setInputProcessor(new com.badlogic.gdx.InputAdapter() {
            @Override public boolean keyTyped(char c) { if (c >= 32 && c != 127) ui.typed.append(c); return true; }
        });
        if (save.fullscreen || !save.vsync) applyVideo();
        uiCam = new OrthographicCamera();
        uiView = new ExtendViewport(1920, 1080, uiCam);
        uiView.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        makeFonts();

        titleGame = new Game(7, new String[]{"A", "B", "C", "D"}, new boolean[]{true, true, true, true}, new float[]{1, 1, 1, 1});
        for (int i = 0; i < 8; i++) titleGame.pieces[i] = Track.BUILDABLE[(i * 5 + 2) % Track.BUILDABLE.length];
        titleGame.pieceCount = 8;
        titleGame.rebuildTrack();
        art.buildTrack(titleGame.track);
        if (solo) startGame();
        if (menuShot != null) screen = Screen.valueOf(menuShot);
    }

    void makeFonts() {
        int h = Gdx.graphics.getBackBufferHeight();
        int bucket = h <= 760 ? 720 : h <= 1100 ? 1080 : h <= 1500 ? 1440 : 2160;
        if (bucket == fontBucket) return;
        fontBucket = bucket;
        fontScale = bucket / 1080f;
        if (ui.logo != null) for (BitmapFont f : new BitmapFont[]{ui.logo, ui.huge, ui.h1, ui.hero, ui.h2, ui.button, ui.body, ui.small}) f.dispose();
        FreeTypeFontGenerator disp = new FreeTypeFontGenerator(Gdx.files.internal("fonts/ArchivoBlack-Regular.ttf"));
        FreeTypeFontGenerator body = new FreeTypeFontGenerator(Gdx.files.internal("fonts/Poppins-Bold.ttf"));
        ui.logo = font(disp, Theme.LOGO, false);
        ui.huge = font(disp, Theme.HUGE, true);
        ui.h1 = font(disp, Theme.H1, true);
        ui.hero = font(disp, Theme.HERO, false);
        ui.h2 = font(disp, Theme.H2, false);
        ui.button = font(disp, Theme.BUTTON, false);
        ui.body = font(body, Theme.BODY, false);
        ui.small = font(body, Theme.SMALL, false);
        ui.fontScale = fontScale;
        disp.dispose(); body.dispose();
    }

    BitmapFont font(FreeTypeFontGenerator g, int size, boolean outline) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = Math.round(size * fontScale);
        p.minFilter = Texture.TextureFilter.Linear; p.magFilter = Texture.TextureFilter.Linear;
        if (outline) { p.borderWidth = 3 * fontScale; p.borderColor = Art.NAVY; p.shadowOffsetY = Math.round(5 * fontScale); p.shadowColor = new Color(0.04f, 0.14f, 0.25f, 0.8f); }
        else { p.shadowOffsetY = Math.round(2 * fontScale); p.shadowColor = new Color(0, 0, 0, 0.45f); }
        p.characters = FreeTypeFontGenerator.DEFAULT_CHARS + "←→↑↓·×–—…";
        BitmapFont f = g.generateFont(p);
        f.getData().setScale(1f / fontScale);
        f.setUseIntegerPositions(false);
        return f;
    }

    void startGame() {
        int bots = Math.max(1, Math.min(3, save.bots));
        String[] botNames = {"Gouda", "Brie", "Feta"};
        String[] names = new String[bots + 1];
        boolean[] isBot = new boolean[bots + 1];
        float[] skill = new float[bots + 1];
        names[0] = save.look.name; isBot[0] = autoplay; skill[0] = 0.85f;
        float[] botSkill = {0.8f, 0.6f, 0.45f};
        for (int i = 0; i < bots; i++) { names[i + 1] = "Bot " + botNames[i]; isBot[i + 1] = true; skill[i + 1] = botSkill[i]; }
        long seed = System.nanoTime();
        if (shotFile != null) seed = 42;
        game = new Game(seed, names, isBot, skill);
        game.skipBotRides = save.botWatch == 2;
        looks = new Save.Look[names.length];
        looks[0] = save.look.copy();
        java.util.Random r = new java.util.Random(seed);
        for (int i = 1; i < names.length; i++) {
            Save.Look l = new Save.Look();
            l.fur = (save.look.fur + i * 2) % Art.FUR.length; l.ears = r.nextInt(3); l.tail = r.nextInt(3);
            l.hat = 1 + r.nextInt(Art.HATS.length - 1); l.eyewear = r.nextInt(Art.EYEWEAR.length); l.scream = r.nextInt(4);
            looks[i] = l;
        }
        if (ridePieces >= 0) {
            int[] order = {Track.LOOP, Track.BOOT, Track.GAP, Track.GEARS, Track.MARBLES, Track.DROP, Track.CORKSCREW, Track.BATHTUB, Track.STAIRS, Track.DIVE, Track.BOOT, Track.MARBLES};
            for (int i = 0; i < ridePieces && i < Game.MAX_PIECES; i++) game.pieces[i] = order[i];
            game.pieceCount = Math.min(ridePieces, Game.MAX_PIECES);
            game.rebuildTrack();
            game.events.clear();
            if (cageTest) { int[] cs = {5, 13, 18}; for (int i = 1; i < game.players.size(); i++) game.players.get(i).pos = cs[i - 1]; game.players.get(1).cheese = 4; game.players.get(2).cheese = 3; }
            game.startLaunch();
        }
        if ("card".equals(stage)) game.debugLand(4, 6);
        if ("shop".equals(stage)) game.debugLand(8, 6);
        if ("win".equals(stage)) game.debugLand(2, Game.WIN_CHEESE - 1);
        art.buildTrack(game.track);
        screen = Screen.GAME;
        modal = null;
        fpView = !save.startChase && !"chase".equals(viewFlag);
        replay.clear();
        replayDone = false;
        ui.forceFocus("roll");
        banners.clear();
        cageT = -1;
        dieT = 99;
    }

    // ================================================================ loop
    @Override public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.05f);
        time += dt;
        handleInput(dt);
        boolean inGame = screen == Screen.GAME && game != null;

        // slow motion and bot fast-forward
        if (slowmoT > 0 && !save.reduceMotion) { slowmoT -= dt; timeScale = MathUtils.lerp(timeScale, 0.3f, 0.3f); } else { slowmoT = 0; timeScale = MathUtils.lerp(timeScale, 1f, 0.15f); }
        float speed = timeScale;
        if (inGame && game.current().bot && save.botWatch == 1 && slowmoT <= 0) speed *= game.phase == Game.RIDING ? 1.8f : 2.2f;
        if (inGame && !replay.playing) {
            acc += dt * speed;
            int guard = 0;
            while (acc >= Game.DT && guard++ < 8) {
                game.tick();
                handleEvents();
                acc -= Game.DT;
            }
        }
        if (screen == Screen.TITLE) titleGame.events.clear();
        if (screen != Screen.PAUSE && !(screen != Screen.GAME && !menuWorld()) && !replay.playing) updateFx(dt * timeScale);
        if (inGame) replayLogic(dt);
        toastT = Math.max(0, toastT - dt);
        updateMusic();
        sfx.update(dt);

        Game g = menuWorld() ? titleGame : game;
        if (art.track != trackModelShown) { trackI = new ModelInstance(art.track); trackModelShown = art.track; }
        float realTime = time;
        if (replay.playing) {
            showFrame = replay.step(dt);
            applyFrame(showFrame);
            time = showFrame.time;
            if (replay.frozen && game.players.get(replay.rider).bot && replay.freezeT > 1.4f) endReplay();
            else if (replay.frozen && replay.freezeT > 12f) endReplay();
        }
        updateCamera(g, dt);
        collect(g);

        Gdx.gl.glViewport(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        Gdx.gl.glClearColor(0.78f, 0.86f, 0.93f, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        sun.begin(tmp.set(cam.position.x * 0.3f, 0, cam.position.z * 0.3f).scl(0.5f), tmp2.set(-0.45f, -1f, -0.35f).nor());
        shadowBatch.begin(sun.getCamera());
        shadowBatch.render(draw);
        shadowBatch.end();
        sun.end();
        Gdx.gl.glViewport(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());

        batch.begin(cam);
        batch.render(draw, env);
        batch.end();

        if (inGame && riderInFirstPerson()) drawViewmodel();
        time = realTime;
        if (photoRequested) savePhoto();
        drawHud(g, dt);

        if (shotFile != null && !shotDone) {
            shotTimer += dt;
            if (shotTimer >= shotSecs) {
                shotDone = true;
                Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
                PixmapIO.writePNG(Gdx.files.absolute(shotFile), pm, Deflater.DEFAULT_COMPRESSION, true);
                pm.dispose();
                Gdx.app.exit();
            }
        }
    }

    /** Menus that show the demo contraption behind them (not the live game). */
    boolean menuWorld() {
        return game == null || screen == Screen.TITLE || screen == Screen.CUSTOMIZE
                || ((screen == Screen.SETTINGS || screen == Screen.HOWTO) && returnTo == Screen.TITLE);
    }

    void applyVideo() {
        try {
            if (save.fullscreen) Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
            else if (Gdx.graphics.isFullscreen()) Gdx.graphics.setWindowedMode(1600, 900);
            Gdx.graphics.setVSync(save.vsync);
        } catch (Exception ignored) { }
    }

    void toTitle() {
        screen = Screen.TITLE;
        modal = null;
        if (replay.playing) endReplay();
        art.buildTrack(titleGame.track);
        ui.forceFocus("play");
        banners.clear();
    }

    // ================================================================ splat replay
    void replayLogic(float dt) {
        Game g = game;
        if (replay.playing || screen != Screen.GAME) return;
        if (g.phase == Game.RIDING || (g.phase == Game.RIDE_OVER && g.ride.splat)) {
            Replay.Frame f = replay.record(dt);
            fillFrame(f);
        }
        if (g.phase == Game.RIDE_OVER && g.ride.splat && ragLanded && !replayDone) {
            landedT += dt;
            boolean allow = save.replays == 0 || (save.replays == 1 && !g.current().bot);
            if (!allow) replayDone = true;
            else if (landedT > 0.55f) startReplay();
        }
    }

    void fillFrame(Replay.Frame f) {
        Game.Ride r = game.ride;
        f.time = time; f.s = r.s; f.x = r.x; f.th = r.th; f.spin = r.spin; f.h = r.h; f.v = r.v; f.ducking = r.crouch; f.grab = r.grabbing; f.rt = r.t;
        f.splat = game.phase == Game.RIDE_OVER && r.splat;
        f.ragPos.set(ragPos); f.ragAxis.set(ragAxis); f.ragAngle = ragAngle; f.ragSquash = ragSquash; f.ragLanded = ragLanded; f.kickAnim = kickAnim;
    }

    void applyFrame(Replay.Frame f) {
        Game.Ride r = game.ride;
        r.s = f.s; r.x = f.x; r.th = f.th; r.spin = f.spin; r.h = f.h; r.v = f.v; r.crouch = f.ducking; r.grabbing = f.grab; r.t = f.rt; r.splat = f.splat;
        game.phase = f.splat ? Game.RIDE_OVER : Game.RIDING;
        ragPos.set(f.ragPos); ragAxis.set(f.ragAxis); ragAngle = f.ragAngle; ragSquash = f.ragSquash; ragLanded = f.ragLanded; kickAnim = f.kickAnim;
    }

    void startReplay() {
        fillFrame(live);
        livePhase = game.phase;
        live.splat = game.ride.splat;
        Game.Player p = game.current();
        Replay.Frame at = replay.get(Math.max(0, replay.splatAt));
        replay.caption = p.name + " vs. " + Track.NAMES[game.track.segAt(at.s).type];
        replay.subCaption = Game.SPLAT_WORD[game.ride.cause];
        replay.rider = game.turn;
        if (!replay.start()) { replayDone = true; return; }
        sfx.play("rewind");
        sfx.wind(0);
        ui.forceFocus("rp_go");
    }

    void endReplay() {
        replay.stop();
        applyFrame(live);
        game.phase = livePhase;
        game.ride.splat = live.splat;
        showFrame = null;
        replayDone = true;
        sfx.play("ui_back");
    }

    void savePhoto() {
        photoRequested = false;
        try {
            Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            String name = "TrapHappy/splat-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss").format(new java.util.Date()) + ".png";
            PixmapIO.writePNG(Gdx.files.external(name), pm, Deflater.DEFAULT_COMPRESSION, true);
            pm.dispose();
            toast = "Photo saved to ~/" + name;
        } catch (Exception e) {
            toast = "Couldn't save photo: " + e.getMessage();
        }
        toastT = 3.5f;
        sfx.play("shutter");
        replay.freezeT = 0;
    }

    boolean riding(Game g) { return g.phase == Game.RIDING || (g.phase == Game.RIDE_OVER && !g.ride.splat); }

    boolean riderInFirstPerson() {
        return !menuWorld() && !replay.playing && fpView && game.turn == 0 && (game.phase == Game.RIDING) && kickAnim > 0.35f;
    }

    void updateMusic() {
        int want;
        if (menuWorld()) want = 0;
        else if (game.phase == Game.LAUNCHING || game.phase == Game.RIDING || game.phase == Game.RIDE_OVER || replay.playing) want = 2;
        else want = 1;
        if (want != lastMusic) { sfx.music(want); lastMusic = want; }
        boolean ridingNow = screen == Screen.GAME && game.phase == Game.RIDING && !replay.playing;
        sfx.wind(ridingNow ? game.ride.v : 0);
    }

    // ================================================================ input

    final com.badlogic.gdx.math.Vector2 mouse = new com.badlogic.gdx.math.Vector2(), lastMouse = new com.badlogic.gdx.math.Vector2();
    boolean spaceWasDown, captured;

    static boolean jp(int key) { return Gdx.input.isKeyJustPressed(key); }
    static boolean down(int key) { return Gdx.input.isKeyPressed(key); }

    /** Mouse + keyboard only. Menus go through Ui; rides read the keys and the captured mouse directly. */
    void handleInput(float dt) {
        boolean typing = ui.typing;
        boolean riding = screen == Screen.GAME && game != null && !replay.playing && game.turn == 0 && !game.players.get(0).bot
                && (game.phase == Game.RIDING || game.phase == Game.LAUNCHING);
        // lock the cursor to the window while you surf; free it everywhere else
        if (riding != captured) { captured = riding; try { Gdx.input.setCursorCatched(riding); } catch (Exception ignored) { } }
        float mdx = captured ? Gdx.input.getDeltaX() : 0;

        boolean kUp = jp(Keys.UP) || (!typing && jp(Keys.W)), kDown = jp(Keys.DOWN) || (!typing && jp(Keys.S));
        boolean kLeft = jp(Keys.LEFT) || (!typing && jp(Keys.A)), kRight = jp(Keys.RIGHT) || (!typing && jp(Keys.D));
        boolean kConfirm = jp(Keys.ENTER) || (!typing && jp(Keys.SPACE)), kBack = jp(Keys.ESCAPE);
        mouse.set(Gdx.input.getX(), Gdx.input.getY());
        uiView.unproject(mouse);
        boolean moved = !captured && mouse.dst2(lastMouse) > 1;
        lastMouse.set(mouse);
        boolean click = Gdx.input.isButtonJustPressed(com.badlogic.gdx.Input.Buttons.LEFT);
        ui.padActive = false;
        ui.mx = mouse.x; ui.my = mouse.y; ui.mouseMoved = moved; ui.click = click && !captured;
        ui.up = kUp; ui.down = kDown; ui.left = kLeft; ui.right = kRight;
        ui.confirm = kConfirm; ui.back = kBack;
        ui.tabPrev = !typing && jp(Keys.Q); ui.tabNext = !typing && jp(Keys.E);
        ui.alt = !typing && (jp(Keys.Y) || jp(Keys.P)); ui.alt2 = false;
        ui.backspace = jp(Keys.BACKSPACE);

        if (screen == Screen.CUSTOMIZE) {
            if (Gdx.input.isButtonPressed(com.badlogic.gdx.Input.Buttons.LEFT) && mouse.x > uiView.getWorldWidth() * 0.5f) previewSpin += Gdx.input.getDeltaX() * 0.6f;
            else previewSpin = MathUtils.lerpAngleDeg(previewSpin, MathUtils.sin(time * 0.6f) * 35, dt * 2);
        }
        if (screen != Screen.GAME || game == null) return;
        Game g = game;
        Input in = g.inputs[0];
        boolean human = g.turn == 0 && !g.players.get(0).bot;
        lean = MathUtils.lerp(lean, g.phase == Game.RIDING ? g.inputs[g.turn].steer : 0, Math.min(1, dt * 8));
        if (replay.playing) {
            if (!replay.frozen && (ui.confirm || ui.back)) { replay.skipToEnd(); ui.confirm = false; ui.back = false; }
            else if (replay.frozen && ui.back) { endReplay(); ui.back = false; }
            return;
        }
        if (kBack) {
            if (g.phase != Game.GAME_OVER) { screen = Screen.PAUSE; ui.forceFocus("resume"); sfx.play("ui_select"); ui.back = false; }
            return;
        }
        if (jp(Keys.F)) { save.botWatch = (save.botWatch + 1) % 3; g.skipBotRides = save.botWatch == 2; save.flush(); sfx.play("ui_move"); banner(new String[]{"WATCH BOT RIDES", "FAST-FORWARD BOTS", "SKIP BOT RIDES"}[save.botWatch], null, Theme.SECONDARY, 1.2f, 2); }
        if (g.phase == Game.RIDING && jp(Keys.C)) { fpView = !fpView; sfx.play("ui_move"); }
        if (g.phase == Game.GAME_OVER || !human) return;
        if (g.phase == Game.RIDING) {
            float keys = (down(Keys.D) || down(Keys.RIGHT) ? 1 : 0) - (down(Keys.A) || down(Keys.LEFT) ? 1 : 0);
            float mouseSteer = mdx * 0.06f * (0.4f + save.mouseSens * 1.6f);
            in.steer = MathUtils.clamp(keys + mouseSteer, -1, 1);
            in.pump = down(Keys.W) || down(Keys.UP);
            boolean duckKey = down(Keys.S) || down(Keys.DOWN) || down(Keys.SHIFT_LEFT) || down(Keys.CONTROL_LEFT);
            if (save.duckToggle) { if (jp(Keys.S) || jp(Keys.DOWN) || jp(Keys.SHIFT_LEFT) || jp(Keys.CONTROL_LEFT)) duckOn = !duckOn; in.duck = duckOn; }
            else in.duck = duckKey;
            boolean space = down(Keys.SPACE);
            in.jumpHeld = space;
            if (spaceWasDown && !space) in.presses |= Input.JUMP; // jump on release (hold to charge)
            spaceWasDown = space;
            in.grab = Gdx.input.isButtonPressed(com.badlogic.gdx.Input.Buttons.LEFT) || down(Keys.E);
        } else if (g.phase == Game.LAUNCHING) {
            in.clear();
            spaceWasDown = down(Keys.SPACE);
            if (kConfirm || click) in.presses |= Input.CONFIRM;
        } else {
            in.steer = 0; in.duck = false; in.pump = false; in.jumpHeld = false; in.grab = false;
            boolean decline = jp(Keys.X) || jp(Keys.N) || (!typing && jp(Keys.BACKSPACE));
            if (decline && (g.phase == Game.DECIDE || g.phase == Game.SHOPPING)) in.presses |= Input.DECLINE;
        }
    }

    // ================================================================ events
    void handleEvents() {
        Game g = game;
        for (Event e : g.events) {
            Game.Player p = g.current();
            boolean human = !p.bot;
            switch (e.type) {
                case Game.E_TURN:
                    banner(g.players.get(e.a).bot ? g.players.get(e.a).name + "'s turn" : "YOUR TURN", g.players.get(e.a).bot ? null : "Press ENTER to roll", Art.PLAYER[e.a % 4], 1.4f, 1);
                    break;
                case Game.E_ROLL:
                    sfx.play("dice");
                    dieT = 0; dieVal = e.a;
                    Art.spacePos(p.pos, diePos);
                    break;
                case Game.E_HOP:
                    sfx.play("hop", 0.7f, 0.9f + 0.05f * (e.b % 5), 0);
                    break;
                case Game.E_LAND:
                    if (e.b != Game.NORMAL) banner(Game.SPACE_NAME[e.b].toUpperCase(), Game.SPACE_TEXT[e.b], spaceColor(e.b), 1.6f, 1);
                    break;
                case Game.E_CHEESE:
                    sfx.play("cheese");
                    Art.spacePos(g.players.get(e.a).pos, tmp);
                    burst(tmp.add(0, 1.5f, 0), 18, 6, 0, 0.35f, true);
                    break;
                case Game.E_LAP:
                    sfx.play("cheese", 1, 1.25f, 0);
                    banner("+" + e.b + " CHEESE", "Passed the Mouse Hole", Art.CHEESE_Y, 1.3f, 1);
                    break;
                case Game.E_BUILD:
                    sfx.play("build");
                    art.buildTrack(g.track);
                    banner("BUILT: " + Track.NAMES[e.b].toUpperCase(), "The contraption has " + e.x + " pieces. +1 cheese", Art.SKY, 2f, 1);
                    break;
                case Game.E_DECIDE:
                    sfx.play("warn", 0.5f, 0.8f, 0);
                    break;
                case Game.E_CHICKEN:
                    sfx.play("chicken");
                    banner("BAWK BAWK", g.players.get(e.a).name + " chickened out. -" + e.b + " cheese", Art.CHEESE_Y, 1.6f, 1);
                    break;
                case Game.E_LAUNCH_READY:
                    kickAnim = 0;
                    replay.clear();
                    replayDone = false;
                    duckOn = false;
                    pieceName = "";
                    break;
                case Game.E_KICK:
                    sfx.play("kick");
                    sfx.play("whoosh", 0.8f, 1, 0);
                    scream(e.a, 1.1f);
                    kickAnim = 0.001f;
                    shake = Math.max(shake, 0.9f);
                    fovPunch = 30;
                    slowmoT = save.reduceMotion ? 0 : 0.18f;
                    if (e.x > 0.9f) banner("PERFECT KICK", null, Art.CHEESE_Y, 0.9f, 2);
                    else if (e.x < 0.4f) banner("WEAK KICK", null, Art.RED, 0.9f, 2);
                    break;
                case Game.E_PIECE:
                    pieceName = Track.NAMES[e.a];
                    pieceT = 0;
                    if (e.x >= 0) popup((g.players.get((int) e.x).name + "'s " + pieceName).toUpperCase(), Art.PLAYER[(int) e.x % 4], true);
                    else popup(pieceName.toUpperCase(), Theme.TEXT, true);
                    break;
                case Game.E_WARN:
                    warnKind = e.a; warnLanes = e.b; warnT = 1.1f;
                    if (human || save.botWatch == 0) sfx.play("warn", 0.7f, e.a == Track.BLOCK ? 1.2f : 1f, 0);
                    break;
                case Game.E_JUMP: sfx.play("jump"); break;
                case Game.E_LANDED: sfx.play("land", 0.6f, 1, 0); shake = Math.max(shake, 0.25f); break;
                case Game.E_DUCK: sfx.play("duck", 0.6f, 1, 0); break;
                case Game.E_LANE: sfx.play("lane", 0.5f, e.a < 0 ? 0.9f : 1.1f, e.a * 0.4f); break;
                case Game.E_HIT:
                    sfx.play("hit");
                    scream(p.id, 1.3f);
                    shake = 1.2f; flash = 0.6f;
                    ridePose(g, P, T, U, R);
                    burst(tmp.set(P).mulAdd(U, 1f), 20, 7, 0, 0.25f, true);
                    int left = g.ride.maxHits - (int) e.x;
                    if (left > 0) banner("OUCH!", left + " whisker" + (left == 1 ? "" : "s") + " left", Theme.DANGER, 0.9f, 2);
                    break;
                case Game.E_SPLAT:
                    replay.markSplat();
                    scream(p.id, 0.8f);
                    startRagdoll(g);
                    slowmoT = save.reduceMotion ? 0 : 1.0f;
                    shake = 1.4f; flash = 0.8f;
                    break;
                case Game.E_SPLASH:
                    sfx.play("splash");
                    ridePose(g, P, T, U, R);
                    burst(tmp.set(P).mulAdd(U, 0.5f), 40, 9, 7, 0.3f, true);
                    shake = Math.max(shake, 0.6f);
                    break;
                case Game.E_BOOST:
                    sfx.play("boost");
                    fovPunch = 22;
                    shake = Math.max(shake, 0.5f);
                    break;
                case Game.E_LOOP_TOP: scream(p.id, 1.5f); break;
                case Game.E_CLACK: sfx.play("clack", 0.5f, 1, 0); break;
                case Game.E_FINISH:
                    sfx.play("finish");
                    finishT = 0;
                    ridePose(g, P, T, U, R);
                    for (int c = 0; c < 6; c++) burst(tmp.set(P).mulAdd(U, 3f), 25, 9, c, 0.3f, true);
                    break;
                case Game.E_RESULT:
                    if (e.x >= 0 && lastItem == Game.PARACHUTE) banner("PARACHUTE SAVE", "Floated down with +" + e.b + " cheese. Kept your space.", Theme.ACCENT, 2.2f, 0);
                    else if (e.x < 0) { banner("+" + e.b + " CHEESE", g.ride.points + " points  ·  " + g.ride.tricks + " tricks  ·  finish bonus " + Game.FINISH_BONUS, Theme.SUCCESS, 2.2f, 0); if (!p.bot) save.ridesSurvived++; }
                    else { sfx.play("lose"); banner("WIPEOUT!", Game.SPLAT_WORD[(int) e.x] + ". Back to the Mouse Hole, " + (e.b >= 0 ? "+" : "") + e.b + " cheese", Art.RED, 2.2f, 0); }
                    lastItem = -1;
                    break;
                case Game.E_CAGE:
                    cageT = 0; cageSounded = false;
                    banner("CAGED!", g.players.get(e.a).name + " loses " + e.b + " cheese to " + g.players.get((int) e.x).name, Art.ORANGE, 2.2f, 0);
                    break;
                case Game.E_SLIDE: sfx.play("slide"); break;
                case Game.E_CRUMB:
                    sfx.play("cheese", 0.35f, 1.3f + Math.min(0.6f, g.ride.combo * 0.02f), 0);
                    break;
                case Game.E_TRICK: {
                    int turns = e.b2 / 1000, grab = e.b2 % 1000;
                    String name = turns >= 3 ? "1080!" : turns == 2 ? "720!" : turns == 1 ? "360!" : grab > 3 ? "GRAB!" : "BIG AIR!";
                    if (turns > 0 && grab > 3) name = (turns * 360) + " GRAB!";
                    popup(name + "  +" + e.a, Theme.SECONDARY, true);
                    sfx.play("finish", 0.5f, 1.2f, 0);
                    break;
                }
                case Game.E_NEAR: popup("NEAR MISS +" + e.a, Theme.SUCCESS, false); sfx.play("whoosh", 0.4f, 1.5f, 0); break;
                case Game.E_RAMP: sfx.play("jump", 0.8f, 0.8f, 0); shake = Math.max(shake, 0.3f); break;
                case Game.E_GRIND: if (e.a == 0 && e.b == 0) { popup("GRIND!", Theme.SECONDARY, false); sfx.play("gear", 0.6f, 1.4f, 0); } else sfx.play("lane", 0.25f, 1.4f, 0); break;
                case Game.E_BONK: sfx.play("land", 0.6f, 1.3f, 0); shake = Math.max(shake, 0.4f); break;
                case Game.E_SKETCHY: popup("SKETCHY LANDING", Theme.DANGER, true); break;
                case Game.E_SNAP: snapT.put(e.a, time); sfx.play("cage", 0.5f, 1.8f, 0); break;
                case Game.E_PAY:
                    sfx.play("buy");
                    banner(g.players.get(e.a).name.toUpperCase() + " +" + e.b, g.players.get((int) e.x).name + " paid " + e.b + " cheese in tolls for crashing on " + g.players.get(e.a).name + "'s pieces", Art.PLAYER[e.a % 4], 2f, 1);
                    break;
                case Game.E_CARD: sfx.play("card"); break;
                case Game.E_SHOP: if (e.b == 0) sfx.play("ui_select"); break;
                case Game.E_BUY:
                    if (e.b < 0) { sfx.play("ui_error"); break; }
                    sfx.play("buy");
                    banner(g.players.get(e.a).name.toUpperCase() + (e.x > 0 ? " BOUGHT " : " GOT ") + Game.ITEM_NAME[e.b].toUpperCase(), Game.ITEM_TEXT[e.b], Menus.ITEM_COL[e.b], 1.8f, 2);
                    mousePos(g, e.a, tmp); burst(tmp.add(0, 2, 0), 16, 6, 0, 0.3f, true);
                    break;
                case Game.E_BUMP:
                    sfx.play("bump");
                    shake = Math.max(shake, 0.6f);
                    banner("BUMP!", g.players.get(e.a).name + " knocked " + g.players.get(e.b).name + " back 2 spaces" + (e.x > 0 ? " and took 1 cheese" : ""), Theme.PRIMARY, 1.8f, 1);
                    mousePos(g, e.b, tmp); burst(tmp.add(0, 1.5f, 0), 14, 7, 1, 0.3f, true);
                    break;
                case Game.E_ITEM: {
                    lastItem = e.a;
                    String[] w = {"CRASH HELMET ON", "AXLE GREASE!", "PARACHUTE!", "CHEESE MAGNET!"};
                    String[] sub = {"+1 whisker for this ride", "20% faster kick", null, "This ride pays double"};
                    sfx.play(e.a == Game.PARACHUTE ? "whoosh" : "boost", 0.7f, 1.2f, 0);
                    banner(w[e.a], sub[e.a], Menus.ITEM_COL[e.a], 1.3f, 2);
                    break;
                }
                case Game.E_PILE:
                    sfx.play("cheese", 1, 1.2f, 0);
                    banner("+" + e.b + " DROPPED CHEESE", g.players.get(e.a).name + " picked up the pile", Theme.ACCENT, 1.5f, 1);
                    break;
                case Game.E_SWAP:
                    sfx.play("slide");
                    banner("MOVING DAY", g.players.get(e.a).name + " swapped places with " + g.players.get(e.b).name, Theme.PURPLE, 1.6f, 1);
                    break;
                case Game.E_TELEPORT: sfx.play("boost"); break;
                case Game.E_LOSE: sfx.play("lose", 0.5f, 1.3f, 0); break;
                case Game.E_DROP: sfx.play("lose", 0.6f, 1.1f, 0); break;
                case Game.E_TRAPDOOR: sfx.play("trapdoor"); break;
                case Game.E_WIN:
                    sfx.play("win");
                    Game.Player w = g.players.get(e.a);
                    banner(w.bot ? w.name.toUpperCase() + " WINS" : "YOU WIN!", w.cheese + " cheese · press ENTER", Art.CHEESE_Y, 999, 0);
                    if (!w.bot) save.gamesWon++;
                    save.bestCheese = Math.max(save.bestCheese, g.players.get(0).cheese);
                    save.flush();
                    for (int c = 0; c < 8; c++) burst(tmp.set(0, 12, 0), 30, 14, c % 7, 0.4f, true);
                    break;
                default:
            }
        }
        g.events.clear();
    }

    void scream(int player, float pitch) {
        if (!save.screams) return;
        sfx.play("scream" + looks[player].scream, 0.8f, pitch, 0);
    }

    Color spaceColor(int t) {
        switch (t) {
            case Game.CHEESE: return Art.CHEESE_Y;
            case Game.BUILD: return Art.SKY;
            case Game.LAUNCH: return Art.ORANGE;
            case Game.CAGE: return Art.STEEL;
            case Game.SLIDE: return Art.GREEN;
            case Game.TRAPDOOR: return Art.RED;
            default: return Color.WHITE;
        }
    }

    void banner(String text, String sub, Color c, float life, int size) {
        if (size == 0 || size == 1) for (Banner b : banners) if (b.size == size) b.t = Math.max(b.t, b.life - 0.15f);
        Banner b = new Banner();
        b.text = text; b.sub = sub; b.color = c; b.life = life; b.size = size;
        banners.add(b);
    }

    // ================================================================ effects
    void burst(Vector3 at, int n, float speed, int col, float size, boolean grav) {
        for (int i = 0; i < n; i++) {
            Particle q = parts[partNext]; partNext = (partNext + 1) % parts.length;
            q.alive = true; q.p.set(at);
            q.v.set(MathUtils.random(-1f, 1f), MathUtils.random(0.2f, 1.4f), MathUtils.random(-1f, 1f)).nor().scl(speed * MathUtils.random(0.4f, 1f));
            q.life = q.max = MathUtils.random(0.6f, 1.3f);
            q.size = size * MathUtils.random(0.6f, 1.3f);
            q.col = col == 0 && n > 30 ? MathUtils.random(7) : col;
            q.grav = grav;
        }
    }

    void updateFx(float dt) {
        shake = Math.max(0, shake - dt * 2.2f);
        flash = Math.max(0, flash - dt * 2f);
        fovPunch = MathUtils.lerp(fovPunch, 0, Math.min(1, dt * 3));
        warnT -= dt;
        pieceT += dt;
        finishT += dt;
        if (kickAnim > 0) kickAnim += dt;
        if (dieT < 50) dieT += dt;
        if (cageT >= 0) cageT += dt;
        for (int i = banners.size - 1; i >= 0; i--) { Banner b = banners.get(i); b.t += dt; if (b.t > b.life) banners.removeIndex(i); }
        for (int i = popups.size - 1; i >= 0; i--) { Popup p = popups.get(i); p.t += dt; if (p.t > p.life) popups.removeIndex(i); }
        for (Particle q : parts) {
            if (!q.alive) continue;
            q.life -= dt;
            if (q.life <= 0) { q.alive = false; continue; }
            if (q.grav) q.v.y -= 22 * dt;
            q.p.mulAdd(q.v, dt);
            if (q.p.y < Art.BOARD_TOP && q.v.y < 0) { q.p.y = Art.BOARD_TOP; q.v.y *= -0.4f; q.v.x *= 0.7f; q.v.z *= 0.7f; }
        }
        // ragdoll
        if (screen == Screen.GAME && game.phase == Game.RIDE_OVER && game.ride.splat) {
            if (!ragLanded) {
                ragVel.y -= 26 * dt;
                ragPos.mulAdd(ragVel, dt);
                ragAngle += ragSpin * dt;
                if (ragPos.y <= Art.BOARD_TOP + 0.15f) {
                    ragPos.y = Art.BOARD_TOP + 0.05f;
                    ragLanded = true;
                    landedT = 0;
                    replay.markImpact();
                    sfx.play("splat");
                    shake = 1.5f;
                    burst(tmp.set(ragPos).add(0, 0.3f, 0), 40, 8, 5, 0.3f, true);
                }
            } else ragSquash = MathUtils.lerp(ragSquash, 0.15f, Math.min(1, dt * 18));
        }
    }

    void startRagdoll(Game g) {
        ridePose(g, P, T, U, R);
        ragPos.set(P).mulAdd(U, 0.5f);
        ragVel.set(T).scl(Math.max(6, g.ride.v) * 0.7f).mulAdd(U, 7).add(MathUtils.random(-3f, 3f), 4, MathUtils.random(-3f, 3f));
        if (g.ride.cause == Game.SPLAT_GAP) ragVel.set(T).scl(g.ride.v * 0.3f).add(0, -2, 0);
        ragAxis.set(MathUtils.random(-1f, 1f), MathUtils.random(-1f, 1f), MathUtils.random(-1f, 1f)).nor();
        ragSpin = MathUtils.random(500, 900);
        ragAngle = 0; ragSquash = 1; ragLanded = false;
    }

    /** Mouse position and frame on the track for the current ride (interpolated). */
    void ridePose(Game g, Vector3 pos, Vector3 t, Vector3 u, Vector3 r) {
        poseAt(g.track, g.ride.s, g.ride.x, g.ride.h, pos, t, u, r);
    }

    static void poseAt(Track tr, float s, float side, float h, Vector3 pos, Vector3 t, Vector3 u, Vector3 r) {
        float fi = MathUtils.clamp(s / Track.STEP, 0, tr.n - 1.001f);
        int i = (int) fi; float f = fi - i; int j = Math.min(tr.n - 1, i + 1);
        pos.set(MathUtils.lerp(tr.px[i], tr.px[j], f), MathUtils.lerp(tr.py[i], tr.py[j], f), MathUtils.lerp(tr.pz[i], tr.pz[j], f));
        t.set(MathUtils.lerp(tr.tx[i], tr.tx[j], f), MathUtils.lerp(tr.ty[i], tr.ty[j], f), MathUtils.lerp(tr.tz[i], tr.tz[j], f)).nor();
        u.set(MathUtils.lerp(tr.ux[i], tr.ux[j], f), MathUtils.lerp(tr.uy[i], tr.uy[j], f), MathUtils.lerp(tr.uz[i], tr.uz[j], f)).nor();
        r.set(t).crs(u).nor();
        u.set(r).crs(t).nor();
        pos.mulAdd(r, side).mulAdd(u, h);
    }

    // ================================================================ camera
    final Vector3 wantPos = new Vector3(), wantLook = new Vector3(), wantUp = new Vector3();

    void updateCamera(Game g, float dt) {
        float fov = 62;
        float follow = 3.5f;
        boolean snap = false;
        if (replay.playing && showFrame != null) {
            replayCamera(g);
            return;
        }
        if (screen == Screen.CUSTOMIZE) {
            wantPos.set(PED).add(-3.6f, 4.6f, 15.5f);
            wantLook.set(PED).add(-3.6f, 2.6f, 0);
            wantUp.set(0, 1, 0);
            fov = 48;
            follow = 4;
        } else if (menuWorld()) {
            float a = time * 0.06f;
            wantPos.set(MathUtils.cos(a) * 150, 55 + MathUtils.sin(time * 0.13f) * 8, MathUtils.sin(a) * 150);
            wantLook.set(-40 * MathUtils.cos(a + 1.2f), -12, -40 * MathUtils.sin(a + 1.2f));
            wantUp.set(0, 1, 0);
        } else {
            Game.Player p = g.current();
            switch (g.phase) {
                case Game.LAUNCHING: {
                    poseAt(g.track, 0, 0, 0, P, T, U, R);
                    wantPos.set(P).mulAdd(R, 6.5f).mulAdd(U, 2.6f).mulAdd(T, 1.5f);
                    wantLook.set(P).mulAdd(T, 0.5f).mulAdd(U, 0.8f);
                    wantUp.set(0, 1, 0);
                    fov = 55;
                    follow = 6;
                    break;
                }
                case Game.RIDING:
                case Game.RIDE_OVER: {
                    ridePose(g, P, T, U, R);
                    boolean splatView = g.phase == Game.RIDE_OVER && g.ride.splat;
                    if (splatView) {
                        wantLook.set(ragPos);
                        float a = time * 0.6f;
                        wantPos.set(ragPos).add(MathUtils.cos(a) * 9, 5 + (ragLanded ? 0 : 2), MathUtils.sin(a) * 9);
                        wantUp.set(0, 1, 0);
                        follow = 5;
                        fov = 58;
                    } else if (kickAnim < 0.35f && g.phase == Game.RIDING) {
                        poseAt(g.track, 0, 0, 0, tmp, tmp2, U, R);
                        wantPos.set(tmp).mulAdd(R, 6.5f).mulAdd(U, 2.6f).mulAdd(tmp2, 1.5f);
                        wantLook.set(P).mulAdd(U, 0.6f);
                        wantUp.set(0, 1, 0);
                        follow = 12;
                    } else if (g.phase == Game.RIDE_OVER) {
                        // finished: swing round to the front of the mouse on the platform
                        wantLook.set(P).mulAdd(U, 0.8f);
                        wantPos.set(P).mulAdd(T, 5.5f).mulAdd(U, 2.5f).mulAdd(R, 2f);
                        wantUp.set(0, 1, 0);
                        follow = 4;
                    } else {
                        Game.Ride r = g.ride;
                        float a = r.th + (save.reduceMotion || !fpView ? 0 : r.spin * MathUtils.degreesToRadians);
                        dir.set(T).scl(MathUtils.cos(a)).mulAdd(R, MathUtils.sin(a));
                        side.set(R).scl(MathUtils.cos(a)).mulAdd(T, -MathUtils.sin(a));
                        if (fpView && p.id == 0) {
                            float crouch = r.crouch ? 0.5f : r.charge * 0.25f;
                            wantPos.set(P).mulAdd(U, 1.35f - crouch);
                            float bob = save.reduceMotion ? 0 : MathUtils.sin(time * 16) * Math.min(1, r.v / 20f) * 0.05f * (r.airborne() ? 0 : 1);
                            wantPos.mulAdd(U, bob);
                            wantLook.set(wantPos).mulAdd(dir, 6).mulAdd(U, -1.1f);
                            wantUp.set(U).mulAdd(side, save.reduceMotion ? 0 : -lean * 0.22f).nor();
                            snap = true;
                            fov = MathUtils.clamp(72 + (r.v - 8) * 1.5f, 72, 108);
                        } else {
                            dir.set(T).scl(MathUtils.cos(r.th * 0.5f)).mulAdd(R, MathUtils.sin(r.th * 0.5f));
                            wantPos.set(P).mulAdd(dir, -7.5f).mulAdd(U, 3.4f);
                            wantLook.set(P).mulAdd(dir, 4f).mulAdd(U, 0.8f);
                            wantUp.set(U).lerp(Vector3.Y, 0.3f).nor();
                            follow = 9;
                            fov = MathUtils.clamp(64 + (r.v - 8), 64, 92);
                        }
                    }
                    break;
                }
                case Game.CAGE_DROP: {
                    if (!g.cageVictims.isEmpty()) {
                        Art.spacePos(g.players.get(g.cageVictims.get(0)).pos, tmp);
                        wantLook.set(tmp).add(0, 1.5f, 0);
                        wantPos.set(tmp).scl(1.25f).add(0, 14, 0);
                        wantUp.set(0, 1, 0);
                        follow = 3;
                        break;
                    }
                }
                // fall through
                default: {
                    mousePos(g, p.id, tmp);
                    tmp2.set(tmp.x, 0, tmp.z);
                    if (tmp2.len2() < 1) tmp2.set(0, 0, 1);
                    tmp2.nor(); // outward from the board centre
                    float a = MathUtils.sin(time * 0.15f + p.id) * 0.25f;
                    float cs = MathUtils.cos(a), sn = MathUtils.sin(a);
                    float ox = tmp2.x * cs - tmp2.z * sn, oz = tmp2.x * sn + tmp2.z * cs;
                    if (g.phase == Game.DECIDE) {
                        // overview of the whole course spiralling round the kitchen
                        float b = time * 0.07f + p.id;
                        wantPos.set(MathUtils.cos(b) * 175, 80, MathUtils.sin(b) * 175);
                        wantLook.set(0, -22, 0);
                        follow = 1.5f;
                    } else {
                        wantPos.set(tmp).add(ox * 19, 25, oz * 19);
                        wantLook.set(tmp).add(-tmp2.x * 7, 0, -tmp2.z * 7);
                    }
                    if (g.phase == Game.GAME_OVER) { float b = time * 0.15f; wantPos.set(MathUtils.cos(b) * 55, 30, MathUtils.sin(b) * 55); wantLook.set(0, 6, 0); }
                    wantUp.set(0, 1, 0);
                    fov = 58;
                }
            }
        }
        float k = snap ? 1 : Math.min(1, dt * follow);
        camPos.lerp(wantPos, k);
        camLook.lerp(wantLook, snap ? 1 : Math.min(1, dt * follow * 1.3f));
        camUp.lerp(wantUp, snap ? Math.min(1, dt * 12) : Math.min(1, dt * 4)).nor();
        cam.position.set(camPos);
        float sk = shake * save.shake * 0.25f * (save.reduceMotion ? 0.3f : 1);
        if (sk > 0) cam.position.add(MathUtils.random(-1f, 1f) * sk, MathUtils.random(-1f, 1f) * sk, MathUtils.random(-1f, 1f) * sk);
        cam.up.set(camUp);
        cam.direction.set(camLook).sub(cam.position).nor();
        // keep up perpendicular to direction
        tmp.set(cam.direction).crs(cam.up).nor();
        cam.up.set(tmp).crs(cam.direction).nor();
        cam.fieldOfView = MathUtils.lerp(cam.fieldOfView, fov + fovPunch, Math.min(1, dt * 6));
        cam.viewportWidth = Gdx.graphics.getBackBufferWidth();
        cam.viewportHeight = Gdx.graphics.getBackBufferHeight();
        cam.update();
    }

    /** Fixed cinematic angles for the splat replay: trackside before the splat, then a low shot of the landing. */
    void replayCamera(Game g) {
        Replay.Frame sp = replay.get(Math.max(0, replay.splatAt));
        if (!replay.afterSplat()) {
            poseAt(g.track, Math.max(0, sp.s - 6), sp.x, 0, P, T, U, R);
            tmp.set(R.x, 0, R.z);
            if (tmp.len2() < 0.01f) tmp.set(1, 0, 0);
            tmp.nor();
            tmp2.set(T.x, 0, T.z);
            if (tmp2.len2() < 0.01f) tmp2.set(0, 0, 1);
            tmp2.nor();
            cam.position.set(P).mulAdd(tmp, 10f).mulAdd(tmp2, -3f).add(0, 4f, 0);
            poseAt(g.track, showFrame.s, showFrame.x, showFrame.h, P, T, U, R);
            camLook.set(P).mulAdd(U, 0.6f);
        } else {
            poseAt(g.track, sp.s, 0, 0, P, T, U, R);
            tmp.set(R.x, 0, R.z);
            if (tmp.len2() < 0.01f) tmp.set(1, 0, 0);
            tmp.nor();
            tmp2.set(T.x, 0, T.z);
            if (tmp2.len2() < 0.01f) tmp2.set(0, 0, 1);
            tmp2.nor();
            cam.position.set(ragPos).mulAdd(tmp, 7f).mulAdd(tmp2, -4f).add(0, 3f, 0);
            camLook.set(ragPos).add(0, 0.5f, 0);
        }
        camPos.set(cam.position);
        cam.up.set(0, 1, 0);
        cam.direction.set(camLook).sub(cam.position).nor();
        tmp.set(cam.direction).crs(cam.up).nor();
        cam.up.set(tmp).crs(cam.direction).nor();
        cam.fieldOfView = 46;
        cam.viewportWidth = Gdx.graphics.getBackBufferWidth();
        cam.viewportHeight = Gdx.graphics.getBackBufferHeight();
        cam.update();
    }

    /** Where player id's token sits on the board right now (with hop animation). */
    Vector3 mousePos(Game g, int id, Vector3 out) {
        Game.Player p = g.players.get(id);
        Art.spacePos(p.pos, out);
        float ox = ((id & 1) == 0 ? -1.1f : 1.1f), oz = (id < 2 ? -1.1f : 1.1f);
        out.add(ox, 0, oz);
        if (g.phase == Game.MOVING && g.turn == id) {
            float t = Math.min(1, g.phaseT / Game.HOP_TIME);
            Art.spacePos(p.hopFrom, tmp2).add(ox, 0, oz);
            out.set(tmp2.lerp(out, t)).add(0, MathUtils.sin(t * MathUtils.PI) * 1.6f, 0);
        }
        return out;
    }

    // ================================================================ draw list
    ModelInstance inst(Model m, Matrix4 t) {
        Art.Pool p = pools.get(m);
        if (p == null) { p = new Art.Pool(m); pools.put(m, p); }
        ModelInstance mi = p.get(t);
        draw.add(mi);
        return mi;
    }

    void collect(Game g) {
        draw.clear();
        for (Art.Pool p : pools.values()) p.reset();
        draw.add(roomI);
        draw.add(boardI);
        if (trackI != null) draw.add(trackI);
        Track tr = g.track;
        boolean rideLive = !menuWorld() && (g.phase == Game.RIDING || g.phase == Game.RIDE_OVER || g.phase == Game.LAUNCHING);
        float rs = rideLive ? g.ride.s : -999, rv = Math.max(g.ride.v, 1);

        // launch boot (kicker) behind the start
        poseAt(tr, 0, 0, 0, P, T, U, R);
        float wind = g.phase == Game.LAUNCHING && !menuWorld() ? -35 - 55 * g.ride.meter : 0;
        if (kickAnim > 0 && !menuWorld()) wind = MathUtils.lerp(-90, 65, Interpolation.pow3Out.apply(Math.min(1, kickAnim / 0.18f)));
        Art.basis(m4, T, U, R, P).translate(-1.6f, 7.2f, 0);
        inst(art.gantry, Art.basis(m5, T, U, R, P).translate(-1.6f, 0.4f, 0).scale(1, 1, 1.7f));
        inst(art.boot, m4.rotate(Vector3.Z, wind));

        // course features
        float ft = rideLive ? g.ride.t : time;
        boolean[] taken = rideLive && g.ride.taken.length == tr.feats.size() ? g.ride.taken : null;
        float cx = cam.position.x, cz = cam.position.z;
        int lastSeg = -1;
        for (int k = 0; k < tr.feats.size(); k++) {
            Track.Feature f = tr.feats.get(k);
            float fs = f.sAt(ft), fx = f.xAt(ft);
            int si = tr.at(fs);
            float dxw = tr.px[si] - cx, dzw = tr.pz[si] - cz;
            boolean near = dxw * dxw + dzw * dzw < 140 * 140;
            if (f.vis == Track.V_CRUMB) {
                if (!near || taken != null && taken[k]) continue;
                poseAt(tr, fs, fx, f.y + 0.35f + MathUtils.sin(time * 3 + k) * 0.08f, P, T, U, R);
                inst(art.crumb, Art.basis(m4, T, U, R, P).rotate(Vector3.Y, time * 120 + k * 30));
                continue;
            }
            if (!near && f.vis != Track.V_RAIL) continue;
            poseAt(tr, fs, fx, 0, P, T, U, R);
            switch (f.vis) {
                case Track.V_RAMP: inst(art.ramp, Art.basis(m4, T, U, R, P).translate(0.7f, 0, 0).scale(1, 1, f.lx * 2)); break;
                case Track.V_RAIL:
                    poseAt(tr, f.s - f.ls, f.x, 0, tmp, T, U, R);
                    poseAt(tr, f.s + f.ls, f.x, 0, tmp2, T, U, R);
                    T.set(tmp2).sub(tmp).nor(); tmp2.add(tmp).scl(0.5f); R.set(T).crs(U).nor(); U.set(R).crs(T).nor();
                    inst(art.rail, Art.basis(m4, T, U, R, tmp2).scale(f.ls * 2, 1, 1));
                    for (int q = -1; q <= 1; q++) inst(art.particle[7], Art.basis(m5, T, U, R, tmp2).translate(q * f.ls * 0.9f, 0.25f, 0).scale(0.15f, 0.5f, 0.15f));
                    break;
                case Track.V_SPRING:
                    if (tr.segs.get(f.seg).type == Track.LOOP) inst(art.spring, Art.basis(m4, T, U, R, P).scale(1, rideLive && Math.abs(g.ride.s - fs) < 1.5f ? 0.4f : 1, 1));
                    else inst(art.pad, Art.basis(m4, T, U, R, P).scale(1.4f, 1, f.lx * 2));
                    break;
                case Track.V_CEREAL: inst(art.cerealO, Art.basis(m4, T, U, R, P).rotate(Vector3.Y, k * 47)); break;
                case Track.V_PEPPER: inst(art.pepper, Art.basis(m4, T, U, R, P)); break;
                case Track.V_MARBLE: {
                    Model mm = k % 3 == 0 ? art.marbleR : k % 3 == 1 ? art.marbleG : art.marbleB;
                    inst(mm, Art.basis(m4, T, U, R, P).translate(0, 0.45f, 0).rotate(Vector3.Z, fs * 130).scale(1.1f, 1.1f, 1.1f));
                    break;
                }
                case Track.V_BALL: inst(art.ball, Art.basis(m4, T, U, R, P).translate(0, 1.2f, 0).rotate(Vector3.Z, fs * 50)); break;
                case Track.V_GEAR: {
                    tmp.set(R).scl(-1);
                    inst(art.gearM, Art.basis(m4, tmp, U, T, P).translate(0, 1.1f, 0).rotate(Vector3.Z, ft * 380));
                    break;
                }
                case Track.V_BOOT: {
                    poseAt(tr, fs, 0, 0, P, T, U, R);
                    float w = tr.hw[si];
                    inst(art.gantry, Art.basis(m4, T, U, R, P).scale(1, 1, (w + 0.4f) / 2.4f));
                    float ang = MathUtils.asinDeg(MathUtils.clamp(fx / 6.2f, -1, 1));
                    // pendulum across the track: rotate around the track direction
                    inst(art.boot, Art.basis(m4, T, U, R, P).translate(0, 6.8f, 0).rotate(Vector3.X, ang).translate(0, 0.25f, 0));
                    break;
                }
                case Track.V_TRAP: {
                    boolean snapped = snapT.containsKey(k) && time - snapT.get(k, 0) < 2.5f || taken != null && taken[k] && rideLive && g.ride.s > fs;
                    inst(art.trapBase, Art.basis(m4, T, U, R, P).rotate(Vector3.Y, 90));
                    float bar = snapped ? 0 : 170;
                    inst(art.trapBar, Art.basis(m4, T, U, R, P).rotate(Vector3.Y, 90).translate(-0.62f, 0.12f, 0).rotate(Vector3.Z, bar));
                    break;
                }
                case Track.V_DUCK: inst(art.duck, Art.basis(m4, T, U, R, P).translate(0, 0.35f + MathUtils.sin(time * 3 + k) * 0.08f, 0).rotate(Vector3.Y, 180 + MathUtils.sin(time * 2 + k) * 25).scale(1.3f, 1.3f, 1.3f)); break;
                case Track.V_HOLE: {
                    for (int side = 0; side <= 1; side++) {
                        poseAt(tr, f.s + (side == 0 ? -f.ls - 0.2f : f.ls + 0.2f), 0, 0, P, T, U, R);
                        int nq = (int) (tr.hw[si] / 1.2f);
                        for (int q = -nq; q <= nq; q++) inst(art.particle[(q & 1) == 0 ? 0 : 6], Art.basis(m4, T, U, R, P).translate(0, 0.05f, q * 1.2f).scale(0.3f, 0.12f, 1.1f));
                    }
                    break;
                }
                default:
            }
            // owner flag at the start of each built section
            if (f.seg != lastSeg) {
                lastSeg = f.seg;
                Track.Seg sg = tr.segs.get(f.seg);
                if (sg.owner >= 0) {
                    poseAt(tr, sg.s0 + 2, tr.hw[tr.at(sg.s0 + 2)] + 0.6f, 0, P, T, U, R);
                    inst(art.flag[sg.owner % 4], Art.basis(m4, T, U, R, P).rotate(Vector3.Y, MathUtils.sin(time * 2) * 10));
                }
            }
        }
        // finish arch at the end
        poseAt(tr, tr.length - 3, 0, 0, P, T, U, R);
        inst(art.finish, Art.basis(m4, T, U, R, P).scale(1, 1, 2.2f));
        inst(art.wedge, Art.basis(m5, T, U, R, P).translate(6, 0.6f + MathUtils.sin(time * 2) * 0.2f, 0).rotate(Vector3.Y, time * 60).scale(0.8f, 0.8f, 0.8f));

        // dice
        if (!menuWorld() && dieT < 2.5f) {
            float t = Math.min(1, dieT / 0.8f);
            float hgt = (1 - Interpolation.bounceOut.apply(t)) * 7 + 1.4f;
            m4.setToTranslation(diePos.x * 0.85f, Art.BOARD_TOP + hgt, diePos.z * 0.85f);
            if (t < 1) m4.rotate(1, 1, 0.3f, dieT * 900);
            else dieFace(m4, dieVal);
            inst(art.die, m4.scale(2.4f, 2.4f, 2.4f));
        }

        // mice on the board (the rider is drawn on the track instead)
        for (Game.Player p : g.players) {
            if (menuWorld()) break;
            boolean rider = p.id == g.turn && (g.phase == Game.LAUNCHING || g.phase == Game.RIDING || g.phase == Game.RIDE_OVER);
            if (rider) continue;
            mousePos(g, p.id, tmp);
            float face = p.id * 90 + MathUtils.sin(time * 0.7f + p.id) * 25;
            if (g.turn == p.id && g.phase == Game.MOVING) { Art.spacePos((p.pos + 1) % Game.SPACES, tmp2); face = MathUtils.atan2(-(tmp2.z - tmp.z), tmp2.x - tmp.x) * MathUtils.radiansToDegrees; }
            base.setToTranslation(tmp).rotate(Vector3.Y, face).scale(1.6f, 1.6f, 1.6f);
            float sq = 1;
            if (g.turn == p.id && g.phase == Game.MOVING) sq = 1 + 0.18f * MathUtils.sin(Math.min(1, g.phaseT / Game.HOP_TIME) * MathUtils.PI);
            boolean caught = g.phase == Game.CAGE_DROP && g.cageVictims.contains(p.id);
            drawMouse(base, looks[p.id], p.id, sq, caught ? 1 : 0, 0);
            inst(art.playerRing[p.id % 4], m4.setToTranslation(tmp.x, Art.BOARD_TOP + 0.26f, tmp.z).scale(2.2f, 1, 2.2f));
            if (caught && cageT >= 0) {
                float fall = Math.max(0, 22 - 0.5f * 40 * cageT * cageT);
                if (fall == 0 && !cageSounded) { cageSounded = true; sfx.play("cage"); shake = 1f; burst(tmp2.set(tmp).add(0, 0.4f, 0), 20, 5, 4, 0.35f, true); }
                inst(art.cage, m4.setToTranslation(tmp.x, Art.BOARD_TOP + 0.1f + fall, tmp.z));
            }
        }

        // the rider
        if (!menuWorld() && (g.phase == Game.LAUNCHING || g.phase == Game.RIDING || g.phase == Game.RIDE_OVER)) {
            Game.Player p = g.current();
            if (g.phase == Game.RIDE_OVER && g.ride.splat) {
                base.setToTranslation(ragPos);
                if (!ragLanded) base.rotate(ragAxis, ragAngle);
                base.scale(1.5f, 1.5f * ragSquash, 1.5f * (ragLanded ? 1.4f : 1));
                drawMouse(base, looks[p.id], p.id, 1, ragLanded ? 0 : 1, 0);
            } else if (!riderInFirstPerson()) {
                ridePose(g, P, T, U, R);
                Game.Ride r = g.ride;
                float sq = r.crouch ? 0.62f : r.h > 0.05f ? 1.1f : 0.85f + r.charge * -0.2f;
                float heading = -(r.th * MathUtils.radiansToDegrees) - r.spin;
                Art.basis(base, T, U, R, P);
                if (g.phase == Game.RIDE_OVER) base.translate(0, Math.abs(MathUtils.sin(finishT * 7)) * 0.6f, 0);
                base.rotate(Vector3.Y, heading).rotate(Vector3.X, -lean * 18);
                inst(art.surfboard, m4.set(base).translate(0, 0.1f, 0).scale(1.2f, 1.2f, 1.2f));
                if (r.grabbing) base.rotate(Vector3.Z, 12);
                base.translate(-0.1f, 0.2f, 0).rotate(Vector3.Y, -25).scale(1.25f, 1.25f, 1.25f);
                drawMouse(base, looks[p.id], p.id, sq, r.stun > 0 ? 1 : 0.25f, g.phase == Game.RIDING ? r.v : 0);
            }
        }

        // customize: pedestal in the corner of the table
        if (screen == Screen.CUSTOMIZE) {
            inst(art.cupPurple, m4.setToTranslation(PED.x, PED.y + 0.5f, PED.z).scale(5.5f, 1f, 5.5f));
            inst(art.playerRing[0], m4.setToTranslation(PED.x, PED.y + 1.02f, PED.z).scale(4.6f, 1, 4.6f));
            base.setToTranslation(PED.x, PED.y + 1.05f, PED.z).rotate(Vector3.Y, -70 + previewSpin).scale(3.2f, 3.2f, 3.2f);
            drawMouse(base, save.look, 0, 1, 0, 0);
        }
        // cheese dropped on spaces
        if (!menuWorld()) for (int i = 0; i < Game.SPACES; i++) {
            if (g.pile[i] <= 0) continue;
            Art.spacePos(i, tmp);
            for (int k = 0; k < Math.min(4, g.pile[i]); k++) inst(art.wedge, m4.setToTranslation(tmp.x + 1.4f - k * 0.5f, Art.BOARD_TOP + 0.4f + k * 0.15f, tmp.z - 1.4f).rotate(Vector3.Y, k * 40 + time * 30).scale(0.35f, 0.35f, 0.35f));
        }
        // title: mice waiting on the launch tower
        if (screen == Screen.TITLE || menuWorld() && screen != Screen.CUSTOMIZE) {
            poseAt(tr, 1.2f, 0, 0, P, T, U, R);
            Art.basis(base, T, U, R, P).scale(1.5f, 1.5f, 1.5f);
            drawMouse(base, save.look, 0, 1, 0, 0);
        }

        // particles
        for (Particle q : parts) {
            if (!q.alive) continue;
            float s = q.size * Math.min(1, q.life / q.max * 2);
            inst(art.particle[q.col % art.particle.length], m4.setToTranslation(q.p).rotate(1, 1, 0, q.life * 400).scale(s, s, s));
        }
    }

    void dieFace(Matrix4 m, int v) {
        switch (v) {
            case 6: m.rotate(Vector3.X, 180); break;
            case 2: m.rotate(Vector3.Z, 90); break;
            case 5: m.rotate(Vector3.Z, -90); break;
            case 3: m.rotate(Vector3.X, -90); break;
            case 4: m.rotate(Vector3.X, 90); break;
            default:
        }
    }

    /**
     * A mouse at `at` (local +x forward, +y up). squash scales height, panic shakes limbs and ears,
     * speed streams the tail back.
     */
    void drawMouse(Matrix4 at, Save.Look look, int id, float squash, float panic, float speed) {
        float t = time + id * 1.7f;
        float breathe = 1 + MathUtils.sin(t * 3) * 0.03f;
        float wob = panic * MathUtils.sin(t * 30) * 10;
        // body
        inst(art.furBody[look.fur], m4.set(at).translate(0, 0.42f * squash, 0).scale(1.05f, 0.78f * squash * breathe, 0.8f));
        // head
        m5.set(at).translate(0.5f, 0.78f * squash, 0).rotate(Vector3.Z, -8 + wob * 0.5f).rotate(Vector3.Y, MathUtils.sin(t * 0.9f) * 12 * (1 - panic));
        inst(art.furHead[look.fur], m4.set(m5).scale(0.74f, 0.66f, 0.66f));
        inst(art.spherePink, m4.set(m5).translate(0.42f, -0.06f, 0).scale(0.15f, 0.13f, 0.13f));
        for (int s = -1; s <= 1; s += 2) {
            inst(art.sphereWhite, m4.set(m5).translate(0.25f, 0.1f, s * 0.17f).scale(0.17f, 0.2f, 0.17f));
            inst(art.sphereBlack, m4.set(m5).translate(0.32f + panic * 0.02f, 0.1f, s * 0.17f).scale(0.08f, 0.1f + panic * 0.04f, 0.08f));
            float earS = look.ears == 0 ? 0.6f : look.ears == 1 ? 1f : 1.55f;
            float flap = speed > 0 ? -25 - Math.min(40, speed * 1.4f) : MathUtils.sin(t * 2 + s) * 6;
            m4.set(m5).translate(-0.05f, 0.28f, s * 0.22f).rotate(Vector3.X, s * (20 + wob)).rotate(Vector3.Z, flap);
            inst(art.furBody[look.fur], m4.cpy().translate(0, 0.2f * earS, 0).scale(0.09f, 0.42f * earS, 0.42f * earS));
            inst(art.earInner, m4.translate(0.03f, 0.2f * earS, 0).scale(0.06f, 0.32f * earS, 0.32f * earS));
            // whiskers
            for (int w = -1; w <= 1; w++) inst(art.whisker, m4.set(m5).translate(0.4f, -0.08f + w * 0.04f, s * 0.2f).rotate(Vector3.Y, -s * (60 + w * 12)).translate(0.18f, 0, 0).scale(0.36f, 1, 1));
        }
        if (look.hat > 0) {
            Model hm = art.hats[look.hat];
            m4.set(m5).translate(-0.02f, 0.26f, 0).rotate(Vector3.Z, 6);
            if (look.hat == 2) m4.translate(0, -0.12f, 0);
            inst(hm, m4);
            if (look.hat == 4) inst(art.propBlade, m4.translate(0, 0.5f, 0).rotate(Vector3.Y, time * (speed > 0 ? 2000 : 500)));
        }
        if (look.eyewear > 0) inst(art.eyewear[look.eyewear], m4.set(m5).translate(0.3f, 0.1f, 0));
        // feet
        for (int f = 0; f < 4; f++) {
            float fx = f < 2 ? 0.32f : -0.3f, fz = (f % 2 == 0 ? -1 : 1) * 0.28f;
            float step = panic > 0 ? MathUtils.sin(t * 25 + f * 1.6f) * 0.12f : 0;
            inst(art.spherePink, m4.set(at).translate(fx, 0.06f + Math.max(0, step), fz).scale(0.2f, 0.1f, 0.16f));
        }
        // tail
        int segs = look.tail == 0 ? 4 : look.tail == 1 ? 9 : 15;
        m5.set(at).translate(-0.5f, 0.3f * squash, 0);
        for (int i = 0; i < segs; i++) {
            float lift = speed > 0 ? 6 : 4;
            float wave = MathUtils.sin(t * (speed > 0 ? 14 : 3) - i * 0.6f) * (speed > 0 ? 9 : 14);
            m5.rotate(Vector3.Y, wave * 0.35f).rotate(Vector3.Z, speed > 0 ? lift * 0.4f : -lift * 0.2f);
            m5.translate(-0.13f, 0, 0);
            float r = 0.09f * (1 - i / (float) segs * 0.5f);
            inst(art.spherePink, m4.set(m5).scale(0.17f, r, r));
        }
    }

    /** Snout, whiskers and paws in front of the first-person camera. */
    void drawViewmodel() {
        Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT);
        vmCam.viewportWidth = Gdx.graphics.getBackBufferWidth();
        vmCam.viewportHeight = Gdx.graphics.getBackBufferHeight();
        vmCam.update();
        Game.Ride r = game.ride;
        Save.Look look = looks[game.turn];
        float sp = Math.min(1, r.v / 25f);
        float bob = save.reduceMotion ? 0 : MathUtils.sin(time * 16) * 0.015f * sp;
        float duck = r.crouch ? 1 : 0;
        float flail = r.stun > 0 ? MathUtils.sin(time * 40) * 0.1f : 0;
        float air = r.airborne() ? 1 : 0;
        float pump = game.ride.pumping ? MathUtils.sin(time * 14) * 0.06f : 0;
        draw.clear();
        for (Art.Pool p : pools.values()) p.reset();
        // the nose of the cheese board, leaning with the carve
        inst(art.surfboard, m4.setToTranslation(0, -1.45f + duck * 0.25f + pump, -2.1f).rotate(Vector3.Z, -lean * 8).rotate(Vector3.Y, 90 - r.th * 20).scale(1.3f, 1.3f, 1.3f));
        inst(art.furBody[look.fur], m4.setToTranslation(0, -0.82f + bob, -1.05f).scale(0.75f, 0.42f, 0.9f));
        inst(art.spherePink, m4.setToTranslation(0, -0.52f + bob, -1.25f).scale(0.12f, 0.1f, 0.1f));
        for (int s2 = -1; s2 <= 1; s2 += 2) {
            for (int w = -1; w <= 1; w++) inst(art.whisker, m4.setToTranslation(s2 * 0.08f, -0.54f + w * 0.03f + bob, -1.22f).rotate(Vector3.Z, s2 * w * 8).rotate(Vector3.Y, s2 == 1 ? 10 : 170).translate(0.2f, 0, 0).scale(0.4f, 0.5f, 0.5f));
            // paws: out for balance on the ground, up in the air, down to the board when grabbing
            float px = s2 * (0.62f - duck * 0.12f + air * 0.12f) + flail * s2;
            float py = -0.62f + duck * 0.12f + air * 0.28f + bob * 2 + (r.stun > 0 ? 0.15f : 0) - (r.grabbing ? 0.55f : 0) + lean * s2 * 0.12f;
            inst(art.spherePink, m4.setToTranslation(px, py, -1.0f).rotate(Vector3.Z, s2 * -20).scale(0.22f, 0.14f, 0.2f));
            for (int f = -1; f <= 1; f++) inst(art.spherePink, m4.setToTranslation(px + f * 0.06f, py + 0.08f, -1.08f).scale(0.06f, 0.06f, 0.06f));
        }
        batch.begin(vmCam);
        batch.render(draw, vmEnv);
        batch.end();
    }

    // ================================================================ HUD + menus
    void drawHud(Game g, float dt) {
        makeFonts();
        uiView.apply();
        float W = uiView.getWorldWidth(), H = uiView.getWorldHeight();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(uiCam.combined);
        sb.setProjectionMatrix(uiCam.combined);
        ui.begin(dt, time);
        switch (screen) {
            case TITLE: menus.title(W, H); break;
            case CUSTOMIZE: menus.customize(W, H); break;
            case SETTINGS: menus.settings(W, H); break;
            case HOWTO: menus.howTo(W, H); break;
            case PAUSE:
                ui.locked = true; menus.hud(game, W, H); ui.locked = false;
                menus.pause(W, H);
                break;
            default:
                if (g.phase == Game.RIDING && g.ride.v > 15 && kickAnim > 0.35f && !save.reduceMotion && !replay.playing) speedLines(W, H, (g.ride.v - 15) / 15f);
                menus.hud(g, W, H);
        }
        ui.end();
    }

    void speedLines(float W, float H, float k) {
        k = MathUtils.clamp(k, 0, 1);
        java.util.Random r = new java.util.Random((long) (time * 30));
        Color c = new Color(1, 1, 1, 0.22f * k);
        for (int i = 0; i < 26; i++) {
            float a = r.nextFloat() * MathUtils.PI2;
            float r0 = (0.55f + r.nextFloat() * 0.2f) * W * 0.5f, r1 = r0 + (120 + r.nextFloat() * 200) * k;
            ui.line(W / 2 + MathUtils.cos(a) * r0, H / 2 + MathUtils.sin(a) * r0 * 0.6f, W / 2 + MathUtils.cos(a) * r1, H / 2 + MathUtils.sin(a) * r1 * 0.6f, 3, c);
        }
    }

    @Override public void resize(int w, int h) {
        uiView.update(w, h, true);
        makeFonts();
    }

    @Override public void dispose() {
        save.flush();
        art.dispose(); batch.dispose(); shadowBatch.dispose(); sun.dispose(); sb.dispose(); shapes.dispose(); sfx.dispose();
        for (BitmapFont f : new BitmapFont[]{ui.logo, ui.huge, ui.h1, ui.hero, ui.h2, ui.button, ui.body, ui.small}) if (f != null) f.dispose();
    }
}
