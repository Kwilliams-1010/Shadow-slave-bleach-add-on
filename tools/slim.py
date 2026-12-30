"""Make a built jar small enough to pass around: python3 tools/slim.py in.jar out.jar  (needs pyoxipng, imagequant, Pillow and numpy)

Pictures keep their look with 256 colours each, chosen for that picture. Bodies' pictures over 1280 across, and weapons' over 1024, come down to that.
Bodies themselves are written in a third of the space; SkinnedMesh reads both kinds."""
import io, struct, sys, zipfile
from concurrent.futures import ProcessPoolExecutor
import imagequant, oxipng
import numpy as np
from PIL import Image

BODY, FINE = 1280, 1024


def picture(name, b):
    p = Image.open(io.BytesIO(b))
    if p.mode not in ("RGB", "RGBA") or min(p.size) < 64 or p.size[1] > 2 * p.size[0]: return tight(b, b)          # small ones, and strips of frames
    most = BODY if "/textures/entity/" in name else FINE if "/textures/fine/" in name else 9999
    if p.size[0] == p.size[1] > most: p = p.resize((most, most), Image.LANCZOS)
    q = p.convert("RGBA"); out = imagequant.quantize_pil_image(q, dithering_level=0.35, max_colors=256); a = np.array(q); see = a[..., 3] > 0; o = io.BytesIO(); pal = bytearray(out.palette.palette); assert out.palette.mode == "RGBA"
    if see.any() and not see.all():                                                           # nothing's there, but its color is still blended in at the edges
        near = bytes(a[see][:, :3].mean(0).round().astype(np.uint8))
        for k in range(0, len(pal), 4):
            if pal[k + 3] == 0: pal[k:k + 3] = near
    rgb = b"".join(bytes(pal[k:k + 3]) for k in range(0, len(pal), 4)); clear = bytes(pal[3::4]); out.putpalette(rgb, "RGB"); out.save(o, "PNG", **({} if see.all() and a[..., 3].min() == 255 else {"transparency": clear})); n = tight(o.getvalue(), b)
    if n is b: return b
    c = np.array(Image.open(io.BytesIO(n)).convert("RGBA")).astype(int); d = np.abs(c - a); full = a[..., 3:] / 255                                # and it has to look like what went in
    assert d[..., 3].mean() < 3 and (d[..., :3] * full).mean() < 4, (name, d[..., 3].mean(), (d[..., :3] * full).mean()); return n


def tight(n, was):
    n = oxipng.optimize_from_memory(n, level=2, bit_depth_reduction=False, color_type_reduction=False, palette_reduction=False, grayscale_reduction=False, optimize_alpha=False)
    return n if len(n) < len(was) else was


def mesh(d):
    n = struct.unpack(">i", d[:4])[0]; o = 4
    if n < 0: return d
    for _ in range(n): o += 2 + struct.unpack(">H", d[o:o + 2])[0] + 16
    head = d[4:o]; m = struct.unpack(">i", d[o:o + 4])[0]; o += 4; R = np.dtype([("p", ">f4", 3), ("n", ">f4", 3), ("t", ">f4", 2), ("b", "i1", 3), ("w", ">f4", 3)]); r = np.frombuffer(d, R, m, o); o += m * R.itemsize
    k = struct.unpack(">i", d[o:o + 4])[0]; f = np.frombuffer(d, ">i4", k * 3, o + 4).astype(np.int64); assert o + 4 + k * 12 == len(d)
    out = [struct.pack(">ii", -2, n), head, struct.pack(">i", m)]
    def column(v):
        v = v.astype(np.float64); lo, st = v.min(), max(1e-9, (v.max() - v.min()) / 65535); q = np.clip(np.round((v - lo) / st), 0, 65535).astype(np.int64); x = np.diff(q, prepend=0) & 0xFFFF; out.append(struct.pack(">ff", lo, st) + (x >> 8).astype(np.uint8).tobytes() + (x & 255).astype(np.uint8).tobytes())
    for i in range(3): column(r["p"][:, i])
    for i in range(2): column(r["t"][:, i])
    for i in range(3): out.append(np.clip(np.round(r["n"][:, i] * 127), -127, 127).astype(np.int8).tobytes())
    for i in range(3): out.append(r["b"][:, i].tobytes())
    for i in range(3): out.append(np.clip(np.round(r["w"][:, i] * 255), 0, 255).astype(np.uint8).tobytes())
    x = np.diff(f, prepend=0); z = (x << 1) ^ (x >> 63); assert z.max() < 1 << 24; out.append(struct.pack(">i", k)); [out.append((z >> s & 255).astype(np.uint8).tobytes()) for s in (16, 8, 0)]
    return b"".join(out)


def one(t):
    name, b = t
    if name.endswith(".png"): return picture(name, b)
    if "/meshes/" in name and name.endswith(".bin"): return mesh(b)
    return b


def main(src, out):
    with zipfile.ZipFile(src) as z, zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as o, ProcessPoolExecutor(2) as ex:
        names = z.infolist()
        for k in range(0, len(names), 64):
            part = names[k:k + 64]
            for i, b in zip(part, ex.map(one, [(i.filename, z.read(i)) for i in part])): o.writestr(i, b, zipfile.ZIP_DEFLATED, 9)


if __name__ == "__main__": main(*sys.argv[1:])
