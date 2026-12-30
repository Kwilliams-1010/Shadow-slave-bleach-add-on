"""The add-on's own music. Every note is written here and every instrument is in synth.py. python3 tools/music.py <resources> [name...]"""
import sys, os, subprocess, wave
import numpy as np
from synth import *
import synth
def chord(root, *iv): return [midi(root) + i for i in iv]
MIN, MAJ, SUS, DIM = (0, 7, 12, 15, 19), (0, 7, 12, 16, 19), (0, 7, 12, 14, 19), (0, 6, 12, 15, 18)
def pad(s, make, notes, beat, d, g, wet=.4, **k):
    for i, n in enumerate(notes): s.add(make(n, d * s.b * .98, **k), beat, g / len(notes) ** .5, (i / max(1, len(notes) - 1) - .5) * .7, wet)
def rock(s, a, b, g=1.0, half=False, fill=True, ride=False):
    """Drums from bar a up to bar b."""
    for bar in range(a, b):
        t = bar * 4; last = fill and bar % 4 == 3
        for k in ((0, 2.5) if half else (0, .75, 1.5, 2.5) if bar % 2 else (0, 1.5, 2, 2.75)): s.add(kick(), t + k, .80 * g, 0, .06)
        for k in ((2,) if half else (1, 3)):
            if not (last and k == 3): s.add(snare(bar % 3), t + k, .66 * g, .05, .22)
        for i in range(8): s.add(hat(i == 7 or (ride and i % 2 == 1), i % 4), t + i / 2, (.62 if i % 2 == 0 else .40) * g, .35, .10)
        if last:
            for i, f in enumerate((170, 170, 135, 135, 105, 82)): s.add(tom(f, i % 2), t + 2.5 + i / 4, .62 * g, .5 - i * .2, .25)
        if bar % 8 == a % 8: s.add(crash(2.6, bar % 2), t, .60 * g, -.3, .3)
def drums(s, a, b, pat, g=1.0, size=1.0):
    """Taiko: X hard, x soft, r the rim, 16 to a bar."""
    for bar in range(a, b):
        p = pat[bar % len(pat)]
        for i, c in enumerate(p):
            at = bar * s.beats + i * s.beats / len(p)
            if c in 'Xx': s.add(taiko(size, 1.4, i % 3), at, (.80 if c == 'X' else .40) * g, -.12 + .24 * (i % 2), .30)
            elif c == 'r': s.add(rim(i % 3), at, .40 * g, .4, .30)
def riff(s, bar, text, up=0, g=1.0):
    """Guitar: '.' muted, note:beats rings."""
    t = bar * 4
    for w in text.split():
        n, d = w.split(':'); d = float(d); mute = n.endswith('.')
        if n != '-': s.add(power(midi(n.rstrip('.')) + up, d * s.b * (.9 if not mute else .8), mute), t, (.72 if mute else .66) * g, 0, .10, .002); s.add(bass(midi(n.rstrip('.')) + up - 12, d * s.b * .95), t, .74 * g, 0, .03, .002)
        t += d
def ostinato(s, make, bar, notes, step, g, pan=0, wet=.25, hold=1.0, accents=4):
    n = int(4 / step)
    for i in range(n): s.add(make(notes[i % len(notes)], step * s.b * hold), bar * 4 + i * step, g * (1 if i % accents == 0 else .68), pan, wet)

def grand_fisher():
    """The lamp in the dunes: something pretty, with nobody holding it."""
    s = Song(100, 32); D = ['D3', 'D3', 'Bb2', 'A2', 'D3', 'G2', 'Bb2', 'A2']
    lure = "D5:1 F5:.5 E5:.5 A5:2 Bb5:1 A5:.5 F5:.5 E5:2 D5:1 F5:.5 E5:.5 D6:2 C6:1 Bb5:.5 G5:.5 A5:2"
    deep = "D4:3 E4:.5 F4:.5 A4:3 G4:1 F4:2 G4:1 Bb4:1 A4:4 D5:3 C5:1 Bb4:2 G4:2 F4:2 E4:1 D4:1 C#4:4"
    for b in range(32):
        r = D[b % 8]; iv = MAJ if r in ('Bb2',) or (r == 'A2') else MIN
        if b % 2 == 0: s.add(choir(midi('D2') if b < 8 else midi(r), 8 * s.b, 'oo'), b * 4, .55, 0, .5)
        if b >= 8: pad(s, strings, chord(r, *iv[:4]), b * 4, 4, .55 if b < 16 else .72, dark=1900)
        if 8 <= b < 28: ostinato(s, stab, b, [n + 12 for n in chord(r, 0, 7, 0, 12, 0, 7, 3 if iv is MIN else 4, 7)], .5, .34 if b < 16 else .46, -.35)
        if b >= 8: s.add(bass(midi(r) - 12, 3.8 * s.b), b * 4, .55, 0, .05)
    s.line(box, lure, 0, .62, .25, .7, hold=3); s.line(box, lure, 16, .55, -.25, .7, hold=3); s.line(box, lure, 32, .40, .3, .7, hold=3); s.line(box, lure, 48, .40, -.3, .7, hold=3); s.line(box, lure, 112, .5, .2, .8, hold=3)
    s.line(strings, deep, 64, .95, .15, .4, 12); s.line(flute, deep, 64, .55, -.2, .5, 12); s.line(strings, deep, 32, .62, .15, .4); s.line(koto, "D5:.5 A4:.5 F5:.5 E5:.5 D5:1 -:1 Bb4:.5 D5:.5 F5:.5 A5:.5 G5:1 -:1 G5:.5 F5:.5 D5:.5 Bb4:.5 G4:1 -:1 A4:.5 C#5:.5 E5:.5 G5:.5 F5:.5 E5:.5 C#5:1", 96, .8, .3, .4, hold=3)
    s.line(flute, "D5:3 F5:1 E5:4 Bb4:3 A4:1 D5:4 A4:4", 96, .75, -.25, .6)
    for b in (0, 4): s.add(taiko(1.5), b * 4, .8, 0, .5); s.add(taiko(1.5, v=1), b * 4 + .75, .4, 0, .5)
    drums(s, 8, 16, ["X..x..x.X..x..r.", "X..x..x.X.x.X.rr"], .8, 1.2); drums(s, 16, 28, ["X..xX.x.X..xX.xx", "X.xxX.x.X.X.XrXr"], 1.0); drums(s, 16, 28, ["X.......X......."], .7, 1.7)
    for b in (8, 16, 24): s.add(crash(), b * 4, .5, .2, .4); s.add(swell(2), b * 4 - 2 / s.b, .7, 0, .3)
    return s.mix(3.0, 4600, .150)

def shirotsuno():
    """The king who tore his own name off."""
    s = Song(154, 40); A = ["E2.:.5 E2.:.5 E2.:.5 F2:.5 E2.:.5 E2.:.5 G2:.5 F2:.5", "E2.:.5 E2.:.5 E2.:.5 Bb2:.5 A2:.5 G2:.5 F2:1"]; B = ["C3:1.5 C3.:.5 C3:1 B2:1", "D3:1.5 D3.:.5 D3:1 C3:1", "E3:1.5 E2.:.5 E2.:.5 E2.:.5 F2:1", "E2:3 F2:1"]
    tune = "E5:1.5 F5:.5 G5:1 F5:1 E5:2 B4:2 C5:1.5 D5:.5 E5:1 D5:1 B4:4 E5:1.5 F5:.5 G5:1 B5:1 A5:2 G5:1 F5:1 G5:1 F5:1 E5:1 D5:1 E5:4"; high = "G5:3 F5:.5 E5:.5 A5:3 G5:.5 F5:.5 B5:2 G5:1 E5:1 F5:2 E5:2 G5:3 F5:.5 E5:.5 A5:2 B5:1 C6:1 B5:6 -:2"
    for b in range(40):
        part = b // 8
        if part in (1, 3): riff(s, b, A[b % 2])
        elif part in (2, 4): riff(s, b, B[b % 4])
        r = ['C3', 'D3', 'E3', 'E3'][b % 4] if part in (2, 4) else ['E3', 'E3', 'F3', 'E3'][b // 2 % 4]
        if part: pad(s, choir, chord(r, *(MAJ if r in ('C3', 'D3', 'F3') else MIN)[1:]), b * 4, 4, .50 if part in (1, 3) else .85)
        if part == 0: ostinato(s, stab, b, chord('E3', 0, 0, 1, 0, 0, 3, 1, 0), .5, .55, -.2, accents=8)
        if part >= 2: ostinato(s, stab, b, chord(r, 12, 7, 12, 15 if r == 'E3' else 16), .25, .30, .4)
        if b % 4 == 0: s.add(taiko(1.7, 1.8), b * 4, .95, 0, .4)
    s.line(lead, tune, 32, .80, .1, .3); s.line(shamisen, tune, 32, .42, -.35, .25, hold=1.5); s.line(strings, high, 64, .85, .1, .4); s.line(choir, high, 64, .5, 0, .5); s.line(lead, tune, 96, .85, -.1, .3, 0); s.line(strings, tune, 96, .6, .2, .4, 12); s.line(lead, high, 128, .85, .12, .3); s.line(strings, high, 128, .75, -.1, .4, 0); s.line(flute, high, 128, .4, -.3, .5, 12)
    s.line(shamisen, "E4:.5 E4:.5 F4:.5 E4:.5 G4:1 F4:1 E4:.5 E4:.5 Bb4:.5 A4:.5 G4:.5 F4:.5 E4:1 " * 4, 0, .75, .3, .3, hold=1.6)
    drums(s, 0, 8, ["X.xxX.xxX.xxX.xx", "X.xxX.xXX.XXXXXX"], .95); drums(s, 8, 40, ["X.....x.X......."], .6, 1.4); rock(s, 8, 40, 1.0); s.add(swell(2.4), 32 - 2.4 / s.b, 1, 0, .3); s.add(swell(2.4), 160 - 2.4 / s.b, .8, 0, .3)
    return s.mix(1.8, 5200, .175, .85)

def kazoe():
    """The one who counts: it never stops ticking."""
    s = Song(132, 40); P = [('C#3', MIN), ('A2', MAJ), ('F#2', MIN), ('G#2', MAJ), ('C#3', MIN), ('E3', MAJ), ('A2', MAJ), ('G#2', MAJ)]
    tune = "C#5:1 E5:1 D#5:.5 C#5:.5 G#5:1 A5:1.5 G#5:.5 E5:2 F#5:1 A5:1 G#5:.5 F#5:.5 C#5:1 D#5:2 C5:2 C#5:1 E5:1 G#5:.5 A5:.5 B5:1 G#5:1.5 F#5:.5 E5:2 A5:1 G#5:.5 F#5:.5 E5:1 F#5:1 G#5:3 C5:1"
    for b in range(40):
        r, iv = P[b % 8]; part = b // 8; n = chord(r, *iv)
        for i in range(4): s.add(tick(i % 2 == 1), b * 4 + i, .85, -.3 if i % 2 else .3, .35, 0)
        if part in (1, 2, 4):
            for i in range(8): s.add(tick(i % 2 == 0, 1), b * 4 + i / 2 + .25, .30, .5, .3, 0)
        a = [n[0] + 12, n[1] + 12, n[2] + 12, n[3] + 12, n[4] + 12, n[3] + 12, n[2] + 12, n[1] + 12]
        if part != 3: ostinato(s, harpsi, b, a, .5 if part == 0 else .25, .50 if part == 0 else .40, .25, .3, 5)
        if part: pad(s, strings, n[:4], b * 4, 4, .62); s.add(bass(n[0] - 12, 1.9 * s.b), b * 4, .6, 0, .05); s.add(bass(n[0] - 12, 1.9 * s.b), b * 4 + 2, .5, 0, .05)
        if part in (2, 4): ostinato(s, stab, b, [n[2], n[2], n[3], n[2], n[4], n[2], n[3], n[1]], .25, .36, -.35); pad(s, choir, n[1:], b * 4, 4, .7)
        lo = ['C#2', 'A1', 'F#1', 'G#1', 'C#2', 'E2', 'A1', 'G#1'][b % 8]
        if part in (2, 4): riff(s, b, f"{lo}:1.5 " + f"{lo}.:.5 " * 5, 12 if lo in ('F#1', 'G#1', 'A1') else 0, .72)
        if b % 4 == 0: s.add(bell('C#4' if b % 8 == 0 else 'G#3', 6), b * 4, .85, -.15, .7)
        if part == 3: s.add(koto(n[2] + 12, 2.5), b * 4, .7, .2, .6); s.add(koto(n[3] + 12, 2.5), b * 4 + 1.5, .6, -.2, .6); s.add(koto(n[4] + 12, 2.5), b * 4 + 3, .5, .1, .6)
    s.line(strings, tune, 32, 1.2, .1, .4); s.line(strings, tune, 64, 1.15, .1, .4, 12); s.line(harpsi, tune, 64, .6, -.2, .3, 12, 2); s.line(flute, tune, 96, .9, -.1, .6, 0); s.line(choir, tune, 128, .7, 0, .5, 0); s.line(lead, tune, 128, .75, .12, .3)
    drums(s, 8, 16, ["X...x...X...x.x.", "X...x...X.x.X.xx"], .8); drums(s, 24, 32, ["X...............", "x.......x......."], .8, 1.5); rock(s, 16, 24, .8); rock(s, 32, 40, .95)
    for b in (16, 32): s.add(swell(2.2), b * 4 - 2.2 / s.b, 1, 0, .3)
    return s.mix(2.3, 6000, .165)

def meridian():
    """The captain of the archers: quick, exact, and very high up."""
    s = Song(146, 40); P = [('F#3', MIN), ('D3', MAJ), ('A3', MAJ), ('E3', MAJ), ('F#3', MIN), ('D3', MAJ), ('B2', MIN), ('C#3', MAJ)]
    tune = "F#5:2 A5:1 G#5:1 F#5:3 E5:1 C#5:2 E5:1 A5:1 G#5:3 E5:1 F#5:2 A5:1 C#6:1 D6:3 C#6:1 B5:2 A5:1 B5:1 G#5:2 F5:2"; second = "C#6:3 B5:1 A5:3 F#5:1 E5:2 A5:2 B5:3 G#5:1 C#6:3 D6:1 F#6:3 E6:1 D6:2 C#6:1 B5:1 C#6:4"
    for b in range(40):
        r, iv = P[b % 8]; n = chord(r, *iv); part = b // 8
        arp = [n[2], n[3], n[4], n[2] + 12, n[4], n[3], n[2], n[4]]; ostinato(s, stab, b, arp, .25, .50 if part else .42, -.4, .3)
        if part in (1, 2, 4): ostinato(s, stab, b, [x + 12 for x in arp[::-1]], .25, .26, .45, .3)
        if part: pad(s, strings, n[:4], b * 4, 4, .6)
        if part in (2, 3, 4): pad(s, choir, n[1:], b * 4, 4, .75)
        if part in (1, 2, 4):
            g = {'F#3': 'F#2', 'D3': 'D2', 'A3': 'A2', 'E3': 'E2', 'B2': 'B2', 'C#3': 'C#3'}[r]; riff(s, b, f"{g}:1.5 {g}:1.5 {g}.:.5 {g}.:.5" if part != 1 else f"{g}.:.5 " * 8, 0, .75)
        if part == 3: s.add(bass(n[0] - 12, 3.8 * s.b), b * 4, .6, 0, .05); s.add(bell(n[2] + 12, 4), b * 4, .4, .3, .7)
        if part == 0 and b % 2 == 0: s.add(bell('F#5', 4), b * 4, .4, .3, .7)
    s.line(strings, tune, 32, 1.35, .1, .4); s.line(strings, second, 64, 1.2, .1, .4); s.line(choir, second, 64, .5, -.1, .5, -12); s.line(flute, tune, 96, .85, 0, .6); s.line(strings, second, 128, .95, .1, .4); s.line(lead, second, 128, .62, -.15, .3, -12); s.line(choir, second, 128, .55, 0, .5)
    drums(s, 4, 8, ["x...x...x...x...", "x...x...x.x.X.XX"], .8); rock(s, 8, 24, .9); drums(s, 24, 32, ["X.....X...X.....", "X.....X...X.xxxx"], .9, 1.2); rock(s, 32, 40, 1.0, ride=True)
    for b in (8, 32): s.add(swell(2), b * 4 - 2 / s.b, 1, 0, .3)
    return s.mix(2.4, 6500, .165)

def omoshi():
    """The one who holds it all up. Slow, because the chain is heavy."""
    s = Song(76, 24); R = ["C2:2 C2.:.5 C2.:.5 Db2:1", "C2:2 Eb2:1 Db2:1", "Ab2:2 G2:2", "C2:2.5 C2.:.5 G2:1"]; tune = "C4:3 Db4:1 Eb4:3 C4:1 Ab4:2 G4:2 C4:4 C5:3 Bb4:1 Ab4:2 G4:1 F4:1 Eb4:2 Db4:2 C4:4"
    for b in range(24):
        r = ['C3', 'C3', 'Ab2', 'G2'][b % 4]; iv = MAJ if r != 'C3' else MIN; part = b // 8
        if b >= 4: riff(s, b, R[b % 4], 0, 1.05)
        pad(s, choir, chord(r, *iv)[:3], b * 4, 4, .85 if b >= 4 else .6, v='oh'); 
        if b >= 8: pad(s, strings, chord(r, *iv), b * 4, 4, .70, dark=1700)
        s.add(taiko(2.0, 2.2), b * 4, 1.0, 0, .5); s.add(taiko(2.0, 2.2, 1), b * 4 + 2.5, .7, 0, .5); s.add(chain(1.4, b % 4), b * 4 + (3 if b % 2 else 1), .60, .5 if b % 2 else -.5, .5)
        if part == 2: ostinato(s, stab, b, chord(r, 12, 12, 15 if iv is MIN else 16, 12, 19, 12, 13 if r == 'C3' else 14, 12), .25, .42, .3)
        if b % 4 == 0: s.add(bell('C3', 7), b * 4, .8, .1, .7)
    s.line(strings, tune, 32, 1.4, .1, .5, 12); s.line(choir, tune, 32, .8, 0, .5, 0); s.line(lead, tune, 64, .75, .1, .4, 12); s.line(strings, tune, 64, .9, -.1, .5, 12); s.line(choir, tune, 64, .7, 0, .5, 12, )
    drums(s, 8, 24, ["....x...x.....xx"], .7, 1.1); rock(s, 16, 24, .85, half=True); s.add(swell(3), 64 - 3 / s.b, 1, 0, .3); s.add(crash(), 32, .6, 0, .4)
    return s.mix(3.4, 4200, .165)

def toi():
    """What was sitting on the throne. It begins as a hymn."""
    s = Song(140, 56); P = [('D3', MIN), ('Bb2', MAJ), ('F3', MAJ), ('C3', MAJ), ('D3', MIN), ('Bb2', MAJ), ('G2', MIN), ('A2', MAJ)]; Q = [('G3', MAJ), ('A3', MAJ), ('B2', MIN), ('F#3', MIN), ('G3', MAJ), ('A3', MAJ), ('D3', MAJ), ('A2', MAJ)]
    hymn = "D5:2 E5:1 F5:1 D5:2 Bb4:2 C5:2 A5:1 G5:1 E5:4 F5:2 G5:1 A5:1 Bb5:2 A5:1 F5:1 G5:2 F5:1 D5:1 E5:2 C#5:2"; war = "D5:1.5 E5:.5 F5:1 A5:1 Bb5:1.5 A5:.5 F5:2 A5:1.5 G5:.5 F5:1 C5:1 E5:4 D5:1.5 E5:.5 F5:1 A5:1 D6:1.5 C6:.5 Bb5:2 G5:1 Bb5:1 D6:1 G5:1 C#6:2 A5:2"; dawn = "B5:2 A5:1 G5:1 A5:2 E5:2 F#5:2 D6:1 C#6:1 A5:4 B5:2 D6:1 G5:1 E6:2 C#6:1 A5:1 F#6:4 E6:2 C#6:2"
    for b in range(56):
        part = b // 8; r, iv = (Q if part == 5 else P)[b % 8]; n = chord(r, *iv); lo = {'D3': 'D2', 'Bb2': 'Bb2', 'F3': 'F2', 'C3': 'C2', 'G2': 'G2', 'A2': 'A2', 'G3': 'G2', 'A3': 'A2', 'B2': 'B2', 'F#3': 'F#2'}[r]
        if part in (0, 1, 3, 6): pad(s, organ, [n[0] - 12] + n[:4], b * 4, 4, .85 if part in (0, 3) else .6)
        if part: pad(s, choir, n[1:], b * 4, 4, .75 if part != 3 else .95)
        if part in (2, 4, 5): pad(s, strings, n, b * 4, 4, .7)
        if part in (1,): riff(s, b, f"{lo}.:.5 " * 8, 0, .75)
        if part in (2, 4): riff(s, b, f"{lo}:1 {lo}.:.25 {lo}.:.25 {lo}.:.5 {lo}:1 {lo}.:.5 {lo}.:.5", 0, .85)
        if part == 5: riff(s, b, f"{lo}:2 {lo}:1.5 {lo}.:.5", 0, .8)
        if part in (2, 4, 5): ostinato(s, stab, b, [n[2] + 12, n[3], n[4], n[3]], .25, .34, .4)
        if part == 6: s.add(bell(n[2] + 12, 5), b * 4, .5, .3, .8); s.add(bell(n[4] + 12, 5), b * 4 + 2, .35, -.3, .8)
        if b % 8 == 0: s.add(bell('D3', 7), b * 4, .9, 0, .7)
    s.line(organ, hymn, 0, .7, 0, .6); s.line(choir, hymn, 0, .55, 0, .6); s.line(strings, war, 64, .95, .1, .4, 0); s.line(lead, war, 64, .55, -.1, .3); s.line(choir, hymn, 96, .95, 0, .6); s.line(lead, war, 128, .85, .1, .3); s.line(strings, war, 128, .8, -.1, .4, 12); s.line(strings, dawn, 160, 1.0, .1, .5); s.line(lead, dawn, 160, .55, -.1, .3); s.line(choir, dawn, 160, .75, 0, .5); s.line(flute, hymn, 192, .9, -.1, .7)
    s.line(shamisen, "D4:.5 D4:.5 A4:.5 D4:.5 F4:.5 E4:.5 D4:1 " * 4, 32, 1.35, .25, .3, hold=1.6); drums(s, 8, 16, ["X..x..x.X..x..x.", "X..x..x.X.X.XxXx"], .9); rock(s, 8, 24, .95); drums(s, 24, 32, ["X...............", "X.......x..x..x."], 1.0, 1.7); rock(s, 32, 48, 1.0, ride=True); drums(s, 32, 48, ["X.......X......."], .6, 1.5)
    for b in (8, 16, 32, 40): s.add(swell(2.4), b * 4 - 2.4 / s.b, 1, 0, .3)
    return s.mix(3.0, 5600, .172)

def the_line():
    """Holding the gate: the squads' own tune."""
    s = Song(160, 40); P = ['A2', 'F2', 'G2', 'A2', 'A2', 'F2', 'G2', 'E2']; sha = "A4:.5 A4:.25 A4:.25 C5:.5 A4:.5 D5:.5 C5:.5 A4:.5 G4:.5 A4:.5 A4:.25 A4:.25 E5:.5 D5:.5 C5:.5 D5:.5 A4:1 "
    tune = "A5:1.5 G5:.5 E5:1 D5:1 F5:1.5 E5:.5 C5:2 D5:1 E5:1 G5:1 B5:1 A5:4 A5:1.5 G5:.5 A5:1 C6:1 A5:1.5 G5:.5 F5:2 G5:1 F5:1 E5:1 D5:1 E5:4"
    for b in range(40):
        part = b // 8; g = P[b % 8]; iv = MIN if g in ('A2', 'E2') else MAJ; n = chord(g, *iv)
        if part in (1, 3): riff(s, b, f"{g}.:.5 {g}.:.25 {g}.:.25 {g}.:.5 {g}:.5 {g}.:.5 {g}.:.25 {g}.:.25 {g}.:.5 {g}:.5", 0, .85)
        if part in (2, 4): riff(s, b, f"{g}:1.5 {g}.:.5 {g}:1.5 {g}.:.5", 0, .85)
        if part >= 2: pad(s, strings, [x + 12 for x in n[:4]], b * 4, 4, .6)
        if part == 4: pad(s, choir, [x + 12 for x in n[1:4]], b * 4, 4, .75)
    s.line(shamisen, sha * 8, 0, .85, .15, .25, hold=1.6); s.line(shamisen, sha * 4, 32, 1.3, .15, .25, hold=1.6); s.line(shamisen, sha * 4, 96, .6, -.3, .25, hold=1.6); s.line(flute, tune, 64, .95, .1, .45); s.line(lead, tune, 64, .4, -.2, .3, -12); s.line(flute, "A5:6 G5:1 E5:1 D5:4 E5:4 G5:6 A5:1 G5:1 E5:8", 96, .75, .1, .6); s.line(lead, tune, 128, .8, .1, .3); s.line(strings, tune, 128, .8, -.1, .4); s.line(flute, tune, 128, .45, .3, .5, 12)
    drums(s, 0, 8, ["X..xX.x.X..xX.x.", "X..xX.x.XxXxXXXX"], 1.0); rock(s, 8, 40, .95); drums(s, 8, 40, ["X.......X.....x."], .6, 1.4)
    for b in (8, 16, 32): s.add(swell(1.8), b * 4 - 1.8 / s.b, .9, 0, .3)
    return s.mix(1.7, 5600, .172, .85)

def within():
    """The other one, who has your face."""
    s = Song(126, 32); P = [('B2', MIN), ('G2', MAJ), ('E3', MIN), ('F#2', MAJ)]; tune = "B5:1 A#5:1 F#5:2 G5:1 F#5:1 D5:2 E5:1 G5:1 B5:1 G5:1 A#5:4 B5:1 C#6:1 D6:2 B5:1 G5:1 D5:2 E5:1 F#5:1 G5:1 E5:1 F#5:4"
    rev = lambda n, d: bell(n, d, .5)[::-1].copy()
    for b in range(32):
        r, iv = P[b % 4]; n = chord(r, *iv); part = b // 8
        s.add(rev(n[3] + 12, 4 * s.b), b * 4, .6, -.4 if b % 2 else .4, .6); s.add(box(n[2] + 24, 2), b * 4 + 1, .4, .3, .7); s.add(box(n[3] + 24, 2), b * 4 + 2.5, .35, -.3, .7)
        if part: g = {'B2': 'B2', 'G2': 'G2', 'E3': 'E2', 'F#2': 'F#2'}[r]; riff(s, b, (f"{g}.:.5 {g}.:.5 {g}:1 {g}.:.5 {g}.:.5 {g}.:.5 {g}:.5" if part != 3 else f"{g}:1.5 {g}:1.5 {g}:1"), 0, .82); pad(s, strings, n[:4], b * 4, 4, .55)
        if part in (0, 3): pad(s, choir, n[1:], b * 4, 4, .8, v='oo' if part == 0 else 'ah')
        if part >= 2: ostinato(s, stab, b, [n[2] + 12, n[3], n[4], n[3] + 12], .25, .30, .4)
    s.line(strings, tune, 32, 1.15, .15, .4, 0); s.line(lead, tune, 64, .8, .1, .3); s.line(choir, tune, 96, .75, 0, .5, 0); s.line(strings, tune, 96, .8, -.1, .4, 0); s.line(box, tune, 0, .95, 0, .8, 0, 3)
    drums(s, 0, 8, ["X.x.............", "X.x.......x....."], .8, 1.4); rock(s, 8, 16, .85, half=True); rock(s, 16, 32, .95); s.add(swell(2.2), 32 - 2.2 / s.b, 1, 0, .3)
    return s.mix(3.0, 4800, .165)

def the_opening():
    """The sky, coming open: a bell that shouldn't be up there, and then all of them at once."""
    s = Song(138, 40); P = ['E2', 'E2', 'F2', 'E2', 'E2', 'G2', 'F2', 'D#2']; Q = [MIN, MIN, MAJ, MIN, MIN, DIM, MAJ, DIM]
    call = "B5:3 C6:1 B5:2 F5:2 E5:4 -:4 B5:3 C6:1 D#6:2 C6:2 B5:8"; tune = "E5:2 F5:1 E5:1 B5:3 A5:1 C6:2 B5:1 A5:1 B5:4 E6:2 D6:1 C6:1 B5:2 G5:2 A5:1 G5:1 F5:2 D#5:4"
    for b in range(40):
        r, iv, part = P[b % 8], Q[b % 8], b // 8; n = chord(r, *iv)
        if b % 2 == 0: s.add(bell('E3' if b % 4 == 0 else 'F3', 6, 1.2), b * 4, .50 if part in (0, 3) else .34, 0, .7)
        s.add(bass(midi(r) - 12 if midi(r) > 40 else midi(r), 3.9 * s.b), b * 4, .5, 0, .05)
        if part in (0, 3): pad(s, choir, [x + 12 for x in n[:4]], b * 4, 4, .8, v='oo' if part == 0 else 'ah')
        if part in (1, 2, 4): ostinato(s, stab, b, [n[0] + 12, n[0] + 12, n[1] + 12, n[0] + 12, n[0] + 13, n[0] + 12, n[1] + 12, n[3] + 12], .5, .44, -.3)
        if part in (1, 2, 4): riff(s, b, f"{r}.:.5 {r}.:.25 {r}.:.25 {r}:1 {r}.:.5 {r}.:.5 {r}:1" if b % 2 == 0 else f"{r}.:.5 {r}.:.25 {r}.:.25 {r}.:.5 {r}.:.5 {r}:2", 0, .86)
        if part in (2, 4): pad(s, strings, [x + 12 for x in n[1:4]], b * 4, 4, .62); pad(s, choir, [x + 12 for x in n[1:4]], b * 4, 4, .72)
    s.line(bell, call, 0, .55, .3, .8, hold=3); s.line(bell, call, 96, .5, -.3, .8, hold=3); s.line(shamisen, tune, 32, 1.15, .2, .3, hold=1.6)
    s.line(strings, tune, 64, 1.0, .1, .4); s.line(lead, tune, 64, .55, -.15, .3); s.line(strings, tune, 128, 1.0, .1, .4); s.line(lead, tune, 128, .75, -.1, .3); s.line(choir, tune, 128, .7, 0, .5)
    drums(s, 0, 8, ["X.......x.......", "X.......x...x.x."], .8, 1.5); drums(s, 8, 40, ["X..x..X.x..x..X."], .7, 1.3); rock(s, 8, 24, .9); rock(s, 32, 40, 1.0, ride=True)
    for b in (8, 16, 32): s.add(swell(2.2), b * 4 - 2.2 / s.b, 1, 0, .3); s.add(crash(), b * 4, .5, .2, .4)
    return s.mix(3.0, 5000, .168)

def seireitei():
    """The safe town."""
    s = Song(72, 24); P = [('D3', (0, 7, 14)), ('B2', (0, 7, 15)), ('G2', (0, 7, 14)), ('A2', (0, 7, 14))]
    a = "D5:1 E5:.5 F#5:.5 A5:2 B5:1 A5:.5 F#5:.5 E5:2 D5:1 B4:.5 D5:.5 E5:2 F#5:.5 E5:.5 D5:1 E5:2"; f = "-:2 A5:2 B5:1 D6:1 B5:2 A5:3 F#5:1 E5:4 -:1 F#5:1 A5:2 B5:3 A5:1 F#5:1 E5:1 D5:2 D5:4"
    for b in range(24):
        r, iv = P[b % 4]; n = chord(r, *iv); 
        for i, x in enumerate([n[0], n[1], n[2], n[1] + 12]): s.add(koto(x, 3), b * 4 + i, .80 - .08 * i, -.3 + .2 * i, .5, .02)
        if b % 2 == 0: pad(s, strings, n, b * 4, 8, .30, a=1.2, r=1.2, dark=1500)
        if b % 8 == 7: 
            for i, x in enumerate(('D5', 'E5', 'F#5', 'A5', 'B5', 'D6')): s.add(koto(x, 2.5), b * 4 + 2 + i * .16, .7, -.3 + i * .1, .6)
        if b % 4 == 0: s.add(bell('D5', 5, .5), b * 4, .16, .4, .9)
    s.line(koto, a, 0, 1.5, .15, .5, 0, 3); s.line(koto, a, 64, 1.3, .15, .5, 0, 3); s.line(flute, f, 32, .30, -.15, .9); s.line(flute, f, 64, .26, -.15, .9); s.line(koto, a, 48, .5, .3, .6, 0, 3)
    return s.mix(3.2, 5000, .095)

def white_desert():
    """Hueco Mundo: mostly nothing."""
    s = Song(60, 20); 
    for i, (r, v) in enumerate((('A2', (0, 7, 14)), ('F2', (0, 7, 16)), ('G2', (0, 7, 12)), ('A2', (0, 7, 15)), ('E2', (0, 7, 14)))):
        pad(s, strings, chord(r, *v), i * 16, 17, .5, a=4, r=4, dark=900); pad(s, choir, [x + 12 for x in chord(r, *v)[:2]], i * 16 + 4, 11, .35, v='oo', a=3, r=3)
    w = lp(np.concatenate([noise(s.n)] * 1), 700); w = bp(w, 180, 700) * (.55 + .45 * np.sin(2 * np.pi * 3 * np.arange(s.n) / s.n)) ; s.add(w, 0, .22 / max(1e-6, w.std()) * .12, 0, .3, 0)
    for t, n in ((3, 'E5'), (4.5, 'A5'), (19, 'C6'), (22, 'G5'), (37, 'D5'), (39, 'B5'), (52, 'E5'), (53.5, 'C6'), (68, 'B4'), (71, 'E5')): s.add(box(n, 3), t, .5, (-1) ** int(t) * .4, 1.0)
    s.line(flute, "A4:3 C5:1 B4:4", 28, .45, -.2, .9); s.line(flute, "E5:3 D5:1 A4:5", 60, .45, .2, .9); s.add(taiko(2.2, 2.5), 0, .5, 0, .9); s.add(taiko(2.2, 2.5), 48, .4, 0, .9)
    return s.mix(4.5, 3600, .085)

def hitotsu():
    """A crowd, walking in step, and all of it him."""
    s = Song(116, 40); P = [('E3', MIN), ('C3', MAJ), ('A2', MIN), ('B2', MAJ), ('E3', MIN), ('G3', MAJ), ('F3', MAJ), ('B2', MAJ)]
    tune = "E4:3 F4:1 E4:2 B3:2 C4:3 D4:1 C4:2 A3:2 E4:2 G4:2 A4:3 G4:1 F4:2 E4:2 D#4:4"; second = "B4:3 C5:1 B4:2 G4:2 C5:3 E5:1 D5:4 E5:2 D5:1 C5:1 B4:4 A4:2 C5:2 B4:4"
    for b in range(40):
        r, iv = P[b % 8]; n = chord(r, *iv); part = b // 8
        for k in range(4): s.add(taiko(1.5, 1.2, k % 3), b * 4 + k, .62 if k % 2 == 0 else .40, -.25 + .5 * (k % 2), .35)                 # feet
        if part != 3: pad(s, choir, n[:3], b * 4, 4, .8 if part else .55, v='oh')
        if part in (1, 2, 4): g = {'E3': 'E2', 'C3': 'C2', 'A2': 'A2', 'B2': 'B2', 'G3': 'G2', 'F3': 'F2'}[r]; riff(s, b, f"{g}:1 {g}.:.5 {g}.:.5 {g}:1 {g}.:.5 {g}.:.5" if b % 2 == 0 else f"{g}.:.5 " * 6 + f"{g}:1", 0, .95)
        if part in (2, 4): ostinato(s, stab, b, [n[2], n[2] + 1 if b % 4 == 3 else n[3], n[2], n[4]] * 2, .25, .40, .3, .3)
        if part == 3: pad(s, strings, n[:4], b * 4, 4, .7, dark=1500); s.add(bell(n[2] + 12, 5), b * 4 + (b % 3), .42, .4 - .4 * (b % 3), .8)
        if b % 8 == 7: s.add(swell(2), b * 4 + 4 - 2 / s.b, .8, 0, .3)
    s.line(choir, tune, 32, .9, 0, .5, 0); s.line(lead, tune, 64, .8, .1, .4, 12); s.line(strings, tune, 64, 1.0, -.1, .5, 12); s.line(choir, second, 64, .6, 0, .5, 0); s.line(flute, tune, 96, .8, -.1, .8, 12); s.line(strings, second, 128, 1.2, .1, .4, 0); s.line(lead, second, 128, .7, -.1, .4, 0); s.line(choir, tune, 128, .8, 0, .5, 12)
    rock(s, 8, 24, .85, half=True); rock(s, 32, 40, .95, ride=True); drums(s, 24, 32, ["X...x...X...x.x."], .7, 1.2)
    return s.mix(3.0, 5200, .165)

def kudaki():
    """A child's tune on a broken box, and what he did with it."""
    s = Song(136, 48); P = [('D3', MIN), ('A2', MIN), ('Bb2', MAJ), ('F3', MAJ), ('G2', MIN), ('D3', MIN), ('E3', DIM), ('A2', MAJ)]
    tune = "D5:1 F5:1 A5:2 G5:1 F5:1 E5:2 F5:1 D5:1 Bb4:2 C5:1 D5:1 A4:2 Bb4:1 D5:1 G5:2 F5:1 E5:1 D5:2 E5:1 G5:1 Bb5:2 A5:1 G5:1 C#5:2"; low = "D4:4 E4:3 C4:1 D4:4 C4:2 A3:2 Bb3:4 A3:2 D4:2 G4:3 F4:1 E4:4"
    for b in range(48):
        r, iv = P[b % 8]; n = chord(r, *iv); part = b // 8
        if part in (0, 3): pad(s, choir, [x + 12 for x in n[:2]], b * 4, 4, .45, v='oo'); s.add(box(n[2] + 12, 2.5), b * 4 + 1.5, .30, .5, .8)
        else: pad(s, strings, n[:4], b * 4, 4, .62); ostinato(s, stab, b, [n[2], n[3], n[4], n[3], n[2] + 12, n[4], n[3], n[4]], .5 if part == 1 else .25, .40, -.35, .3)
        if part in (2, 4, 5): g = {'D3': 'D2', 'A2': 'A2', 'Bb2': 'Bb2', 'F3': 'F2', 'G2': 'G2', 'E3': 'E2'}[r]; riff(s, b, f"{g}:1.5 {g}.:.5 {g}.:.5 {g}:1.5", 0, .85); pad(s, choir, n[1:], b * 4, 4, .7)
        if b % 4 == 2: s.add(chain(1.3, b % 3), b * 4 + 2, .38, .5 if b % 8 == 2 else -.5, .6)
        if b % 8 == 0: s.add(bell(n[0] + 12, 6), b * 4, .55, 0, .8)
    for at, g in ((0, .8), (96, .9)): s.line(box, tune, at, g, .1, .9)
    s.line(strings, low, 32, 1.1, 0, .5, 0); s.line(box, tune, 32, .5, .2, .7); s.line(strings, tune, 64, 1.15, .1, .4); s.line(lead, low, 64, .7, -.1, .4, 12); s.line(flute, low, 96, .6, -.2, .8, 12)
    s.line(strings, tune, 128, 1.0, .1, .4); s.line(lead, tune, 128, .6, -.1, .4); s.line(choir, low, 128, .8, 0, .5, 12); s.line(strings, low, 160, 1.2, 0, .4, 12); s.line(lead, tune, 160, .7, .1, .4); s.line(box, tune, 160, .45, .3, .7)
    drums(s, 8, 16, ["X..x..X.x..x..X."], .7); rock(s, 16, 24, .9); rock(s, 32, 48, .95, ride=True)
    for b in (16, 32): s.add(swell(2.5), b * 4 - 2.5 / s.b, 1, 0, .3)
    return s.mix(2.6, 5600, .165)

SONGS = [grand_fisher, shirotsuno, kazoe, meridian, omoshi, toi, the_line, within, seireitei, white_desert, the_opening, hitotsu, kudaki]
def write(path, x, q=4):
    os.makedirs(os.path.dirname(path), exist_ok=True); x = np.atleast_2d(x)
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(SR), '-ac', str(x.shape[0]), '-i', '-', '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact', '-c:a', 'libvorbis', '-q:a', str(q), path], input=x.T.astype('<f4').tobytes(), check=True)
if __name__ == '__main__':
    out = os.path.join(sys.argv[1], 'assets/ssbleach/sounds/music')
    for i, f in enumerate(SONGS):
        if len(sys.argv) > 2 and f.__name__ not in sys.argv[2:]: continue
        synth.seed(100 + i)
        for g in list(vars(synth).values()):
            if hasattr(g, 'cache_clear'): g.cache_clear()
        x = f(); write(os.path.join(out, f.__name__ + '.ogg'), x); print(f"{f.__name__}: {x.shape[1] / SR:.0f} s, peak {np.abs(x).max():.2f}, level {20 * np.log10(np.sqrt((x ** 2).mean())):.1f} dB, seam {np.abs(x[:, 0] - x[:, -1]).max():.3f}", flush=True)
