"""Gives cloth legs. Run it on every sculpted outfit after it's made (it knows the ones it has already done):
python3 tools/rerig.py src/main/resources
What hangs below the hips is split in four, front and back of each leg, so that whichever leg swings pushes only the cloth in front of it (see KinLayer.cloth).
And whatever sits on the chest is pressed in where an arm hangs beside it, so arms don't sink into it."""
import glob, os, struct, sys
import numpy as np
smooth = lambda a, b, x: (lambda t: t * t * (3 - 2 * t))(np.clip((x - a) / (b - a), 0, 1))
ROW = np.dtype([("p", ">f4", 3), ("n", ">f4", 3), ("t", ">f4", 2), ("b", "i1", 3), ("w", ">f4", 3)])
HIP = 12.6                                                                                         # up from the ground, as the sculpts count

def do(path):
    b = open(path, "rb").read(); n = struct.unpack_from(">i", b)[0]; o = 4; bones = []
    if n < 0: return "packed"
    for _ in range(n): l = struct.unpack_from(">H", b, o)[0]; bones.append((b[o + 2:o + 2 + l].decode(), *struct.unpack_from(">ifff", b, o + 2 + l))); o += l + 18
    names = [x[0] for x in bones]
    if "cloth_lf" in names or "coat_l" not in names: return "nothing to do"
    c = struct.unpack_from(">i", b, o)[0]; a = np.frombuffer(b, ROW, c, o + 4).copy(); rest = b[o + 4 + c * ROW.itemsize:]; body = names.index("body")
    P = a["p"].astype(float); x, y, z = P[:, 0], 24 - P[:, 1], P[:, 2]; W = np.zeros((c, n + 4)); [np.add.at(W, (np.arange(c), a["b"][:, k]), a["w"][:, k]) for k in range(3)]
    for q, (s, f) in enumerate(((1, 0), (1, 1), (-1, 0), (-1, 1))): bones.append((("cloth_l" if s > 0 else "cloth_r") + "fb"[f], body, 1.9 * s, 24 - HIP, 0.0))
    side = smooth(-1.6, 1.6, x); back = smooth(-1.8, 1.8, z); four = np.stack([side * (1 - back), side * back, (1 - side) * (1 - back), (1 - side) * back], 1)
    hang = [names.index(k) for k in ("coat_l", "coat_r") if k in names]; low = smooth(HIP + .4, HIP - 2.2, y); own = W[:, hang].sum(1) + W[:, body] * (y < HIP) * smooth(HIP, HIP - 3, y)
    top = own * (1 - low); W[:, body] *= 1 - (y < HIP) * smooth(HIP, HIP - 3, y); W[:, hang] = 0; W[:, body] += top; W[:, n:] += four * (own * low)[:, None]
    arm = W[:, [i for i, k in enumerate(names) if k.endswith("arm")]].sum(1); w = (1 - arm) * W[:, [body]].sum(1) * smooth(11.5, 12.5, y) * smooth(23.4, 21.8, y) * smooth(3.4, 2.4, np.abs(z)); over = np.maximum(0, np.abs(x) - 4.15); a["p"][:, 0] = np.sign(x) * (np.abs(x) - over * .85 * w)
    I = np.argsort(-W, 1)[:, :3]; V = np.take_along_axis(W, I, 1); V[V < .03] = 0; a["b"] = I; a["w"] = V / np.maximum(V.sum(1, keepdims=True), 1e-9)
    with open(path, "wb") as out:
        out.write(struct.pack(">i", len(bones)))
        for k, *r in bones: e = k.encode(); out.write(struct.pack(">H", len(e)) + e + struct.pack(">ifff", *r))
        out.write(struct.pack(">i", c) + a.tobytes() + rest)
    return f"{int((own * low > .3).sum())} of {c} points hang, {int((over * w > .1).sum())} pressed in"

if __name__ == "__main__":
    for p in sorted(sum((glob.glob(f"{sys.argv[1]}/assets/ssbleach/meshes/{k}_*.bin") for k in ("garb", "form")), [])): print(os.path.basename(p), do(p))
