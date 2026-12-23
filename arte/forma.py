"""Modellatore a campi di distanza: scolpisce una figura, la illumina e la riduce a pixel della tavolozza comune."""
import numpy as np
from PIL import Image
from tavolozza import TAV, TONI, NERO, tinta



def grana(h, w, seme=7):
    """Un velo di disturbo, meno di mezzo tono: rompe le fasce senza fare retino."""
    return np.random.default_rng(seme).random((h, w)) - .5


V = lambda *a: np.array(a, float)
lun = lambda a: np.sqrt((a * a).sum(-1))


def rot(x=0, y=0, z=0):
    x, y, z = np.radians([x, y, z])
    cx, sx, cy, sy, cz, sz = np.cos(x), np.sin(x), np.cos(y), np.sin(y), np.cos(z), np.sin(z)
    return np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])


# ---- Primitive ----
def sfera(c, r):
    c = V(*c)
    return lambda p: lun(p - c) - r


def elli(c, r):
    c, r = V(*c), V(*r)

    def f(p):
        q = p - c
        k0, k1 = lun(q / r), lun(q / (r * r))
        return np.where(k1 > 1e-9, k0 * (k0 - 1) / np.maximum(k1, 1e-9), -r.min())
    return f


def caps(a, b, r1, r2=None):
    a, b = V(*a), V(*b)
    r2 = r1 if r2 is None else r2
    ab = b - a

    def f(p):
        t = np.clip((p - a) @ ab / (ab @ ab), 0, 1)
        return lun(p - a - t[:, None] * ab) - (r1 + (r2 - r1) * t)
    return f


def filo(punti, r):
    """Catena di capsule; r può essere una lista di raggi."""
    r = [r] * len(punti) if np.isscalar(r) else r
    return unisci(*[caps(punti[i], punti[i + 1], r[i], r[i + 1]) for i in range(len(punti) - 1)])


def scat(c, m, t=0.03):
    c, m = V(*c), V(*m) - t

    def f(p):
        q = np.abs(p - c) - m
        return lun(np.maximum(q, 0)) + np.minimum(q.max(-1), 0) - t
    return f


def cil(c, r, h, t=0.02, asse=1, r2=None):
    """Cilindro (o tronco di cono, raggio r in basso e r2 in alto) di mezza altezza h."""
    c = V(*c)
    r2 = r if r2 is None else r2
    altri = [i for i in range(3) if i != asse]

    def f(p):
        q = p - c
        y = q[:, asse]
        rr = r + (r2 - r) * np.clip((y + h) / (2 * h), 0, 1)
        dx, dy = lun(q[:, altri]) - rr + t, np.abs(y) - h + t
        return (np.hypot(np.maximum(dx, 0), np.maximum(dy, 0)) + np.minimum(np.maximum(dx, dy), 0) - t) * (0.85 if r2 != r else 1)
    return f


def toro(c, R, r, asse=1):
    c = V(*c)
    altri = [i for i in range(3) if i != asse]

    def f(p):
        q = p - c
        return np.hypot(lun(q[:, altri]) - R, q[:, asse]) - r
    return f


# ---- Operazioni ----
def unisci(*f):
    return lambda p: np.minimum.reduce([g(p) for g in f])


def fondi(k, *f):
    def g(p):
        d = f[0](p)
        for h in f[1:]:
            e = h(p)
            t = np.clip(.5 + .5 * (e - d) / k, 0, 1)
            d = e * (1 - t) + d * t - k * t * (1 - t)
        return d
    return g


def togli(f, *g):
    return lambda p: np.maximum.reduce([f(p)] + [-h(p) for h in g])


def scava(k, f, *g):
    def r(p):
        d = f(p)
        for h in g:
            e = -h(p)
            t = np.clip(.5 - .5 * (e - d) / -k, 0, 1)
            d = d * (1 - t) + e * t + k * t * (1 - t)
        return d
    return r


def taglia(f, g):
    return lambda p: np.maximum(f(p), g(p))


def guscio(f, s):
    return lambda p: np.abs(f(p)) - s


def specchio(f):
    return lambda p: f(np.column_stack([np.abs(p[:, 0]), p[:, 1], p[:, 2]]))


def sposta(f, t=(0, 0, 0), r=None, s=1.0):
    t, m = V(*t), (np.eye(3) if r is None else r)
    return lambda p: f((p - t) @ m / s) * s


def piano(n, d):
    n = V(*n) / np.linalg.norm(n)
    return lambda p: p @ n - d


def gonfia(f, r):
    return lambda p: f(p) - r


def mosso(f, amp, freq, fase=0):
    return lambda p: f(p) + amp * np.sin(p[:, 0] * freq + fase) * np.sin(p[:, 1] * freq * 1.1) * np.sin(p[:, 2] * freq + 1)


# ---- Trame ----
def rumore(p, f):
    q = p * f
    i = np.floor(q)
    u = q - i
    u = u * u * (3 - 2 * u)
    out = 0
    for dx in (0, 1):
        for dy in (0, 1):
            for dz in (0, 1):
                c = i + (dx, dy, dz)
                h = np.sin(c @ V(127.1, 311.7, 74.7)) * 43758.5453
                w = np.where(dx, u[:, 0], 1 - u[:, 0]) * np.where(dy, u[:, 1], 1 - u[:, 1]) * np.where(dz, u[:, 2], 1 - u[:, 2])
                out = out + w * (h - np.floor(h))
    return out * 2 - 1


TRAME = {
    "": lambda p: 0,
    "pelle": lambda p: .035 * rumore(p, 6),
    "legno": lambda p: .10 * np.sin(p[:, 1] * 26 + 3 * rumore(p, 2.2)) * .6 + .06 * rumore(p, 9),
    "legnox": lambda p: .10 * np.sin(p[:, 0] * 26 + 3 * rumore(p, 2.2)) * .6 + .06 * rumore(p, 9),
    "pietra": lambda p: .13 * rumore(p, 4) + .08 * rumore(p, 11),
    "pelo": lambda p: .16 * np.sin(np.arctan2(p[:, 0], p[:, 2] + .3) * 34 + 2.5 * rumore(p, 2.5)) + .05 * rumore(p, 9),
    "ciocche": lambda p: .17 * np.sin(p[:, 0] * 22 + 3 * np.sin(p[:, 1] * 2.2) + 2 * rumore(p, 2)),
    "maglia": lambda p: .2 * np.sin(p[:, 0] * 24) * np.sin(p[:, 1] * 24),
    "stoffa": lambda p: .10 * np.sin(p[:, 0] * 9 + 2.5 * rumore(p, 1.6)),
    "bende": lambda p: -.30 * (np.abs(np.mod(p[:, 1] * 3.4 + .8 * p[:, 0] + .5 * np.sin(p[:, 0] * 3) + .35 * rumore(p, 1.4), 1) - .5) > .40) + .05 * rumore(p, 9),
    "scaglie": lambda p: .15 * np.sin(p[:, 0] * 15 + np.pi * np.floor(p[:, 1] * 5)) * np.abs(np.sin(p[:, 1] * 15.7)) + .06 * rumore(p, 8),
    "ruggine": lambda p: .10 * rumore(p, 5) - .14 * (rumore(p, 9) > .35),
    "marmo": lambda p: .12 * np.sin(p[:, 0] * 5 + p[:, 1] * 3 + 4 * rumore(p, 1.5)),
}


class Materia:
    def __init__(s, scala, trama="", luce=None, lucido=0.0, gamma=1.0, base=0.0):
        s.scala, s.trama, s.luce, s.lucido, s.gamma, s.base = scala, trama, luce, lucido, gamma, base


class Scena:
    def __init__(s):
        s.pezzi = []

    def __call__(s, mat, *forme):
        m = mat if isinstance(mat, Materia) else Materia(mat)
        for f in forme:
            s.pezzi.append((m, f))
        return s

    def d(s, p):
        return np.minimum.reduce([f(p) for _, f in s.pezzi])

    def chi(s, p):
        return np.argmin(np.array([f(p) for _, f in s.pezzi]), 0)


def marcia(sc, o, d, tmax, passi=70, eps=.004):
    n = len(o)
    t, vivo, preso = np.zeros(n), np.arange(n), np.zeros(n, bool)
    for _ in range(passi):
        if not len(vivo):
            break
        h = sc.d(o[vivo] + t[vivo, None] * d[vivo])
        colp = h < eps
        preso[vivo[colp]] = True
        t[vivo[~colp]] += h[~colp] * .9
        vivo = vivo[(~colp) & (t[vivo] < tmax)]
    return t, preso


def normale(sc, p, e=.012):
    k = np.array([[1, -1, -1], [-1, -1, 1], [-1, 1, -1], [1, 1, 1]], float)
    n = sum(v * sc.d(p + v * e)[:, None] for v in k)
    return n / np.maximum(lun(n)[:, None], 1e-9)


def ombra(sc, p, n, L, tmax=3.2, k=7):
    t, r = np.full(len(p), .06), np.ones(len(p))
    o = p + n * .03
    for _ in range(18):
        h = sc.d(o + t[:, None] * L)
        r = np.minimum(r, np.clip(k * h / t, 0, 1))
        t += np.clip(h, .04, .3)
        if t.min() > tmax:
            break
    return r


def occlusione(sc, p, n):
    o = 0
    for k, h in enumerate((.08, .2, .42)):
        o = o + (h - sc.d(p + n * h)) / h * (.5 ** k)
    return np.clip(1 - .55 * o, .15, 1)


def scatta(sc, w=64, h=64, vista=2.2, centro=(0, 0, 0), gira=0, china=0, ss=3, chiave=(-.55, .72, .62), bordo=(.85, .35, -.45), forza_bordo=.42, retino=.75, contorno=True, amb=.17, linee=2, esposizione=1.0):
    """Ritorna una matrice h×w di indici della tavolozza (0 = trasparente)."""
    M = rot(china, 0, 0) @ rot(0, gira, 0)  # mondo → vista
    c = V(*centro)
    W, H = w * ss, h * ss
    asp = h / w
    xs = (np.arange(W) + .5) / W * 2 - 1
    ys = 1 - (np.arange(H) + .5) / H * 2
    gx, gy = np.meshgrid(xs * vista, ys * vista * asp)
    ov = np.column_stack([gx.ravel(), gy.ravel(), np.full(W * H, 6.0)])
    o = ov @ M + c
    d = np.tile(V(0, 0, -1) @ M, (W * H, 1))
    t, preso = marcia(sc, o, d, 12)
    idx = np.where(preso)[0]
    p = o[idx] + t[idx, None] * d[idx]
    n = normale(sc, p)
    chi = sc.chi(p)
    nv = n @ M.T
    L = V(*chiave) / np.linalg.norm(chiave)
    B = V(*bordo) / np.linalg.norm(bordo)
    Lw = L @ M
    diff = np.clip(nv @ L, 0, 1)
    sh = ombra(sc, p, n, Lw)
    ao = occlusione(sc, p, n)
    riemp = np.clip(nv @ V(.6, .1, .75), 0, 1) * .16
    cielo = np.clip(nv[:, 1] * .5 + .5, 0, 1) * .12
    fres = (1 - np.clip(nv[:, 2], 0, 1)) ** 2
    rim = np.clip(nv @ B + .25, 0, 1) * fres * forza_bordo
    semi = L + V(0, 0, 1)
    semi = semi / np.linalg.norm(semi)
    spec = np.clip(nv @ semi, 0, 1)
    lum = (amb + riemp + cielo) * ao + diff * (.12 + .88 * sh) * .72
    out = np.zeros(len(p))
    for k, (m, _) in enumerate(sc.pezzi):
        s = chi == k
        if not s.any():
            continue
        l = lum[s] + rim[s] + m.base
        l = l + TRAME[m.trama](p[s]) * (.45 + .55 * np.clip(l * 1.6, 0, 1))
        if m.lucido:
            l = l + m.lucido * (spec[s] ** 22 * 1.1 + spec[s] ** 6 * .28) * (.25 + .75 * sh[s]) - .10 * m.lucido
        if m.luce is not None:
            l = m.luce + (.25 if m.luce > .1 else .04) * np.clip(nv[s, 2], 0, 1)
        out[s] = np.clip(l * esposizione, 0, 1) ** m.gamma
    # Riduzione: materia di maggioranza, luce media.
    chi_img = np.full(W * H, -1)
    chi_img[idx] = chi
    lum_img = np.zeros(W * H)
    lum_img[idx] = out
    prof = np.full(W * H, -9.0)
    prof[idx] = 6 - t[idx]
    blocchi = lambda a: a.reshape(h, ss, w, ss).transpose(0, 2, 1, 3).reshape(h, w, ss * ss)
    cb, lb, pb = blocchi(chi_img), blocchi(lum_img), blocchi(prof)
    img = np.zeros((h, w), np.uint8)
    materia = np.full((h, w), -1)
    tono = np.zeros((h, w))
    quanti = np.stack([(cb == k).sum(-1) for k in range(len(sc.pezzi))], -1)
    pieno = quanti.sum(-1) > ss * ss * .45
    materia[pieno] = quanti.argmax(-1)[pieno]
    for k in range(len(sc.pezzi)):
        s = materia == k
        if s.any():
            m = cb[s] == k
            tono[s] = (lb[s] * m).sum(-1) / m.sum(-1)
    pr = np.where(pieno, np.median(pb, -1), -9)
    luce = tono + grana(h, w) * retino / TONI
    if linee:
        # Linee interne: il pixel più lontano, accanto a uno stacco di profondità, scende di tono.
        scuro = np.zeros((h, w))
        for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
            v = np.roll(pr, (dy, dx), (0, 1))
            st = pieno & (v - pr > .22) & (v > -8)
            scuro[st] += 1
        luce = luce - np.minimum(scuro, 2) * linee * .075
    for k, (m, _) in enumerate(sc.pezzi):
        s = materia == k
        img[s] = tinta(m.scala, luce[s].clip(0, 1))
    if contorno:
        vicino = np.zeros((h, w), bool)
        for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
            q = np.zeros((h, w), bool)
            q[max(0, dy):h + min(0, dy), max(0, dx):w + min(0, dx)] = pieno[max(0, -dy):h + min(0, -dy), max(0, -dx):w + min(0, -dx)]
            vicino |= q
        img[vicino & ~pieno] = NERO
    return img


def salva(img, nome, trasparente=True):
    im = Image.fromarray(img.astype(np.uint8), "P")
    im.putpalette(TAV.ravel().tolist())
    kw = {"transparency": 0} if trasparente else {}
    im.save(nome, optimize=True, **kw)


def foglio(imgs, nome, col=6, scala=4, sfondo=(38, 34, 44)):
    """Foglio di controllo, solo per guardare il risultato."""
    h, w = max(i.shape[0] for i in imgs), max(i.shape[1] for i in imgs)
    righe = (len(imgs) + col - 1) // col
    out = np.zeros((righe * (h + 4), col * (w + 4), 3), np.uint8) + np.array(sfondo, np.uint8)
    for k, i in enumerate(imgs):
        y, x = k // col * (h + 4) + 2, k % col * (w + 4) + 2
        z = out[y:y + i.shape[0], x:x + i.shape[1]]
        z[i > 0] = TAV[i[i > 0]]
    Image.fromarray(out).resize((out.shape[1] * scala, out.shape[0] * scala), Image.NEAREST).save(nome)
