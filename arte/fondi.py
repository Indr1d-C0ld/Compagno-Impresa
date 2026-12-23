"""Pietre, pergamene e finestre a nove parti, e la schermata del titolo a 320×200."""
from forma import *
from PIL import Image
from tavolozza import INIZIO, ind, tinta


def periodico(h, w, scala, seme, p=1.0):
    """Rumore che si ripete senza giunte: banda di frequenze intorno a `scala` pixel."""
    r = np.random.default_rng(seme).standard_normal((h, w))
    fy, fx = np.fft.fftfreq(h)[:, None], np.fft.fftfreq(w)[None]
    f = np.hypot(fx, fy)
    a = np.fft.ifft2(np.fft.fft2(r) * np.exp(-((np.log2(np.maximum(f, 1e-6) * scala)) ** 2) / p)).real
    return a / np.abs(a).max()


def _tona(v, scala, retino=.5, seme=11):
    """Porta una mappa di luce 0-1 sui sedici toni di una scala VGA."""
    h, w = v.shape
    return (INIZIO[scala] + np.floor(v * TONI + grana(h, w, seme) * retino).clip(0, TONI - 1)).astype(np.uint8)


def _luce(alt, forza=1.0):
    """Luce radente da in alto a sinistra su una mappa di altezze che si ripete."""
    gy, gx = np.roll(alt, -1, 0) - np.roll(alt, 1, 0), np.roll(alt, -1, 1) - np.roll(alt, 1, 1)
    return (gx * .75 + gy) * forza


def _sassi(n, quanti, seme):
    """Lastre irregolari senza giunte: distanza dal bordo e numero della lastra."""
    rng = np.random.default_rng(seme)
    passo = n / quanti
    c = np.array([((i + .5 + .5 * (j % 2) + rng.uniform(-.30, .30)) * passo, (j + .5 + rng.uniform(-.28, .28)) * passo) for j in range(quanti) for i in range(quanti)])
    yy, xx = np.mgrid[0:n, 0:n]
    ondula = periodico(n, n, 12, seme + 1) * 2.4
    d = np.stack([np.hypot((xx + ondula - x + n / 2) % n - n / 2, ((yy + ondula - y + n / 2) % n - n / 2) * 1.12) for x, y in c])
    o = np.sort(d, 0)
    return o[1] - o[0], d.argmin(0), rng


def muro():
    """Il pavimento della segreta, 128×128: lastre di pietra spaccate, grigie e fredde."""
    n = 128
    bordo, chi, rng = _sassi(n, 6, 21)
    n1, n2, n3 = periodico(n, n, 8, 1), periodico(n, n, 3, 2), periodico(n, n, 22, 3)
    # Crepe: dove un rumore liscio passa per lo zero.
    crepa = np.exp(-(np.abs(periodico(n, n, 18, 6)) / .035) ** 2) * (n3 > .05)
    alt = np.clip(bordo / 3.2, 0, 1) * 2.2 + n1 * 1.1 + n2 * .9 - crepa * 1.4
    alza = rng.uniform(-.035, .04, 64)[chi]
    v = .215 + alza + n3 * .03 + _luce(alt, .040) - .15 * np.clip(1 - bordo / 1.7, 0, 1) - .05 * crepa
    out = _tona(np.clip(v, .02, .50), "grigio", .7)
    fredde = np.isin(chi, rng.choice(36, 15, replace=False))
    out[fredde] = (out[fredde] - INIZIO["grigio"]) + INIZIO["ferro"]
    musco = (periodico(n, n, 16, 9) + n2 * .25 > .52) & (bordo < 4)
    out[musco] = _tona(np.clip(v + .05, .06, .42), "muschio", .7)[musco]
    return out


def _distanza(n):
    yy, xx = np.mgrid[0:n, 0:n]
    su = np.minimum.reduce([xx, yy, n - 1 - xx, n - 1 - yy])
    chiaro = np.minimum(xx, yy) <= np.minimum(n - 1 - xx, n - 1 - yy)
    return yy, xx, su, chiaro


def pergamena(n=72, b=12):
    """Foglio invecchiato, nove parti da 12: orlo bruciato, macchie e fibre."""
    yy, xx, d, chiaro = _distanza(n)
    m = n - 2 * b
    tre = lambda a: np.roll(np.tile(a, (2, 2))[:n, :n], (b, b), (0, 1))
    macchie, fibre, orlo_ = tre(periodico(m, m, 17, 3)), tre(periodico(m, m, 2.6, 4)), tre(periodico(m, m, 5, 8))
    ang = np.hypot(np.maximum(5 - np.minimum(xx, n - 1 - xx), 0), np.maximum(5 - np.minimum(yy, n - 1 - yy), 0))
    orlo = d + .5 - 1.6 + orlo_ * 1.7 - np.maximum(ang - 3.8, 0)
    e = np.maximum(orlo, 0)
    v = .845 + macchie * .055 + fibre * .035 - .52 * np.exp(-e / 1.6) - .10 * np.exp(-e / 6)
    v = v + np.where((orlo < 2.4) & (orlo >= 1), np.where(chiaro, .10, -.06), 0)
    out = _tona(np.clip(v, .06, .99), "carta", .45)
    cotto = (orlo >= 0) & (orlo < 1)
    out[cotto] = _tona(np.full((n, n), .17), "bruno", 1)[cotto]
    out[orlo < 0] = 0
    ombra = (np.roll(orlo, (1, 1), (0, 1)) >= 0) & (orlo < 0) & (np.minimum(yy, xx) > 1)
    out[ombra] = NERO
    return out


def _telaio(n, profilo, centro, seme=5, mosso=.8):
    """Cornice da un profilo, dal bordo verso l'interno: (scala, tono in luce, tono in ombra) per ogni pixel."""
    yy, xx, d, chiaro = _distanza(n)
    r = np.random.default_rng(seme).integers(-1, 2, (n, n)) * (np.random.default_rng(seme + 1).random((n, n)) < mosso * .5)
    out = centro.copy()
    for k, (scala, luce, buio) in enumerate(profilo):
        s = d == k
        t = np.where(chiaro, luce, buio)
        t = np.clip(t + (r if min(luce, buio) > 0 else 0), 0, 15)
        out[s] = (INIZIO[scala] + t)[s]
    return out


def _borchia(out, cy, cx, r, scala, forte=1.0):
    yy, xx = np.mgrid[0:out.shape[0], 0:out.shape[1]]
    X, Y = (xx - cx) / r, (yy - cy) / r
    q = X * X + Y * Y
    z = np.sqrt(np.clip(1 - q, 0, 1))
    l = np.clip(.12 + forte * (.62 * np.clip(-.55 * X - .62 * Y + .56 * z, 0, 1) + .35 * np.clip(-.40 * X - .45 * Y + .80 * z, 0, 1) ** 12), 0, 1)
    s, o = q <= 1, (q > 1) & (q <= (1 + 1.05 / r) ** 2)
    out[o] = NERO
    out[s] = (INIZIO[scala] + np.floor(l * 15.9).astype(int))[s]


def cornice(oro=False, n=48, b=8):
    """Finestra di pietra scolpita, nove parti da 8: filo di bronzo, gola, borchie agli angoli."""
    m = n - 2 * b
    fondo = np.roll(np.tile(periodico(m, m, 7, 9) * .05 + periodico(m, m, 2.6, 13) * .045, (2, 2))[:n, :n], (b, b), (0, 1))
    centro = _tona(np.clip(.165 + fondo, .04, .32), "ferro", .5)
    if oro:
        p = [("ferro", 0, 0), ("oro", 13, 7), ("oro", 10, 5), ("oro", 6, 9), ("oro", 3, 11), ("ferro", 0, 0), ("ferro", 2, 5), ("ferro", 1, 3)]
    else:
        p = [("ferro", 0, 0), ("grigio", 11, 5), ("grigio", 8, 4), ("grigio", 7, 3), ("bruno", 3, 10), ("bruno", 9, 4), ("ferro", 0, 0), ("ferro", 1, 4)]
    out = _telaio(n, p, centro)
    # Tacche nella cornice, ogni 16 pixel come il passo della ripetizione.
    yy, xx, d, _ = _distanza(n)
    if not oro:
        for a, z in ((xx, yy), (yy, xx)):
            t = ((a - b) % 16 == 7) & (d >= 1) & (d <= 3) & (np.minimum(z, n - 1 - z) <= 3)
            out[t] = (INIZIO["grigio"] + 2)
            t = ((a - b) % 16 == 8) & (d >= 1) & (d <= 3) & (np.minimum(z, n - 1 - z) <= 3)
            out[t] = (INIZIO["grigio"] + 10)
    for cy in (3.5, n - 4.5):
        for cx in (3.5, n - 4.5):
            _borchia(out, cy, cx, 3.2, "oro", 1.0 if oro else .86)
    out[0, 0] = out[0, -1] = out[-1, 0] = out[-1, -1] = 0
    return out


def tasto(scala, giu=False, n=24):
    """Tasto scolpito, nove parti da 4: spigolo vivo, faccia granulosa, ombra sotto."""
    yy, xx, d, chiaro = _distanza(n)
    r = np.roll(np.tile(periodico(16, 16, 3, 12), (2, 2))[:n, :n], (4, 4), (0, 1))
    mezzo = {"grigio": .40, "oro": .60, "rosso": .42}[scala]
    faccia = mezzo + r * (.075 if scala == "grigio" else .05)
    if giu:
        v = faccia - .12
        v = np.where(d == 1, np.where(chiaro, .06, mezzo + .06), v)
        v = np.where(d == 2, np.where(chiaro, .14, mezzo - .06), v)
    else:
        v = np.where(d == 1, np.where(chiaro, mezzo + .30, mezzo - .20), faccia)
        v = np.where(d == 2, np.where(chiaro, mezzo + .12, mezzo - .11), v)
    out = _tona(np.clip(v, .03, .97), scala, .35)
    out[d == 0] = NERO
    for y in (0, -1):
        for x in (0, -1):
            out[y, x] = 0
    return out


def incavo(orlo=None, n=24):
    """Vasca scavata nella pietra per caselle, elenchi e campi; con `orlo` si accende il filo."""
    r = np.roll(np.tile(periodico(16, 16, 4, 31), (2, 2))[:n, :n], (4, 4), (0, 1))
    centro = _tona(np.clip(.085 + r * .035, .01, .2), "ferro", .5)
    p = [("ferro", 0, 0), (orlo, 10, 13), ("ferro", 0, 0), ("ferro", 0, 2)] if orlo else [("ferro", 0, 6), ("ferro", 0, 4), ("ferro", 0, 1), ("ferro", 1, 1)]
    return _telaio(n, p, centro, mosso=0)


def barra(n=32):
    """Fascia di pietra per testata e strumenti, alta tre parti (4-24-4), larga 32 ripetibile."""
    r = periodico(n, n, 6, 41) * .045 + periodico(n, n, 2.4, 42) * .04
    out = _tona(np.clip(.20 + r, .04, .4), "ferro", .5)
    for y, (scala, t) in {0: ("ferro", 0), 1: ("oro", 9), 2: ("oro", 4), 3: ("ferro", 0), n - 4: ("ferro", 0), n - 3: ("oro", 9), n - 2: ("oro", 4), n - 1: ("ferro", 0)}.items():
        out[y] = ind(scala, t)
    for x in (8, 24):
        for y in (1, n - 3):
            out[y, x], out[y, x + 1], out[y + 1, x], out[y + 1, x + 1] = ind("oro", 14), ind("oro", 11), ind("oro", 7), ind("oro", 2)
    return out


def rigo(n=16):
    """Filetto inciso, 16×2."""
    out = np.zeros((2, n), np.uint8)
    out[0], out[1] = ind("ferro", 0), ind("ferro", 6)
    return out


def rigo_carta(n=16):
    out = np.zeros((2, n), np.uint8)
    t = np.random.default_rng(8).integers(5, 9, n)
    out[0] = INIZIO["carta"] + t
    out[1] = INIZIO["carta"] + 15
    return out


def velo():
    """Retino a scacchiera: il modo DOS di spegnere un tasto."""
    out = np.zeros((2, 2), np.uint8)
    out[0, 0] = out[1, 1] = ind("ferro", 1)
    return out


def nicchia(n=64):
    """Fondo dei ritratti: una luce di torcia che si spegne nel buio."""
    yy, xx = np.mgrid[0:n, 0:n]
    r = np.hypot((xx - n * .5) / (n * .62), (yy - n * .42) / (n * .66))
    v = .40 * np.clip(1 - r, 0, 1) ** 1.2 + .035 + periodico(n, n, 5, 51) * .04 * np.clip(1.2 - r, 0, 1)
    return _tona(np.clip(v, .02, .5), "bruno", .8)


def cursore():
    """Una freccia d'acciaio 16×16, raddoppiata: il puntatore del mouse non segue la griglia della pagina."""
    f = ["#...............", "##..............", "#F#.............", "#EF#............", "#EEF#...........", "#DDEF#..........", "#DDDEF#.........", "#CCDDEF#........", "#CCCDDEF#.......", "#BCCCC####......", "#BB#BC#.........", "#B#.#BB#........", "##..#AB#........", "#....#AA#.......", ".....###........", "................"]
    out = np.zeros((16, 16), np.uint8)
    for y, r in enumerate(f):
        for x, c in enumerate(r):
            if c != ".":
                out[y, x] = NERO if c == "#" else ind("oro", int(c, 16))
    return np.kron(out, np.ones((2, 2), np.uint8))


FONDI = {
    "muro": muro, "pergamena": pergamena, "cornice": cornice, "cornice-oro": lambda: cornice(True), "incavo": incavo, "incavo-oro": lambda: incavo("oro"), "incavo-gelo": lambda: incavo("gelo"), "incavo-rosso": lambda: incavo("rosso"),
    "barra": barra, "rigo": rigo, "rigo-carta": rigo_carta, "velo": velo, "nicchia": nicchia, "nicchia-40": lambda: nicchia(40), "nicchia-24": lambda: nicchia(24),
    "tasto": lambda: tasto("grigio"), "tasto-giu": lambda: tasto("grigio", True), "tasto-oro": lambda: tasto("oro"), "tasto-oro-giu": lambda: tasto("oro", True), "tasto-rosso": lambda: tasto("rosso"), "tasto-rosso-giu": lambda: tasto("rosso", True),
}


def insegna(righe=("Compagno", "d'Impresa")):
    """Il nome del gioco in lettere d'oro sbalzate, dal carattere Jacquard 24 (OFL) alla sua misura naturale."""
    import io
    import os
    from fontTools.ttLib import TTFont
    from PIL import ImageDraw, ImageFont
    t = TTFont(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "node_modules", "@fontsource", "jacquard-24", "files", "jacquard-24-latin-400-normal.woff2"))
    t.flavor = None
    b = io.BytesIO()
    t.save(b)
    b.seek(0)
    car = ImageFont.truetype(b, 43)
    fatte = []
    for r in righe:
        im = Image.new("1", (320, 60))
        d = ImageDraw.Draw(im)
        d.fontmode = "1"
        d.text((8, 8), r, font=car, fill=1)
        m = np.array(im)
        x = np.where(m.any(0))[0]
        fatte.append(m[:, x[0]:x[-1] + 1])
    larga, passo = max(m.shape[1] for m in fatte) + 8, 28
    tutto = np.zeros((60 + passo * (len(righe) - 1) + 8, larga), bool)
    for k, m in enumerate(fatte):
        x = (larga - m.shape[1]) // 2
        tutto[k * passo:k * passo + 60, x:x + m.shape[1]] |= m
    y = np.where(tutto.any(1))[0]
    M = np.pad(tutto[y[0]:y[-1] + 1], ((3, 5), (1, 1)))
    h, w = M.shape
    v = lambda dy, dx: np.roll(M, (dy, dx), (0, 1))
    luce, buio = M & ~(v(1, 0) & v(0, 1)), M & ~(v(-1, 0) & v(0, -1))
    yy = np.mgrid[0:h, 0:w][0]
    fascia = ((yy - 3) % passo) / 25
    tono = np.where(fascia < .48, 13 - fascia * 9, 6 + (fascia - .48) * 9) + grana(h, w, 5) * 1.2
    tono = np.where(luce, 15, np.where(buio, 4, np.clip(tono, 4, 13)))
    out = np.zeros((h, w), np.uint8)
    giro = lambda m, r: np.logical_or.reduce([np.roll(m, (dy, dx), (0, 1)) for dy in range(-r, r + 1) for dx in range(-r, r + 1) if abs(dy) + abs(dx) <= r + (r > 1)])
    orlo = giro(M, 1)
    out[np.roll(giro(M, 2), 1, 0)] = NERO
    out[orlo] = ind("rosso", 4)
    out[np.roll(M, 1, 0) & ~M] = ind("rosso", 2)
    out[M] = (INIZIO["oro"] + np.floor(tono).astype(int))[M]
    return out


def soglia(w=320, h=200, ss=2):
    """Quattro eroi davanti a un portone, luce di torce. In alto resta il buio per il titolo; gli eroi stanno nei 200 pixel centrali, quelli che vede un telefono."""
    M = Materia
    s = Scena()
    PI = M("pietra", "pietra")
    muro_ = lambda z: (lambda p: p[:, 2] - z)
    s(PI, togli(lambda p: p[:, 2] + 0.0, cil((0, 1.9, 0), 1.25, 1.2, asse=2), scat((0, .8, 0), (1.25, 1.2, 1.2))))
    s(M("pietra", "pietra", base=.02), lambda p: p[:, 1] + .02 * np.sin(p[:, 0] * 5) * np.sin(p[:, 2] * 5))
    # Conci dell'arco e pilastri.
    A = M("roccia", "pietra")
    s(A, *[sposta(scat((0, 1.45, 0), (.17, .20, .16), .04), (0, 1.9, .05), rot(0, 0, a)) for a in range(-90, 91, 15)])
    s(A, *[scat((x * 1.45, y, .05), (.22 + .03 * (k % 2), .185, .18), .04) for x in (-1, 1) for k, y in enumerate(np.arange(.2, 1.9, .38))])
    for x in (-3.1, 3.1, -6.4, 6.4):
        s(A, cil((x, 2.2, .10), .40, 2.6), scat((x, .16, .12), (.56, .18, .50), .05), scat((x, 3.95, .12), (.56, .14, .5), .05), toro((x, .42, .10), .42, .08))
    # Portone socchiuso, con luce oltre la soglia.
    P = M("legno", "legno")
    s(M("gelo", luce=.72), lambda p: np.maximum(np.abs(p[:, 0]) - .34, np.maximum(np.abs(p[:, 2] + .55) - .02, p[:, 1] - 3.3)))
    for x in (-1, 1):
        anta = taglia(unisci(cil((0, 1.9, 0), 1.2, .08, asse=2), scat((0, .9, 0), (1.2, 1.0, .08))), scat((x * .78, 1.5, 0), (.56, 2.2, .5), 0))
        s(P, sposta(anta, (0, 0, -.30)))
        s(M("ferro", lucido=.7, base=.08), *[sposta(taglia(anta, scat((x * .7, y, 0), (.58, .07, .5), 0)), (0, 0, -.25)) for y in (.45, 1.35, 2.25)])
        s(M("oro", lucido=.9), toro((x * .42, 1.10, -.12), .13, .035, asse=2))
    s(M("osso", lucido=.3), elli((0, 3.52, .22), (.26, .28, .24)), elli((0, 3.26, .28), (.16, .13, .16)))
    s(M("ferro", luce=0.0), *[elli((x, 3.50, .43), (.075, .085, .06)) for x in (-.105, .105)], caps((0, 3.40, .46), (0, 3.36, .47), .025, .035), *[caps((x, 3.26, .42), (x, 3.18, .41), .010) for x in (-.09, -.03, .03, .09)])
    # Torce.
    torce = [(-2.25, 2.35, .45), (2.25, 2.35, .45), (-4.75, 2.35, .45), (4.75, 2.35, .45)]
    for x, y, z in torce:
        s(M("ferro", lucido=.5), caps((x, y - .15, 0), (x, y - .25, z), .05), caps((x, y - .45, z - .04), (x, y, z), .07, .11))
        s(M("fuoco", luce=.62), filo([(x, y + .10, z), (x + .05, y + .30, z), (x - .02, y + .62, z)], [.14, .11, .01]))
        s(M("fuoco", luce=.80), filo([(x, y + .08, z + .08), (x + .02, y + .32, z + .06)], [.08, .02]))
    # Casse, ossa e stendardi.
    s(P, sposta(scat((0, .34, 0), (.40, .34, .36), .03), (-3.95, 0, 1.0), rot(0, 24, 0)), sposta(scat((0, .24, 0), (.28, .24, .26), .03), (-4.30, .68, 1.0), rot(0, -12, 0)), sposta(taglia(elli((0, .5, 0), (.42, 1.0, .42)), scat((0, .5, 0), (1, .5, 1))), (4.05, 0, 1.0)), sposta(taglia(elli((0, .5, 0), (.38, .9, .38)), scat((0, .5, 0), (1, .5, 1))), (4.85, 0, 1.35)))
    s(M("osso"), elli((2.55, .16, 1.8), (.17, .17, .19)), caps((2.75, .06, 2.0), (3.15, .06, 1.8), .05), caps((2.2, .06, 2.1), (2.5, .05, 2.3), .045))
    for x, c in ((-5.55, "rosso"), (5.55, "rosso"), (-3.95, "blu"), (3.95, "blu")):
        s(M(c, "stoffa"), taglia(scat((x, 2.75, .10), (.40, 1.0, .04)), lambda p, x=x: -(p[:, 1] - 1.75 - .35 * (.4 - np.abs(p[:, 0] - x)) * 2.0) + 0))
        s(M("oro", lucido=.6), sfera((x, 2.85, .15), .13), caps((x - .48, 3.72, .12), (x + .48, 3.72, .12), .05))

    def pieghe(f, a=.030, n=9):
        """Stoffa che cade: solchi verticali, più fondi verso l'orlo."""
        return lambda p: (f(p) + a * np.clip(1.7 - p[:, 1], .15, 1.3) * np.sin(np.arctan2(p[:, 0], p[:, 2] - .02) * n + p[:, 1] * 1.3)) * .85

    def figura(x, z, a, corpo, mantello, fianchi=.24):
        """Eroe di spalle, alto `a`."""
        k = a / 1.75
        o = lambda f: sposta(f, (x, 0, z), None, k)
        s(M("cuoio"), o(specchio(caps((.13, .10, 0), (.12, .80, 0), .10, .13))), o(specchio(elli((.13, .06, -.05), (.10, .08, .17)))))
        s(corpo, o(fondi(.1, elli((0, 1.12, 0), (.28, .40, .19)), specchio(sfera((.29, 1.36, 0), .13)))))
        if mantello:
            s(mantello, o(pieghe(fondi(.06, cil((0, .80, .06), fianchi + .14, .62, r2=.20), elli((0, 1.38, .04), (.33, .13, .17))))))
        return o
    o = figura(-1.22, 2.7, 1.95, M("pelle", "pelle", lucido=.3), None)
    s(M("bruno", "ciocche", lucido=.2), o(elli((0, 1.72, .02), (.17, .20, .18))), o(caps((0, 1.62, .10), (0, 1.25, .16), .15, .08)))
    s(M("legno", "pelle"), o(elli((0, .84, 0), (.27, .16, .21))))
    s(M("pelle", lucido=.3), o(filo([(.34, 1.34, 0), (.50, 1.05, .05), (.52, .80, -.10)], [.10, .085, .07])), o(filo([(-.34, 1.34, 0), (-.50, 1.05, .05), (-.52, .80, -.05)], [.10, .085, .07])))
    s(M("acciaio", lucido=.9), o(sposta(scat((0, .55, 0), (.05, .60, .015)), (-.54, .82, -.05), rot(10, 0, 18))))
    s(M("oro", lucido=.8), o(sposta(caps((-.14, 0, 0), (.14, 0, 0), .03), (-.54, .82, -.05), rot(10, 0, 18))))
    s(M("cuoio"), o(caps((-.26, 1.42, .16), (.24, .95, .20), .035)))
    o = figura(-.42, 3.1, 1.30, M("acciaio", "maglia", lucido=.6), M("cuoio", "stoffa"), .30)
    s(M("acciaio", lucido=.9), o(elli((0, 1.70, .02), (.24, .24, .24))))
    s(M("osso"), o(specchio(filo([(.22, 1.74, 0), (.38, 1.84, 0), (.42, 2.04, 0)], [.07, .05, .01]))))
    s(M("oro", lucido=.8), o(toro((0, 1.62, .02), .24, .03)))
    s(M("legno"), o(caps((.52, .15, -.05), (.60, 1.85, -.05), .035)))
    s(M("acciaio", lucido=.9), o(togli(elli((.74, 1.62, -.05), (.26, .26, .04)), sfera((.50, 1.62, -.05), .12))))
    s(M("ferro", "maglia", lucido=.4), o(filo([(.32, 1.34, 0), (.54, 1.1, .04), (.57, .92, -.05)], [.12, .10, .08])))
    o = figura(.40, 2.6, 1.72, M("verde", "stoffa"), M("verde", "stoffa"), .20)
    s(M("biondo", "ciocche", lucido=.3), o(elli((0, 1.72, .02), (.15, .19, .16))), o(caps((0, 1.62, .10), (0, 1.18, .20), .13, .06)))
    s(M("chiara"), o(specchio(caps((.14, 1.70, 0), (.27, 1.84, .02), .035, .008))))
    s(M("legno", "legno", base=.08), o(filo([(.42, .50, .05), (.60, .85, .02), (.62, 1.20, .02), (.44, 1.58, .05)], [.015, .03, .03, .015])))
    s(M("bianco"), o(caps((.42, .50, .05), (.44, 1.58, .05), .007)))
    s(M("cuoio"), o(caps((-.05, 1.05, .28), (.16, 1.46, .30), .075)), o(caps((.12, 1.46, .28), (.19, 1.60, .28), .03)))
    o = figura(1.20, 2.9, 1.78, M("blu", "stoffa"), M("blu", "stoffa"), .30)
    s(M("blu", "stoffa"), o(cil((0, 1.74, .02), .40, .025)), o(filo([(0, 1.76, .02), (.02, 2.02, .03), (.10, 2.28, .06)], [.20, .12, .02])))
    s(M("grigio", "ciocche"), o(caps((0, 1.66, .10), (0, 1.36, .16), .15, .09)))
    s(M("oro", lucido=.6), o(toro((0, 1.79, .02), .20, .025)))
    s(M("legno", "legno"), o(caps((.50, .05, 0), (.50, 1.92, 0), .035)))
    s(M("gelo", luce=.85), o(sfera((.50, 2.04, 0), .10)))
    s(M("blu", "stoffa"), o(filo([(.30, 1.36, 0), (.44, 1.12, .02), (.50, 1.05, 0)], [.12, .10, .08])))
    bastone = (1.20 + .5 * 1.78 / 1.75, 2.04 * 1.78 / 1.75, 2.9)

    occhio = V(0, 1.75, 9.4)
    W, H = w * ss, h * ss
    gx, gy = np.meshgrid((np.arange(W) + .5) / W * 2 - 1, 1 - (np.arange(H) + .5) / H * 2)
    d = np.column_stack([gx.ravel() * 4.2 / 9.4, (.325 + gy.ravel() * 2.625) / 9.4, -np.ones(W * H)])
    d /= lun(d)[:, None]
    return s, occhio, d, torce, bastone


def _fetta(a):
    """Rende una fascia orizzontale della scena, per dividere il lavoro fra processi."""
    k, n, w, h, ss = a
    s, occhio, d, torce, bastone = soglia(w, h, ss)
    righe = h // n * ss * w * ss
    d = d[k * righe:(k + 1) * righe]
    t, preso = marcia(s, np.tile(occhio, (len(d), 1)), d, 16, passi=90, eps=.006)
    p = occhio + t[:, None] * d
    nm = normale(s, p, .015)
    chi = s.chi(p)
    ao = occlusione(s, p, nm)
    caldo, freddo = np.zeros(len(p)), np.zeros(len(p))
    luci = [(V(x, y + .35, z + .25), 1.45, True) for x, y, z in torce] + [(V(0, 1.7, -.42), 3.4, False), (V(0, 1.0, 1.5), .42, False), (V(*bastone), .42, False), (V(-3.4, 3.2, 6.6), 1.9, True)]
    for c, forza, w_ in luci:
        q = c - p
        r = lun(q)
        L = q / r[:, None]
        dif = np.clip((nm * L).sum(-1), 0, 1)
        o, tt, sh = p + nm * .04, np.full(len(p), .08), np.ones(len(p))
        for _ in range(16):
            e = s.d(o + tt[:, None] * L)
            sh = np.where(tt < r - .55, np.minimum(sh, np.clip(9 * e / tt, 0, 1)), sh)
            tt += np.clip(e, .05, .5)
        v = forza * dif * (.10 + .90 * sh) / (.55 + .42 * r + .10 * r * r)
        if w_:
            caldo += v
        else:
            freddo += v
    out = np.zeros(len(p))
    for j, (m, _) in enumerate(s.pezzi):
        z = chi == j
        if not z.any():
            continue
        l = (caldo + freddo)[z] * (1 + .5 * m.lucido) + (.040 + .03 * np.clip(nm[z, 1], 0, 1)) * ao[z] + m.base * .6
        l = l + TRAME[m.trama](p[z]) * np.clip(l * 1.7, .1, 1)
        # La fessura della porta: bianca al centro, turchese ai lati.
        out[z] = l if m.luce is None else np.clip(1.02 - np.abs(p[z, 0]) * 1.5 - .10 * np.abs(p[z, 1] - 1.5), .3, 1) if m.scala == "gelo" and m.luce == .72 else m.luce
    # Giunti del muro e del pavimento.
    fondo = np.abs(p[:, 2]) < .02
    if fondo.any():
        q = p[fondo]
        fila = np.floor(q[:, 1] / .42)
        gx = np.abs(np.mod(q[:, 0] + .45 * (fila % 2) + .08 * np.sin(fila * 7), .9) - .45)
        gy = np.abs(np.mod(q[:, 1], .42) - .21)
        out[fondo] *= np.where((gx > .425) | (gy > .188), .45, 1) * (1 + .16 * np.sin(np.floor((q[:, 0] + .45 * (fila % 2)) / .9) * 12.9 + fila * 4.1))
    terra = p[:, 1] < .03
    if terra.any():
        q = p[terra]
        out[terra] *= np.where((np.abs(np.mod(q[:, 0], .8) - .4) > .372) | (np.abs(np.mod(q[:, 2], .8) - .4) > .365), .5, 1) * (1 + .14 * np.sin(np.floor(q[:, 0] / .8) * 5.1 + np.floor(q[:, 2] / .8) * 9.7))
    tinta = caldo / np.maximum(caldo + freddo + .05, 1e-6)
    return chi, np.where(preso, out, 0), tinta, t


def scena(pool, **k):
    return componi(*luci(pool, **k))


def luci(pool, w=320, h=200, ss=2, fette=40):
    """Il lavoro lungo: raggi, ombre e luci di ogni punto."""
    pz = pool.map(_fetta, [(k, fette, w, h, ss) for k in range(fette)], chunksize=1)
    return [np.concatenate([x[j] for x in pz]) for j in range(4)]


def componi(chi, lum, tinta_, t, w=320, h=200):
    """Da punti illuminati a pixel della tavolozza."""
    ss = int(round((len(chi) / (w * h)) ** .5))
    pezzi = soglia(8, 8, 1)[0].pezzi
    bl = lambda a: a.reshape(h, ss, w, ss).transpose(0, 2, 1, 3).reshape(h, w, ss * ss)
    cb, lb, tb, pb = bl(chi), bl(lum), bl(tinta_), bl(t)
    c = np.median(cb, -1).astype(int)
    c = np.where((cb == c[:, :, None]).any(-1), c, cb[:, :, ss * ss // 2])
    m = cb == c[:, :, None]
    l = (lb * m).sum(-1) / m.sum(-1)
    ti = tb.mean(-1)
    pr = pb.min(-1)
    yy, xx = np.mgrid[0:h, 0:w]
    vign = 1 - .75 * np.clip(np.hypot((xx - w / 2) / (w / 2), (yy - h * .62) / (h * .66)) - .55, 0, 1) - .62 * np.clip(1 - yy / 62, 0, 1) ** 1.3
    luce = np.clip(l * np.clip(vign, .1, 1), 0, 1) ** .95
    for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        st = pr - np.roll(pr, (dy, dx), (0, 1)) > .45
        luce[st] *= .62
    gr = grana(h, w, 3)
    chiazze = periodico(h, w, 9, 77)
    luce = np.clip(luce + gr * .045, 0, 1)
    img = np.zeros((h, w), np.uint8)
    for j, (mt, _) in enumerate(pezzi):
        z = c == j
        if not z.any():
            continue
        img[z] = tinta(mt.scala, luce[z] if mt.luce is None else np.clip(l[z] + gr[z] * .10, 0, 1))
        if mt.scala in ("pietra", "roccia"):
            # La luce delle torce scalda la pietra, quella oltre la porta la raffredda.
            q = ti + gr * .07 + chiazze * .10
            for sopra, sc in ((-9, "gelo"), (.16, "ferro"), (.46, "grigio"), (.66, "osso"), (.86, "bruno")):
                s = z & (q > sopra)
                img[s] = (INIZIO[sc] + np.floor(luce[s] * {"gelo": 8, "ferro": 9.5, "grigio": 10, "osso": 9.5, "bruno": 11}[sc]) + 1).astype(int)
    return img
