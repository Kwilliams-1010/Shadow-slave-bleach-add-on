"""The add-on's own sounds. python3 tools/sfx.py <resources>. Also writes sounds.json, with the music in it."""
import sys, os, json
import numpy as np
import synth
from synth import *
from music import write, SONGS
def sweep(d, a, b, q=1.0): t = T(d); return np.cumsum(a * (b / a) ** ((t / d) ** q)) / SR
def tail(x, d=1.2, wet=.35, dark=5000):
    """A room, in one ear."""
    x = np.asarray(x, np.float32); ir = space(d, dark)[0]; n = len(x) + len(ir); F = 2 ** int(np.ceil(np.log2(n))); w = np.fft.irfft(np.fft.rfft(x, F) * np.fft.rfft(ir, F))[:n]; o = np.zeros(n); o[:len(x)] = x; return (o + wet * w).astype(np.float32)
def mixd(*p):
    """(sound, when, how loud)"""
    n = max(int(w * SR) + len(x) for x, w, g in p); o = np.zeros(n, np.float32)
    for x, w, g in p: k = int(w * SR); o[k:k + len(x)] += x * g
    return o
def whoosh(d, lo, hi, at=.4, width=.6, sharp=5):
    """Air going past: a band of noise that goes up and comes down."""
    n = int(d * SR); t = np.arange(n) / n; x = noise(n); o = np.zeros(n, np.float32); e = np.exp(-((t - at) * sharp) ** 2)
    for k in range(12):
        c = lo * (hi / lo) ** (k / 11); m = np.exp(-(((np.log(c / lo) / np.log(hi / lo)) - np.exp(-((t - at) * 3.2) ** 2)) / width * 2.2) ** 2); o += bp(x, c * .82, c * 1.22, 1) * m
    return norm(o * e * np.clip((1 - t) * 14, 0, 1))
def ring(f, d, g=((1, 1, 5), (2.76, .6, 7), (5.4, .4, 10), (8.9, .2, 16))):
    t = T(d); return sum(a * np.sin(2 * np.pi * f * k * t + k) * np.exp(-t * q) for k, a, q in g if f * k < 18000).astype(np.float32)
def growl(d, f, rough=28, form=((420, 140, 1), (900, 200, .7), (2300, 500, .3)), bend=(1.0, 1.25, .7), breath=.3):
    """A throat that isn't a person's."""
    n = int(d * SR); t = np.arange(n) / n; b = np.interp(t, (0, .35, 1), bend); jit = lp(noise(n), 25) ; jit /= jit.std() + 1e-9; fr = f * b * (1 + .035 * jit); s = saw(np.cumsum(fr) / SR, f / SR * 1.4) + .7 * saw(np.cumsum(fr * .502) / SR, f / SR)
    am = 1 + .75 * np.sin(2 * np.pi * np.cumsum(rough * (1 + .15 * jit)) / SR); x = s * am + breath * noise(n) * 1.6; mouth = np.sin(np.pi * np.clip(t * 1.05, 0, 1)) ** .5
    o = sum(g * bp(x, max(40, c - w), c + w, 1) for c, w, g in form) + .35 * lp(x, 220); o = np.tanh(2.2 * norm(o)) * mouth; return norm(o * env(n, .03, .12 * d))
def boom(d=1.6, f=48, n=.7): t = T(d); return norm(np.tanh(2 * (np.sin(2 * np.pi * np.cumsum(f * (1 + 2.2 * np.exp(-t * 26))) / SR) * np.exp(-t * 3.2) + n * lp(noise(len(t)), 900) * np.exp(-t * 6) + .4 * n * bp(noise(len(t)), 900, 5000) * np.exp(-t * 22))))
def shards(d, n, lo, hi, q=30, late=1.6):
    o = np.zeros(int(d * SR) + SR // 2, np.float32)
    for _ in range(n): f = synth._r.uniform(lo, hi); k = int(synth._r.random() ** late * d * SR); h = ring(f, .3, ((1, 1, q), (1.63, .6, q * 1.4), (2.41, .4, q * 2))); o[k:k + len(h)] += h * synth._r.uniform(.2, 1)
    return norm(o)
def crackle(d, n, lo=800, hi=9000):
    o = np.zeros(int(d * SR) + 4000, np.float32)
    for _ in range(n): k = int(synth._r.random() * d * SR); m = synth._r.integers(60, 900); o[k:k + m] += noise(m) * np.exp(-np.arange(m) / m * 6) * synth._r.random() ** 2
    return norm(bp(o, lo, hi))
def rise(d, notes, v='ah'): c = sum(choir(n, d, v, a=d * .8, r=.25).mean(0) for n in notes); return norm(c)
# ---- one function for each sound; the number is how many of it there are
def slash(i): return norm(mixd((whoosh(.34 + .03 * i, 500 + 90 * i, 6800 - 500 * i, .32), 0, 1), (ring(2300 + 260 * i, .5), .05, .13), (ring(3650 - 170 * i, .4), .06, .07)))
def slash_heavy(i): return norm(mixd((whoosh(.62, 130, 2600 - 300 * i, .38), 0, 1), (whoosh(.4, 700, 5200, .5), .06, .4), (boom(.7, 60, .3), .16, .5), (ring(880 + 90 * i, .9), .1, .15)))
def cut(i): t = T(.3); return norm(mixd((bp(noise(len(t)), 1500, 9000) * np.exp(-t * 34), 0, 1), (lp(noise(len(t)), 700) * np.exp(-t * 22), .008, 1.6), (ring(2800 + 300 * i, .35), 0, .25), (whoosh(.2, 900, 5000), 0, .4)))
def flash_step(i): return norm(tail(mixd((whoosh(.16, 900, 8800, .7, sharp=4), 0, 1), (boom(.35, 95, .5), .10, .55), (whoosh(.3, 300, 4200 + 500 * i, .15, sharp=6), .12, .7)), .6, .25))
def clash(i): return norm(mixd((ring(1850 + 210 * i, 1.4, ((1, 1, 4), (1.51, .8, 5), (2.76, .8, 6), (4.1, .5, 9), (6.3, .4, 14))), 0, .6), (hp(noise(2600), 2500) * np.exp(-np.arange(2600) / 420), 0, .7)))
def draw_steel(i): n = int(.7 * SR); t = np.arange(n) / n; x = bp(noise(n), 2600, 9000) * (.3 + t) * (1 + .5 * np.sin(2 * np.pi * 95 * t)); return norm(mixd((x * env(n, .05, .06), 0, .35), (ring(2480, 1.6), .62, .6), (ring(3720, 1.3), .63, .3)))
def shikai(i): return norm(tail(mixd((whoosh(.36, 260, 5200, .45, sharp=4), 0, .8), (boom(1.3, 55), .10, 1), (ring(1174, 2.2), .11, .45), (ring(1760, 2.0), .13, .3), (norm(sweepring(.5, 1320, 440))[::-1], .1, .2), (shards(.7, 16, 2500, 7000), .12, .22)), 1.8, .4))
def sweepring(d, a, b): p = sweep(d, a, b); return (np.sin(2 * np.pi * p) + .5 * np.sin(2 * np.pi * 2.01 * p) + .3 * np.sin(2 * np.pi * 3.02 * p)) * (T(d) / d) ** 2
def bankai(i): return norm(tail(mixd((boom(2.6, 38, 1.0), 0, 1.25), (bell('D3', 4), 0, 2.4), (crash(2.4), 0, .8), (choirhit(), 0, .8), (taiko(1.6), .42, .55), (taiko(1.6), .62, .5), (taiko(1.9), .84, .8)), 2.8, .45))
def bankai_rise(i): return norm(tail(mixd((rise(1.7, ('D3', 'A3', 'D4', 'F4')), 0, .75), (whoosh(1.9, 70, 1700, .88, sharp=2.2), 0, .7), (taiko(1.6), 0, .5), (taiko(1.6), .55, .6), (taiko(1.6), 1.0, .7), (taiko(1.6), 1.3, .8), (taiko(1.6), 1.55, .9)), .7, .3))
def choirhit(): return norm(sum(choir(n, 1.4, 'ah', a=.02, r=.9).mean(0) for n in ('D3', 'A3', 'D4', 'F4', 'A4')))
def ultimate(i): return norm(tail(mixd((boom(3.2, 32, 1.2), 0, 1.5), (choirhit(), 0, 1.1), (crash(2.6), 0, .9), (bell('D3', 5), 0, 2.4), (bell('D2', 5), .02, 1.6), (rise(2.6, ('D2', 'D3', 'A3', 'D4', 'F4')), .5, .8), (boom(1.2, 44), .9, .6), (boom(1.2, 46), 1.7, .65), (boom(1.2, 50), 2.3, .7), (boom(2.4, 36, 1.0), 3.0, 1.1), (choirhit(), 3.0, .9)), 3.0, .45))
def last_blow(i): return norm(tail(mixd((boom(3.0, 30, 1.3), 0, 1.5), (boom(1.5, 70, 1.0), .06, .7), (crackle(1.8, 240, 200, 4000), .02, .5), (crash(2.6), 0, .7)), 3.0, .5, 3800))
def wave(i): n = int(1.1 * SR); t = T(1.1); hum = saw(np.cumsum(88 * (1 + .5 * np.exp(-t * 5))) / SR, .004) ; hum = lp(np.tanh(2 * hum), 1500) * np.exp(-t * 3.2); return norm(tail(mixd((whoosh(.8, 150, 4600, .22, sharp=3), 0, 1), (hum, .05, .7), (boom(.9, 58, .6), .06, .8), (ring(1400 + 80 * i, .8), .05, .12)), 1.0, .3))
def cero_charge(i): d = 1.4; t = T(d); p = sweep(d, 70, 420, 1.6); x = np.tanh(2.5 * (np.sin(2 * np.pi * p) + .6 * np.sin(2 * np.pi * 1.503 * p) + .4 * np.sin(2 * np.pi * 2.99 * p))) * (t / d) ** 1.2 * (1 + .4 * np.sin(2 * np.pi * np.cumsum(9 + 30 * t / d) / SR)); return norm(mixd((x * env(len(t), .05, .02), 0, .8), (crackle(d, 160, 2500, 11000) , 0, .30), (whoosh(d, 200, 5200, .95, sharp=1.8), 0, .5)))
def cero(i): d = 1.5; t = T(d); x = np.tanh(3 * (saw(np.cumsum(62 * (1 + 1.4 * np.exp(-t * 14))) / SR, .004) + saw(np.cumsum(93.5 * (1 + 1.2 * np.exp(-t * 14))) / SR, .005) + .8 * noise(len(t)))) ; x = lp(x, 3400) * (1 + .3 * np.sin(2 * np.pi * 37 * t)) * np.exp(-t * 2.0); return norm(tail(mixd((x * env(len(t), .004, .5), 0, .9), (boom(1.6, 42, 1.0), 0, 1.1), (crackle(1.2, 200, 1500, 9000), 0, .4)), 1.8, .4))
def hollow_voice(i): return norm(tail(growl((1.1, 1.5, .9, 1.3)[i], (82, 66, 98, 74)[i], (24, 19, 31, 27)[i], bend=((1, 1.2, .8), (1.1, .9, .7), (.9, 1.35, 1), (1, 1.05, .6))[i]), 1.4, .3, 3000))
def hollow_hurt(i): return norm(tail(growl(.42 + .06 * i, 150 + 24 * i, 38, ((700, 220, 1), (1500, 320, .8), (2900, 600, .4)), (1.25, 1.1, .7), .5), .7, .2))
def hollow_death(i): return norm(tail(mixd((growl(1.8, 118 + 20 * i, 26, ((560, 180, 1), (1250, 300, .7), (2600, 600, .35)), (1.35, 1.0, .35), .5), 0, 1), (shards(.5, 26, 900, 3400, 40), .9, .4), (whoosh(1.0, 200, 2600, .3), 1.0, .3)), 2.0, .4, 3600))
def hollow_roar(i): return norm(tail(mixd((growl(2.3, 74 - 8 * i, 21, ((480, 200, 1), (1080, 300, .9), (2500, 700, .4)), (.8, 1.3, .7), .6), 0, 1), (growl(2.2, 111 - 12 * i, 33, bend=(.8, 1.25, .75)), .03, .55), (lp(noise(int(2 * SR)), 160) * env(int(2 * SR), .3, 1), .1, 1.6)), 2.4, .45, 3400))
def giant_voice(i): return norm(tail(growl(3.0, 38 + 5 * i, 13, ((210, 90, 1), (480, 130, .7), (1100, 260, .25)), (1, 1.12, .8), .35), 3.4, .55, 2000))
def winged_voice(i): d = .75; t = T(d); jit = lp(noise(len(t)), 60); jit /= jit.std(); p = np.cumsum(np.interp(t / d, (0, .2, 1), (900 + 90 * i, 1650 + 140 * i, 780)) * (1 + .04 * jit)) / SR; x = np.tanh(2.5 * (np.sin(2 * np.pi * p) + .6 * np.sin(2 * np.pi * 1.5 * p)) * (1 + .7 * np.sin(2 * np.pi * 71 * t))) + .5 * bp(noise(len(t)), 1800, 6000); return norm(tail(bp(x, 600, 8000) * env(len(t), .03, .35), 1.5, .4))
def mask_crack(i): return norm(mixd((bp(noise(int(.12 * SR)), 900, 6500) * np.exp(-T(.12) * 55), 0, 1), (shards(.35, 22, 1200, 4800, 55), .01, .7), (ring(620 + 70 * i, .3, ((1, 1, 26), (1.8, .7, 34))), 0, .5)))
def mask_on(i): return norm(tail(mixd((shards(.55, 30, 900, 3600, 48, .7), 0, .5), (growl(1.1, 92, 30, bend=(.8, 1.3, .9)), .35, .8), (boom(.9, 60, .5), .5, .8)), 1.4, .35))
def mask_rot(i): return norm(tail(mixd((crackle(1.3, 260, 700, 7000), 0, .55), (shards(.9, 34, 500, 2600, 60, .8), 0, .45), (whoosh(1.4, 900, 7000, .35, sharp=2.2), 0, .30), (growl(.9, 70, 17, bend=(1, .8, .5)), .05, .28), (lp(noise(int(1.2 * SR)), 300) * env(int(1.2 * SR), .1, .9), 0, .6)), 1.2, .3, 4200))
def chant(i): return norm(tail(mixd((norm(sum(choir(n, 2.6, 'oo', a=.5, r=1.0).mean(0) for n in ('D3', 'A3', 'D4'))), 0, .8), (whoosh(2.4, 700, 5200, .6, sharp=1.6), 0, .10), (box('A5', 2), .15, .22), (box('D6', 2), .7, .20), (box('E6', 2), 1.25, .18)), 2.0, .5))
def spell_ready(i): return norm(tail(mixd((bell('D6', 1.8, .6), 0, 1.4), (bell('A6', 1.6, .6), .07, 1.1), (whoosh(.4, 2200, 9500, .4), 0, .12)), 1.6, .5))
def spell_cast(i): return norm(tail(mixd((whoosh(.42, 420 + 80 * i, 7200, .35, sharp=4), 0, .9), (boom(.7, 74, .4), .05, .7), (ring(1318, 1.4), .06, .30), (ring(1976, 1.2), .07, .2), (norm(sweepring(.4, 1700, 420)), 0, .14)), 1.4, .4))
def bind(i): return norm(tail(mixd((chain(.7, i), 0, .8), (koto('D3', 1.6, 1), .02, .9), (koto('A3', 1.4, 1), .09, .6), (boom(.7, 60, .3), .10, .8), (rim(), .12, .6)), 1.3, .35))
def ward(i): return norm(tail(mixd((norm(sum(choir(n, 1.4, 'ah', a=.08, r=.8).mean(0) for n in ('D4', 'A4', 'E5'))), 0, .6), (bell('D4', 3), 0, 1.6), (boom(1.0, 52, .4), 0, .8), (whoosh(.9, 1200, 8000, .3), 0, .22)), 2.0, .45))
def mend(i): return norm(tail(mixd(*[(box(n, 2.2), k * .10, .7) for k, n in enumerate(('A4', 'D5', 'F#5', 'A5', 'D6'))], (norm(sum(choir(n, 1.8, 'oo', a=.3, r=.9).mean(0) for n in ('D4', 'F#4', 'A4'))), 0, .5)), 2.2, .55))
def tear(i): n = int(1.3 * SR); t = np.arange(n) / n; x = bp(noise(n), 300, 5000) * (1 + .9 * np.sign(np.sin(2 * np.pi * np.cumsum(30 + 55 * t) / SR * 1.0))) * np.exp(-((t - .35) * 2.6) ** 2); return norm(tail(mixd((x, 0, .7), (norm(sweepring(.9, 190, 60)), .1, .5), (lp(noise(n), 130) * env(n, .3, .6), .1, 2.0), (boom(1.0, 46, .4), .5, .8)), 2.2, .45, 2800))
def butterfly(i): return norm(tail(mixd(*[(box(n, 1.6), k * .11, .8 - .08 * k) for k, n in enumerate((('D6', 'F#6', 'A6', 'D7'), ('E6', 'A6', 'B6', 'E7'))[i])], (whoosh(.6, 1800, 9000, .5), 0, .10)), 2.0, .6))
def fire(i): n = int(1.2 * SR); t = T(1.2); return norm(mixd((lp(noise(n), 1500) * env(n, .03, .7) * (1 + .5 * norm(lp(noise(n), 14))), 0, 1.5), (whoosh(.8, 180, 2600, .3), 0, .8), (crackle(1.1, 90, 1200, 8000), .05, .5), (boom(.8, 55, .5), 0, .6)))
def ice(i): return norm(tail(mixd((shards(.8, 46, 1900, 8200, 24), 0, 1), (bp(noise(int(.2 * SR)), 1800, 9000) * np.exp(-T(.2) * 40), 0, .7), (ring(1560 + 160 * i, 1.2), 0, .3), (boom(.4, 90, .4), 0, .4)), 1.5, .4, 8000))
def storm(i): n = int(2.0 * SR); r = lp(noise(n), 260) * np.exp(-T(2.0) * 1.7) * (1 + .7 * norm(lp(noise(n), 9))); return norm(tail(mixd((hp(noise(int(.09 * SR)), 1200) * np.exp(-T(.09) * 50), 0, 1.1), (hp(noise(int(.14 * SR)), 700) * np.exp(-T(.14) * 32), .045, 1), (crackle(.5, 120, 1500, 12000), 0, .7), (r, .03, 3.2), (boom(1.2, 42, .8), .03, .8)), 1.8, .3, 3500))
def gale(i): return norm(tail(mixd((whoosh(1.2, 220, 3000, .4, sharp=2.6), 0, 1), (whoosh(.8, 600, 6000, .5, sharp=3), .15, .5)), 1.0, .25))
def dusk(i): return norm(tail(mixd((norm(sweepring(1.0, 420, 90))[::1], 0, .6), (whoosh(1.0, 90, 900, .6, sharp=2.6), 0, 1), (boom(1.1, 38, .5), .55, .9)), 2.4, .55, 1800))
def moonlight(i): return norm(tail(mixd(*[(bell(n, 2.6, .5), k * .05, 1.6) for k, n in enumerate((('E5', 'B5', 'F#6'), ('D5', 'A5', 'E6'))[i])], (whoosh(.7, 2500, 9500, .3), 0, .22)), 2.6, .6, 8000))
def blood(i): n = int(.6 * SR); return norm(mixd((lp(noise(n), 900) * np.exp(-T(.6) * 9) * (1 + .9 * np.sin(2 * np.pi * np.cumsum(38 - 20 * T(.6)) / SR)), 0, 2), (whoosh(.5, 250, 3300, .3), 0, .8), (boom(.6, 62, .3), .02, .6)))
def stone(i): return norm(tail(mixd((boom(1.3, 40, 1.2), 0, 1.1), (crackle(1.0, 170, 150, 2200), .02, .9), (lp(noise(int(1.0 * SR)), 420) * np.exp(-T(1.0) * 5), 0, 1.4)), 1.0, .25, 2600))
def blast(i): return norm(tail(mixd((boom(1.5, 44 - 6 * i, 1.1), 0, 1.2), (lp(noise(int(1.1 * SR)), 1300) * np.exp(-T(1.1) * 6), 0, .9), (crackle(.9, 120, 200, 5000), .02, .5)), 1.6, .35, 3000))
def heartbeat(i): return norm(tail(mixd((boom(.45, 46, .15), 0, 1), (boom(.5, 40, .12), .24, .75)), 1.2, .3, 900))
def gong(i): return norm(tail(mixd((bell('D3', 5), 0, 1), (bell('D2', 5), 0, .6), (taiko(1.8, 1.6), 0, .25)), 3.0, .5, 4200))
def clock(i): return norm(mixd((tick(i == 1), 0, 1), (tick(i == 0), .02, .3)))
def squad_bell(i): return norm(tail(mixd((bell('A5', 1.6), 0, 1), (bell('A5', 1.6), .16, .9), (bell('E6', 2.0), .32, 1)), 1.4, .4))
def alarm(i): return norm(tail(mixd(*[(bell('G4', 2.0), k * .34, 1 - .05 * k) for k in range(5)], (taiko(1.4), 0, .35), (taiko(1.4), .68, .35), (taiko(1.4), 1.36, .4)), 2.2, .4))
def promoted(i): return norm(tail(mixd(*[(koto(n, 2.2), k * .10, .9) for k, n in enumerate(('D4', 'A4', 'D5', 'E5', 'A5', 'D6'))], (taiko(1.3), .60, .9), (stabs(), .60, .7), (bell('D5', 3), .6, .9), (crash(2.0), .60, .3)), 2.4, .45))
def stabs(): return norm(sum(strings(n, 1.3, a=.02, r=.5).mean(0) for n in ('D4', 'F#4', 'A4', 'D5')))
def mission_done(i): return norm(tail(mixd((koto('A4', 2), 0, .9), (koto('D5', 2), .12, .9), (koto('F#5', 2.4), .24, 1), (rim(), .24, .4)), 1.8, .5))
def level_up(i): return norm(tail(mixd(*[(box(n, 2), k * .09, .8) for k, n in enumerate(('D5', 'E5', 'A5', 'B5', 'E6'))], (ring(2350, 1.8), .36, .3), (whoosh(.7, 900, 7000, .7), 0, .25)), 2.0, .5))
# name: how many, how far off it carries (16 is ordinary), what it says when it's heard
S = {"slash": (4, 16, "Blade cuts the air"), "slash_heavy": (2, 24, "Heavy blade swings"), "cut": (3, 16, "Blade strikes"), "flash_step": (3, 20, "Flash Step"), "clash": (3, 20, "Blades meet"), "draw_steel": (1, 16, "Blade is drawn"), "shikai": (1, 32, "A blade is released"), "bankai": (1, 64, "Bankai"), "bankai_rise": (1, 48, "Power gathers"), "ultimate": (1, 80, "Something final begins"), "last_blow": (1, 96, "The last blow lands"), "wave": (2, 32, "A wave of force"), "cero_charge": (1, 40, "Something gathers light"), "cero": (1, 64, "A beam fires"),
 "hollow_voice": (4, 20, "Hollow growls"), "hollow_hurt": (3, 16, "Hollow is hurt"), "hollow_death": (2, 24, "Hollow falls apart"), "hollow_roar": (2, 48, "Hollow roars"), "giant_voice": (2, 48, "Something huge moans"), "winged_voice": (3, 28, "Winged Hollow shrieks"), "mask_crack": (2, 20, "A mask cracks"), "mask_on": (1, 28, "A mask forms"), "tear": (2, 32, "The sky tears"), "butterfly": (2, 16, "Butterfly's wings chime"),
 "fire": (2, 28, "Flames burst"), "ice": (2, 28, "Ice shatters"), "storm": (2, 48, "Lightning strikes"), "gale": (2, 28, "Wind howls"), "dusk": (2, 28, "Shadows fold"), "moonlight": (2, 28, "Moonlight rings"), "blood": (2, 24, "Blood splashes"), "stone": (2, 32, "Stone breaks"), "blast": (2, 48, "Something explodes"), "heartbeat": (1, 24, "A heart beats"), "gong": (1, 48, "A great bell sounds"), "clock": (2, 16, "A clock ticks"),
 "squad_bell": (1, 32, "Squad bell rings"), "alarm": (1, 48, "Alarm bell rings"), "promoted": (1, 16, "A promotion"), "mission_done": (1, 16, "Mission done"), "level_up": (1, 16, "Something grows"), "mask_rot": (1, 24, "A mask crumbles"), "chant": (1, 16, "A spell is spoken"), "spell_ready": (1, 16, "The words are said"), "spell_cast": (2, 32, "A spell is cast"), "bind": (1, 28, "Something is bound"), "ward": (1, 28, "A ward goes up"), "mend": (1, 24, "Something mends")}
LOUD = {'bankai', 'ultimate', 'last_blow', 'blast', 'storm', 'stone', 'cero', 'gong'}  # these come several at a time
TEXT = {"subtitles.ssbleach." + k: v[2] for k, v in S.items()}
if __name__ == '__main__':
    res = os.path.join(sys.argv[1], 'assets/ssbleach'); J = {}
    for k, (name, (n, far, _)) in enumerate(S.items()):
        L = []
        for i in range(n):
            synth.seed(1000 + k * 10 + i); x = globals()[name](i); q = np.abs(x) > .0015; x = x[:np.nonzero(q)[0][-1] + 1]; m = min(len(x), 2000); x[-m:] *= np.linspace(1, 0, m); f = f"{name}{i + 1}" if n > 1 else name; write(os.path.join(res, 'sounds', f + '.ogg'), norm(hp(x, 30), .62 if name in LOUD else .88), 5); L.append({"name": "ssbleach:" + f, **({"attenuation_distance": far} if far != 16 else {})})
        J[name] = {"subtitle": "subtitles.ssbleach." + name, "sounds": L}
        print(f"{name}: {len(x) / SR:.1f}s rms {np.sqrt((x ** 2).mean()):.2f}", end='; ', flush=True)
    for f in SONGS: J["music." + f.__name__] = {"sounds": [{"name": "ssbleach:music/" + f.__name__, "stream": True}]}
    json.dump(J, open(os.path.join(res, 'sounds.json'), 'w'), indent=1); print()
