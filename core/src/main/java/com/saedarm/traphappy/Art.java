package com.saedarm.traphappy;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.FloatAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder.VertexInfo;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;

/** Every model in the game, built in code. Instances come from pools that reset each frame. */
public final class Art implements Disposable {
    static final long ATTR = Usage.Position | Usage.Normal;
    static final long ATTR_C = Usage.Position | Usage.Normal | Usage.ColorPacked;

    // palette for the world (toy plastic colours, matching menu palette #79)
    public static final Color NAVY = Color.valueOf("0A2440"), ORANGE = Color.valueOf("E4572E"), SKY = Color.valueOf("7AC7FF"),
            CHEESE_Y = Color.valueOf("F7C548"), GREEN = Color.valueOf("4FD17A"), RED = Color.valueOf("FF5A6A"),
            CREAM = Color.valueOf("F4F1EA"), PINK = Color.valueOf("F2A9B5"), WOOD = Color.valueOf("B07A45"),
            WOOD_D = Color.valueOf("7E5230"), WALL = Color.valueOf("E9DCC5"), TILE = Color.valueOf("D9CFC0"),
            WHITE = Color.WHITE, BLACK = Color.valueOf("15161C"), STEEL = Color.valueOf("9AA3AE"), PURPLE = Color.valueOf("9B5DE5");

    public static final Color[] FUR = {Color.valueOf("B8BCC6"), Color.valueOf("C8874C"), Color.valueOf("F4F1EA"),
            Color.valueOf("4A4A55"), Color.valueOf("E9A0C0"), Color.valueOf("8FB8E8")};
    public static final String[] FUR_NAME = {"Classic grey", "Caramel", "Lab white", "Alley black", "Bubblegum", "Smurf-adjacent"};
    public static final String[] EARS = {"Tiny", "Normal", "Satellite dishes"};
    public static final String[] TAILS = {"Stubby", "Normal", "Extra long"};
    public static final String[] HATS = {"None", "Party hat", "Crash helmet", "Top hat", "Propeller beanie", "Chef hat"};
    public static final String[] EYEWEAR = {"None", "Aviator goggles", "Shades", "Monocle"};
    public static final String[] SCREAMS = {"Squeak", "Tea kettle", "Opera", "Goat"};
    public static final Color[] PLAYER = {ORANGE, GREEN, SKY, CHEESE_Y};
    /** Colours for contraption pieces, cycled per piece. */
    static final Color[] PIECE_COL = {ORANGE, SKY, CHEESE_Y, GREEN, PURPLE, RED};

    final ModelBuilder mb = new ModelBuilder();
    final Array<Model> owned = new Array<>();

    public Model room, board, tower, die, cage, gantry, boot, gearM, marbleR, marbleB, marbleG, tub, duck, spring, finish, wedge;
    public Model sphereWhite, sphereBlack, spherePink, whisker, earInner, gold, cupPurple, ringNavy;
    public Model[] furBody = new Model[FUR.length], furHead = new Model[FUR.length], hats = new Model[HATS.length], eyewear = new Model[EYEWEAR.length];
    public Model propBlade, playerRing[] = new Model[4], particle[];
    public Model surfboard, cerealO, pepper, trapBase, trapBar, ball, ramp, rail, pad, crumb;
    public Model[] flag = new Model[4];
    public Model track;
    private Model trackOld;

    public Art() {
        room = buildRoom();
        board = buildBoard();
        die = buildDie();
        cage = buildCage(4.2f, 4f, STEEL);
        gantry = buildGantry();
        boot = buildBoot();
        gearM = buildGear();
        marbleR = own(mb.createSphere(0.9f, 0.9f, 0.9f, 20, 16, glossy(RED), ATTR));
        marbleB = own(mb.createSphere(0.9f, 0.9f, 0.9f, 20, 16, glossy(SKY), ATTR));
        marbleG = own(mb.createSphere(0.9f, 0.9f, 0.9f, 20, 16, glossy(GREEN), ATTR));
        tub = buildTub();
        duck = buildDuck();
        spring = buildSpring();
        finish = buildFinish();
        wedge = buildWedge(1f, CHEESE_Y);
        sphereWhite = own(mb.createSphere(1, 1, 1, 14, 12, mat(WHITE), ATTR));
        sphereBlack = own(mb.createSphere(1, 1, 1, 12, 10, glossy(BLACK), ATTR));
        spherePink = own(mb.createSphere(1, 1, 1, 14, 12, mat(PINK), ATTR));
        earInner = own(mb.createSphere(1, 1, 1, 14, 12, mat(Color.valueOf("E88AA0")), ATTR));
        whisker = own(mb.createBox(1, 0.02f, 0.02f, mat(BLACK), ATTR));
        gold = own(mb.createSphere(1, 1, 1, 12, 10, glossy(CHEESE_Y), ATTR));
        cupPurple = own(mb.createCylinder(1, 1, 1, 18, mat(PURPLE), ATTR));
        ringNavy = own(mb.createCylinder(1, 0.1f, 1, 24, mat(NAVY), ATTR));
        for (int i = 0; i < FUR.length; i++) {
            furBody[i] = own(mb.createSphere(1, 1, 1, 22, 18, mat(FUR[i]), ATTR));
            furHead[i] = furBody[i];
        }
        buildHats();
        buildEyewear();
        for (int i = 0; i < 4; i++) playerRing[i] = own(mb.createCylinder(1, 0.12f, 1, 24, mat(PLAYER[i]), ATTR));
        buildSurfProps();
        Color[] pc = {CHEESE_Y, ORANGE, SKY, GREEN, WHITE, RED, PURPLE, Color.valueOf("8CB7E0")};
        particle = new Model[pc.length];
        for (int i = 0; i < pc.length; i++) particle[i] = own(mb.createBox(1, 1, 1, mat(pc[i]), ATTR));
    }

    Model own(Model m) { owned.add(m); return m; }

    /** Surfboard, course props and hazards for the surf ride. Local +x is along the track, +z to the right. */
    private void buildSurfProps() {
        Matrix4 m = new Matrix4();
        // cheese-slice surfboard: flat triangular slab, point forward, holes on top
        mb.begin();
        MeshPartBuilder p = mb.part("slice", GL20.GL_TRIANGLES, ATTR, mat(CHEESE_Y));
        p.setVertexTransform(m.setToRotation(Vector3.Y, 90).scale(1, 1, 1));
        p.cylinder(1.5f, 0.16f, 2.6f, 3);
        p = mb.part("rind", GL20.GL_TRIANGLES, ATTR, mat(Color.valueOf("E0A21E")));
        p.setVertexTransform(m.setToTranslation(-0.66f, 0, 0));
        p.box(0.12f, 0.2f, 1.25f);
        p = mb.part("holes", GL20.GL_TRIANGLES, ATTR, mat(Color.valueOf("D9A62E")));
        float[][] hs = {{-0.2f, 0.25f, 0.22f}, {0.25f, -0.15f, 0.16f}, {-0.35f, -0.3f, 0.14f}, {0.55f, 0.05f, 0.1f}};
        for (float[] h : hs) { p.setVertexTransform(m.setToTranslation(h[0], 0.082f, h[1])); p.cylinder(h[2] * 2, 0.02f, h[2] * 2, 12); }
        p.setVertexTransform(null);
        surfboard = own(mb.end());
        // Blender-made board (assets/models/cheese_surfboard.glb) replaces it when present.
        // The file is Y up with the nose toward -Z and the deck bottom at y=0; turn the nose to +x and centre the deck.
        try {
            com.badlogic.gdx.files.FileHandle f = com.badlogic.gdx.Gdx.files.internal("models/cheese_surfboard.glb");
            if (f.exists()) {
                Matrix4 fix = new Matrix4().scale(1.4f, 1.4f, 1.4f).rotate(Vector3.Y, -90).translate(0, -0.055f, 0);
                Model glb = Glb.load(f, fix, (name, c) -> name.equals("Cheese") ? mat(CHEESE_Y)
                        : name.equals("CheeseRind") ? mat(Color.valueOf("C9731C")) : mat(c), ATTR);
                surfboard = own(glb);
            }
        } catch (Exception e) {
            com.badlogic.gdx.Gdx.app.error("Art", "cheese_surfboard.glb failed to load, using the built-in board", e);
        }
        // cereal O standing upright: ring of beads
        mb.begin();
        p = mb.part("o", GL20.GL_TRIANGLES, ATTR, mat(Color.valueOf("E5A850")));
        for (int i = 0; i < 14; i++) {
            float a = i * MathUtils.PI2 / 14;
            p.setVertexTransform(m.setToTranslation(0, 0.5f + MathUtils.sin(a) * 0.38f, MathUtils.cos(a) * 0.38f));
            p.sphere(0.32f, 0.32f, 0.32f, 8, 6);
        }
        p.setVertexTransform(null);
        cerealO = own(mb.end());
        // pepper shaker
        mb.begin();
        p = mb.part("body", GL20.GL_TRIANGLES, ATTR, glossy(WHITE));
        p.setVertexTransform(m.setToTranslation(0, 1.1f, 0)); p.cylinder(1.3f, 2.2f, 1.3f, 18);
        p = mb.part("cap", GL20.GL_TRIANGLES, ATTR, glossy(STEEL));
        p.setVertexTransform(m.setToTranslation(0, 2.35f, 0)); p.sphere(1.3f, 0.6f, 1.3f, 14, 8, 0, 360, 0, 90);
        p.setVertexTransform(null);
        pepper = own(mb.end());
        // mousetrap: base + snapping bar (bar pivots at the base's middle on local z)
        mb.begin();
        p = mb.part("wood", GL20.GL_TRIANGLES, ATTR, mat(Color.valueOf("C89B63")));
        p.box(0, 0.06f, 0, 1.3f, 0.12f, 1.7f);
        p = mb.part("bait", GL20.GL_TRIANGLES, ATTR, mat(STEEL));
        p.box(0.25f, 0.14f, 0, 0.25f, 0.05f, 0.35f);
        trapBase = own(mb.end());
        mb.begin();
        p = mb.part("bar", GL20.GL_TRIANGLES, ATTR, glossy(STEEL));
        p.box(0.6f, 0.03f, -0.75f, 1.2f, 0.06f, 0.06f);
        p.box(0.6f, 0.03f, 0.75f, 1.2f, 0.06f, 0.06f);
        p.box(1.2f, 0.03f, 0, 0.06f, 0.06f, 1.56f);
        trapBar = own(mb.end());
        // bowling ball with finger holes
        mb.begin();
        p = mb.part("ball", GL20.GL_TRIANGLES, ATTR, glossy(Color.valueOf("2B2F6B")));
        p.sphere(2.4f, 2.4f, 2.4f, 24, 18);
        p = mb.part("holes", GL20.GL_TRIANGLES, ATTR, mat(BLACK));
        p.setVertexTransform(m.setToTranslation(0.95f, 0.55f, 0.2f)); p.sphere(0.32f, 0.32f, 0.32f, 8, 6);
        p.setVertexTransform(m.setToTranslation(0.95f, 0.55f, -0.25f)); p.sphere(0.32f, 0.32f, 0.32f, 8, 6);
        p.setVertexTransform(m.setToTranslation(1.05f, 0.05f, 0)); p.sphere(0.36f, 0.36f, 0.36f, 8, 6);
        p.setVertexTransform(null);
        ball = own(mb.end());
        // ramp wedge: rises along +x from 0 to 0.9, 1.4 long, unit width (scale z to taste)
        mb.begin();
        p = mb.part("ramp", GL20.GL_TRIANGLES, ATTR, twoSided(ORANGE));
        VertexInfo a = new VertexInfo(), b = new VertexInfo(), c = new VertexInfo(), d = new VertexInfo();
        a.setPos(-1.4f, 0, -0.5f).setNor(-0.5f, 0.85f, 0); b.setPos(-1.4f, 0, 0.5f).setNor(-0.5f, 0.85f, 0);
        c.setPos(0, 0.9f, 0.5f).setNor(-0.5f, 0.85f, 0); d.setPos(0, 0.9f, -0.5f).setNor(-0.5f, 0.85f, 0);
        p.rect(a, b, c, d);
        a.setPos(0, 0, -0.5f).setNor(1, 0, 0); b.setPos(0, 0.9f, -0.5f).setNor(1, 0, 0); c.setPos(0, 0.9f, 0.5f).setNor(1, 0, 0); d.setPos(0, 0, 0.5f).setNor(1, 0, 0);
        p.rect(a, b, c, d);
        p = mb.part("stripe", GL20.GL_TRIANGLES, ATTR, mat(WHITE));
        p.setVertexTransform(m.setToTranslation(-0.05f, 0.9f, 0)); p.box(0.1f, 0.04f, 1.0f);
        p.setVertexTransform(null);
        ramp = own(mb.end());
        // grind rail: unit length along x at height 0.5 with posts
        mb.begin();
        p = mb.part("rail", GL20.GL_TRIANGLES, ATTR, glossy(STEEL));
        p.setVertexTransform(m.setToTranslation(0, 0.5f, 0).rotate(Vector3.Z, 90)); p.cylinder(0.16f, 1f, 0.16f, 10);
        p.setVertexTransform(null);
        rail = own(mb.end());
        // boost pad: flat orange plate with yellow chevrons
        mb.begin();
        p = mb.part("pad", GL20.GL_TRIANGLES, ATTR, mat(ORANGE));
        p.box(0, 0.04f, 0, 1.6f, 0.08f, 1f);
        p = mb.part("chev", GL20.GL_TRIANGLES, ATTR, mat(CHEESE_Y));
        for (int k = 0; k < 3; k++) {
            p.setVertexTransform(m.setToTranslation(-0.5f + k * 0.45f, 0.09f, 0.2f).rotate(Vector3.Y, 35)); p.box(0.12f, 0.02f, 0.5f);
            p.setVertexTransform(m.setToTranslation(-0.5f + k * 0.45f, 0.09f, -0.2f).rotate(Vector3.Y, -35)); p.box(0.12f, 0.02f, 0.5f);
        }
        p.setVertexTransform(null);
        pad = own(mb.end());
        crumb = own(mb.createBox(0.42f, 0.32f, 0.42f, mat(CHEESE_Y), ATTR));
        for (int i = 0; i < 4; i++) {
            mb.begin();
            p = mb.part("pole", GL20.GL_TRIANGLES, ATTR, mat(NAVY));
            p.box(0, 3, 0, 0.25f, 6, 0.25f);
            p = mb.part("cloth", GL20.GL_TRIANGLES, ATTR, twoSided(PLAYER[i]));
            p.box(0.9f, 5.3f, 0, 1.8f, 1.2f, 0.06f);
            flag[i] = own(mb.end());
        }
    }

    static Material mat(Color c) {
        return new Material(ColorAttribute.createDiffuse(c), ColorAttribute.createSpecular(0.18f, 0.18f, 0.18f, 1f), FloatAttribute.createShininess(12f));
    }

    static Material glossy(Color c) {
        return new Material(ColorAttribute.createDiffuse(c), ColorAttribute.createSpecular(0.7f, 0.7f, 0.7f, 1f), FloatAttribute.createShininess(48f));
    }

    static Material twoSided(Color c) {
        Material m = mat(c);
        m.set(IntAttribute.createCullFace(GL20.GL_NONE));
        return m;
    }

    // ------------------------------------------------------------------ board layout

    public static final float BOARD = 64f, BOARD_TOP = 0.6f;
    static final float RING = 27f; // distance of the space loop from the centre

    /** World position of board space i (on top of the board). */
    public static Vector3 spacePos(int i, Vector3 out) {
        int side = i / 10, k = i % 10;
        float step = RING * 2 / 10f, t = -RING + k * step;
        switch (side) {
            case 0: return out.set(t, BOARD_TOP, RING);   // bottom edge, left to right
            case 1: return out.set(RING, BOARD_TOP, -t);  // right edge, bottom to top
            case 2: return out.set(-t, BOARD_TOP, -RING); // top edge, right to left
            default: return out.set(-RING, BOARD_TOP, t); // left edge, top to bottom
        }
    }

    private Model buildRoom() {
        mb.begin();
        MeshPartBuilder p;
        Matrix4 m = new Matrix4();
        // kitchen floor far below the table, walls, table
        p = mb.part("floor", GL20.GL_TRIANGLES, ATTR, mat(TILE));
        p.box(0, -40.5f, 0, 600, 1, 600);
        p = mb.part("walls", GL20.GL_TRIANGLES, ATTR, mat(WALL));
        p.box(0, 40, -240, 600, 160, 2);
        p.box(-240, 40, 0, 2, 160, 600);
        p.box(240, 40, 0, 2, 160, 600);
        p.box(0, 40, 240, 600, 160, 2);
        p = mb.part("baseboard", GL20.GL_TRIANGLES, ATTR, mat(WOOD_D));
        p.box(0, -37, -238.5f, 480, 6, 1); p.box(-238.5f, -37, 0, 1, 6, 480); p.box(238.5f, -37, 0, 1, 6, 480); p.box(0, -37, 238.5f, 480, 6, 1);
        p = mb.part("window", GL20.GL_TRIANGLES, ATTR, new Material(ColorAttribute.createDiffuse(Color.valueOf("BFE6FF")), ColorAttribute.createEmissive(0.55f, 0.7f, 0.8f, 1f)));
        p.box(-20, 48, -238.5f, 90, 50, 1);
        p = mb.part("frame", GL20.GL_TRIANGLES, ATTR, mat(WHITE));
        p.box(-20, 48, -238f, 92, 3, 1.5f); p.box(-20, 73, -238f, 94, 3, 1.5f); p.box(-20, 23, -238f, 94, 3, 1.5f);
        p.box(-66, 48, -238f, 3, 52, 1.5f); p.box(26, 48, -238f, 3, 52, 1.5f);
        p = mb.part("table", GL20.GL_TRIANGLES, ATTR, mat(WOOD));
        p.box(0, -1.5f, 0, 110, 3, 90);
        p = mb.part("legs", GL20.GL_TRIANGLES, ATTR, mat(WOOD_D));
        for (int sx = -1; sx <= 1; sx += 2) for (int sz = -1; sz <= 1; sz += 2) p.box(sx * 50, -21.5f, sz * 40, 5, 38, 5);
        // counters + fridge for scale
        p = mb.part("counter", GL20.GL_TRIANGLES, ATTR, mat(Color.valueOf("5D7FA6")));
        p.box(90, -12, -215, 120, 56, 46);
        p.box(-130, -12, -215, 80, 56, 46);
        p = mb.part("countertop", GL20.GL_TRIANGLES, ATTR, mat(CREAM));
        p.box(90, 17, -213, 124, 3, 52);
        p.box(-130, 17, -213, 84, 3, 52);
        p = mb.part("fridge", GL20.GL_TRIANGLES, ATTR, glossy(Color.valueOf("E8EEF2")));
        p.box(195, 30, -205, 34, 140, 40);
        // giant props on the table: a mug, a cereal box, a fork
        p = mb.part("mug", GL20.GL_TRIANGLES, ATTR, glossy(RED));
        m.setToTranslation(44, 7, -30); p.setVertexTransform(m); p.cylinder(13, 14, 13, 24);
        p = mb.part("mugIn", GL20.GL_TRIANGLES, ATTR, mat(Color.valueOf("5A3420")));
        m.setToTranslation(44, 13.6f, -30); p.setVertexTransform(m); p.cylinder(11.4f, 1, 11.4f, 24);
        p = mb.part("cereal", GL20.GL_TRIANGLES, ATTR, mat(CHEESE_Y));
        m.setToTranslation(-44, 15, -34).rotate(Vector3.Y, 20); p.setVertexTransform(m); p.box(18, 30, 6);
        p = mb.part("cerealBand", GL20.GL_TRIANGLES, ATTR, mat(RED));
        m.setToTranslation(-44, 22, -34).rotate(Vector3.Y, 20); p.setVertexTransform(m); p.box(18.4f, 6, 6.4f);
        p = mb.part("fork", GL20.GL_TRIANGLES, ATTR, glossy(STEEL));
        m.setToTranslation(46, 0.3f, 32).rotate(Vector3.Y, -35); p.setVertexTransform(m); p.box(22, 0.6f, 1.6f);
        m.translate(13, 0, 0); p.setVertexTransform(m); p.box(5, 0.6f, 4.5f);
        m.idt();
        p.setVertexTransform(m);
        return own(mb.end());
    }

    private Model buildBoard() {
        mb.begin();
        Matrix4 m = new Matrix4();
        MeshPartBuilder p = mb.part("base", GL20.GL_TRIANGLES, ATTR, mat(CREAM));
        p.box(0, BOARD_TOP / 2, 0, BOARD, BOARD_TOP, BOARD);
        p = mb.part("edge", GL20.GL_TRIANGLES, ATTR, mat(NAVY));
        p.box(0, BOARD_TOP / 2, BOARD / 2, BOARD + 0.8f, BOARD_TOP + 0.2f, 0.8f);
        p.box(0, BOARD_TOP / 2, -BOARD / 2, BOARD + 0.8f, BOARD_TOP + 0.2f, 0.8f);
        p.box(BOARD / 2, BOARD_TOP / 2, 0, 0.8f, BOARD_TOP + 0.2f, BOARD);
        p.box(-BOARD / 2, BOARD_TOP / 2, 0, 0.8f, BOARD_TOP + 0.2f, BOARD);
        p = mb.part("path", GL20.GL_TRIANGLES, ATTR, mat(Color.valueOf("C9D9EA")));
        p.box(0, BOARD_TOP + 0.02f, RING, RING * 2 + 6, 0.04f, 6.4f);
        p.box(0, BOARD_TOP + 0.02f, -RING, RING * 2 + 6, 0.04f, 6.4f);
        p.box(RING, BOARD_TOP + 0.02f, 0, 6.4f, 0.04f, RING * 2 + 6);
        p.box(-RING, BOARD_TOP + 0.02f, 0, 6.4f, 0.04f, RING * 2 + 6);
        Game g = new Game(0, new String[]{"x"}, new boolean[]{true}, new float[]{0});
        Color[] spaceCol = {WHITE, CHEESE_Y, SKY, ORANGE, Color.valueOf("8A93A0"), GREEN, RED, WOOD_D, PURPLE, PINK};
        Vector3 v = new Vector3();
        for (int t = 0; t < spaceCol.length; t++) {
            MeshPartBuilder sp = mb.part("space" + t, GL20.GL_TRIANGLES, ATTR, mat(spaceCol[t]));
            sp.setVertexTransform(null);
            for (int i = 0; i < Game.SPACES; i++) if (g.spaces[i] == t) { spacePos(i, v); sp.box(v.x, v.y + 0.1f, v.z, 4.6f, 0.2f, 4.6f); }
        }
        // icons, one material per pass
        MeshPartBuilder icon = mb.part("icons", GL20.GL_TRIANGLES, ATTR, mat(NAVY));
        for (int i = 0; i < Game.SPACES; i++) {
            spacePos(i, v);
            float y = v.y + 0.25f;
            switch (g.spaces[i]) {
                case Game.CHEESE:
                    icon.setVertexTransform(m.setToTranslation(v.x, y + 0.3f, v.z).rotate(Vector3.Y, 30 * i)); icon.cylinder(2.3f, 0.58f, 2.3f, 3);
                    break;
                case Game.BUILD:
                    icon.setVertexTransform(m.setToTranslation(v.x, y, v.z).rotate(Vector3.Y, 45)); icon.box(2.8f, 0.2f, 0.6f);
                    icon.setVertexTransform(m.translate(1.4f, 0, 0)); icon.cylinder(1.2f, 0.2f, 1.2f, 6);
                    break;
                case Game.CAGE:
                    for (int b = -2; b <= 2; b++) { icon.setVertexTransform(m.setToTranslation(v.x + b * 0.8f, y, v.z)); icon.box(0.25f, 0.12f, 3.6f); }
                    break;
                case Game.HOLE:
                    icon.setVertexTransform(m.setToTranslation(v.x, y + 0.9f, v.z - 1.6f).rotate(Vector3.X, 90)); icon.cylinder(3.2f, 0.6f, 3.6f, 20);
                    break;
                default:
            }
        }
        MeshPartBuilder iconY = mb.part("iconsY", GL20.GL_TRIANGLES, ATTR, mat(CHEESE_Y));
        for (int i = 0; i < Game.SPACES; i++) {
            spacePos(i, v);
            float y = v.y + 0.25f;
            if (g.spaces[i] == Game.CHEESE) { iconY.setVertexTransform(m.setToTranslation(v.x, y + 0.34f, v.z).rotate(Vector3.Y, 30 * i)); iconY.cylinder(1.9f, 0.62f, 1.9f, 3); }
            if (g.spaces[i] == Game.TRAPDOOR) { iconY.setVertexTransform(m.setToTranslation(v.x, y, v.z)); iconY.box(2.6f, 0.12f, 2.6f); }
            if (g.spaces[i] == Game.SHOP) for (int c = 0; c < 3; c++) { iconY.setVertexTransform(m.setToTranslation(v.x - 0.8f + c * 0.8f, y + 0.1f + (c == 1 ? 0.5f : 0), v.z)); iconY.cylinder(1.3f, 0.35f, 1.3f, 16); }
        }
        MeshPartBuilder iconW = mb.part("iconsW", GL20.GL_TRIANGLES, ATTR, mat(WHITE));
        for (int i = 0; i < Game.SPACES; i++) {
            spacePos(i, v);
            float y = v.y + 0.25f;
            if (g.spaces[i] == Game.CARD) { iconW.setVertexTransform(m.setToTranslation(v.x, y + 0.08f, v.z).rotate(Vector3.Y, 18)); iconW.box(1.8f, 0.12f, 2.6f); iconW.setVertexTransform(m.setToTranslation(v.x + 0.3f, y + 0.2f, v.z + 0.2f).rotate(Vector3.Y, -12)); iconW.box(1.8f, 0.12f, 2.6f); }
            if (g.spaces[i] == Game.LAUNCH) { iconW.setVertexTransform(m.setToTranslation(v.x, y + 0.5f, v.z)); iconW.cone(2.4f, 1.6f, 2.4f, 4); }
            if (g.spaces[i] == Game.SLIDE) {
                Vector3 nx = spacePos((i + 1) % Game.SPACES, new Vector3()).sub(v);
                float ang = MathUtils.atan2(-nx.z, nx.x) * MathUtils.radiansToDegrees;
                iconW.setVertexTransform(m.setToTranslation(v.x, y + 0.2f, v.z).rotate(Vector3.Y, ang).rotate(Vector3.Z, -90)); iconW.cone(1.8f, 2.2f, 0.4f, 3);
            }
        }
        iconW.setVertexTransform(null);
        // cheese wheel in the middle-top corner
        MeshPartBuilder w = mb.part("wheel", GL20.GL_TRIANGLES, ATTR, mat(CHEESE_Y));
        m.setToTranslation(22, BOARD_TOP + 1.5f, -22); w.setVertexTransform(m); w.cylinder(8, 3, 8, 28);
        w.setVertexTransform(null);
        MeshPartBuilder holes = mb.part("holes", GL20.GL_TRIANGLES, ATTR, mat(Color.valueOf("D9A62E")));
        for (int i = 0; i < 6; i++) { m.setToTranslation(22 + (float) Math.cos(i) * 2.4f, BOARD_TOP + 3.02f, -22 + (float) Math.sin(i * 1.7f) * 2.2f); holes.setVertexTransform(m); holes.cylinder(0.9f, 0.05f, 0.9f, 10); }
        holes.setVertexTransform(null);
        return own(mb.end());
    }

    private Model buildDie() {
        mb.begin();
        MeshPartBuilder p = mb.part("cube", GL20.GL_TRIANGLES, ATTR, glossy(WHITE));
        p.box(1, 1, 1);
        MeshPartBuilder d = mb.part("pips", GL20.GL_TRIANGLES, ATTR, mat(NAVY));
        float o = 0.25f, e = 0.505f, s = 0.16f;
        // +y: 1
        d.box(0, e, 0, s, 0.02f, s);
        // -y: 6
        for (int i = -1; i <= 1; i++) { d.box(-o, -e, i * o, s, 0.02f, s); d.box(o, -e, i * o, s, 0.02f, s); }
        // +x: 2
        d.box(e, o, o, 0.02f, s, s); d.box(e, -o, -o, 0.02f, s, s);
        // -x: 5
        d.box(-e, 0, 0, 0.02f, s, s); d.box(-e, o, o, 0.02f, s, s); d.box(-e, -o, -o, 0.02f, s, s); d.box(-e, o, -o, 0.02f, s, s); d.box(-e, -o, o, 0.02f, s, s);
        // +z: 3
        d.box(0, 0, e, s, s, 0.02f); d.box(o, o, e, s, s, 0.02f); d.box(-o, -o, e, s, s, 0.02f);
        // -z: 4
        d.box(o, o, -e, s, s, 0.02f); d.box(-o, o, -e, s, s, 0.02f); d.box(o, -o, -e, s, s, 0.02f); d.box(-o, -o, -e, s, s, 0.02f);
        return own(mb.end());
    }

    private Model buildCage(float w, float h, Color c) {
        mb.begin();
        MeshPartBuilder p = mb.part("cage", GL20.GL_TRIANGLES, ATTR, glossy(c));
        float t = 0.18f;
        p.box(0, h, 0, w, t * 1.5f, w);
        for (int i = 0; i <= 5; i++) {
            float a = -w / 2 + i * w / 5;
            p.box(a, h / 2, -w / 2, t, h, t); p.box(a, h / 2, w / 2, t, h, t);
            p.box(-w / 2, h / 2, a, t, h, t); p.box(w / 2, h / 2, a, t, h, t);
        }
        p.box(0, 0.1f, -w / 2, w, t, t); p.box(0, 0.1f, w / 2, w, t, t); p.box(-w / 2, 0.1f, 0, t, t, w); p.box(w / 2, 0.1f, 0, t, t, w);
        Matrix4 m = new Matrix4().setToTranslation(0, h + 1.2f, 0);
        p.setVertexTransform(m); p.cylinder(0.25f, 2.4f, 0.25f, 8);
        p.setVertexTransform(m.idt());
        return own(mb.end());
    }

    private Model buildGantry() {
        mb.begin();
        MeshPartBuilder p = mb.part("g", GL20.GL_TRIANGLES, ATTR, mat(NAVY));
        p.box(0, 3.4f, -2.4f, 0.35f, 6.8f, 0.35f);
        p.box(0, 3.4f, 2.4f, 0.35f, 6.8f, 0.35f);
        p.box(0, 6.8f, 0, 0.5f, 0.5f, 5.2f);
        return own(mb.end());
    }

    /** Boot hanging from its pivot at the origin, pointing down -y, toe toward +x. */
    private Model buildBoot() {
        mb.begin();
        MeshPartBuilder p = mb.part("arm", GL20.GL_TRIANGLES, ATTR, mat(NAVY));
        p.box(0, -2.4f, 0, 0.25f, 4.8f, 0.25f);
        p = mb.part("boot", GL20.GL_TRIANGLES, ATTR, glossy(Color.valueOf("8B4A2B")));
        p.box(0, -5.3f, 0, 1.3f, 1.8f, 1.6f);
        p.box(0.75f, -5.95f, 0, 1.7f, 0.9f, 1.6f);
        p = mb.part("sole", GL20.GL_TRIANGLES, ATTR, mat(NAVY));
        p.box(0.45f, -6.5f, 0, 2.5f, 0.25f, 1.7f);
        p = mb.part("laces", GL20.GL_TRIANGLES, ATTR, mat(WHITE));
        for (int i = 0; i < 3; i++) p.box(0.66f, -5.0f - i * 0.35f, 0, 0.05f, 0.08f, 1.0f);
        return own(mb.end());
    }

    /** Gear spinning around its local z axis (which gets aligned to the track's right). */
    private Model buildGear() {
        mb.begin();
        MeshPartBuilder p = mb.part("gear", GL20.GL_TRIANGLES, ATTR, glossy(STEEL));
        Matrix4 m = new Matrix4().setToRotation(Vector3.X, 90);
        p.setVertexTransform(m);
        p.cylinder(2.2f, 0.45f, 2.2f, 24);
        for (int i = 0; i < 10; i++) {
            m.setToRotation(Vector3.Z, i * 36).translate(0, 1.25f, 0);
            p.setVertexTransform(m);
            p.box(0.42f, 0.55f, 0.45f);
        }
        p = mb.part("hub", GL20.GL_TRIANGLES, ATTR, mat(ORANGE));
        m.setToRotation(Vector3.X, 90);
        p.setVertexTransform(m);
        p.cylinder(0.7f, 0.6f, 0.7f, 12);
        p.setVertexTransform(m.idt());
        return own(mb.end());
    }

    private Model buildTub() {
        mb.begin();
        MeshPartBuilder p = mb.part("tub", GL20.GL_TRIANGLES, ATTR, glossy(WHITE));
        // open-top tub around the track: two long side walls, a back wall, floor below the track
        p.box(0, 0.2f, -2.4f, 8, 2.4f, 0.5f);
        p.box(0, 0.2f, 2.4f, 8, 2.4f, 0.5f);
        p.box(4, 0.2f, 0, 0.5f, 2.4f, 5.3f);
        p.box(0, -0.9f, 0, 8, 0.3f, 5.3f);
        p = mb.part("water", GL20.GL_TRIANGLES, ATTR, glossy(Color.valueOf("5FB4F0")));
        p.box(0, 0.05f, 0, 7.6f, 0.08f, 4.4f);
        p = mb.part("feet", GL20.GL_TRIANGLES, ATTR, glossy(CHEESE_Y));
        p.box(-3.3f, -1.4f, -2.2f, 0.6f, 0.8f, 0.6f); p.box(3.3f, -1.4f, -2.2f, 0.6f, 0.8f, 0.6f);
        p.box(-3.3f, -1.4f, 2.2f, 0.6f, 0.8f, 0.6f); p.box(3.3f, -1.4f, 2.2f, 0.6f, 0.8f, 0.6f);
        return own(mb.end());
    }

    private Model buildDuck() {
        mb.begin();
        MeshPartBuilder p = mb.part("duck", GL20.GL_TRIANGLES, ATTR, glossy(CHEESE_Y));
        p.sphere(1.1f, 0.8f, 0.9f, 16, 12);
        Matrix4 m = new Matrix4().setToTranslation(-0.3f, 0.6f, 0);
        p.setVertexTransform(m); p.sphere(0.6f, 0.6f, 0.6f, 14, 10);
        p = mb.part("beak", GL20.GL_TRIANGLES, ATTR, mat(ORANGE));
        m.setToTranslation(-0.65f, 0.55f, 0).rotate(Vector3.Z, 90); p.setVertexTransform(m); p.cone(0.25f, 0.35f, 0.25f, 8);
        p = mb.part("eye", GL20.GL_TRIANGLES, ATTR, mat(BLACK));
        m.setToTranslation(-0.48f, 0.7f, 0.2f); p.setVertexTransform(m); p.sphere(0.1f, 0.1f, 0.1f, 6, 6);
        m.setToTranslation(-0.48f, 0.7f, -0.2f); p.setVertexTransform(m); p.sphere(0.1f, 0.1f, 0.1f, 6, 6);
        p.setVertexTransform(m.idt());
        return own(mb.end());
    }

    private Model buildSpring() {
        mb.begin();
        MeshPartBuilder p = mb.part("coil", GL20.GL_TRIANGLES, ATTR, glossy(RED));
        Matrix4 m = new Matrix4();
        for (int i = 0; i < 5; i++) { m.setToTranslation(0, 0.18f + i * 0.22f, 0); p.setVertexTransform(m); p.cylinder(3.2f, 0.12f, 1.4f, 20); }
        p = mb.part("plate", GL20.GL_TRIANGLES, ATTR, glossy(CHEESE_Y));
        m.setToTranslation(0, 1.25f, 0); p.setVertexTransform(m); p.box(3.4f, 0.15f, 1.8f);
        p.setVertexTransform(m.idt());
        return own(mb.end());
    }

    private Model buildFinish() {
        mb.begin();
        MeshPartBuilder p = mb.part("posts", GL20.GL_TRIANGLES, ATTR, mat(NAVY));
        p.box(0, 3, -2.6f, 0.4f, 6, 0.4f);
        p.box(0, 3, 2.6f, 0.4f, 6, 0.4f);
        p = mb.part("banner", GL20.GL_TRIANGLES, ATTR, mat(CHEESE_Y));
        p.box(0, 6, 0, 0.3f, 1.4f, 5.6f);
        p = mb.part("checks", GL20.GL_TRIANGLES, ATTR, mat(NAVY));
        for (int i = 0; i < 8; i++) p.box(-0.17f, 6 + ((i % 2) * 2 - 1) * 0.35f, -2.45f + i * 0.7f, 0.05f, 0.7f, 0.7f);
        p = mb.part("platform", GL20.GL_TRIANGLES, ATTR, mat(GREEN));
        p.box(3.5f, -0.3f, 0, 8, 0.5f, 6.5f);
        return own(mb.end());
    }

    Model buildWedge(float s, Color c) {
        mb.begin();
        MeshPartBuilder p = mb.part("w", GL20.GL_TRIANGLES, ATTR, mat(c));
        p.cylinder(2.4f * s, 1.2f * s, 2.4f * s, 3);
        return own(mb.end());
    }

    private void buildHats() {
        Matrix4 m = new Matrix4();
        hats[0] = null;
        mb.begin();
        MeshPartBuilder p = mb.part("party", GL20.GL_TRIANGLES, ATTR, mat(PURPLE));
        m.setToTranslation(0, 0.28f, 0); p.setVertexTransform(m); p.cone(0.36f, 0.6f, 0.36f, 14);
        p = mb.part("pom", GL20.GL_TRIANGLES, ATTR, mat(CHEESE_Y));
        m.setToTranslation(0, 0.6f, 0); p.setVertexTransform(m); p.sphere(0.14f, 0.14f, 0.14f, 8, 8);
        p.setVertexTransform(m.idt());
        hats[1] = own(mb.end());

        mb.begin();
        p = mb.part("helmet", GL20.GL_TRIANGLES, ATTR, glossy(RED));
        p.sphere(0.82f, 0.82f, 0.82f, 18, 12, 0, 360, 0, 90);
        p = mb.part("stripe", GL20.GL_TRIANGLES, ATTR, mat(WHITE));
        p.box(0, 0.4f, 0, 0.84f, 0.06f, 0.14f);
        hats[2] = own(mb.end());

        mb.begin();
        p = mb.part("top", GL20.GL_TRIANGLES, ATTR, mat(BLACK));
        m.setToTranslation(0, 0.05f, 0); p.setVertexTransform(m); p.cylinder(0.7f, 0.05f, 0.7f, 20);
        m.setToTranslation(0, 0.35f, 0); p.setVertexTransform(m); p.cylinder(0.42f, 0.6f, 0.42f, 20);
        p = mb.part("band", GL20.GL_TRIANGLES, ATTR, mat(RED));
        m.setToTranslation(0, 0.14f, 0); p.setVertexTransform(m); p.cylinder(0.44f, 0.1f, 0.44f, 20);
        p.setVertexTransform(m.idt());
        hats[3] = own(mb.end());

        mb.begin();
        p = mb.part("beanie", GL20.GL_TRIANGLES, ATTR, mat(GREEN));
        p.sphere(0.72f, 0.72f, 0.72f, 16, 10, 0, 360, 0, 90);
        p = mb.part("post", GL20.GL_TRIANGLES, ATTR, mat(CHEESE_Y));
        m.setToTranslation(0, 0.42f, 0); p.setVertexTransform(m); p.cylinder(0.05f, 0.14f, 0.05f, 6);
        p.setVertexTransform(m.idt());
        hats[4] = own(mb.end());
        mb.begin();
        p = mb.part("blades", GL20.GL_TRIANGLES, ATTR, mat(RED));
        p.box(0.9f, 0.03f, 0.12f);
        p = mb.part("blades2", GL20.GL_TRIANGLES, ATTR, mat(SKY));
        p.box(0.12f, 0.03f, 0.9f);
        propBlade = own(mb.end());

        mb.begin();
        p = mb.part("chef", GL20.GL_TRIANGLES, ATTR, mat(WHITE));
        m.setToTranslation(0, 0.14f, 0); p.setVertexTransform(m); p.cylinder(0.5f, 0.28f, 0.5f, 18);
        m.setToTranslation(0, 0.46f, 0); p.setVertexTransform(m); p.sphere(0.72f, 0.46f, 0.72f, 16, 10);
        p.setVertexTransform(m.idt());
        hats[5] = own(mb.end());
    }

    /** Eyewear models sit at the eye line, centred, facing +x. */
    private void buildEyewear() {
        Matrix4 m = new Matrix4();
        eyewear[0] = null;
        mb.begin();
        MeshPartBuilder p = mb.part("lens", GL20.GL_TRIANGLES, ATTR, glossy(SKY));
        for (int s = -1; s <= 1; s += 2) { m.setToTranslation(0.02f, 0, s * 0.15f).rotate(Vector3.Z, 90); p.setVertexTransform(m); p.cylinder(0.2f, 0.1f, 0.2f, 14); }
        p = mb.part("strap", GL20.GL_TRIANGLES, ATTR, mat(WOOD_D));
        m.setToTranslation(-0.22f, 0, 0); p.setVertexTransform(m); p.box(0.5f, 0.07f, 0.58f);
        p.setVertexTransform(m.idt());
        eyewear[1] = own(mb.end());

        mb.begin();
        p = mb.part("shades", GL20.GL_TRIANGLES, ATTR, glossy(BLACK));
        p.box(0.04f, 0.13f, 0.2f, 0.06f, 0.14f, 0.18f);
        p.box(0.04f, 0.13f, -0.2f, 0.06f, 0.14f, 0.18f);
        p.box(0.04f, 0.16f, 0, 0.05f, 0.04f, 0.5f);
        eyewear[2] = own(mb.end());

        mb.begin();
        p = mb.part("monocle", GL20.GL_TRIANGLES, ATTR, glossy(CHEESE_Y));
        m.setToTranslation(0.04f, 0, 0.15f).rotate(Vector3.Z, 90); p.setVertexTransform(m); p.cylinder(0.24f, 0.04f, 0.24f, 16);
        m.setToTranslation(0.02f, -0.25f, 0.18f); p.setVertexTransform(m); p.box(0.02f, 0.35f, 0.02f);
        p.setVertexTransform(m.idt());
        eyewear[3] = own(mb.end());
    }

    // ------------------------------------------------------------------ track mesh

    static final Color[] BASE_COL = {CHEESE_Y, SKY, CREAM};

    /** Rebuild the course mesh. Each part is built in its own pass (parts with the same vertex
     *  format share one MeshBuilder and its vertex transform). */
    public void buildTrack(Track tr) {
        if (track != null) { trackOld = track; owned.removeValue(trackOld, true); trackOld.dispose(); }
        mb.begin();
        VertexInfo a = new VertexInfo(), b = new VertexInfo(), c = new VertexInfo(), d = new VertexInfo();
        Matrix4 m = new Matrix4();
        Vector3 T = new Vector3(), U = new Vector3(), R = new Vector3(), P = new Vector3();
        int baseNo = 0;
        for (Track.Seg sg : tr.segs) {
            Color col = sg.owner >= 0 ? PLAYER[sg.owner % 4] : sg.built ? STEEL : BASE_COL[baseNo++ % BASE_COL.length];
            Color stripe = sg.owner >= 0 ? new Color(col).lerp(Color.WHITE, 0.35f) : new Color(col).lerp(NAVY, 0.15f);
            int i0 = tr.at(sg.s0), i1 = Math.min(tr.at(sg.s1), tr.n - 1);
            MeshPartBuilder bed = mb.part("bed" + sg.s0, GL20.GL_TRIANGLES, ATTR, twoSided(col));
            bed.setVertexTransform(null);
            for (int i = i0; i < i1; i++) if (tr.solid[i] && tr.solid[i + 1] && !tr.water[i] && ((i / 8) % 2 == 0)) quadStrip(bed, tr, i, -tr.hw[i], tr.hw[i], 0, 0, a, b, c, d);
            MeshPartBuilder bed2 = mb.part("bed2" + sg.s0, GL20.GL_TRIANGLES, ATTR, twoSided(stripe));
            bed2.setVertexTransform(null);
            for (int i = i0; i < i1; i++) if (tr.solid[i] && tr.solid[i + 1] && !tr.water[i] && ((i / 8) % 2 == 1)) quadStrip(bed2, tr, i, -tr.hw[i], tr.hw[i], 0, 0, a, b, c, d);
        }
        MeshPartBuilder water = mb.part("water", GL20.GL_TRIANGLES, ATTR, glossy(Color.valueOf("5FB4F0")));
        water.setVertexTransform(null);
        for (int i = 0; i < tr.n - 1; i++) if (tr.water[i]) quadStrip(water, tr, i, -tr.hw[i], tr.hw[i], 0.02f, 0.02f, a, b, c, d);
        MeshPartBuilder curb = mb.part("curb", GL20.GL_TRIANGLES, ATTR, twoSided(NAVY));
        curb.setVertexTransform(null);
        int verts = 0;
        for (int i = 0; i < tr.n - 1; i++) {
            if (!tr.solid[i] || !tr.solid[i + 1]) continue;
            if (tr.curb[i]) {
                float w = tr.hw[i];
                quadStrip(curb, tr, i, -w - 0.25f, -w, 0.55f, 0.55f, a, b, c, d);
                quadStrip(curb, tr, i, w, w + 0.25f, 0.55f, 0.55f, a, b, c, d);
                wall(curb, tr, i, -w - 0.25f, a, b, c, d);
                wall(curb, tr, i, w + 0.25f, a, b, c, d);
                wall(curb, tr, i, -w, a, b, c, d);
                wall(curb, tr, i, w, a, b, c, d);
                verts += 24;
            }
            quadStrip(curb, tr, i, -tr.hw[i] - (tr.curb[i] ? 0.25f : 0), tr.hw[i] + (tr.curb[i] ? 0.25f : 0), -0.15f, -0.15f, a, b, c, d);
            verts += 4;
            if (verts > 30000) { curb = mb.part("curb" + i, GL20.GL_TRIANGLES, ATTR, twoSided(NAVY)); curb.setVertexTransform(null); verts = 0; }
        }
        MeshPartBuilder lines = mb.part("lines", GL20.GL_TRIANGLES, ATTR, twoSided(WHITE));
        lines.setVertexTransform(null);
        for (int i = 0; i < tr.n - 1; i++) {
            if (!tr.solid[i] || !tr.solid[i + 1] || tr.water[i] || (i / 4) % 2 != 0) continue;
            quadStrip(lines, tr, i, -0.06f, 0.06f, 0.03f, 0.03f, a, b, c, d);
        }
        MeshPartBuilder ties = mb.part("ties", GL20.GL_TRIANGLES, ATTR, mat(NAVY));
        int count = 0;
        for (int i = 0; i < tr.n; i += tr.liftAt[i] ? 2 : 8) {
            if (!tr.solid[i]) continue;
            frame(tr, i, P, T, U, R);
            ties.setVertexTransform(basis(m, T, U, R, P).translate(0, -0.35f, 0));
            ties.box(0.35f, 0.2f, tr.hw[i] * 2 + 0.9f);
            if (++count > 700) { ties = mb.part("ties" + i, GL20.GL_TRIANGLES, ATTR, mat(NAVY)); count = 0; }
        }
        MeshPartBuilder sup = mb.part("supports", GL20.GL_TRIANGLES, ATTR, mat(NAVY));
        for (int i = 0; i < tr.n; i += 16) {
            if (tr.uy[i] < 0.6f) continue;
            float ground = Math.abs(tr.px[i]) < 55 && Math.abs(tr.pz[i]) < 45 ? 0 : Track.FLOOR_Y - 0.6f;
            float h = tr.py[i] - ground;
            if (h < 1.8f) continue;
            for (int side = -1; side <= 1; side += 2) {
                float sx = tr.px[i] + tr.rx[i] * side * (tr.hw[i] - 0.6f), sz = tr.pz[i] + tr.rz[i] * side * (tr.hw[i] - 0.6f);
                sup.setVertexTransform(m.setToTranslation(sx, ground + h / 2 - 0.3f, sz));
                sup.box(0.35f, h - 0.6f, 0.35f);
            }
        }
        // launch tower under the start
        float h = tr.py[0] - BOARD_TOP;
        MeshPartBuilder tw = mb.part("tower", GL20.GL_TRIANGLES, ATTR, mat(SKY));
        tw.setVertexTransform(m.setToTranslation(tr.px[0], BOARD_TOP + h / 2 - 0.4f, tr.pz[0]));
        tw.box(6, h - 0.8f, 6);
        MeshPartBuilder tw2 = mb.part("towerTrim", GL20.GL_TRIANGLES, ATTR, mat(NAVY));
        for (float y = 4; y < h - 1; y += 5) { tw2.setVertexTransform(m.setToTranslation(tr.px[0], BOARD_TOP + y, tr.pz[0])); tw2.box(6.3f, 0.4f, 6.3f); }
        tw2.setVertexTransform(null);
        track = own(mb.end());
    }

    /** m = rotation with columns x, y, z (unit vectors) and translation p. */
    public static Matrix4 basis(Matrix4 m, Vector3 x, Vector3 y, Vector3 z, Vector3 p) {
        float[] v = m.val;
        v[Matrix4.M00] = x.x; v[Matrix4.M10] = x.y; v[Matrix4.M20] = x.z; v[Matrix4.M30] = 0;
        v[Matrix4.M01] = y.x; v[Matrix4.M11] = y.y; v[Matrix4.M21] = y.z; v[Matrix4.M31] = 0;
        v[Matrix4.M02] = z.x; v[Matrix4.M12] = z.y; v[Matrix4.M22] = z.z; v[Matrix4.M32] = 0;
        v[Matrix4.M03] = p.x; v[Matrix4.M13] = p.y; v[Matrix4.M23] = p.z; v[Matrix4.M33] = 1;
        return m;
    }

    static void frame(Track tr, int i, Vector3 P, Vector3 T, Vector3 U, Vector3 R) {
        P.set(tr.px[i], tr.py[i], tr.pz[i]);
        T.set(tr.tx[i], tr.ty[i], tr.tz[i]);
        U.set(tr.ux[i], tr.uy[i], tr.uz[i]);
        R.set(tr.rx[i], tr.ry[i], tr.rz[i]);
    }

    /** One quad between sample i and i+1, from lateral offset l0 to l1 at heights h0/h1 above the bed. */
    private static void quadStrip(MeshPartBuilder p, Track tr, int i, float l0, float l1, float h0, float h1,
                                  VertexInfo a, VertexInfo b, VertexInfo c, VertexInfo d) {
        int j = i + 1;
        a.setPos(tr.px[i] + tr.rx[i] * l0 + tr.ux[i] * h0, tr.py[i] + tr.ry[i] * l0 + tr.uy[i] * h0, tr.pz[i] + tr.rz[i] * l0 + tr.uz[i] * h0).setNor(tr.ux[i], tr.uy[i], tr.uz[i]);
        b.setPos(tr.px[i] + tr.rx[i] * l1 + tr.ux[i] * h1, tr.py[i] + tr.ry[i] * l1 + tr.uy[i] * h1, tr.pz[i] + tr.rz[i] * l1 + tr.uz[i] * h1).setNor(tr.ux[i], tr.uy[i], tr.uz[i]);
        c.setPos(tr.px[j] + tr.rx[j] * l1 + tr.ux[j] * h1, tr.py[j] + tr.ry[j] * l1 + tr.uy[j] * h1, tr.pz[j] + tr.rz[j] * l1 + tr.uz[j] * h1).setNor(tr.ux[j], tr.uy[j], tr.uz[j]);
        d.setPos(tr.px[j] + tr.rx[j] * l0 + tr.ux[j] * h0, tr.py[j] + tr.ry[j] * l0 + tr.uy[j] * h0, tr.pz[j] + tr.rz[j] * l0 + tr.uz[j] * h0).setNor(tr.ux[j], tr.uy[j], tr.uz[j]);
        p.rect(a, b, c, d);
    }

    /** Vertical side wall at lateral offset l, 0.45 high. */
    private static void wall(MeshPartBuilder p, Track tr, int i, float l, VertexInfo a, VertexInfo b, VertexInfo c, VertexInfo d) {
        int j = i + 1;
        float nx = tr.rx[i], ny = tr.ry[i], nz = tr.rz[i];
        a.setPos(tr.px[i] + tr.rx[i] * l, tr.py[i] + tr.ry[i] * l, tr.pz[i] + tr.rz[i] * l).setNor(nx, ny, nz);
        b.setPos(tr.px[j] + tr.rx[j] * l, tr.py[j] + tr.ry[j] * l, tr.pz[j] + tr.rz[j] * l).setNor(nx, ny, nz);
        c.setPos(tr.px[j] + tr.rx[j] * l + tr.ux[j] * 0.55f, tr.py[j] + tr.ry[j] * l + tr.uy[j] * 0.55f, tr.pz[j] + tr.rz[j] * l + tr.uz[j] * 0.55f).setNor(nx, ny, nz);
        d.setPos(tr.px[i] + tr.rx[i] * l + tr.ux[i] * 0.55f, tr.py[i] + tr.ry[i] * l + tr.uy[i] * 0.55f, tr.pz[i] + tr.rz[i] * l + tr.uz[i] * 0.55f).setNor(nx, ny, nz);
        p.rect(a, b, c, d);
    }

    // ------------------------------------------------------------------ pools

    /** Reusable instances of one model; reset() each frame, get() hands out the next one. */
    public static final class Pool {
        final Model model; final Array<ModelInstance> items = new Array<>(); int used;
        public Pool(Model model) { this.model = model; }
        public ModelInstance get(Matrix4 transform) {
            if (used == items.size) items.add(new ModelInstance(model));
            ModelInstance mi = items.get(used++);
            mi.transform.set(transform);
            return mi;
        }
        public void reset() { used = 0; }
    }

    @Override public void dispose() { for (Model m : owned) m.dispose(); owned.clear(); }
}
