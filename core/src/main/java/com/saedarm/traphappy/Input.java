package com.saedarm.traphappy;

/** One player's controls for a tick. Mouse + keyboard and bots both fill this in. */
public final class Input {
    public static final int CONFIRM = 1, DECLINE = 2, LEFT = 4, RIGHT = 8, JUMP = 16;
    /** Presses latched until the rules tick reads them. JUMP fires on release of the jump key. */
    public int presses;
    /** -1..1: carve left/right on the ground, spin in the air. */
    public float steer;
    public boolean duck, pump, jumpHeld, grab;
    public void clear() { presses = 0; duck = false; steer = 0; pump = false; jumpHeld = false; grab = false; }
    public boolean has(int p) { return (presses & p) != 0; }
}
