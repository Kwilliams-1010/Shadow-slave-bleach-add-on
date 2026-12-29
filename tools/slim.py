"""Pack the pictures in a built jar tighter without changing a pixel: python3 tools/slim.py in.jar out.jar  (needs pyoxipng and Pillow)"""
import io, sys, zipfile
from concurrent.futures import ThreadPoolExecutor
import oxipng
from PIL import Image


def slim(b):
    # the same kind of picture comes out as went in; only the packing differs
    n = oxipng.optimize_from_memory(b, level=2, bit_depth_reduction=False, color_type_reduction=False, palette_reduction=False, grayscale_reduction=False, optimize_alpha=False)
    if len(n) >= len(b): return b
    x, y = Image.open(io.BytesIO(b)), Image.open(io.BytesIO(n))
    assert x.mode == y.mode and x.size == y.size and x.tobytes() == y.tobytes()
    return n


def main(src, out):
    with zipfile.ZipFile(src) as z, zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as o, ThreadPoolExecutor() as ex:
        names = z.infolist(); saved = 0
        for k in range(0, len(names), 64):
            part = names[k:k + 64]; raw = [z.read(i) for i in part]
            for i, a, b in zip(part, raw, ex.map(lambda t: slim(t[1]) if t[0].filename.endswith(".png") else t[1], zip(part, raw))):
                saved += len(a) - len(b); o.writestr(i, b, zipfile.ZIP_DEFLATED, 9)
    print("saved", saved // 1_000_000, "MB")


main(*sys.argv[1:])
