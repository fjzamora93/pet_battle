"""PRUEBA (el juego no la usa): versión robot de una hoja de pájaro, sacada de la suya con la misma rejilla.

Separa cada casilla en zonas por color (careta, vientre y el resto), les da relieve de plancha metálica con juntas y
remaches, y dibuja los ojos LED, el reactor del pecho, las luces de la espalda y la antena. Ajustada para el petirrojo.

Uso: python robot.py ENTRADA.png SALIDA.png [r,g,b de las luces, de 0 a 1] [lista de casillas (fila, columna)]
Necesita numpy, pillow, scipy y opencv-python-headless.
"""
import sys, cv2, numpy as np
from PIL import Image
from scipy import ndimage as nd
C, K = 176, 4
N = C * K
G = lambda x, s: cv2.GaussianBlur(x.astype(np.float32), (0, 0), s * K)
def disk(r):
    r = max(1, int(round(r * K))); return cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (2 * r + 1, 2 * r + 1))
def mor(m, op, r): return cv2.morphologyEx(m.astype(np.uint8), op, disk(r)) > 0
def mix(a, b, t): return a + (np.asarray(b, np.float32) - a) * np.clip(t, 0, 1)[..., None]
def suave(m, s): return G(m, s) > .5
def dist(m): return cv2.distanceTransform(m.astype(np.uint8), cv2.DIST_L2, 5) / K
def comps(m, amin):
    n, l, st, ce = cv2.connectedComponentsWithStats(m.astype(np.uint8), 8)
    return [(l == i, st[i, 4] / K / K, ce[i] / K, st[i]) for i in range(1, n) if st[i, 4] >= amin * K * K]
YY, XX = np.mgrid[0:N, 0:N].astype(np.float32) / K
rng = np.random.default_rng(3)
BRUSH = cv2.resize(rng.random((N // 2, N // 40)).astype(np.float32), (N, N), interpolation=cv2.INTER_LINEAR) - .5

ANT = (5, 11)
def cell(im, row, glow, col=0):
    a = im[..., 3].astype(np.float32) / 255
    if a.max() < .1: return im
    pm = im[..., :3].astype(np.float32) / 255 * a[..., None]
    A = np.clip(cv2.resize(a, (N, N), interpolation=cv2.INTER_CUBIC), 0, 1)
    P = np.clip(cv2.resize(pm, (N, N), interpolation=cv2.INTER_CUBIC), 0, 1)
    rgb = np.clip(P / np.maximum(A, .02)[..., None], 0, 1)
    solid = A > .5
    # Color de dentro hacia fuera, para que el contorno no ensucie las zonas.
    iy, ix = nd.distance_transform_edt(~(A > .9), return_distances=False, return_indices=True)
    rgb = rgb[iy, ix]
    sm = cv2.bilateralFilter(cv2.medianBlur((rgb * 255).astype(np.uint8), 4 * K + 1), 0, 28, 3 * K)
    lab = cv2.cvtColor(sm.astype(np.float32) / 255, cv2.COLOR_RGB2LAB)
    fine = cv2.cvtColor(rgb.astype(np.float32), cv2.COLOR_RGB2LAB)
    L, ch = lab[..., 0], np.hypot(lab[..., 1], lab[..., 2])
    # --- ojos
    eyes, slits = [], np.zeros_like(solid)
    white = solid & (fine[..., 0] > 78) & (np.hypot(fine[..., 1], fine[..., 2]) < 16)
    dark = solid & (fine[..., 0] < 24)
    if row in (0, 1, 2, 3, 6):
        for m, ar, ce, st in comps(white, 12):
            if ar > 420 or not 8 < st[3] / K < 34: continue
            near = mor(m, cv2.MORPH_DILATE, 5) & dark
            if near.sum() < 20 * K * K: continue
            pts = np.argwhere(m)[:, ::-1]
            full = m | (dark & mor(m, cv2.MORPH_DILATE, 9))
            full = mor(mor(full, cv2.MORPH_CLOSE, 3), cv2.MORPH_OPEN, 3.5)
            q = comps(full, 100)
            if not q: continue
            b = max(q, key=lambda t: t[1])[3]
            eyes.append(((b[0] + b[2] / 2) / K, (b[1] + b[3] / 2) / K, b[2] / 2 / K, b[3] / 2 / K))
    back, front = row == 5 and col in (5, 7), row == 5 and col in (2, 3, 4)
    # Base de la antena: lo más alto de la cabeza (de perfil, a partir del ojo, porque el ala puede tapar).
    ys, xs = np.nonzero(mor(solid, cv2.MORPH_OPEN, 12)); ant = None
    if row in (0, 1, 2) and eyes: ant = (eyes[0][0] + 13, eyes[0][1] - 26.5)
    elif len(ys): ant = (float(np.median(xs[ys <= ys.min() + K])) / K, ys.min() / K + .5)
    eye = np.zeros_like(solid)
    for x, y, rx, ry in eyes: eye |= ((XX - x) / rx) ** 2 + ((YY - y) / ry) ** 2 <= 1
    # --- zonas: careta de color, vientre claro y el resto
    face = solid & (lab[..., 1] > 24) & (lab[..., 2] > 30) & (L > 38)
    belly = solid & (L > 66) & ~face & ~eye
    keep = lambda m, amin: np.any([c[0] for c in comps(m, amin)] or [np.zeros_like(m)], 0)
    face = keep(mor(mor(face, cv2.MORPH_CLOSE, 1.5), cv2.MORPH_OPEN, 1.2), 60)
    belly = keep(mor(mor(belly, cv2.MORPH_CLOSE, 2), cv2.MORPH_OPEN, 3), 150) & ~face
    if row in (3, 5):
        for m, ar, ce, st in comps(dark & ~eye, 45):
            if st[2] > 1.25 * st[3] and ar < 200:
                ring = mor(m, cv2.MORPH_DILATE, 2) & ~m
                if face[ring].mean() > .32: slits |= m
    if row in (4, 7) or back: belly[:] = False
    if row == 5:   # los dedos asoman por abajo: no son careta
        yb = np.nonzero(solid)[0].max() / K
        for m, ar, ce, st in comps(face, 1):
            if ce[1] > yb - 14: face &= ~m
    face &= ~eye; face |= slits
    thick = mor(solid, cv2.MORPH_OPEN, 7)
    thin = solid & ~mor(thick, cv2.MORPH_DILATE, 1) & ~face & ~belly
    hullc = solid & ~face & ~belly & ~eye & ~thin
    # --- relieve: cada zona es una plancha con su canto redondeado
    dome = G(dist(solid).clip(0, 26), 2) ; dome = np.sqrt(dome / 26) * 20
    H = dome.copy(); seam = np.zeros((N, N), np.float32); inset = seam.copy(); riv = np.zeros_like(solid)
    det = G(fine[..., 0], .5) - G(fine[..., 0], 3)          # plumas: serán láminas
    # Ala: donde el plumaje tiene mucho contraste; o lo que sale del cuerpo.
    wing = np.clip((G(np.abs(det), 3) - 3.2) / 2.0, 0, 1)
    if row in (3, 4, 6, 7): wing = np.maximum(wing, G(solid & ~mor(solid, cv2.MORPH_OPEN, 24), 1.5))
    for m in (face, belly, hullc, thin):
        if not m.any(): continue
        d = dist(m); H += np.sqrt(np.clip(d / 2.2, 0, 1)) * 2.0
        seam = np.maximum(seam, np.where(m, np.clip(1.25 - d, 0, 1), 0))
        if m is thin: continue
        flat = (wing < .35) | (m is not hullc)
        d = dist(suave(m, 2.2)) if m is not face else d
        inset = np.maximum(inset, np.where(m & flat, np.clip(1 - np.abs(d - (5.6 if m is not face else 99)) / .5, 0, 1), 0))
        # remaches entre el borde y la junta
        cs, _ = cv2.findContours((d > (3.1 if m is not face else 2.6)).astype(np.uint8), cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_NONE)
        for c in cs:
            c = c[:, 0]
            if len(c) < 60 * K: continue
            top = c[:, 1].argmin(); c = np.roll(c, -top, 0)
            n = max(3, int(len(c) / K / (15 if m is not face else 12)))
            for x, y in c[(np.arange(n) * len(c) / n).astype(int)]:
                if flat[y, x] and not eye[max(0, y - 2 * K):y + 2 * K, max(0, x - 2 * K):x + 2 * K].any():
                    riv |= (XX - x / K) ** 2 + (YY - y / K) ** 2 < 1.0 ** 2
    H -= inset * 1.1
    H += np.where(hullc | thin, np.clip(det, -14, 14) * (.035 + .10 * wing), np.clip(det, -8, 8) * .015)
    rd = dist(riv); H += np.sqrt(np.clip(rd / 1.1, 0, 1)) * 1.5
    H = G(H, .28)
    gx, gy = cv2.Sobel(H, cv2.CV_32F, 1, 0, ksize=3) / 8 * K, cv2.Sobel(H, cv2.CV_32F, 0, 1, ksize=3) / 8 * K
    nz = 1 / np.sqrt(1 + gx * gx + gy * gy); nx, ny = -gx * nz, -gy * nz
    # --- luz y reflejo del entorno (cielo claro, horizonte oscuro, suelo cálido)
    dif = np.clip(nx * -.42 + ny * -.62 + nz * .66, 0, 1)
    up = -ny + BRUSH * .10
    env = np.interp(up, [-1, -.45, -.12, .02, .22, .5, .8, 1], [.30, .40, .34, .42, .72, .64, .95, 1])
    spec = np.clip(nx * -.36 + ny * -.52 + nz * .775, 0, 1) ** 26
    ao = np.clip(L / 100, 0, 1)
    out = np.zeros((N, N, 3), np.float32)
    def metal(lo, hi, refl): return mix(np.ones((N, N, 3), np.float32) * np.float32(lo), hi, dif * (1 - refl) + env * refl)
    gun = metal([.09, .11, .15], [.74, .81, .92], .5); gun *= (.62 + 1.0 * np.clip(G(ao, 1.2), 0, .55))[..., None]
    steel = metal([.42, .45, .50], [1.06, 1.07, 1.08], .38)
    paint = metal([.62, .15, .02], [1.1, .56, .14], .25)
    dk = metal([.05, .055, .07], [.50, .53, .58], .6)
    for m, col in ((hullc, gun), (thin, dk), (belly, steel), (face, paint)):
        out = mix(out, col, G(m, .22))
    out = mix(out, [1, 1, 1], spec * np.where(face, .75, .55))
    out = mix(out, [.03, .035, .045], seam * .62 + inset * .72)
    out = mix(out, mix(steel, [1, 1, 1], spec * .8), G(riv, .2))
    out = mix(out, [.03, .03, .04], ((dist(~riv) < .5) & ~riv) * .6) if riv.any() else out
    # --- luces
    g = np.float32(glow); lit = np.zeros((N, N), np.float32); hot = lit.copy()
    for x, y, rx, ry in eyes:
        r = np.sqrt(((XX - x) / rx) ** 2 + ((YY - y) / ry) ** 2)
        aa = lambda e, w=.06: np.clip((e - r) / w + .5, 0, 1)
        out = mix(out, mix(np.zeros((N, N, 3), np.float32) + .16, [.80, .84, .9], env), aa(1.12))   # aro
        out = mix(out, [.02, .025, .035], aa(.94))                                                   # cristal
        ringl = np.clip(1 - np.abs(r - .60) / .15, 0, 1) ** .7; core = np.clip((.30 - r) / .1 + .5, 0, 1)
        scan = .93 + .07 * (np.sin(YY * 2 * np.pi / 1.6) > 0)
        hot = np.maximum(hot, np.maximum(ringl, core * 1.05) * aa(.9) * scan)
        gl = ((XX - x + rx * .38) / (rx * .26)) ** 2 + ((YY - y + ry * .48) / (ry * .17)) ** 2
        out = mix(out, [1, 1, 1], np.clip(1.3 - gl, 0, 1) * .55)
    for m, ar, ce, st in comps(slits, 10):   # ojo cerrado: rendija negra con una línea de luz tenue
        d = dist(m); out = mix(out, [.02, .025, .035], G(m, .25)); hot = np.maximum(hot, np.clip((d - d.max() * .55) * 2.2, 0, 1) * .3)
    if belly.any() and row in (3, 6):
        d = dist(belly); y, x = np.unravel_index(d.argmax(), d.shape); x, y = np.median(np.nonzero(belly)[1]) / K, y / K
        r = np.hypot(XX - x, YY - y); aa = lambda e: np.clip((e - r) * 2 + .5, 0, 1)
        out = mix(out, dk, aa(8.2)); out = mix(out, [.02, .02, .03], aa(6.6))
        tri = np.abs(((np.arctan2(YY - y, XX - x) / np.pi * 3) % 1) - .5) < .40
        hot = np.maximum(hot, np.maximum(aa(5.8) * (r > 3.4) * tri, aa(2.2)))
    if row in (4, 7) or (row == 5 and back):
        b = mor(solid, cv2.MORPH_OPEN, 20); ys, xs = np.nonzero(b); x, y0, y1 = np.median(xs) / K, ys.min() / K, ys.max() / K
        for t in (.38, .53, .68):
            y = y0 + (y1 - y0) * t; r = np.abs(XX - x) / 4.6 + np.abs(YY - y) / 3.4
            out = mix(out, dk * .6, np.clip((1.5 - r) * 4, 0, 1)); hot = np.maximum(hot, np.clip((1 - r) * 4, 0, 1) * .95)
    hot = G(hot, .18)
    halo = np.clip(G(hot, 2.2) * .85 + G(hot, 5) * .55, 0, 1)
    out = 1 - (1 - np.clip(out, 0, 1)) * (1 - halo[..., None] * g * .75)
    out = mix(out, g, hot); out = mix(out, [1, 1, .95], np.clip(hot - .72, 0, 1) * 1.6)
    # canto oscuro de la silueta
    out = mix(out, [.02, .025, .035], np.clip(1.0 - dist(solid), 0, 1) * .55 * (A > .3))
    # antena: varilla con bola encendida
    if ant is not None:
        x, y = ant; x2, y2 = x + ANT[0] * (1 if row in (0, 1, 2, 5) and not front else .35), y - ANT[1]
        t = np.clip(((XX - x) * (x2 - x) + (YY - y) * (y2 - y)) / ((x2 - x) ** 2 + (y2 - y) ** 2), 0, 1)
        rod = np.clip((1.05 - np.hypot(XX - x - t * (x2 - x), YY - y - t * (y2 - y))) * 3 + .5, 0, 1)
        side = np.clip((XX - x - t * (x2 - x)) / 2 + .5, 0, 1)
        base = np.clip((1 - ((XX - x) / 4.2) ** 2 - ((YY - y - 1.2) / 2.4) ** 2) * 3, 0, 1)
        out = mix(out, mix(np.zeros_like(out) + .75, [.18, .2, .25], side), rod); out = mix(out, dk * 1.3, base)
        rb = np.hypot(XX - x2, YY - y2); ball = np.clip((2.9 - rb) * 3 + .5, 0, 1)
        out = mix(out, mix(np.zeros_like(out) + g * .75, [1, 1, .92], np.clip(1.15 - np.hypot(XX - x2 + .8, YY - y2 + .9) / 2.4, 0, 1)), ball)
        A = np.maximum(A, np.maximum(np.maximum(rod, ball), base)); a = np.maximum(a, cv2.resize(np.maximum(np.maximum(rod, ball), base), (C, C), interpolation=cv2.INTER_AREA))
    q = np.dstack([np.clip(out, 0, 1) * A[..., None], A])
    q = cv2.resize(q, (C, C), interpolation=cv2.INTER_AREA)
    q[..., :3] /= np.maximum(q[..., 3:], 1e-3); q[..., 3] = a
    return (q.clip(0, 1) * 255).round().astype(np.uint8)

if __name__ == '__main__':
    glow = [float(v) for v in (sys.argv[3] if len(sys.argv) > 3 else '1,.72,.18').split(',')]
    s = np.array(Image.open(sys.argv[1]).convert('RGBA')); o = np.zeros_like(s)
    only = set(eval(sys.argv[4])) if len(sys.argv) > 4 else None
    for r in range(8):
        for c in range(11):
            if only and (r, c) not in only: continue
            z = np.s_[r * C:r * C + C, c * C:c * C + C]; o[z] = cell(s[z], r, glow, c)
    Image.fromarray(o).save(sys.argv[2], optimize=True)
