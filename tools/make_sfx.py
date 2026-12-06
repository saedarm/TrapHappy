#!/usr/bin/env python3
"""Synthesizes every sound effect and the three music loops for Trap Happy.

22050 Hz mono 16-bit WAV into assets/sfx and assets/music. Placeholders: drop in
replacements with the same file names. Needs numpy + scipy.
"""
import os
import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, lfilter

SR = 22050
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "assets")
rng = np.random.default_rng(7)


def t(d):
    return np.arange(int(SR * d)) / SR


def env(n, a=0.005, r=0.1, sustain=1.0):
    e = np.ones(n) * sustain
    ai = max(1, int(a * SR)); ri = max(1, min(n, int(r * SR)))
    e[:ai] = np.linspace(0, sustain, ai)
    e[-ri:] *= np.linspace(1, 0, ri)
    return e


def sine(f, d):
    f = np.broadcast_to(f, (int(SR * d),)) if np.ndim(f) == 0 else f
    return np.sin(2 * np.pi * np.cumsum(f) / SR)


def square(f, d, duty=0.5):
    f = np.broadcast_to(f, (int(SR * d),)) if np.ndim(f) == 0 else f
    ph = (np.cumsum(f) / SR) % 1.0
    return np.where(ph < duty, 1.0, -1.0)


def saw(f, d):
    f = np.broadcast_to(f, (int(SR * d),)) if np.ndim(f) == 0 else f
    ph = (np.cumsum(f) / SR) % 1.0
    return 2 * ph - 1


def tri(f, d):
    return 2 * np.abs(saw(f, d)) - 1


def noise(d):
    return rng.uniform(-1, 1, int(SR * d))


def lp(x, fc, order=2):
    b, a = butter(order, min(fc / (SR / 2), 0.99), "low")
    return lfilter(b, a, x)


def hp(x, fc, order=2):
    b, a = butter(order, max(fc / (SR / 2), 0.001), "high")
    return lfilter(b, a, x)


def bp(x, lo, hi):
    b, a = butter(2, [lo / (SR / 2), min(hi / (SR / 2), 0.99)], "band")
    return lfilter(b, a, x)


def sweep(f0, f1, d, curve=1.0):
    n = int(SR * d)
    k = np.linspace(0, 1, n) ** curve
    return f0 + (f1 - f0) * k


def cat(*xs):
    return np.concatenate(xs)


def mix(*xs):
    n = max(len(x) for x in xs)
    out = np.zeros(n)
    for x in xs:
        out[:len(x)] += x
    return out


def save(name, x, peak=0.5, folder="sfx"):
    x = np.asarray(x, dtype=np.float64)
    m = np.max(np.abs(x)) or 1
    x = x / m * peak
    os.makedirs(os.path.join(ROOT, folder), exist_ok=True)
    wavfile.write(os.path.join(ROOT, folder, name + ".wav"), SR, (x * 32767).astype(np.int16))


# ---------------------------------------------------------------- effects

def boing(f0, f1, d, wob=18):
    tt = t(d)
    f = sweep(f0, f1, d, 0.6) * (1 + 0.08 * np.sin(2 * np.pi * wob * tt) * np.exp(-tt * 4))
    return sine(f, d) * env(len(tt), 0.002, d * 0.7)


def thud(f0=120, d=0.2):
    return sine(sweep(f0, 40, d, 0.4), d) * np.exp(-t(d) * 18) + lp(noise(d), 600) * np.exp(-t(d) * 40) * 0.6


def make_effects():
    # boot kick: thwack + low punch
    save("kick", mix(thud(160, 0.3) * 1.2, bp(noise(0.12), 800, 4000) * np.exp(-t(0.12) * 35)), 0.8)
    # whoosh: filtered noise rising then falling
    d = 0.7; n = noise(d); f = np.concatenate([np.linspace(300, 2500, int(SR * d * 0.6)), np.linspace(2500, 600, int(SR * d) - int(SR * d * 0.6))])
    w = np.zeros_like(n)
    for i in range(0, len(n), 512):
        w[i:i + 512] = bp(n[i:i + 512], max(100, f[i] * 0.7), f[i] * 1.3)
    save("whoosh", w * np.sin(np.linspace(0, np.pi, len(w))), 0.6)
    # wind loop: 2 s, seamless (crossfaded)
    d = 2.0; n = lp(noise(d + 0.3), 1200) + 0.4 * bp(noise(d + 0.3), 1500, 3500)
    a, b = n[:int(SR * d)], n[int(SR * d):]
    a[:len(b)] = a[:len(b)] * np.linspace(0, 1, len(b)) + b * np.linspace(1, 0, len(b))
    save("wind", a, 0.5)
    save("clack", mix(bp(noise(0.05), 1500, 5000) * np.exp(-t(0.05) * 90), square(180, 0.04) * np.exp(-t(0.04) * 80) * 0.3), 0.5)
    save("jump", boing(260, 720, 0.28), 0.5)
    save("land", thud(100, 0.18), 0.55)
    save("duck", bp(noise(0.18), 400, 1800) * np.sin(np.linspace(0, np.pi, int(SR * 0.18))), 0.35)
    save("lane", sine(sweep(900, 1300, 0.05), 0.05) * env(int(SR * 0.05), 0.002, 0.04), 0.35)
    # hit: bonk (wood block) + squeak
    bonk = mix(sine(sweep(700, 300, 0.12), 0.12) * np.exp(-t(0.12) * 30), bp(noise(0.05), 1000, 3000) * np.exp(-t(0.05) * 60))
    squeak = sine(sweep(2400, 3200, 0.12) * (1 + 0.05 * np.sin(2 * np.pi * 30 * t(0.12))), 0.12) * env(int(SR * 0.12), 0.005, 0.05)
    save("hit", cat(bonk, squeak * 0.6), 0.75)
    # splat: wet low noise + pitch drop
    d = 0.5
    save("splat", mix(lp(noise(d), 900) * np.exp(-t(d) * 7), sine(sweep(220, 50, d, 0.5), d) * np.exp(-t(d) * 8) * 0.8,
                      bp(noise(0.25), 2000, 6000) * np.exp(-t(0.25) * 25) * 0.3), 0.85)
    d = 0.8
    sp = mix(lp(noise(d), 2500) * np.exp(-t(d) * 4), sum(sine(rng.uniform(800, 2000), 0.06) * np.exp(-t(0.06) * 50) for _ in range(1)))
    for k in range(10):
        st = int(rng.uniform(0.05, 0.6) * SR); f0 = rng.uniform(600, 1600)
        b = sine(sweep(f0, f0 * 1.8, 0.05), 0.05) * np.exp(-t(0.05) * 50) * 0.4
        sp[st:st + len(b)] += b
    save("splash", sp, 0.7)
    save("boost", cat(boing(150, 900, 0.35, 25), boing(500, 1200, 0.15)), 0.6)
    save("loop", mix(sine(sweep(400, 1200, 0.6) * (1 + 0.03 * np.sin(2 * np.pi * 7 * t(0.6))), 0.6) * env(int(SR * 0.6), 0.02, 0.2) * 0.4,
                     saw(sweep(200, 600, 0.6), 0.6) * env(int(SR * 0.6), 0.02, 0.2) * 0.15), 0.45)
    beep = square(1320, 0.07, 0.3) * env(int(SR * 0.07), 0.002, 0.02)
    save("warn", cat(beep, np.zeros(int(SR * 0.04)), beep), 0.4)
    # finish fanfare: C E G C'
    notes = [523, 659, 784, 1047]
    fan = cat(*[(square(f, 0.11, 0.25) * 0.5 + tri(f, 0.11)) * env(int(SR * 0.11), 0.005, 0.03) for f in notes[:3]],
              (square(notes[3], 0.45, 0.25) * 0.5 + tri(notes[3], 0.45)) * env(int(SR * 0.45), 0.005, 0.3))
    save("finish", fan, 0.55)
    # cage: metal clang (inharmonic partials)
    d = 1.2; c = sum(sine(f, d) * np.exp(-t(d) * k) for f, k in [(220, 3), (563, 4), (871, 5), (1317, 6), (2011, 9)])
    save("cage", mix(c, thud(90, 0.3)), 0.8)
    save("cheese", cat(*[sine(f, 0.07) * env(int(SR * 0.07), 0.002, 0.05) for f in (988, 1319)]), 0.45)
    save("lose", cat(*[(square(f, 0.16, 0.4) * 0.4 + tri(f, 0.16)) * env(int(SR * 0.16), 0.005, 0.05) for f in (392, 370, 349)],
                     (square(330, 0.5, 0.4) * 0.4 + tri(330, 0.5)) * env(int(SR * 0.5), 0.005, 0.4) * (1 + 0.1 * np.sin(2 * np.pi * 6 * t(0.5)))), 0.5)
    dice = np.zeros(int(SR * 0.8))
    for k in range(9):
        st = int((k * 0.08 + rng.uniform(0, 0.03)) * SR)
        b = bp(noise(0.03), 1500, 6000) * np.exp(-t(0.03) * 120) * (1 - k / 11)
        dice[st:st + len(b)] += b
    save("dice", dice, 0.6)
    save("hop", sine(sweep(500, 800, 0.08), 0.08) * env(int(SR * 0.08), 0.002, 0.06), 0.35)
    rat = np.zeros(int(SR * 0.6))
    for k in range(8):
        st = int(k * 0.07 * SR); b = bp(noise(0.025), 2000, 7000) * np.exp(-t(0.025) * 150)
        rat[st:st + len(b)] += b
    save("build", mix(rat, thud(140, 0.2) * 0.6), 0.6)
    save("slide", sine(sweep(400, 1400, 0.5, 0.7), 0.5) * env(int(SR * 0.5), 0.02, 0.1), 0.45)
    save("trapdoor", sine(sweep(1400, 300, 0.6, 1.4), 0.6) * env(int(SR * 0.6), 0.02, 0.1), 0.45)
    # chicken: bawk bawk (nasal saw with formant-ish filtering)
    def bawk(d, f0):
        x = saw(sweep(f0, f0 * 0.7, d) * (1 + 0.04 * np.sin(2 * np.pi * 25 * t(d))), d)
        return bp(x, 500, 2200) * env(int(SR * d), 0.01, d * 0.5)
    save("chicken", cat(bawk(0.12, 420), np.zeros(int(SR * 0.05)), bawk(0.12, 420), np.zeros(int(SR * 0.05)), bawk(0.3, 520)), 0.6)
    w = []
    for f, d in [(523, .12), (523, .12), (523, .12), (659, .35), (587, .12), (659, .12), (784, .6)]:
        w.append((square(f, d, 0.3) * 0.4 + tri(f, d) + 0.3 * tri(f * 2, d)) * env(int(SR * d), 0.005, d * 0.3))
    save("win", cat(*w), 0.6)
    save("marble", lp(noise(0.6), 300) * (0.6 + 0.4 * np.sin(2 * np.pi * 9 * t(0.6))), 0.4)
    save("gear", bp(square(90 * (1 + 0.1 * np.sin(2 * np.pi * 12 * t(0.5))), 0.5), 200, 3000) * env(int(SR * 0.5), 0.02, 0.2), 0.4)
    # card flip: two quick paper snaps
    snap = lambda: bp(noise(0.04), 1500, 7000) * np.exp(-t(0.04) * 90)
    save("card", cat(snap(), np.zeros(int(SR * 0.06)), snap(), sine(sweep(600, 900, 0.12), 0.12) * env(int(SR * .12), .005, .08) * 0.3), 0.5)
    # cha-ching: bell + coins
    bell = sum(sine(f, 0.5) * np.exp(-t(0.5) * k) for f, k in [(1568, 6), (2093, 7), (3136, 9)])
    coins = np.zeros(int(SR * 0.5))
    for k in range(6):
        st = int(k * 0.035 * SR); b = bp(noise(0.03), 3000, 9000) * np.exp(-t(0.03) * 120)
        coins[st:st + len(b)] += b
    save("buy", cat(coins[:int(SR * .12)], bell), 0.55)
    save("bump", cat(boing(300, 140, 0.18, 30), sine(sweep(2600, 3400, 0.1), 0.1) * env(int(SR * .1), .004, .05) * 0.6), 0.6)
    # tape rewind: fast descending chirps over hiss
    d = 0.7; rw = lp(noise(d), 4000) * 0.3
    for k in range(14):
        st = int(k * 0.045 * SR); f0 = 2400 - k * 90; b = sine(sweep(f0, f0 * 0.6, 0.035), 0.035) * np.exp(-t(0.035) * 40)
        rw[st:st + len(b)] += b * 0.6
    save("rewind", rw, 0.45)
    save("shutter", cat(bp(noise(0.02), 2000, 8000) * np.exp(-t(0.02) * 200), np.zeros(int(SR * .05)), bp(noise(0.05), 800, 5000) * np.exp(-t(0.05) * 80)), 0.6)
    # screams
    d = 0.55
    save("scream0", sine(sweep(1800, 3400, d, 0.5) * (1 + 0.06 * np.sin(2 * np.pi * 28 * t(d))), d) * env(int(SR * d), 0.01, 0.2), 0.5)  # squeak
    d = 0.9
    kettle = sine(sweep(1400, 2600, d, 0.4) * (1 + 0.01 * np.sin(2 * np.pi * 6 * t(d))), d) + 0.3 * bp(noise(d), 2000, 5000)
    save("scream1", kettle * env(int(SR * d), 0.05, 0.25), 0.45)
    d = 1.0
    f = 520 * (1 + 0.05 * np.sin(2 * np.pi * 6 * t(d))) * np.where(t(d) < 0.4, 1, 1.5)
    opera = sum(sine(f * h, d) / h for h in (1, 2, 3, 4))
    save("scream2", bp(opera, 300, 3500) * env(int(SR * d), 0.03, 0.3), 0.5)
    d = 0.7
    goat = saw(sweep(380, 300, d) * (1 + 0.12 * np.sign(np.sin(2 * np.pi * 14 * t(d)))), d)
    save("scream3", bp(goat, 400, 2600) * env(int(SR * d), 0.02, 0.2), 0.55)
    # ui
    save("ui_move", sine(1800, 0.04) * env(int(SR * 0.04), 0.002, 0.035), 0.25)
    save("ui_select", cat(sine(660, 0.05) * env(int(SR * .05), .002, .02), sine(990, 0.08) * env(int(SR * .08), .002, .06)), 0.35)
    save("ui_back", cat(sine(880, 0.05) * env(int(SR * .05), .002, .02), sine(587, 0.07) * env(int(SR * .07), .002, .05)), 0.3)
    save("ui_error", cat(square(140, 0.06) * env(int(SR * .06), .002, .02), np.zeros(int(SR * .03)), square(140, 0.07) * env(int(SR * .07), .002, .03)), 0.3)


# ---------------------------------------------------------------- music

NOTE = {n: i for i, n in enumerate(["C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"])}


def hz(name):
    """'C4', 'F#3' -> frequency."""
    p, o = name[:-1], int(name[-1])
    return 440.0 * 2 ** ((NOTE[p] + (o - 4) * 12 - 9) / 12)


def kick(d=0.25):
    return sine(sweep(140, 45, d, 0.3), d) * np.exp(-t(d) * 16)


def snare(d=0.18):
    return hp(noise(d), 1200) * np.exp(-t(d) * 22) * 0.6 + sine(220, d) * np.exp(-t(d) * 30) * 0.3


def hat(d=0.05):
    return hp(noise(d), 6000) * np.exp(-t(d) * 80) * 0.35


def place(buf, x, start):
    s = int(start * SR)
    e = min(len(buf), s + len(x))
    buf[s:e] += x[:e - s]


def song(bpm, bars, chords, melody, lead, style):
    beat = 60 / bpm
    total = bars * 4 * beat
    buf = np.zeros(int(total * SR) + 1)
    # chords: one per bar, list of note names; bass on 1 and 3 (oom), chord on 2 and 4 (pah)
    for b in range(bars):
        ch = chords[b % len(chords)]
        root = hz(ch[0]) / 2
        for k in range(4):
            st = (b * 4 + k) * beat
            if style == "oompah":
                if k % 2 == 0:
                    f = root if k == 0 else root * 1.5
                    place(buf, (tri(f, beat * 0.8) + 0.3 * square(f, beat * 0.8, 0.5)) * env(int(SR * beat * 0.8), 0.005, 0.2) * 0.55, st)
                else:
                    for n in ch:
                        place(buf, (square(hz(n), beat * 0.45, 0.3) * 0.18) * env(int(SR * beat * 0.45), 0.005, 0.1), st)
            elif style == "chill":
                if k == 0:
                    for n in ch:
                        place(buf, tri(hz(n), beat * 3.8) * env(int(SR * beat * 3.8), 0.08, 1.0) * 0.17, st)
                    place(buf, sine(root, beat * 1.8) * env(int(SR * beat * 1.8), 0.01, 0.5) * 0.5, st)
                if k == 2:
                    place(buf, sine(root * 1.5, beat * 1.8) * env(int(SR * beat * 1.8), 0.01, 0.5) * 0.4, st)
            else:  # surf: driving eighth-note bass
                for e in range(2):
                    f = root * (1 if e == 0 else 2)
                    place(buf, (saw(f, beat * 0.45) * 0.35 + square(f, beat * 0.45) * 0.15) * env(int(SR * beat * 0.45), 0.003, 0.08), st + e * beat / 2)
                if k in (1, 3):
                    for n in ch:
                        place(buf, square(hz(n), beat * 0.2, 0.25) * env(int(SR * beat * 0.2), 0.002, 0.05) * 0.12, st)
            # drums
            if style != "chill" or k in (0, 2):
                if k % 2 == 0: place(buf, kick(), st)
            if style != "chill" and k % 2 == 1: place(buf, snare(), st)
            for e in range(2 if style != "surf" else 4):
                place(buf, hat() * (0.6 if style == "chill" else 1), st + e * beat / (2 if style != "surf" else 4))
    # melody: (note or None, beats)
    pos = 0.0
    while pos < total - 0.01:
        for n, d in melody:
            dur = d * beat
            if pos >= total - 0.01: break
            if n:
                f = hz(n)
                if lead == "whistle":
                    x = sine(f * (1 + 0.012 * np.sin(2 * np.pi * 5.5 * t(dur))), dur) + 0.15 * sine(f * 2, dur)
                elif lead == "organ":
                    x = sum(sine(f * h, dur) / h for h in (1, 2, 3)) * 0.8
                else:
                    x = square(f, dur, 0.25) * 0.5 + saw(f, dur) * 0.3
                    x = lp(x, 3500)
                place(buf, x * env(len(x), 0.01, min(0.12, dur * 0.4)) * 0.32, pos)
            pos += dur
    # loop-friendly: fade the tail of reverb-free buffer is unnecessary; trim to exact length
    return buf[:int(total * SR)]


def make_music():
    # menu: carnival oom-pah in C, organ lead
    chords = [["C4", "E4", "G4"], ["G3", "B3", "D4"], ["C4", "E4", "G4"], ["F3", "A3", "C4"],
              ["C4", "E4", "G4"], ["G3", "B3", "D4"], ["F3", "A3", "C4"], ["G3", "B3", "D4"]]
    mel = [("E5", .5), ("G5", .5), ("C6", 1), ("B5", .5), ("G5", .5), ("D5", 1), ("E5", .5), ("G5", .5), ("C6", .5), ("E6", .5),
           ("D6", 1), ("C6", 1), ("A5", .5), ("C6", .5), ("F5", 1), ("E5", .5), ("G5", .5), ("C5", 1),
           ("E5", .5), ("G5", .5), ("C6", 1), ("B5", .5), ("G5", .5), ("D5", 1), ("A5", .5), ("G5", .5), ("F5", .5), ("D5", .5), ("G5", 1), ("B4", 1)]
    save("menu", song(132, 16, chords, mel, "organ", "oompah"), 0.6, "music")
    # board: calm, whistled tune
    chords = [["F3", "A3", "C4"], ["D3", "F3", "A3"], ["G3", "A#3", "D4"], ["C3", "E3", "G3"]]
    mel = [("C5", 1), ("A4", .5), ("F4", .5), ("G4", 1), (None, 1), ("A4", .5), ("A#4", .5), ("C5", .5), ("D5", .5), ("C5", 2),
           ("A#4", 1), ("G4", .5), ("A#4", .5), ("A4", 1), ("F4", 1), ("G4", .5), ("A4", .5), ("G4", .5), ("E4", .5), ("F4", 2)]
    save("board", song(96, 16, chords, mel, "whistle", "chill"), 0.5, "music")
    # ride: fast surf in E minor
    chords = [["E4", "G4", "B4"], ["E4", "G4", "B4"], ["C4", "E4", "G4"], ["D4", "F#4", "A4"],
              ["E4", "G4", "B4"], ["A3", "C4", "E4"], ["C4", "E4", "G4"], ["B3", "D#4", "F#4"]]
    mel = [("E5", .25), ("E5", .25), ("B4", .25), ("E5", .25), ("G5", .5), ("F#5", .25), ("E5", .25), ("D5", .5), ("B4", .5), ("E5", 1),
           ("C5", .25), ("E5", .25), ("G5", .25), ("C6", .25), ("B5", .5), ("A5", .5), ("F#5", .5), ("D5", .5), ("A5", 1),
           ("E5", .25), ("G5", .25), ("B5", .25), ("E6", .25), ("D6", .5), ("B5", .5), ("A5", .5), ("C6", .5), ("B5", 1),
           ("G5", .25), ("A5", .25), ("B5", .5), ("A5", .25), ("G5", .25), ("F#5", .5), ("D#5", .5), ("B4", .5), ("E5", 1)]
    save("ride", song(168, 16, chords, mel, "lead", "surf"), 0.6, "music")


if __name__ == "__main__":
    make_effects()
    make_music()
    print("wrote", len(os.listdir(os.path.join(ROOT, "sfx"))), "effects and", len(os.listdir(os.path.join(ROOT, "music"))), "songs")
