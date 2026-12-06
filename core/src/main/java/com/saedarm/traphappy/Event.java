package com.saedarm.traphappy;

/** Something that happened in the rules; the screen turns these into sound, particles and camera moves. */
public final class Event {
    public final int type, a, b;
    /** Extra detail some events carry (trick: turns*1000 + grab tenths). */
    public int b2;
    public final float x;
    public Event(int type, int a, int b, float x) { this.type = type; this.a = a; this.b = b; this.x = x; }
}
