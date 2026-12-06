package com.saedarm.traphappy;

import com.badlogic.gdx.graphics.Color;

/** Palette #79 Board Game Box (from the libgdx skill's palette list) plus the type scale and shape rules. */
public final class Theme {
    private Theme() {}
    public static final Color BG = Color.valueOf("0F3D6Eff");
    public static final Color SURFACE = Color.valueOf("15528Fff");
    public static final Color PRIMARY = Color.valueOf("E4572Eff");
    public static final Color SECONDARY = Color.valueOf("7AC7FFff");
    public static final Color ACCENT = Color.valueOf("F7C548ff");
    public static final Color TEXT = Color.valueOf("FFFFFFff");
    public static final Color MUTED = Color.valueOf("B9CBE0ff");
    public static final Color DANGER = Color.valueOf("FF5A6Aff");
    public static final Color SUCCESS = Color.valueOf("4FD17Aff");
    public static final Color ON_PRIMARY = Color.valueOf("FFFFFFff");
    /** Hard drop shadow under buttons and panels. */
    public static final Color INK = Color.valueOf("0A2440ff");
    public static final Color PURPLE = Color.valueOf("9B5DE5ff");

    // type scale at 1080p (px)
    public static final int LOGO = 150, HUGE = 110, H1 = 64, HERO = 52, H2 = 38, BUTTON = 30, BODY = 28, SMALL = 22;
    /** One corner radius everywhere. */
    public static final float R = 14;
    /** Safe-area margins. */
    public static final float MX = 96, MY = 64;

    public static Color a(Color c, float alpha) { return new Color(c.r, c.g, c.b, c.a * alpha); }
}
