"""Puts what tools/weapons.py sculpted (tools/forged/) into the add-on: a mesh for each part of a weapon, one picture for all of them, and the sheets its icon is made of."""
import os, shutil
import numpy as np
import mesh
HERE = os.path.join(os.path.dirname(os.path.abspath(__file__)), "forged"); KINDS = ("body", "trim", "wrap", "light")
def save(folder, name, P, N, uv, F):
    used = np.unique(F); new = np.zeros(len(P), int); new[used] = np.arange(1, len(used) + 1); F = new[F]
    with open(os.path.join(folder, name + ".obj"), "w") as o:
        o.writelines("v %.5f %.5f %.5f\n" % tuple(p) for p in P[used]); o.writelines("vt %.5f %.5f\n" % tuple(t) for t in uv[used]); o.writelines("vn %.3f %.3f %.3f\n" % tuple(n) for n in N[used]); o.write("o skin\n")
        o.writelines("f " + " ".join(f"{i}/{i}/{i}" for i in (a, b, c, c)) + "\n" for a, b, c in F)
def build(item, meshes, part, styles, cuts):
    import weapons as w
    for f in os.listdir(meshes):
        if f.startswith(("arm_", "orn_", "form_", "forged_", "part_guard_")): os.remove(os.path.join(meshes, f))
    parts = os.path.join(os.path.dirname(meshes), "part")
    for f in os.listdir(parts): os.remove(os.path.join(parts, f))
    for n in w.ALL:
        d = np.load(f"{HERE}/{n}.npz"); P, N, uv, F, which = (d[k] for k in ("P", "N", "uv", "F", "which")); own = n.startswith(("orn_", "guard_"))
        shutil.copy(f"{HERE}/{n}.png", f"{item}/mesh/forged_{n}.png")
        if n.startswith("guard_"):                                                               # square to the blade, where it bends the way the blade does there
            e = 1e-3; at = lambda u, s, z: mesh.place(np.float64(u), np.float64(s), np.float64(z), 3.0); o = at(mesh.G, 0, 0); a, b, c = ((at(mesh.G + e, 0, 0) - o) / e, (at(mesh.G, e, 0) - o) / e, (at(mesh.G, 0, e) - o) / e); M = np.stack([b, a, c], 1) * 0.94
            if np.linalg.det(M) > 0: M[:, 0] *= -1                                               # the page's y runs down, so a true turn has this sign
            P = (P @ M.T + o); P = np.stack([P[:, 0] / 32, 1 - P[:, 1] / 32, 0.5 + P[:, 2] / 32], 1); N = N @ (M / np.linalg.norm(M, axis=0)).T * np.array([1, -1, 1]); save(meshes, "forged_" + n, P, N, uv, F); continue
        for i, k in enumerate(KINDS):
            f = F[which == i]
            if own and k != "body": continue
            if not len(f): f = F[:1] * 0                                                         # a weapon with nothing of that kind still has an empty part
            save(meshes, f"forged_{n}_{k}", P, N, uv, f); part(f"{n}_{k}", f"forged_{n}_{k}", "forged_" + n, "skin", shine={"skin"} if k in ("body", "trim") else ())
            if not own: shutil.copy(f"{HERE}/icon_{n}_{k}.png", f"{item}/mesh/icon_{n}_{k}.png")
    G = list(w.GUARDS)
    for i, s in enumerate(styles):
        for k in range(cuts): g = G[(i * 5 + k) % len(G)]; part(f"guard_{s}_{k}", "forged_guard_" + g, "forged_guard_" + g, "skin", shine={"skin"})
