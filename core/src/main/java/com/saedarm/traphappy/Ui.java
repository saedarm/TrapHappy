package com.saedarm.traphappy;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ObjectFloatMap;

/**
 * Immediate-mode menu widgets in the 1920x1080 UI space. Every widget registers its rect for
 * focus navigation (mouse, keyboard, gamepad), queues draw commands, and is flushed in order by end().
 */
public final class Ui {
    public static final int NORMAL = 0, HERO = 1, GHOST = 2, DANGER = 3;

    // fonts (owned by TrapHappy; regenerated on resize)
    public BitmapFont logo, huge, h1, hero, h2, button, body, small;
    public float fontScale = 1;
    private final ShapeRenderer sr;
    private final SpriteBatch sb;
    private final Sfx sfx;
    private final GlyphLayout gl = new GlyphLayout();

    // ---- input for this frame (filled by TrapHappy.handleInput)
    public boolean up, down, left, right, confirm, back, tabPrev, tabNext, alt, alt2;
    public float mx = -1, my = -1;
    public boolean click, mouseMoved, padActive;
    public final StringBuilder typed = new StringBuilder();
    public boolean backspace;
    /** True while a text field has focus; TrapHappy then stops treating letters as navigation. */
    public boolean typing;

    // ---- focus
    public String focus;
    private String wantFocus;
    private boolean consumedLR, consumedUD;
    private final Array<Reg> regs = new Array<>(), regsPrev = new Array<>();
    private final ObjectFloatMap<String> anim = new ObjectFloatMap<>();
    public float dt, time;
    /** While true (a modal is open over a screen), widgets draw but do not register or react. */
    public boolean locked;

    static final class Reg { String id; float x, y, w, h; }

    // ---- command queue
    private static final int C_RECT = 0, C_RING = 1, C_CIRCLE = 2, C_TEXT = 3, C_GRAD = 4, C_LINE = 5, C_TRI = 6;
    static final class Cmd {
        int type, align; float x, y, w, h, r, t, rot, scale; String s; BitmapFont f; final Color c = new Color(), c2 = new Color(); float wrap;
    }
    private final Array<Cmd> cmds = new Array<>();
    private int used;
    private final Matrix4 rotM = new Matrix4(), idt = new Matrix4();

    public Ui(ShapeRenderer sr, SpriteBatch sb, Sfx sfx) { this.sr = sr; this.sb = sb; this.sfx = sfx; }

    // ================================================================ frame
    public void begin(float dt, float time) {
        this.dt = dt; this.time = time;
        Array<Reg> t = regsPrev; t.clear(); t.addAll(regs); regs.clear();
        consumedLR = consumedUD = false;
        typing = false;
        used = 0;
        // mouse hover moves focus
        if (mouseMoved) for (Reg r : regsPrev) if (inside(r)) { setFocus(r.id, true); break; }
    }

    /** Ask for a default focus when nothing valid is focused (call before widgets). */
    public void defaultFocus(String id) {
        boolean valid = false;
        for (Reg r : regsPrev) if (r.id.equals(focus)) { valid = true; break; }
        if (!valid || focus == null) wantFocus = id;
    }

    /** Force focus (e.g. Cancel on a destructive modal). */
    public void forceFocus(String id) { focus = id; wantFocus = null; }

    public void end() {
        if (wantFocus != null) {
            for (Reg r : regs) if (r.id.equals(wantFocus)) { focus = wantFocus; break; }
            wantFocus = null;
        }
        boolean found = false;
        for (Reg r : regs) if (r.id.equals(focus)) { found = true; break; }
        if (!found && regs.size > 0) focus = regs.first().id;
        // spatial navigation
        int dx = 0, dy = 0;
        if (!consumedUD) { if (up) dy = 1; else if (down) dy = -1; }
        if (!consumedLR && dy == 0) { if (left) dx = -1; else if (right) dx = 1; }
        if ((dx != 0 || dy != 0) && focus != null) {
            Reg cur = null;
            for (Reg r : regs) if (r.id.equals(focus)) cur = r;
            if (cur != null) {
                Reg best = null; float bestCost = Float.MAX_VALUE;
                float cx = cur.x + cur.w / 2, cy = cur.y + cur.h / 2;
                for (Reg r : regs) {
                    if (r == cur) continue;
                    float ox = r.x + r.w / 2 - cx, oy = r.y + r.h / 2 - cy;
                    float along = dx != 0 ? ox * dx : oy * dy;
                    float across = dx != 0 ? Math.abs(oy) : Math.abs(ox);
                    if (along <= 4) continue;
                    float cost = along + 2.2f * across;
                    if (cost < bestCost) { bestCost = cost; best = r; }
                }
                if (best == null && dy != 0) { // wrap vertical lists
                    for (Reg r : regs) {
                        if (r == cur) continue;
                        float ox = Math.abs(r.x + r.w / 2 - cx);
                        if (ox > 300) continue;
                        float key = (r.y + r.h / 2) * dy; // dy=-1 (down) wraps to top
                        if (best == null || key < (best.y + best.h / 2) * dy) best = r;
                    }
                }
                if (best != null) setFocus(best.id, true);
            }
        }
        flush();
        click = false; mouseMoved = false; backspace = false; typed.setLength(0);
        up = down = left = right = confirm = back = tabPrev = tabNext = alt = alt2 = false;
    }

    private void setFocus(String id, boolean sound) {
        if (id.equals(focus)) return;
        focus = id;
        if (sound) sfx.play("ui_move");
    }

    private boolean inside(Reg r) { return mx >= r.x && mx <= r.x + r.w && my >= r.y && my <= r.y + r.h; }
    private boolean inside(float x, float y, float w, float h) { return mx >= x && mx <= x + w && my >= y && my <= y + h; }

    private Reg reg(String id, float x, float y, float w, float h) {
        Reg r = new Reg(); r.id = id; r.x = x; r.y = y; r.w = w; r.h = h;
        if (!locked) regs.add(r);
        return r;
    }

    private boolean live() { return !locked; }

    public boolean focused(String id) { return !locked && id.equals(focus); }

    /** 0..1 eased focus amount for an id. */
    private float hoverAnim(String id) {
        float a = anim.get(id, 0), target = focused(id) ? 1 : 0;
        float sp = dt / (target > a ? 0.09f : 0.12f);
        a = target > a ? Math.min(target, a + sp) : Math.max(target, a - sp);
        anim.put(id, a);
        return Interpolation.pow3Out.apply(a);
    }

    // ================================================================ widgets

    /** Chunky toy-box button. Returns true on the frame it is activated. */
    public boolean button(String id, String label, float x, float y, float w, float h, int style, BitmapFont font) {
        reg(id, x, y, w, h);
        float a = hoverAnim(id);
        boolean pressed = live() && (focused(id) && confirm || click && inside(x, y, w, h));
        float lift = 6 * a, grow = 0.04f * a;
        float gx = x - w * grow / 2, gy = y + lift - h * grow / 2, gw = w * (1 + grow), gh = h * (1 + grow);
        if (style != GHOST) {
            if (a > 0.01f) rect(gx - 14, gy - 14, gw + 28, gh + 28, Theme.R + 10, Theme.a(Theme.ACCENT, 0.18f * a));
            rect(gx, gy - 8 - 6 * a, gw, gh, Theme.R, Theme.INK);
        }
        Color fill = style == HERO ? Theme.PRIMARY : style == DANGER ? Theme.DANGER : style == GHOST ? Theme.a(Theme.INK, 0.25f * a) : Theme.SURFACE;
        rect(gx, gy, gw, gh, Theme.R, fill);
        if (style == GHOST) ring(gx, gy, gw, gh, Theme.R, 3, Theme.a(Theme.MUTED, 0.35f + 0.65f * a));
        if (a > 0.01f) ring(gx - 5, gy - 5, gw + 10, gh + 10, Theme.R + 5, 5, Theme.a(Theme.ACCENT, a));
        Color tc = style == GHOST ? (a > 0.5f ? Theme.TEXT : Theme.MUTED) : style == HERO ? Theme.ON_PRIMARY : style == DANGER ? Theme.INK : Theme.TEXT;
        textC(font, label, gx + gw / 2, gy + gh / 2, tc);
        if (pressed) { sfx.play(style == DANGER ? "ui_back" : "ui_select"); anim.put(id + "#flash", 1); }
        float fl = anim.get(id + "#flash", 0);
        if (fl > 0) { rect(gx, gy, gw, gh, Theme.R, Theme.a(Theme.ACCENT, 0.35f * fl)); anim.put(id + "#flash", Math.max(0, fl - dt / 0.15f)); }
        return pressed;
    }

    /** Plain list row background with focus outline; returns focus amount. */
    private float row(String id, String label, float x, float y, float w, float h) {
        reg(id, x, y, w, h);
        float a = hoverAnim(id);
        if (a > 0.01f) { rect(x, y, w, h, 12, Theme.a(Color.BLACK, 0.22f * a)); ring(x, y, w, h, 12, 4, Theme.a(Theme.ACCENT, a)); }
        text(body, label, x + 28 + 6 * a, y + h / 2 + 12, Theme.TEXT, -1);
        return a;
    }

    /** ◀ value ▶ chooser. */
    public int stepper(String id, String label, int value, String[] options, float x, float y, float w, float h) {
        float a = row(id, label, x, y, w, h);
        int v = value;
        float rx = x + w - 28;
        gl.setText(body, options[v]);
        float vw = Math.max(260, gl.width + 90);
        float lx = rx - vw;
        boolean clickL = live() && click && inside(lx - 10, y, 50, h), clickR = live() && click && inside(rx - 40, y, 50, h);
        if (focused(id)) {
            consumedLR = true;
            if (left || clickL) { v = (v + options.length - 1) % options.length; sfx.play("ui_move"); }
            if (right || clickR) { v = (v + 1) % options.length; sfx.play("ui_move"); }
            if (confirm) { v = (v + 1) % options.length; sfx.play("ui_select"); }
        } else if (clickL || clickR) { v = (v + (clickL ? options.length - 1 : 1)) % options.length; sfx.play("ui_move"); }
        Color arrow = a > 0.5f ? Theme.ACCENT : Theme.MUTED;
        text(h2, "<", lx, y + h / 2 + 17, arrow, -1);
        text(h2, ">", rx, y + h / 2 + 17, arrow, 1);
        text(body, options[v], (lx + rx) / 2, y + h / 2 + 12, Theme.TEXT, 0);
        return v;
    }

    /** 0..1 slider, steps of 0.05. */
    public float slider(String id, String label, float value, float x, float y, float w, float h) {
        float a = row(id, label, x, y, w, h);
        float v = value;
        float bw = 420, bx = x + w - 28 - 110 - bw, by = y + h / 2 - 7;
        if (focused(id)) {
            consumedLR = true;
            if (left) { v = Math.max(0, v - 0.05f); sfx.play("ui_move", 1, 0.6f + v, 0); }
            if (right) { v = Math.min(1, v + 0.05f); sfx.play("ui_move", 1, 0.6f + v, 0); }
        }
        if (live() && click && inside(bx - 10, y, bw + 20, h)) { v = MathUtils.clamp((mx - bx) / bw, 0, 1); v = Math.round(v * 20) / 20f; sfx.play("ui_move", 1, 0.6f + v, 0); }
        rect(bx, by, bw, 14, 7, Theme.a(Color.BLACK, 0.3f));
        rect(bx, by, Math.max(14, bw * v), 14, 7, Theme.SECONDARY);
        circle(bx + bw * v, by + 7, 21 + 3 * a, Theme.INK);
        circle(bx + bw * v, by + 7, 15 + 3 * a, Theme.TEXT);
        text(body, Math.round(v * 100) + "%", x + w - 28, y + h / 2 + 12, Theme.MUTED, 1);
        return v;
    }

    public boolean toggle(String id, String label, boolean on, float x, float y, float w, float h) {
        row(id, label, x, y, w, h);
        boolean v = on;
        if (focused(id) && (confirm || (left && on) || (right && !on))) { v = !on; sfx.play("ui_select", 1, on ? 0.9f : 1.1f, 0); }
        if (focused(id)) consumedLR = true;
        if (live() && click && inside(x, y, w, h) && !(focused(id) && confirm)) { v = !on; sfx.play("ui_select"); }
        float tw = 96, th = 48, tx = x + w - 28 - tw, ty = y + h / 2 - th / 2;
        float k = anim.get(id + "#t", on ? 1 : 0), target = v ? 1 : 0;
        k += (target - k) * Math.min(1, dt * 14);
        anim.put(id + "#t", k);
        rect(tx - 4, ty - 4, tw + 8, th + 8, th / 2 + 4, Theme.INK);
        rect(tx, ty, tw, th, th / 2, new Color(0, 0, 0, 0.35f).lerp(Theme.SUCCESS, k));
        circle(tx + th / 2 + (tw - th) * k, ty + th / 2, 16, Theme.TEXT);
        return v;
    }

    /** Colour swatches; left/right/click to choose. */
    public int swatches(String id, String label, int value, Color[] cols, float x, float y, float w, float h) {
        row(id, label, x, y, w, h);
        int v = value;
        if (focused(id)) {
            consumedLR = true;
            if (left) { v = (v + cols.length - 1) % cols.length; sfx.play("ui_move"); }
            if (right) { v = (v + 1) % cols.length; sfx.play("ui_move"); }
        }
        float sx = x + w - 28 - cols.length * 58 + 29;
        for (int i = 0; i < cols.length; i++) {
            float cx = sx + i * 58, cy = y + h / 2;
            if (live() && click && inside(cx - 24, cy - 24, 48, 48)) { v = i; sfx.play("ui_select"); }
            if (i == v) circle(cx, cy, 29, Theme.ACCENT);
            circle(cx, cy, 23, Theme.INK);
            circle(cx, cy, 19, cols[i]);
        }
        return v;
    }

    /** Editable text when focused (keyboard). */
    public String textField(String id, String label, String value, int max, float x, float y, float w, float h) {
        float a = row(id, label, x, y, w, h);
        String v = value;
        if (focused(id)) {
            typing = true;
            consumedLR = true;
            StringBuilder b = new StringBuilder(v);
            for (int i = 0; i < typed.length(); i++) {
                char c = typed.charAt(i);
                if ((Character.isLetterOrDigit(c) || c == ' ' || c == '\'' || c == '-') && b.length() < max) b.append(c);
            }
            if (backspace && b.length() > 0) b.setLength(b.length() - 1);
            v = b.toString();
        }
        boolean caret = focused(id) && (time % 1f) < 0.55f;
        text(body, v + (caret ? "|" : ""), x + w - 28, y + h / 2 + 12, a > 0.5f ? Theme.TEXT : Theme.MUTED, 1);
        return v;
    }

    /** Selectable tab label; returns true when clicked. */
    public boolean tabLabel(String label, boolean on, float x, float y, float w, float h) {
        if (on) { rect(x, y - 6, w, h, 12, Theme.INK); rect(x, y, w, h, 12, Theme.PRIMARY); }
        boolean hit = live() && click && inside(x, y, w, h);
        textC(button, label, x + w / 2, y + h / 2, on ? Theme.TEXT : Theme.MUTED);
        if (hit) sfx.play("ui_select");
        return hit;
    }

    /** Selectable card/tile (shop, how-to) with focus ring; returns true on activation. */
    public boolean tile(String id, float x, float y, float w, float h, Color fill) {
        reg(id, x, y, w, h);
        float a = hoverAnim(id);
        float lift = 8 * a;
        rect(x, y - 8, w, h, Theme.R, Theme.INK);
        rect(x, y + lift, w, h, Theme.R, fill);
        if (a > 0.01f) ring(x - 5, y + lift - 5, w + 10, h + 10, Theme.R + 5, 5, Theme.a(Theme.ACCENT, a));
        boolean p = live() && (focused(id) && confirm || click && inside(x, y, w, h));
        if (p) sfx.play("ui_select");
        return p;
    }

    // ================================================================ drawing helpers (queued)

    private Cmd cmd(int type) {
        if (used == cmds.size) cmds.add(new Cmd());
        Cmd c = cmds.get(used++);
        c.type = type; c.rot = 0; c.scale = 1; c.wrap = 0; c.s = null; c.f = null;
        return c;
    }

    public void rect(float x, float y, float w, float h, float r, Color col) { Cmd c = cmd(C_RECT); c.x = x; c.y = y; c.w = w; c.h = h; c.r = r; c.c.set(col); }
    public void ring(float x, float y, float w, float h, float r, float t, Color col) { Cmd c = cmd(C_RING); c.x = x; c.y = y; c.w = w; c.h = h; c.r = r; c.t = t; c.c.set(col); }
    public void circle(float x, float y, float r, Color col) { Cmd c = cmd(C_CIRCLE); c.x = x; c.y = y; c.r = r; c.c.set(col); }
    public void line(float x1, float y1, float x2, float y2, float t, Color col) { Cmd c = cmd(C_LINE); c.x = x1; c.y = y1; c.w = x2; c.h = y2; c.t = t; c.c.set(col); }
    /** Small cheese wedge icon centred at x,y. */
    public void wedge(float x, float y, float size, Color col) { Cmd c = cmd(C_TRI); c.x = x; c.y = y; c.r = size; c.c.set(col); }
    /** Horizontal gradient: left colour to right colour. */
    public void grad(float x, float y, float w, float h, Color left, Color right) { Cmd c = cmd(C_GRAD); c.x = x; c.y = y; c.w = w; c.h = h; c.c.set(left); c.c2.set(right); }

    /** Text with baseline-ish y = top of glyphs. align -1 left, 0 centre, 1 right. */
    public void text(BitmapFont f, String s, float x, float y, Color col, int align) { Cmd c = cmd(C_TEXT); c.f = f; c.s = s; c.x = x; c.y = y; c.c.set(col); c.align = align; }
    public void textScaled(BitmapFont f, String s, float x, float y, Color col, int align, float scale, float rot) { Cmd c = cmd(C_TEXT); c.f = f; c.s = s; c.x = x; c.y = y; c.c.set(col); c.align = align; c.scale = scale; c.rot = rot; }
    public void textWrap(BitmapFont f, String s, float x, float y, float width, Color col) { Cmd c = cmd(C_TEXT); c.f = f; c.s = s; c.x = x; c.y = y; c.c.set(col); c.align = -1; c.wrap = width; }
    /** Single line shrunk to fit maxW. */
    public void textFit(BitmapFont f, String s, float cx, float cy, float maxW, Color col) {
        gl.setText(f, s);
        float k = Math.min(1, maxW / Math.max(1, gl.width));
        textScaled(f, s, cx, cy + gl.height * k / 2, col, 0, k, 0);
    }

    /** Text vertically centred on cy. */
    public void textC(BitmapFont f, String s, float cx, float cy, Color col) {
        gl.setText(f, s);
        text(f, s, cx, cy + gl.height / 2, col, 0);
    }
    public float width(BitmapFont f, String s) { gl.setText(f, s); return gl.width; }

    /** Navy panel with hard shadow and a light top edge. */
    public void panel(float x, float y, float w, float h) {
        rect(x, y - 10, w, h, Theme.R, Theme.INK);
        rect(x, y, w, h, Theme.R, Theme.a(Theme.SURFACE, 0.94f));
        rect(x + Theme.R, y + h - 2, w - 2 * Theme.R, 2, 1, Theme.a(Color.WHITE, 0.12f));
    }

    /** Gamepad/keyboard prompt bar: pairs of (key, label); key colours follow Xbox layout. */
    public void prompts(float rightX, float y, String... pairs) {
        float total = 0;
        for (int i = 0; i < pairs.length; i += 2) {
            String key = padActive ? pairs[i] : keyName(pairs[i]);
            total += Math.max(38, width(small, key) + 18) + 10 + width(body, pairs[i + 1]) + 34;
        }
        rect(rightX - total + 34 - 18, y - 28, total - 34 + 36, 56, 28, Theme.a(Theme.INK, 0.72f));
        float x = rightX;
        for (int i = pairs.length - 2; i >= 0; i -= 2) {
            String key = padActive ? pairs[i] : keyName(pairs[i]), label = pairs[i + 1];
            float lw = width(body, label), kw = Math.max(38, width(small, key) + 18);
            x -= lw;
            text(body, label, x, y + 15, Theme.TEXT, -1);
            x -= kw + 10;
            Color kc = key.equals("A") ? Color.valueOf("6BCB5B") : key.equals("B") ? Color.valueOf("E8574F") : key.equals("X") ? Color.valueOf("4A90E2") : key.equals("Y") ? Color.valueOf("F2C94C") : Color.valueOf("D8E3EE");
            rect(x, y - 19, kw, 38, 19, kc);
            textC(small, key, x + kw / 2, y, Theme.INK);
            x -= 34;
        }
    }

    /** Same as prompts() but laid out left to right from x. */
    public void promptsLeft(float x, float y, String... pairs) {
        float w = 0;
        for (int i = 0; i < pairs.length; i += 2) {
            String key = padActive ? pairs[i] : keyName(pairs[i]);
            w += Math.max(38, width(small, key) + 18) + 10 + width(body, pairs[i + 1]) + 34;
        }
        prompts(x + w - 34, y, pairs);
    }

    private static String keyName(String pad) {
        switch (pad) {
            case "A": return "ENTER";
            case "B": return "ESC";
            case "X": return "X";
            case "Y": return "Y";
            case "LB": return "Q";
            case "RB": return "E";
            case "START": return "ESC";
            case "LANE": return "A / D";
            case "JUMP": return "SPACE";
            case "DUCK": return "S";
            case "CAM": return "C";
            default: return pad;
        }
    }

    // ================================================================ flush

    private void flush() {
        int mode = 0; // 0 none, 1 shapes, 2 sprites
        for (int i = 0; i < used; i++) {
            Cmd c = cmds.get(i);
            boolean isText = c.type == C_TEXT;
            if (isText && mode != 2) { if (mode == 1) sr.end(); sb.begin(); mode = 2; }
            if (!isText && mode != 1) {
                if (mode == 2) sb.end();
                Gdx.gl.glEnable(GL20.GL_BLEND); // SpriteBatch.end() switches blending off
                Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
                sr.begin(ShapeRenderer.ShapeType.Filled);
                mode = 1;
            }
            switch (c.type) {
                case C_RECT: sr.setColor(c.c); roundRect(c.x, c.y, c.w, c.h, c.r); break;
                case C_RING: sr.setColor(c.c); ringRect(c.x, c.y, c.w, c.h, c.r, c.t); break;
                case C_CIRCLE: sr.setColor(c.c); sr.circle(c.x, c.y, c.r, 32); break;
                case C_LINE: sr.setColor(c.c); sr.rectLine(c.x, c.y, c.w, c.h, c.t); break;
                case C_TRI: {
                    float r = c.r;
                    sr.setColor(Theme.INK); sr.triangle(c.x - r - 3, c.y - r * 0.6f - 3, c.x + r + 3, c.y - r * 0.6f - 3, c.x - r * 0.2f, c.y + r * 0.9f + 3);
                    sr.setColor(c.c); sr.triangle(c.x - r, c.y - r * 0.6f, c.x + r, c.y - r * 0.6f, c.x - r * 0.2f, c.y + r * 0.9f);
                    break;
                }
                case C_GRAD: sr.rect(c.x, c.y, c.w, c.h, c.c, c.c2, c.c2, c.c); break;
                case C_TEXT: drawText(c); break;
                default:
            }
        }
        if (mode == 1) sr.end();
        if (mode == 2) sb.end();
    }

    private void drawText(Cmd c) {
        BitmapFont f = c.f;
        float base = 1f / fontScale;
        f.getData().setScale(base * c.scale);
        f.setColor(c.c);
        if (c.wrap > 0) {
            gl.setText(f, c.s, c.c, c.wrap, -1, true);
            f.draw(sb, gl, c.x, c.y);
        } else {
            gl.setText(f, c.s);
            float dx = c.align == 0 ? -gl.width / 2 : c.align == 1 ? -gl.width : 0;
            if (c.rot != 0) {
                sb.end();
                rotM.set(sb.getTransformMatrix()).translate(c.x, c.y, 0).rotate(0, 0, 1, c.rot);
                sb.setTransformMatrix(rotM);
                sb.begin();
                f.draw(sb, c.s, dx, 0);
                sb.end();
                sb.setTransformMatrix(idt.idt());
                sb.begin();
            } else f.draw(sb, c.s, c.x + dx, c.y);
        }
        f.getData().setScale(base);
        f.setColor(Color.WHITE);
    }

    private void roundRect(float x, float y, float w, float h, float r) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r < 1) { sr.rect(x, y, w, h); return; }
        sr.rect(x + r, y, w - 2 * r, h);
        sr.rect(x, y + r, r, h - 2 * r);
        sr.rect(x + w - r, y + r, r, h - 2 * r);
        int seg = Math.max(6, (int) (r / 2));
        sr.arc(x + r, y + r, r, 180, 90, seg); sr.arc(x + w - r, y + r, r, 270, 90, seg);
        sr.arc(x + w - r, y + h - r, r, 0, 90, seg); sr.arc(x + r, y + h - r, r, 90, 90, seg);
    }

    private void ringRect(float x, float y, float w, float h, float r, float t) {
        r = Math.min(r, Math.min(w, h) / 2);
        sr.rect(x + r, y, w - 2 * r, t); sr.rect(x + r, y + h - t, w - 2 * r, t);
        sr.rect(x, y + r, t, h - 2 * r); sr.rect(x + w - t, y + r, t, h - 2 * r);
        int seg = 16;
        for (int q = 0; q < 4; q++) {
            float cx = q == 0 || q == 3 ? x + r : x + w - r, cy = q < 2 ? y + r : y + h - r;
            float start = q == 0 ? 180 : q == 1 ? 270 : q == 2 ? 0 : 90;
            for (int k = 0; k < seg; k++) {
                float a1 = (start + 90f * k / seg) * MathUtils.degreesToRadians, a2 = (start + 90f * (k + 1) / seg) * MathUtils.degreesToRadians;
                float ri = r - t / 2;
                sr.rectLine(cx + MathUtils.cos(a1) * ri, cy + MathUtils.sin(a1) * ri, cx + MathUtils.cos(a2) * ri, cy + MathUtils.sin(a2) * ri, t);
            }
        }
    }
}
