package com.saedarm.traphappy;

/** One player's controls for a tick. Keyboard, gamepad and bots all fill this in. */
public final class Input {
    public static final int CONFIRM = 1, DECLINE = 2, LEFT = 4, RIGHT = 8, JUMP = 16;
    /** Presses latched until the rules tick reads them. */
    public int presses;
    public boolean duck;
    public void clear() { presses = 0; duck = false; }
    public boolean has(int p) { return (presses & p) != 0; }
}
