"""Instruments made from nothing but numbers: no samples, nobody else's recordings."""
import numpy as np
from functools import lru_cache
from scipy.signal import lfilter, butter, sosfilt
SR = 44100
_r = np.random.default_rng(7)
def seed(n):
    global _r
    _r = np.random.default_rng(n)
def noise(n): return _r.standard_normal(n).astype(np.float32)
def T(d): return np.arange(int(d * SR), dtype=np.float32) / SR
def lp(x, f, o=2): return sosfilt(butter(o, min(f, SR * .45), 'low', fs=SR, output='sos'), x).astype(np.float32)
def hp(x, f, o=2): return sosfilt(butter(o, f, 'high', fs=SR, output='sos'), x).astype(np.float32)
def bp(x, a, b, o=2): return sosfilt(butter(o, [a, min(b, SR * .45)], 'band', fs=SR, output='sos'), x).astype(np.float32)
def peak(x, f, g, q=1.0):
    """One bump in the spectrum, g in decibels."""
    A, w = 10 ** (g / 40), 2 * np.pi * f / SR; al = np.sin(w) / (2 * q); c = np.cos(w)
    b, a = np.array([1 + al * A, -2 * c, 1 - al * A]), np.array([1 + al / A, -2 * c, 1 - al / A]); return lfilter(b / a[0], a / a[0], x).astype(np.float32)
def env(n, a, r, s=1.0, d=0.0):
    e = np.ones(n, np.float32) * s; na, nr, nd = min(int(a * SR), n), min(int(r * SR), n), int(d * SR)
    if nd: k = min(nd, n - na); e[na:na + k] = np.linspace(1, s, nd, dtype=np.float32)[:k] if k > 0 else e[na:na + k]
    if na: e[:na] = np.sin(np.linspace(0, np.pi / 2, na)) ** 2
    if nr: e[n - nr:] *= np.cos(np.linspace(0, np.pi / 2, nr)) ** 2
    return e
NOTE = {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}
def midi(s):
    if isinstance(s, (int, np.integer)): return int(s)
    k = NOTE[s[0]]; s = s[1:]
    while s[0] in '#b': k += 1 if s[0] == '#' else -1; s = s[1:]
    return k + 12 * (int(s) + 1)
def hz(s): return 440 * 2 ** ((midi(s) - 69) / 12)
def norm(x, p=1.0): return (x * (p / max(1e-9, float(np.abs(x).max())))).astype(np.float32)
# ---- oscillators
def saw(ph, dt):
    """A saw without the fizz: polyBLEP."""
    ph = ph % 1.0; y = 2 * ph - 1; a = ph < dt; b = ph > 1 - dt
    t = ph / dt; y = np.where(a, y - (2 * t - t * t - 1), y); t = (ph - 1) / dt; return np.where(b, y - (t * t + 2 * t + 1), y).astype(np.float32)
def stack(f, d, voices=6, cents=9, vib=4.8, depth=5):
    t = T(d); out = np.zeros((2, len(t)), np.float32)
    for v in range(voices):
        c = (v - (voices - 1) / 2) / max(1, (voices - 1) / 2) * cents + _r.normal() * 1.5
        w = depth * np.sin(2 * np.pi * (vib + _r.normal() * .3) * t + _r.random() * 6.28) * np.clip(t / .5, 0, 1); fr = f * 2 ** ((c + w) / 1200)
        s = saw(np.cumsum(fr.astype(np.float64)) / SR + _r.random(), f / SR); p = .5 + .42 * (1 if v % 2 else -1) * (v + 1) / voices; out[0] += s * np.sqrt(1 - p); out[1] += s * np.sqrt(p)
    return out / voices ** .7
@lru_cache(4000)
def strings(n, d, dark=2600, a=.09, r=.25):
    s = stack(hz(n), d + r, 7, 11); s = np.stack([peak(peak(lp(hp(c, 90), dark), 300, 2.5), 1100, 2) for c in s]); return s * env(s.shape[1], a, r) * .5
@lru_cache(4000)
def stab(n, d):
    s = stack(hz(n), d + .12, 6, 9, depth=0); s = np.stack([peak(lp(hp(c, 110), 3600), 1400, 3) for c in s]); return s * env(s.shape[1], .006, .11, .45, .13) * .55
VOW = {'ah': ((700, 130, 1), (1120, 150, .55), (2600, 260, .22), (3400, 400, .1)), 'oh': ((430, 90, 1), (820, 120, .5), (2500, 260, .10), (3300, 400, .05)), 'oo': ((320, 80, 1), (700, 110, .25), (2400, 260, .04))}
@lru_cache(4000)
def choir(n, d, v='ah', a=.18, r=.45):
    s = stack(hz(n), d + r, 8, 17, 5.2, 13); out = np.zeros_like(s)
    for c in range(2):
        x = s[c] + .05 * noise(s.shape[1])
        for f, w, g in VOW[v]: out[c] += g * bp(x, f - w, f + w, 1)
        out[c] += .10 * lp(x, 500)
    return out * env(s.shape[1], a, r) * 1.5
@lru_cache(4000)
def organ(n, d, r=.18, full=True):
    f = hz(n); t = T(d + r); o = np.zeros((2, len(t)), np.float32)
    for k, g in ((.5, .5), (1, 1), (2, .7), (3, .32), (4, .42), (6, .16), (8, .22)) + (((10, .07), (12, .08), (16, .06)) if full else ()):
        if f * k < 12000:
            for c in range(2): o[c] += g * np.sin(2 * np.pi * f * k * (1 + (.0011 if c else -.0011)) * t + _r.random() * 6.28)
    return o * env(len(t), .022, r) * .22
# ---- things that are plucked
def string(f, d, bright=.5, keep=.996, pick=.13):
    """Karplus and Strong's string, tuned between the samples."""
    n = int(d * SR); P = SR / f; m = int(P - .5); fr = P - .5 - m
    x = noise(m + 2); x = lfilter([1 - bright * .0 - (1 - bright) * .75], [1, -(1 - bright) * .75], x); k = max(1, int(pick * P)); x = np.concatenate([x, np.zeros(n - len(x), np.float32)]) if n > len(x) else x[:n]; x[k:] -= .9 * x[:-k].copy()
    a = np.zeros(m + 3); a[0] = 1; a[m] = -keep * .5 * (1 - fr); a[m + 1] = -keep * .5; a[m + 2] = -keep * .5 * fr
    return lfilter([1.0], a, x).astype(np.float32)
@lru_cache(4000)
def koto(n, d=2.2, hard=.6):
    s = string(hz(n), d, .35 + .4 * hard, .9975, .11); s = peak(peak(s, 420, 4), 2300, 3); return norm(s * env(len(s), .001, .2) + .10 * bp(noise(len(s)), 1500, 5000) * np.exp(-T(d) * 160)) * .6
@lru_cache(4000)
def shamisen(n, d=.7):
    s = string(hz(n), d, .95, .990, .07); s = np.tanh(3.2 * norm(s)); s = peak(peak(hp(s, 160), 900, 5), 3100, 5); return norm(s * env(len(s), .001, .1) + .5 * bp(noise(len(s)), 700, 2600) * np.exp(-T(d) * 110)) * .55
@lru_cache(4000)
def harpsi(n, d=1.4):
    s = string(hz(n), d, 1, .9965, .05) + .6 * string(hz(n) * 2, d, 1, .994, .05); return norm(hp(peak(s, 2600, 4), 180) * env(len(s), .0008, .15)) * .5
def _amp(x, drive):
    x = hp(x, 95); x = np.tanh(drive * x); x = np.tanh(1.7 * peak(x, 700, 3)); x = lp(lp(hp(x, 85), 4300, 4), 6000); return peak(peak(x, 120, 2.5), 2500, 3.5, .8)
@lru_cache(4000)
def power(n, d, mute=False, drive=9, third=None):
    """Two guitars, one each side, playing a fifth."""
    f = hz(n); o = []
    for side in range(2):
        L = d + .06; k = .93 if mute else .9994; x = sum(g * norm(string(f * m * 2 ** (_r.normal() * 3 / 1200), L, .45 if mute else .8, k ** (1 if not mute else 1 / m), .16)) for m, g in ((1, 1), (1.5, .8), (2, .7)) + (((2 ** (third / 12), .5),) if third else ()))
        o.append(_amp(x * .5, drive) * env(int(L * SR), .001, .05))
    return np.stack(o) * .33
@lru_cache(4000)
def lead(n, d, slide=0):
    f = hz(n); t = T(d + .1); vib = 22 * np.sin(2 * np.pi * 5.6 * t) * np.clip((t - .18) / .3, 0, 1); sl = -slide * 100 * np.exp(-t * 26); fr = f * 2 ** ((vib + sl) / 1200)
    x = saw(np.cumsum(fr.astype(np.float64)) / SR, f / SR) * .6 + .4 * np.sin(2 * np.pi * np.cumsum(fr.astype(np.float64)) / SR).astype(np.float32); return peak(_amp(x * env(len(t), .008, .09), 7), 1200, 4) * .30
@lru_cache(4000)
def bass(n, d):
    f = hz(n); t = T(d + .05); x = norm(string(f, d + .05, .55, .9985, .2)) * .6 + .7 * np.sin(2 * np.pi * f * t) * np.exp(-t * 1.6); return lp(np.tanh(2.0 * x), 1900) * env(len(t), .002, .05) * .55
# ---- breath and bells
@lru_cache(4000)
def flute(n, d, scoop=.7, r=.18):
    """A bamboo flute: more air than note, and the note arrives late."""
    f = hz(n); t = T(d + r); dv = np.clip((t - .25) / .6, 0, 1); lfo = np.sin(2 * np.pi * (4.6 + .5 * dv) * t); fr = f * 2 ** ((-scoop * 100 * np.exp(-t * 16) + 24 * dv * lfo) / 1200); ph = 2 * np.pi * np.cumsum(fr.astype(np.float64)) / SR
    a = env(len(t), .055, r) * (1 + .16 * dv * lfo); x = np.sin(ph) + .34 * np.sin(2 * ph + .3) + .16 * np.sin(3 * ph) + .05 * np.sin(4 * ph)
    b = bp(noise(len(t)), f * .85, f * 1.2, 1) * .9 + bp(noise(len(t)), f * 1.9, f * 2.3, 1) * .4 + hp(noise(len(t)), 2500) * .035; return ((x * .42 + b * (.30 + 1.5 * np.exp(-t * 20))) * a * .62).astype(np.float32)
@lru_cache(4000)
def bell(n, d=5, hard=1.0):
    f = hz(n); t = T(d); x = np.zeros(len(t), np.float32)
    for k, g, q in ((.5, .5, .45), (1, 1, .7), (1.19, .55, 1.0), (1.5, .3, 1.2), (2, .8, 1.3), (2.51, .35, 2.0), (2.66, .3, 2.3), (3.01, .28, 2.6), (4.17, .22, 4), (5.43, .14, 6), (6.8, .10, 8)):
        if f * k < 15000: x += g * hard ** (k > 2) * np.sin(2 * np.pi * f * k * t + _r.random() * 6) * np.exp(-t * q)
    return x * env(len(t), .001, .3) * .22
@lru_cache(4000)
def box(n, d=2.2):
    f = hz(n); t = T(d); x = sum(g * np.sin(2 * np.pi * f * k * t) * np.exp(-t * q) for k, g, q in ((1, 1, 2.2), (2.0, .22, 3.4), (3.93, .24, 7), (6.7, .10, 16)) if f * k < 16000); return (x * env(len(t), .001, .1) * .4).astype(np.float32)
# ---- things that are hit
@lru_cache(300)
def taiko(size=1.0, d=1.5, v=0):
    t = T(d); f0 = 62 / size; ph = 2 * np.pi * np.cumsum(f0 * (1 + 1.5 * np.exp(-t * 34))) / SR; x = np.sin(ph) * np.exp(-t * 3.4 / size) + .45 * np.sin(1.59 * ph + 1) * np.exp(-t * 7) + .22 * np.sin(2.14 * ph) * np.exp(-t * 11)
    x += .9 * bp(noise(len(t)), 90, 420) * np.exp(-t * 17) + .5 * bp(noise(len(t)), 900, 3400) * np.exp(-t * 95); return norm(np.tanh(1.5 * x) * env(len(t), .0008, .2)) * .9
@lru_cache(60)
def rim(v=0): t = T(.16); return norm(bp(noise(len(t)), 1300, 4200) * np.exp(-t * 60) + .6 * np.sin(2 * np.pi * 830 * t) * np.exp(-t * 70)) * .5
@lru_cache(60)
def kick(): t = T(.42); x = np.sin(2 * np.pi * np.cumsum(47 + 130 * np.exp(-t * 42)) / SR) * np.exp(-t * 8.5) + .35 * bp(noise(len(t)), 1800, 6000) * np.exp(-t * 210); return norm(np.tanh(1.8 * x)) * .85
@lru_cache(60)
def snare(v=0): t = T(.38); x = .8 * np.sin(2 * np.pi * np.cumsum(185 + 60 * np.exp(-t * 60)) / SR) * np.exp(-t * 22) + 1.0 * bp(noise(len(t)), 1100, 9000) * np.exp(-t * 15) + .5 * bp(noise(len(t)), 250, 900) * np.exp(-t * 24); return norm(np.tanh(1.6 * x)) * .72
@lru_cache(60)
def hat(o=False, v=0): t = T(.34 if o else .07); return norm(hp(noise(len(t)), 7200, 4) * np.exp(-t * (11 if o else 62))) * .26
@lru_cache(60)
def crash(d=2.6, v=0): t = T(d); x = hp(noise(len(t)), 3300, 2) * np.exp(-t * 1.9) + .5 * bp(noise(len(t)), 700, 3500) * np.exp(-t * 4.5); return norm(x * env(len(t), .001, .4)) * .42
@lru_cache(60)
def tom(f=110, v=0): t = T(.6); x = np.sin(2 * np.pi * np.cumsum(f * (1 + .7 * np.exp(-t * 30))) / SR) * np.exp(-t * 7.5) + .3 * bp(noise(len(t)), 300, 2400) * np.exp(-t * 45); return norm(np.tanh(1.5 * x)) * .7
@lru_cache(60)
def tick(hi=False, v=0): t = T(.09); return norm(sum(g * np.sin(2 * np.pi * f * (1.18 if hi else 1) * t) * np.exp(-t * q) for f, g, q in ((1750, 1, 90), (3120, .7, 130), (5230, .5, 190))) + .5 * hp(noise(len(t)), 4000) * np.exp(-t * 420)) * .4
@lru_cache(60)
def chain(d=1.0, v=0):
    x = np.zeros(int(SR * d), np.float32)
    for i in range(int(16 * d)):
        s = int(_r.random() ** 1.4 * (len(x) - SR * .12)); t = T(.12); f = _r.uniform(1500, 4600); h = (np.sin(2 * np.pi * f * t) + .7 * np.sin(2 * np.pi * f * 1.47 * t) + .5 * np.sin(2 * np.pi * f * 2.31 * t)) * np.exp(-t * _r.uniform(35, 80)); x[s:s + len(h)] += h * _r.uniform(.3, 1)
    return norm(hp(x, 700)) * .5
@lru_cache(30)
def swell(d=2.0, v=0): t = T(d); x = hp(noise(len(t)), 2200) * (t / d) ** 3; return norm(x * env(len(t), .01, .03)) * .35
# ---- the desk
def space(d=2.4, dark=5200, pre=.022, n=None):
    """The room they're all in: noise that dies away, duller as it goes."""
    L = int(d * SR); t = np.arange(L) / SR; o = []
    for c in range(2): a = noise(L); o.append(np.concatenate([np.zeros(int(pre * SR) + 90 * c), hp(.55 * lp(a, dark) * np.exp(-t * 6.9 / d) + .45 * a * np.exp(-t * 16 / d), 170)]))
    m = min(map(len, o)); o = np.stack([c[:m] for c in o]); return o / np.sqrt((o ** 2).sum(1, keepdims=True))
class Song:
    """A stretch of time that runs into its own beginning, so it can go round for ever."""
    def __init__(s, bpm, bars, beats=4): s.b, s.bars, s.beats = 60 / bpm, bars, beats; s.n = int(round(bars * beats * s.b * SR)); s.dry, s.wet = np.zeros((2, s.n), np.float32), np.zeros((2, s.n), np.float32)
    def add(s, x, beat, g=1.0, pan=0.0, wet=.25, human=.004):
        x = np.atleast_2d(x); L, R = (np.cos((pan + 1) * np.pi / 4), np.sin((pan + 1) * np.pi / 4)) if x.shape[0] == 1 else (min(1, 1 - pan), min(1, 1 + pan)); x = np.stack([x[0] * L * (1.41 if x.shape[0] == 1 else 1), x[-1] * R * (1.41 if x.shape[0] == 1 else 1)]) * g
        at = int((beat * s.b + abs(_r.normal()) * human) * SR) % s.n; k = 0
        while k < x.shape[1]: m = min(x.shape[1] - k, s.n - at); s.dry[:, at:at + m] += x[:, k:k + m]; s.wet[:, at:at + m] += wet * x[:, k:k + m]; k += m; at = 0
    def line(s, make, text, beat, g=1.0, pan=0.0, wet=.3, up=0, hold=1.0):
        """'D5:1 F5:.5 -:1' and so on."""
        for w in text.split():
            n, d = w.split(':'); d = float(d)
            if n != '-': s.add(make(midi(n) + up, d * s.b * hold), beat, g, pan, wet)
            beat += d
        return beat
    def mix(s, room=2.4, dark=5200, loud=.17, wet=1.0):
        ir = space(room, dark); L = s.n; k = np.zeros((2, L), np.float32)
        for i in range(0, ir.shape[1], L): q = ir[:, i:i + L]; k[:, :q.shape[1]] += q
        w = np.fft.irfft(np.fft.rfft(s.wet) * np.fft.rfft(k), L).astype(np.float32); x = s.dry + wet * w; two = np.concatenate([x, x], 1); two = np.stack([hp(c, 34) for c in two]); two = two - .34 * np.stack([lp(c, 95) for c in two]) + .55 * np.stack([hp(c, 5200, 1) for c in two]); x = two[:, L:]
        x *= loud / np.sqrt((x ** 2).mean()); 
        # what sticks out is leaned on, not cut off
        m = np.abs(x).max(0); m = np.maximum.reduceat(m, np.arange(0, L, 64)); g = np.minimum(1, (.62 / np.maximum(m, 1e-6)) ** .6); q = len(g); g = np.concatenate([g, g, g]); g = np.minimum(np.minimum(g, np.roll(g, -2)), np.roll(g, 2)); g = lfilter([.035], [1, -.965], g[::-1])[::-1]; g = lfilter([.12], [1, -.88], g)[q:2 * q]
        x = x * np.interp(np.arange(L), np.arange(q) * 64, g); return (np.tanh(x * 1.05) * .93).astype(np.float32)
