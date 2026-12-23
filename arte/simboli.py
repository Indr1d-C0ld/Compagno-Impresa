"""Icone 16×16, dadi 24×24 e segnapunti 7×7."""
from forma import *
from tavolozza import ind

M = Materia
AC, OR, L = M("acciaio", lucido=.8), M("oro", lucido=.8), M("legno", "legno")
FE = M("ferro", lucido=.6, base=.08)
NO = M("ferro", luce=0.0)


def lastra(f2, z=0.0, h=.12, t=.05):
    """Dà spessore a una sagoma piana, con lo spigolo smussato."""
    def f(p):
        d, w = f2(p[:, :2]) + t, np.abs(p[:, 2] - z) - h + t
        return np.hypot(np.maximum(d, 0), np.maximum(w, 0)) + np.minimum(np.maximum(d, w), 0) - t
    return f


def disco(x, y, r):
    return lambda q: np.hypot(q[:, 0] - x, q[:, 1] - y) - r


def poli(pt):
    pt = np.array(pt, float)

    def f(q):
        d, dentro = np.full(len(q), 1e9), np.zeros(len(q), bool)
        for i in range(len(pt)):
            a, b = pt[i], pt[(i + 1) % len(pt)]
            e, w = b - a, q - a
            t = np.clip(w @ e / (e @ e), 0, 1)
            d = np.minimum(d, np.hypot(*(w - t[:, None] * e).T))
            cr = (a[1] > q[:, 1]) != (b[1] > q[:, 1])
            dentro ^= cr & (q[:, 0] < (b[0] - a[0]) * (q[:, 1] - a[1]) / (b[1] - a[1] + 1e-12) + a[0])
        return np.where(dentro, -d, d)
    return f


def arco(p0, giri, r, n=16):
    return [(p0[0] + np.cos(a) * r, p0[1] + np.sin(a) * r) for a in np.radians(np.linspace(*giri, n))]


CUORE = poli([(0, -.95), (.62, -.30), (.95, .16), (.90, .58), (.62, .80), (.30, .74), (0, .44), (-.30, .74), (-.62, .80), (-.90, .58), (-.95, .16), (-.62, -.30)])
SCUDO = poli([(-.80, .85), (0, .98), (.80, .85), (.80, .10), (.62, -.45), (0, -1.0), (-.62, -.45), (-.80, .10)])
TESCHIO = lambda q: np.maximum(np.minimum(np.hypot(q[:, 0], q[:, 1] - .20) - .72, np.maximum(np.abs(q[:, 0]) - .40, np.abs(q[:, 1] + .58) - .34)), -np.minimum.reduce([np.hypot(np.abs(q[:, 0]) - .29, q[:, 1] - .10) - .21, np.maximum(np.abs(q[:, 0]) + (q[:, 1] + .22) * .8 - .12, -(q[:, 1] + .30)), np.maximum(np.abs(np.abs(q[:, 0]) - .135) - .035, np.abs(q[:, 1] + .80) - .17)]))


def icone():
    d = {}

    def nuova(nome, **o):
        s = Scena()
        d[nome] = (s, dict(vista=1.12, china=8, gira=-14) | o)
        return s
    s = nuova("corpo"); s(M("rosso", lucido=.9, base=.08), lastra(CUORE, h=.32, t=.24))
    s = nuova("mente"); s(M("blu", lucido=.9, base=.08), lastra(poli([(0, 1.0), (.42, .30), (.66, -.25), (.52, -.72), (0, -.98), (-.52, -.72), (-.66, -.25), (-.42, .30)]), h=.36, t=.24))
    s = nuova("attacco", gira=0); s(AC, sposta(lastra(poli([(-.16, -.35), (.16, -.35), (.16, .95), (0, 1.25), (-.16, .95)]), h=.08), (.0, .0, 0), rot(0, 0, -45)), ); s(OR, sposta(caps((-.42, -.40, 0), (.42, -.40, 0), .11), (0, 0, 0), rot(0, 0, -45)), sposta(sfera((0, -1.02, 0), .15), (0, 0, 0), rot(0, 0, -45))); s(M("cuoio"), sposta(caps((0, -.45, 0), (0, -.9, 0), .09), (0, 0, 0), rot(0, 0, -45)))
    s = nuova("difesa"); s(M("acciaio", lucido=.6), lastra(SCUDO, h=.12)); s(M("blu", lucido=.5), sposta(lastra(SCUDO, h=.14), (0, 0, .06), s=.78)); s(OR, lastra(lambda q: np.minimum(np.maximum(np.abs(q[:, 0]) - .10, np.abs(q[:, 1]) - .66), np.maximum(np.abs(q[:, 1] - .15) - .10, np.abs(q[:, 0]) - .5)), z=.17, h=.08))
    s = nuova("passi", gira=20); s(M("cuoio", lucido=.4, base=.05), fondi(.10, caps((-.15, .85, 0), (-.12, -.35, 0), .36, .30), elli((.22, -.62, 0), (.62, .28, .30)))); s(M("cuoio", base=-.12), scat((.18, -.90, 0), (.64, .07, .30))); s(M("osso"), toro((-.15, .84, 0), .35, .12)); s(OR, sfera((.02, .10, .34), .09))
    s = nuova("azione", gira=0); s(M("fuoco", luce=.52), lastra(poli([(-.05, 1.05), (.50, .25), (.40, .05), (.72, -.35), (.45, -.92), (-.45, -.92), (-.75, -.35), (-.42, .20), (-.30, 0)]), h=.2)); s(M("fuoco", luce=.75), lastra(poli([(0, .30), (.32, -.30), (.22, -.80), (-.22, -.80), (-.34, -.30)]), z=.2, h=.1))
    s = nuova("porta", gira=-22); s(M("pietra", "pietra"), togli(scat((0, 0, 0), (.80, 1.0, .20)), scat((0, -.12, 0), (.56, .95, .4)))); s(M("legno", "legno"), scat((0, -.10, 0), (.55, .88, .10))); s(FE, scat((0, .35, .10), (.54, .07, .04)), scat((0, -.50, .10), (.54, .07, .04))); s(OR, sfera((.32, -.08, .16), .10))
    s = nuova("corridoio", gira=0, china=0); s(M("roccia", "pietra", base=.1), togli(scat((0, 0, 0), (1.0, 1.0, .5)), cil((0, .20, .4), .60, .8, asse=2), scat((0, -.45, .4), (.60, .65, .8)))); s(NO, scat((0, 0, -.45), (.9, .9, .05))); s(M("fuoco", luce=.7), elli((0, .15, -.1), (.14, .26, .1)))
    s = nuova("tesoro", china=22, gira=-26); s(L, scat((0, -.40, 0), (.85, .38, .55)), taglia(cil((0, -.02, 0), .55, .85, asse=0), piano((0, -1, 0), .02))); s(FE, *[togli(cil((x, -.02, 0), .60, .07, asse=0), scat((x, -.6, 0), (.2, .58, .7))) for x in (-.6, .6)], *[scat((x, -.40, 0), (.07, .40, .60)) for x in (-.6, .6)]); s(OR, scat((0, -.12, .57), (.17, .22, .06)))
    s = nuova("trappola", china=25, gira=-20); s(M("pietra", "pietra"), togli(scat((0, -.6, 0), (1.0, .25, .8)), scat((0, -.3, 0), (.72, .35, .55)))); s(NO, scat((0, -.68, 0), (.72, .05, .55))); s(M("acciaio", lucido=.9), *[caps((x, -.65, z), (x, .55 - abs(x) * .3, z), .16, .01) for x, z in ((-.45, .2), (0, .25), (.45, .2), (-.24, -.28), (.24, -.28))])
    s = nuova("mappa", gira=0, china=0); s(M("carta", "pelle", base=-.03), scat((0, 0, 0), (.80, .72, .05)), *[cil((0, y, .05), .15, .92, asse=0) for y in (-.78, .78)]); s(M("rosso", luce=.30), *[caps((x - .13, -.32 + dy, .08), (x + .13, -.06 - dy, .08), .05) for x in (.42,) for dy in (0, .26)], ); s(M("cuoio", luce=.35), *[sfera((x, y, .07), .055) for x, y in ((-.55, .40), (-.40, .16), (-.18, .02), (.08, .06))])
    s = nuova("evento", gira=-16); s(M("verde", lucido=.4), scat((0, 0, 0), (.68, .96, .07), .06)); s(M("oro", lucido=.7), lastra(poli([(np.sin(a) * r, np.cos(a) * r) for a, r in zip(np.radians(np.arange(16) * 22.5), [.60, .24] * 8)]), z=.10, h=.05)); s(M("rosso", luce=.5), sfera((0, 0, .14), .12))
    s = nuova("mostro", gira=-10); T = lastra(TESCHIO, h=.26, t=.12); s(M("osso", lucido=.3), T); s(NO, scat((0, -.02, -.1), (.55, .4, .05)))
    s = nuova("libro", gira=-24, china=20); s(M("rosso", lucido=.4), scat((0, 0, .22), (.70, .92, .05)), scat((0, 0, -.22), (.70, .92, .05)), scat((-.68, 0, 0), (.07, .92, .26))); s(M("carta", "legnox"), scat((.02, 0, 0), (.64, .84, .18))); s(OR, toro((.05, .05, .27), .26, .06, asse=2), *[scat((x, y, .25), (.12, .12, .05)) for x in (-.54, .58) for y in (-.80, .80)])
    s = nuova("moneta", gira=-18); s(M("oro", lucido=.9), cil((0, 0, 0), .92, .13, asse=2), toro((0, 0, .11), .78, .09, asse=2)); s(M("oro", base=-.2), sposta(lastra(TESCHIO, h=.05), (0, .02, .15), s=.62))
    s = nuova("fama", gira=0); s(M("oro", lucido=.9), lambda p: lastra(poli([(np.sin(a) * r, np.cos(a) * r) for a, r in zip(np.radians(np.arange(10) * 36), [1.02, .44] * 5)]), h=.20, t=.10)(p) )
    s = nuova("corona", china=14, gira=0); s(M("oro", lucido=.8), togli(cil((0, -.45, 0), .84, .24), cil((0, -.3, 0), .68, .6)), *[caps((np.sin(a) * .76, -.3, np.cos(a) * .76), (np.sin(a) * .92, .62, np.cos(a) * .92), .15, .04) for a in np.radians(np.arange(0, 360, 60) + 30)], *[sfera((np.sin(a) * .94, .68, np.cos(a) * .94), .11) for a in np.radians(np.arange(0, 360, 60) + 30)]); s(M("rosso", lucido=.9), sfera((0, -.45, .84), .14))
    s = nuova("pozione", gira=0); s(M("rosso", lucido=1, base=.05), elli((0, -.35, 0), (.66, .60, .60))); s(M("bianco", lucido=1, base=-.12), cil((0, .38, 0), .22, .32), toro((0, .66, 0), .22, .08)); s(M("cuoio"), cil((0, .84, 0), .17, .14))
    s = nuova("fuoco", gira=0); s(M("fuoco", luce=.50), lastra(poli([(.05, 1.05), (.55, .30), (.72, -.35), (.42, -.92), (-.42, -.92), (-.72, -.40), (-.50, .10), (-.22, .35)]), h=.2)); s(M("fuoco", luce=.78), lastra(poli([(.05, .20), (.30, -.35), (.20, -.80), (-.22, -.80), (-.30, -.40)]), z=.2, h=.1))
    s = nuova("acqua"); s(M("gelo", lucido=.9), lastra(poli([(0, 1.05), (.42, .30), (.68, -.25), (.52, -.72), (0, -.98), (-.52, -.72), (-.68, -.25), (-.42, .30)]), h=.36, t=.24)); s(M("bianco", luce=1), sfera((-.26, -.30, .42), .10))
    s = nuova("terra", china=16); s(M("verde", "pietra"), fondi(.15, elli((-.05, -.72, 0), (1.0, .30, .5)))); s(M("pietra", "pietra", base=.06), lastra(poli([(-.90, -.70), (-.35, .55), (-.12, .25), (.22, .95), (.90, -.70)]), h=.30, t=.12)); s(M("bianco"), lastra(poli([(.0, .52), (.22, .97), (.45, .42), (.30, .50), (.20, .35)]), z=.10, h=.25))
    s = nuova("aria", gira=0, china=0); W = M("bianco", lucido=.4); s(W, filo([(-.95, .30, 0), (.35, .30, 0), *[(.35 + np.sin(a) * .27, .57 - np.cos(a) * .27, 0) for a in np.radians([40, 90, 140, 190, 240])]], .10), filo([(-.75, -.08, 0), (.90, -.08, 0)], .09), filo([(-.95, -.44, 0), (.20, -.44, 0), *[(.20 + np.sin(a) * .22, -.66 + np.cos(a) * .22, 0) for a in np.radians([40, 90, 140, 190, 230])]], .09))
    s = nuova("turno", gira=0); s(OR, *[cil((0, y, 0), .66, .10) for y in (-.88, .88)], *[specchio(caps((.55, -.85, 0), (.55, .85, 0), .06))]); s(M("gelo", lucido=.9, base=.1), specchio(caps((0, .10, 0), (0, .55, 0), .12, .42)), caps((0, -.10, 0), (0, -.55, 0), .12, .42)); s(M("carta", base=.1), caps((0, .10, .22), (0, .36, .24), .06, .24), elli((0, -.66, .22), (.36, .20, .22)))
    s = nuova("annulla", gira=0, china=0); s(OR, filo([*[(np.cos(a) * .62, np.sin(a) * .62 - .10, 0) for a in np.radians(np.linspace(-150, 120, 12))]], .14), lastra(poli([(-1.0, .42), (-.18, .98), (-.12, .02)]), h=.14))
    s = nuova("opzioni", gira=0); s(M("acciaio", lucido=.7), togli(unisci(cil((0, 0, 0), .66, .16, asse=2), *[sposta(scat((0, .74, 0), (.17, .22, .15)), (0, 0, 0), rot(0, 0, a)) for a in range(0, 360, 45)]), cil((0, 0, 0), .28, .5, asse=2)))
    s = nuova("cerca", gira=0); s(L, caps((.32, -.32, 0), (.88, -.88, 0), .14)); s(OR, toro((-.20, .20, 0), .56, .13, asse=2)); s(M("gelo", lucido=1, base=.1), elli((-.20, .20, 0), (.52, .52, .10)))
    s = nuova("attrezzi", gira=0); s(L, caps((-.75, -.90, 0), (.35, .35, 0), .11)); s(AC, sposta(scat((0, 0, 0), (.62, .24, .22), .06), (.42, .45, 0), rot(0, 0, -42)))
    s = nuova("abilita", gira=-14); s(M("rosso", lucido=.4), scat((0, 0, 0), (.68, .96, .07), .06)); s(M("oro", lucido=.7), lastra(lambda q: np.minimum(np.maximum(np.abs(q[:, 0]) - .13, np.abs(q[:, 1] + .22) - .42), poli([(-.48, .10), (0, .72), (.48, .10)])(q)), z=.10, h=.05))
    s = nuova("artefatto", gira=0, china=12); s(M("oro", lucido=.9), toro((0, -.28, 0), .56, .13, asse=2)); s(M("viola", lucido=1, base=.12), sposta(scat((0, 0, 0), (.33, .33, .30), .08), (0, .58, 0), rot(0, 0, 45))); s(OR, specchio(caps((.36, .22, 0), (.42, .48, 0), .08)))
    s = nuova("zaino", gira=-16); s(M("cuoio", "pelle", lucido=.2, base=.04), fondi(.10, elli((0, -.30, 0), (.78, .66, .52)), cil((0, .34, 0), .34, .20))); s(M("cuoio", base=.12), togli(elli((0, .74, 0), (.52, .26, .36)), sfera((0, 1.0, 0), .26))); s(OR, toro((0, .36, 0), .36, .08), sfera((.12, .22, .42), .10))
    s = nuova("indizio", gira=0, china=0); s(M("bianco", lucido=.4), elli((0, 0, 0), (.98, .56, .40))); s(M("oro", luce=.5), sfera((0, 0, .18), .36)); s(NO, elli((0, 0, .48), (.13, .22, .10))); s(M("pelle"), taglia(elli((0, 0, 0), (1.08, .68, .48)), lambda p: -(np.abs(p[:, 1]) - .44 + .30 * p[:, 0] ** 2)))
    s = nuova("caduto", china=14); s(M("roccia", "pietra", base=.12), unisci(scat((0, -.25, 0), (.60, .70, .18)), taglia(cil((0, .40, 0), .62, .20, asse=2), scat((0, .8, 0), (2, .5, 1))))); s(NO, scat((0, .30, .19), (.07, .36, .03)), scat((0, .42, .19), (.24, .07, .03))); s(M("verde", "pietra"), elli((0, -.92, .1), (.95, .16, .5)))
    s = nuova("citta", gira=-20, china=14); s(M("pietra", "pietra", base=.05), scat((0, -.35, 0), (.62, .58, .45)), scat((-.62, -.05, -.05), (.28, .88, .30))); s(M("rosso", lucido=.2), sposta(lastra(poli([(-.78, 0), (0, .62), (.78, 0)]), h=.55), (.08, .20, 0)), caps((-.62, .80, -.05), (-.62, 1.08, -.05), .40, .02)); s(M("legno"), scat((.18, -.62, .46), (.16, .30, .03))); s(M("fuoco", luce=.7), scat((-.62, .30, .27), (.09, .14, .03)))
    s = nuova("dado", gira=-32, china=24); s(M("osso", lucido=.4, base=.06), scat((0, 0, 0), (.68, .68, .68), .14)); s(NO, *[sfera((x, y, .67), .12) for x, y in ((-.32, .32), (0, 0), (.32, -.32))], *[sfera((.67, y, z), .12) for y, z in ((.3, .3), (-.3, -.3))], *[sfera((x, .67, z), .12) for x in (-.32, .32) for z in (-.32, 0, .32)])
    s = nuova("diario", gira=0); s(M("carta", "pelle", base=.02), specchio(sposta(scat((.46, 0, 0), (.46, .70, .06), .05), (0, 0, 0), rot(0, -10, 0)))); s(M("cuoio", luce=.30), *[specchio(caps((.20, y, .16), (.72, y, .22), .035)) for y in (.40, .16, -.08, -.32)]); s(M("cuoio"), scat((0, 0, -.12), (1.02, .80, .06)), scat((0, 0, 0), (.05, .76, .10))); s(M("rosso"), scat((.62, -.75, .12), (.09, .28, .03)))
    s = nuova("fiducia", gira=0); s(M("verde", lucido=.6, base=.05), lastra(poli([(-.95, 0), (-.62, .32), (-.28, 0), (.62, .82), (.95, .48), (-.28, -.72)]), h=.18, t=.08))
    s = nuova("no", gira=0); s(M("rosso", lucido=.6, base=.05), *[sposta(scat((0, 0, 0), (.95, .22, .16), .06), (0, 0, 0), rot(0, 0, a)) for a in (45, -45)])
    s = nuova("piu", gira=0); s(OR, scat((0, 0, 0), (.85, .24, .17), .06), scat((0, 0, 0), (.24, .85, .17), .06))
    s = nuova("campagna", gira=-12, china=0); s(L, caps((-.62, -1.05, 0), (-.62, 1.0, 0), .08)); s(OR, sfera((-.62, 1.02, 0), .13)); s(M("rosso", "legnox", lucido=.2), lambda p: lastra(poli([(-.58, .90), (.92, .74), (.55, .28), (.92, -.20), (-.58, -.04)]), h=.07)(p + np.column_stack([p[:, 0] * 0, .07 * np.sin(p[:, 0] * 4), .1 * np.sin(p[:, 0] * 4)])))
    return d


def dado(quale):
    s = Scena()
    s(M("osso", lucido=.35, base=.07), scat((0, 0, 0), (.80, .80, .80), .17))
    ch = M("rosso", luce=.16)
    if quale == "teschio":
        s(ch, sposta(lastra(TESCHIO, h=.05, t=.01), (0, .03, .80), s=.70))
    elif quale in ("bianco", "nero"):
        s(M("ferro", luce=.06), sposta(lastra(SCUDO, h=.05, t=.01), (0, 0, .80), s=.62))
        if quale == "bianco":
            s(M("bianco", luce=.80), sposta(lastra(SCUDO, h=.05, t=.01), (0, 0, .83), s=.44))
        else:
            s(M("roccia", luce=.42), sposta(lastra(lambda q: np.minimum(np.maximum(np.abs(q[:, 0]) - .09, np.abs(q[:, 1]) - .62), np.maximum(np.abs(q[:, 1] - .2) - .09, np.abs(q[:, 0]) - .48)), h=.05, t=.01), (0, 0, .83), s=.62))
    elif quale in "123456":
        n = int(quale)
        a = .40
        pt = {1: [(0, 0)], 2: [(-a, a), (a, -a)], 3: [(-a, a), (0, 0), (a, -a)], 4: [(x, y) for x in (-a, a) for y in (-a, a)], 5: [(x, y) for x in (-a, a) for y in (-a, a)] + [(0, 0)], 6: [(x, y) for x in (-a, a) for y in (-a, 0, a)]}[n]
        s(M("rosso" if n == 1 else "ferro", luce=.18 if n == 1 else .04), *[elli((x, y, .80), (.155, .155, .05)) for x, y in pt])
    return s


def giro(k):
    """Fotogrammi del dado che rotola."""
    R = [rot(20, 30, 40), rot(-50, 70, 10), rot(110, 20, 60), rot(200, 140, 30)][k]
    s = Scena()
    s(M("osso", lucido=.35, base=.07), sposta(scat((0, 0, 0), (.78, .78, .78), .17), (0, 0, 0), R))
    s(M("rosso", luce=.16), *[sposta(sposta(lastra(TESCHIO, h=.05, t=.01), (0, .03, .78), s=.68), (0, 0, 0), R @ Q) for Q in (rot(0, 0, 0), rot(0, 90, 0), rot(-90, 0, 0))])
    s(M("ferro", luce=.06), *[sposta(sposta(lastra(SCUDO, h=.05, t=.01), (0, 0, .78), s=.6), (0, 0, 0), R @ Q) for Q in (rot(0, 180, 0), rot(0, -90, 0), rot(90, 0, 0))])
    return s


SEGNI = {
    "cuore": ("rosso", [".##.##.", "#CA#87#", "#A98765", "#87654#", ".#654#.", "..#4#..", "...#..."]),
    "goccia": ("blu", ["...#...", "..#C#..", ".#CA9#.", "#CBA98#", "#BA987#", ".#987#.", "..###.."]),
}


def segni(nome, pieno):
    """Cuori e gocce 7×7, a mano. I toni sono in esadecimale."""
    scala, righe = SEGNI[nome]
    out = np.zeros((7, 7), np.uint8)
    for y, r in enumerate(righe):
        for x, c in enumerate(r):
            if c == "#":
                out[y, x] = NERO if pieno else ind("ferro", 5)
            elif c != ".":
                out[y, x] = ind(scala, int(c, 16)) if pieno else ind("ferro", 2)
    return out
