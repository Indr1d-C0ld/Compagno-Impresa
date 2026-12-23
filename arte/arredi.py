"""I ventitré mobili del tabellone, 64×64, visti di tre quarti dall'alto."""
from forma import *

M = Materia
L, LX, P = M("legno", "legno"), M("legno", "legnox"), M("pietra", "pietra")
OR, FE, AC = M("oro", lucido=.8), M("ferro", "ruggine", lucido=.6, base=.04), M("acciaio", lucido=.8)
NOTTE = M("ferro", luce=0.0)


def trono():
    s = Scena()
    s(P, scat((0, -.95, 0), (1.05, .12, .95)), scat((0, -.74, -.05), (.85, .10, .78)))
    G = M("oro", "ruggine", lucido=.55, base=-.08)
    s(G, scat((0, .45, -.58), (.62, 1.10, .11), .05), specchio(scat((.68, -.15, 0), (.13, .16, .62), .05)), specchio(scat((.68, -.48, .5), (.10, .34, .10))), scat((0, -.40, 0), (.62, .26, .58), .05))
    s(G, specchio(caps((.60, 1.5, -.58), (.64, 1.95, -.58), .13, .02)), sfera((0, 1.62, -.56), .24), specchio(sfera((.68, .0, .62), .17)))
    R = M("rosso", "stoffa", lucido=.15)
    s(R, scat((0, .50, -.44), (.44, .80, .07), .06), scat((0, -.10, .03), (.52, .12, .50), .09))
    s(M("osso"), sfera((0, 1.62, -.38), .14))
    s(NOTTE, specchio(sfera((.055, 1.64, -.25), .035)))
    s(M("blu", lucido=.9, base=.1), specchio(sfera((.36, 1.36, -.42), .07)))
    return s, dict(centro=(0, .28, 0))


def statua():
    s = Scena()
    s(P, scat((0, -1.05, 0), (.78, .20, .70)), scat((0, -.78, 0), (.62, .10, .56)))
    G = M("roccia", "pietra", base=.10)
    s(G, specchio(filo([(.20, -.66, .06), (.22, -.15, .06), (.16, .35, 0)], [.17, .15, .22])), fondi(.12, elli((0, .80, 0), (.40, .48, .28)), specchio(sfera((.44, 1.04, 0), .21))), elli((0, 1.56, .02), (.23, .28, .25)))
    s(G, specchio(filo([(.52, 1.0, 0), (.58, .60, .20), (.14, .52, .48)], [.15, .12, .11])), scat((0, .02, .50), (.075, .62, .035)), scat((0, .62, .50), (.26, .05, .06)), specchio(filo([(.18, 1.72, 0), (.40, 1.84, 0), (.46, 2.06, 0)], [.08, .06, .01])))
    s(G, elli((0, .5, -.24), (.56, 1.05, .10)))
    s(M("rosso", luce=.62), specchio(sfera((.09, 1.58, .23), .045)))
    s(M("verde", "pietra"), elli((.45, -.66, .35), (.22, .06, .2)), elli((-.5, -.84, .5), (.2, .05, .16)), elli((.42, 1.24, .02), (.16, .05, .15)))
    return s, dict(centro=(0, .36, 0))


def forziere():
    s = Scena()
    s(LX, togli(scat((0, -.45, 0), (1.05, .46, .66), .04), scat((0, -.05, 0), (.93, .40, .54))))
    cop = taglia(cil((0, .0, 0), .68, 1.05, asse=0), piano((0, -1, 0), 0))
    s(LX, sposta(togli(cop, cil((0, .0, 0), .57, .94, asse=0)), (0, .02, -.66), rot(-62, 0, 0) @ np.eye(3)) if False else sposta(sposta(togli(cop, cil((0, 0, 0), .57, .94, asse=0)), (0, 0, .66)), (0, .03, -.66), rot(-58, 0, 0)))
    for x in (-.80, .80):
        s(FE, scat((x, -.45, 0), (.09, .49, .70), .02))
        s(FE, sposta(sposta(togli(taglia(cil((x, 0, 0), .73, .09, asse=0), piano((0, -1, 0), 0)), cil((x, 0, 0), .57, .2, asse=0)), (0, 0, .66)), (0, .03, -.66), rot(-58, 0, 0)))
    s(FE, scat((0, -.03, .66), (1.07, .06, .05), .02))
    s(OR, scat((0, -.20, .70), (.17, .20, .06), .03))
    s(NOTTE, sfera((0, -.18, .77), .045), caps((0, -.18, .77), (0, -.29, .77), .022))
    rng = np.random.default_rng(3)
    s(OR, elli((0, -.28, 0), (.92, .34, .52)))
    for k in range(34):
        x, z = rng.uniform(-.8, .8), rng.uniform(-.42, .46)
        y = .02 + .10 * (1 - (x / .92) ** 2) * (1 - (z / .55) ** 2)
        s(OR, sposta(cil((0, 0, 0), .115, .024), (x, y, z), rot(rng.uniform(-35, 45), 0, rng.uniform(-35, 35))))
    s(M("rosso", lucido=1, base=.15), sfera((.42, .16, .16), .11))
    s(M("gelo", lucido=1, base=.1), sfera((-.45, .15, .22), .10))
    s(M("bianco", lucido=.8), *[sfera((-.12 + .10 * k, .16 - abs(k - 2) * .02, .44 - .02 * k), .055) for k in range(5)])
    return s, dict(centro=(0, .02, 0), vista=1.62)


def tomba():
    s = Scena()
    s(P, scat((0, -.72, 0), (1.42, .10, .82)), scat((0, -.38, 0), (1.26, .30, .66)), scat((0, -.02, 0), (1.42, .10, .82), .04))
    s(P, *[scat((x, -.36, .66), (.05, .26, .05)) for x in (-1.1, -.38, .38, 1.1)])
    G = M("roccia", "pietra", base=.14)
    s(G, elli((-1.0, .26, 0), (.24, .22, .22)), elli((-.38, .16, 0), (.52, .20, .38)), specchioz(caps((-.62, .18, .34), (-.18, .30, .10), .10)), specchioz(caps((.0, .16, .14), (1.08, .13, .15), .16, .12)), specchioz(elli((1.16, .22, .15), (.09, .17, .09))))
    s(G, scat((.22, .33, 0), (.66, .035, .05)), scat((-.20, .33, 0), (.05, .04, .22)))
    s(M("rosso", luce=.35), *[sfera((x, -.36, .68), .06) for x in (-.74, 0, .74)])
    s(M("carta", lucido=.2), specchio(caps((1.26, .07, .62), (1.26, .28, .62), .055)))
    s(M("fuoco", luce=.75), specchio(elli((1.26, .42, .62), (.045, .09, .045))))
    return s, dict(gira=-28, centro=(0, -.10, 0), vista=1.62)


def specchioz(f):
    return lambda p: f(np.column_stack([p[:, 0], p[:, 1], np.abs(p[:, 2])]))


def armadio():
    s = Scena()
    s(L, togli(scat((0, .20, 0), (.90, 1.28, .50), .04), scat((0, .20, .4), (.76, 1.12, .60))))
    s(LX, scat((0, 1.54, 0), (1.02, .10, .60)), scat((0, -1.12, .02), (1.00, .11, .58)))
    s(L, sposta(sposta(scat((0, 0, 0), (.38, 1.10, .05)), (.38, 0, 0)), (-.80, .20, .50), rot(0, -100, 0)), scat((.40, .20, .47), (.38, 1.10, .05)))
    s(M("cuoio", "legno"), scat((.40, .72, .53), (.24, .42, .02)), scat((.40, -.36, .53), (.24, .42, .02)))
    s(OR, sfera((.10, .20, .56), .06), *[scat((.76, y, .53), (.05, .07, .03)) for y in (.95, -.55)])
    s(NOTTE, scat((0, .2, -.35), (.76, 1.12, .06)))
    s(M("rosso", "stoffa"), scat((-.52, .28, .05), (.12, .72, .26), .08))
    s(M("blu", "stoffa"), scat((-.24, .22, .05), (.12, .78, .24), .08))
    s(M("verde", "stoffa"), scat((.02, .30, .05), (.11, .66, .26), .08))
    s(AC, caps((-.75, 1.12, .1), (.75, 1.12, .1), .04))
    return s, dict(centro=(0, .20, 0), vista=1.75)


def specchio_():
    s = Scena()
    O = M("oro", "ruggine", lucido=.6, base=-.05)
    s(O, togli(elli((0, .42, 0), (.82, 1.20, .16)), elli((0, .42, .12), (.64, 1.00, .30))))
    s(M("gelo", "marmo", lucido=.9, base=.02), elli((0, .42, .03), (.68, 1.04, .07)))
    s(M("viola", luce=.35), elli((.05, .42, .06), (.17, .20, .055)), elli((.05, .02, .06), (.30, .30, .055)))
    s(M("bianco", luce=1), specchio(sfera((0, 9, 0), .01)), sfera((-.01, .46, .12), .035), sfera((.12, .46, .12), .035))
    s(O, sfera((0, 1.62, .04), .18), specchio(caps((.22, 1.60, .02), (.62, 1.46, .02), .09, .02)), specchio(sfera((.84, .42, .02), .12)))
    s(LX, specchio(filo([(.92, .42, 0), (.92, -.80, 0), (.98, -1.02, .42)], [.08, .08, .09])), specchio(caps((.92, -.80, 0), (.98, -1.02, -.42), .08)), caps((-.92, -.76, 0), (.92, -.76, 0), .06))
    s(M("rosso", lucido=1, base=.1), sfera((0, 1.62, .20), .08))
    return s, dict(gira=-24, centro=(0, .28, 0), vista=1.68)


def fontana():
    s = Scena()
    s(P, togli(cil((0, -.62, 0), 1.22, .30), cil((0, -.32, 0), 1.02, .36)), cil((0, -.88, 0), 1.36, .08), toro((0, -.32, 0), 1.12, .11))
    A = M("gelo", "marmo", lucido=.9, base=.02)
    s(A, cil((0, -.55, 0), 1.03, .13))
    s(P, cil((0, -.05, 0), .20, .55, r2=.14), togli(elli((0, .46, 0), (.62, .24, .62)), elli((0, .60, 0), (.54, .22, .54))), cil((0, .72, 0), .10, .24), sfera((0, 1.02, 0), .17))
    s(A, cil((0, .52, 0), .53, .035))
    s(M("gelo", luce=.78), *[filo([(np.sin(a) * .56, .50, np.cos(a) * .56), (np.sin(a) * .74, .30, np.cos(a) * .74), (np.sin(a) * .80, -.42, np.cos(a) * .80)], [.03, .045, .06]) for a in np.radians([-62, -8, 48, 100, 180, 250])], *[filo([(0, 1.18, 0), (np.sin(a) * .16, 1.30, np.cos(a) * .16), (np.sin(a) * .30, .56, np.cos(a) * .30)], [.03, .03, .035]) for a in np.radians([-30, 90, 210])])
    s(M("verde", "pietra"), elli((-.9, -.24, .60), (.2, .05, .13)), elli((1.05, -.60, .55), (.10, .20, .10)))
    return s, dict(centro=(0, .05, 0), vista=1.62, china=26)


def calderone():
    s = Scena()
    s(M("ferro", "ruggine", lucido=.7, base=.05), togli(elli((0, -.10, 0), (.98, .84, .98)), cil((0, .65, 0), 1.2, .28), elli((0, .08, 0), (.84, .74, .84))), toro((0, .36, 0), .84, .11))
    s(M("tossico", "marmo", lucido=.6, base=.18), cil((0, .24, 0), .80, .05))
    s(M("tossico", lucido=.8, base=.25), *[sfera((x, .30, z), r) for x, z, r in ((-.30, .2, .16), (.25, -.05, .20), (.10, .42, .10), (-.45, -.25, .10), (.52, .25, .09))])
    s(M("tossico", luce=.55), *[sfera((x, y, 0), r) for x, y, r in ((-.2, .92, .08), (.22, 1.18, .06), (.02, 1.46, .045), (-.34, 1.30, .035))])
    s(FE, specchio(toro((1.0, .10, 0), .15, .04, asse=2)), *[caps((np.sin(a) * .5, -.7, np.cos(a) * .5), (np.sin(a) * .7, -1.05, np.cos(a) * .7), .09, .06) for a in np.radians([0, 120, 240])])
    s(LX, *[caps((np.sin(a) * .15, -.96, np.cos(a) * .15), (np.sin(a) * 1.02, -1.02, np.cos(a) * 1.02), .11) for a in np.radians([25, 85, 150, 210, 275, 330])])
    s(M("fuoco", luce=.58), *[filo([(np.sin(a) * .45, -.95, np.cos(a) * .45), (np.sin(a) * .62, -.74, np.cos(a) * .62), (np.sin(a) * .74, -.45 + .1 * (k % 2), np.cos(a) * .74)], [.13, .11, .01]) for k, a in enumerate(np.radians([-75, -45, -15, 12, 42, 70]))])
    s(L, sposta(caps((0, 0, 0), (0, 1.35, 0), .055), (.18, .28, -.2), rot(0, 0, -28)))
    return s, dict(centro=(0, .08, 0), vista=1.62, china=26)


def cristalli():
    s = Scena()
    s(P, fondi(.2, elli((0, -.92, 0), (1.25, .28, .90)), sfera((-.55, -.80, .3), .32), sfera((.60, -.82, -.1), .36)))

    def cri(b, inc, h, r):
        a = [piano((np.cos(t), .0, np.sin(t)), r) for t in np.radians([10, 70, 130, 190, 250, 310])]
        pu = [piano((np.cos(t), .75, np.sin(t)), h * .60) for t in np.radians([10, 70, 130, 190, 250, 310])]
        return sposta(lambda p: np.maximum.reduce([f(p) for f in a + pu] + [-p[:, 1]]), b, rot(*inc))
    G, V_ = M("gelo", "marmo", lucido=.7, base=-.02), M("viola", "marmo", lucido=.7, base=-.02)
    s(G, cri((0, -.85, 0), (0, 0, 3), 2.75, .33), cri((-.45, -.85, .15), (8, 0, 24), 2.3, .23), cri((.28, -.85, .42), (24, 0, -10), 1.5, .17))
    s(V_, cri((.45, -.85, .05), (4, 0, -26), 2.7, .25), cri((-.18, -.85, .48), (26, 0, 12), 1.35, .16), cri((.85, -.85, .15), (8, 0, -48), 1.5, .15), cri((-.85, -.85, 0), (0, 0, 50), 1.4, .14))
    s(M("bianco", luce=1), *[sfera(c, .035) for c in ((-.75, .95, .3), (.95, .85, .2), (.1, 1.55, .3))])
    return s, dict(centro=(0, .10, 0), vista=1.62)


def ossa():
    s = Scena()
    O = M("osso", "ruggine", lucido=.2)

    def osso(a, b, r=.075):
        a, b = V(*a), V(*b)
        u = (b - a) / np.linalg.norm(b - a)
        w = np.cross(u, V(0, 1, 0)) * r * .9
        return [caps(a, b, r * .8), *[sfera(q + k * w, r * 1.15) for q in (a, b) for k in (-1, 1)]]
    s(M("pietra", "pietra", base=-.1), elli((0, -.98, 0), (1.35, .14, .95)))
    for a, b in (((-1.2, -.75, .4), (.10, -.55, .68)), ((.2, -.78, .75), (1.25, -.72, .1)), ((-1.0, -.7, -.35), (.3, -.55, -.55)), ((-.75, -.60, .7), (-.5, -.35, -.4)), ((.55, -.5, .55), (.95, -.42, -.5)), ((-.2, -.80, .95), (.75, -.82, .92))):
        s(O, *osso(a, b))
    for c, sc, g, i in (((0, -.02, .02), .62, 34, -26), ((-.72, -.36, .30), .46, 8, -24), ((.76, -.34, .34), .44, 58, -22)):
        R = rot(0, g, 0) @ rot(i, 0, (g - 34) * .5)
        t = fondi(.12, elli((0, .46, -.08), (.76, .74, .86)), elli((0, .02, .30), (.44, .34, .52)), specchio(sfera((.50, .14, .42), .19)))
        t = scava(.05, t, specchio(elli((.30, .28, .86), (.21, .20, .40))), elli((0, .0, .92), (.09, .14, .3)))
        s(O, sposta(t, c, R, sc), *[sposta(specchio(caps((.10 * (k + .5), -.24, .78 - .06 * k), (.10 * (k + .5), -.38, .78 - .06 * k), .045)), c, R, sc) for k in range(3)])
        s(NOTTE, sposta(sfera((0, .22, .15), .46), c, R, sc))
    s(FE, sposta(scat((0, 0, 0), (.07, .62, .03)), (1.0, .10, -.45), rot(20, 0, -24)))
    s(OR, caps((.98, -.58, -.18), (.52, -.40, -.18), .05))
    return s, dict(centro=(0, -.22, 0), vista=1.5, china=26)


def letto():
    s = Scena()
    s(LX, scat((0, -.55, 0), (1.30, .18, .74)), *[scat((x, y, z), (.09, h, .09)) for x, h, y in ((-1.32, .92, -.10), (1.32, .55, -.42)) for z in (-.72, .72)])
    s(L, scat((-1.32, .22, 0), (.06, .42, .68)), scat((1.32, -.30, 0), (.06, .26, .68)))
    s(OR, *[sfera((x, y, z), .12) for x, y in ((-1.32, .90), (1.32, .20)) for z in (-.72, .72)])
    s(M("bianco", "stoffa", base=-.05), scat((0, -.26, 0), (1.24, .16, .68), .10))
    s(M("bianco", base=-.02), elli((-.94, .02, 0), (.30, .16, .52)))
    s(M("rosso", "legnox"), scat((.36, -.20, 0), (.90, .20, .75), .10))
    s(M("oro", lucido=.3), scat((-.52, -.17, 0), (.09, .20, .765), .05))
    return s, dict(gira=-32, centro=(0, -.08, 0), vista=1.62)


def leva():
    s = Scena()
    for r in range(5):
        for c in range(4):
            x = -1.05 + c * .72 + (.36 if r % 2 else 0) - .15
            s(M("pietra", "pietra", base=-.03 + .05 * ((r * 3 + c * 5) % 3)), scat((x, -.92 + r * .50, -.30), (.34, .23, .22), .05))
    s(M("ferro", luce=.02), scat((0, .1, -.42), (1.4, 1.2, .2)))
    s(FE, scat((0, .05, 0), (.36, .72, .10), .05), *[specchio(sfera((.26, y, .10), .055)) for y in (.65, -.55)])
    s(NOTTE, scat((0, .05, .08), (.075, .52, .05)))
    s(M("acciaio", lucido=.9), caps((0, .02, .05), (.10, .72, .74), .075))
    s(M("rosso", lucido=.9), sfera((.11, .80, .82), .19))
    s(OR, cil((0, .02, .10), .15, .06, asse=2))
    s(M("fuoco", luce=.66), specchio(sfera((0, 9, 0), .01)), sfera((-.22, -.40, .12), .05))
    s(M("verde", "pietra"), elli((-.95, -1.05, .0), (.35, .12, .14)), elli((.95, 1.10, -.05), (.28, .10, .12)))
    return s, dict(gira=-24, centro=(0, .1, 0), vista=1.55, china=12)


def vergine():
    s = Scena()
    f = M("ferro", "ruggine", lucido=.7, base=.07)
    corpo = fondi(.12, cil((0, -.20, 0), .74, .95, r2=.60), elli((0, 1.0, 0), (.44, .50, .44)))
    s(f, togli(corpo, scat((0, -.20, .55), (.44, .80, .75), .1)))
    s(NOTTE, scat((0, -.2, -.18), (.42, .82, .1)))
    anta = taglia(togli(gonfia(cil((0, -.20, 0), .72, .86), .02), cil((0, -.2, 0), .60, .9)), piano((0, 0, -1), 0))
    s(f, sposta(sposta(anta, (.72, 0, 0)), (-.76, 0, .10), rot(0, -146, 0)))
    s(AC, *[caps((x, y, -.15), (x, y, .32), .06, .008) for x in (-.24, .02, .26) for y in (-.72, -.30, .12, .50)])
    s(M("rosso", luce=.30), *[sfera((x, y, .14), .035) for x, y in ((.02, -.30), (.26, .12), (-.24, -.72))])
    s(f, *[toro((0, y, 0), .70 - (y + 1) * .05, .055) for y in (-1.05,)], cil((0, -1.18, 0), .92, .08))
    s(NOTTE, specchio(elli((.14, 1.06, .41), (.075, .035, .06))), elli((0, .82, .42), (.10, .03, .05)))
    s(M("acciaio", lucido=.5), elli((0, .95, .43), (.04, .10, .05)))
    return s, dict(gira=-14, centro=(-.18, .12, 0), vista=1.62, china=12)


def cerchio():
    s = Scena()
    s(P, cil((0, -.62, 0), 1.45, .10))
    s(M("roccia", "pietra"), cil((0, -.53, 0), 1.32, .05))
    G = M("viola", luce=.62)
    s(G, toro((0, -.47, 0), 1.20, .035), toro((0, -.47, 0), .92, .03))
    pt = [(np.sin(a) * .92, -.47, np.cos(a) * .92) for a in np.radians(np.arange(5) * 72 + 180)]
    s(G, *[caps(pt[k], pt[(k + 2) % 5], .032) for k in range(5)])
    s(M("viola", luce=.80), *[scat((np.sin(a) * 1.06, -.47, np.cos(a) * 1.06), (.045, .02, .045)) for a in np.radians(np.arange(0, 360, 30))])
    s(M("carta", lucido=.2), *[caps((x * 1.12, -.45, z * 1.12), (x * 1.12, -.12, z * 1.12), .075) for x, _, z in pt])
    s(M("fuoco", luce=.75), *[elli((x * 1.12, .04, z * 1.12), (.05, .11, .05)) for x, _, z in pt])
    s(M("viola", luce=.45), filo([(0, -.4, 0), (.12, .0, 0), (-.10, .42, 0), (.08, .84, 0), (0, 1.15, 0)], [.16, .12, .13, .08, .01]))
    s(M("bianco", luce=.95), sfera((-.02, .42, .06), .07), sfera((.34, .72, .1), .03), sfera((-.36, .20, .1), .03), sfera((.28, .12, .2), .025))
    return s, dict(centro=(0, -.10, 0), vista=1.58, china=34)


def barile():
    s = Scena()
    B = lambda c, r, h: sposta(taglia(elli((0, 0, 0), (r, h * 1.9, r)), scat((0, 0, 0), (2, h, 2))), c)
    s(L, B((-.42, -.20, -.10), .70, .82))
    s(FE, *[sposta(togli(cil((0, y, 0), .70 * np.sqrt(1 - (y / 1.56) ** 2) + .025, .06), cil((0, y, 0), .5, .3)), (-.42, -.20, -.10)) for y in (-.58, .58, .22, -.22)])
    s(LX, cil((-.42, .56, -.10), .56, .03))
    s(M("cuoio"), cil((-.42, .60, .12), .08, .05))
    C = sposta(scat((0, 0, 0), (.56, .52, .52), .02), (.72, -.52, .35), rot(0, -20, 0))
    s(M("legno", "legnox", base=.06), C)
    R = rot(0, -20, 0)
    s(M("cuoio", "legno"), *[sposta(scat(c, m, .02), (.72, -.52, .35), R) for c, m in (((0, .46, .50), (.58, .08, .06)), ((0, -.46, .50), (.58, .08, .06)), ((.50, 0, .50), (.08, .5, .06)), ((-.50, 0, .50), (.08, .5, .06)), ((-.52, .46, 0), (.06, .08, .54)), ((-.52, -.46, 0), (.06, .08, .54)))], sposta(caps((-.42, -.38, .52), (.42, .38, .52), .06), (.72, -.52, .35), R))
    s(M("rosso", lucido=.9), sfera((.52, .12, .42), .13), sfera((.80, .12, .30), .13))
    s(M("verde", lucido=.9), sfera((.68, .13, .60), .12))
    return s, dict(centro=(.12, -.18, 0), vista=1.55)


def funghi():
    s = Scena()
    s(M("verde", "pietra", base=-.05), fondi(.2, elli((0, -.95, 0), (1.30, .26, .92)), sfera((.6, -.86, .2), .28)))

    def f(b, h, r, mat, punti=True, inc=0):
        R = rot(0, 0, inc)
        s(M("osso", "legno", base=.02), sposta(caps((0, 0, 0), (0, h, 0), r * .30, r * .22), b, R))
        cap = togli(elli((0, h, 0), (r, r * .78, r)), scat((0, h - r * .55, 0), (2, r * .48, 2)))
        s(M(mat, lucido=.6), sposta(cap, b, R))
        if punti:
            s(M("bianco", base=.05), *[sposta(sfera((np.sin(a) * r * np.cos(e) * .96, h + r * .76 * np.sin(e), np.cos(a) * r * np.cos(e) * .96), r * q), b, R) for a, e, q in ((-.7, .5, .17), (.3, .45, .19), (0, 1.05, .16), (1.2, .7, .15), (-1.6, .8, .14))])
    f((-.12, -.85, 0), 1.25, .78, "rosso", True, 4)
    f((.78, -.80, .30), .62, .42, "rosso", True, -10)
    f((-.92, -.86, .36), .50, .36, "viola", False, 12)
    f((.22, -.86, .72), .30, .24, "viola", False, -4)
    f((-.55, -.86, .78), .22, .17, "gelo", False, 6)
    s(M("gelo", luce=.7), *[sfera(c, .03) for c in ((-1.0, .2, .3), (.95, .55, .3), (.5, -.2, .8), (-.4, -.1, .8))])
    return s, dict(centro=(0, -.08, 0), vista=1.50, china=16)


def _tavolo(s, w=1.35, d=.72, h=-.05):
    s(LX, scat((0, h, 0), (w, .09, d), .03))
    s(L, *[scat((x, h - .50, z), (.10, .46, .10)) for x in (-w + .18, w - .18) for z in (-d + .16, d - .16)], scat((0, h - .72, -d + .16), (w - .2, .06, .05)))


def _candela(s, x, y, z, h=.28):
    s(M("carta", lucido=.2), caps((x, y, z), (x, y + h, z), .06))
    s(M("fuoco", luce=.75), elli((x, y + h + .15, z), (.05, .11, .05)))


def _pozione(s, c, mat, r=.15):
    x, y, z = c
    s(M(mat, lucido=1, base=.12), sfera((x, y + r, z), r))
    s(M("bianco", lucido=1, base=-.1), cil((x, y + r * 2.2, z), r * .36, r * .5))
    s(M("cuoio"), sfera((x, y + r * 2.85, z), r * .32))


def tavolo():
    s = Scena()
    _tavolo(s)
    s(AC, cil((-.55, .08, .15), .36, .03), toro((-.55, .10, .15), .33, .03))
    s(M("cuoio", "pelle", lucido=.7, base=.08), elli((-.55, .24, .15), (.26, .18, .19)), caps((-.36, .28, .20), (-.14, .38, .28), .07, .05))
    s(M("osso"), sfera((-.09, .41, .30), .065))
    s(OR, cil((.30, .18, .30), .12, .14, r2=.15), cil((.86, .18, -.2), .12, .14, r2=.15))
    s(M("rosso", luce=.3), cil((.30, .31, .30), .11, .02), cil((.86, .31, -.2), .11, .02))
    s(M("biondo", "pelle"), elli((.62, .14, .38), (.26, .13, .15)))
    _candela(s, .15, .04, -.35, .36)
    s(M("legno", "legno"), scat((-1.0, -.62, 1.05), (.34, .05, .24)), *[caps((-1.0 + x, -.66, 1.05 + z), (-1.0 + x * 1.2, -1.0, 1.05 + z * 1.2), .05) for x in (-.26, .26) for z in (-.16, .16)])
    return s, dict(gira=-26, centro=(0, -.22, .1), vista=1.60)


def stregone():
    s = Scena()
    _tavolo(s)
    s(M("viola", "stoffa"), scat((0, .0, 0), (.62, .09, .76), .04), scat((0, -.30, .77), (.62, .34, .03), .02))
    s(OR, scat((0, -.60, .79), (.62, .04, .03)))
    s(M("osso", lucido=.2), elli((-.95, .24, .1), (.20, .19, .22)), elli((-.95, .10, .24), (.12, .09, .10)))
    s(NOTTE, *[sfera((x, .24, .32), .05) for x in (-1.03, -.87)])
    s(OR, toro((0, .14, .05), .17, .05))
    s(M("gelo", "marmo", lucido=1, base=.15), sfera((0, .42, .05), .30))
    s(M("cuoio"), sposta(scat((0, 0, 0), (.36, .035, .28)), (.92, .07, .18), rot(0, 18, 0)))
    s(M("carta"), *[sposta(elli((x, .06, 0), (.18, .06, .25)), (.92, .07, .18), rot(0, 18, 0)) for x in (-.17, .17)])
    _candela(s, .60, .06, -.42, .40)
    _candela(s, -.55, .06, -.45, .26)
    _pozione(s, (1.18, .04, -.42), "tossico", .13)
    return s, dict(gira=-24, centro=(0, -.10, 0), vista=1.55)


def libreria():
    s = Scena()
    s(L, togli(scat((0, .15, 0), (1.05, 1.30, .36), .03), *[scat((0, y, .16), (.92, .34, .34), .01) for y in (.95, .15, -.65)]))
    s(LX, scat((0, 1.50, 0), (1.16, .08, .46)), scat((0, -1.16, .02), (1.12, .10, .42)))
    s(M("ferro", luce=.03), scat((0, .15, -.16), (.95, 1.15, .04)))
    rng = np.random.default_rng(11)
    for y in (.95, .15, -.65):
        x = -.88
        while x < .80:
            w = rng.uniform(.05, .10)
            h = rng.uniform(.20, .29)
            if rng.random() < .12:
                x += .16
                continue
            c = ("rosso", "blu", "verde", "viola", "cuoio", "rame", "roccia")[rng.integers(7)]
            s(M(c, lucido=.3, base=.04), scat((x + w, y - .33 + h, .10), (w * .92, h, .20), .02))
            if rng.random() < .5:
                s(M("oro", lucido=.5), scat((x + w, y - .33 + h * 1.35, .11), (w * .95, .022, .205), .01))
            x += 2 * w
    s(M("osso", lucido=.2), elli((.72, 1.76, .1), (.18, .18, .20)))
    s(NOTTE, *[sfera((x, 1.76, .29), .045) for x in (.65, .79)])
    _candela(s, -.70, 1.56, .1, .24)
    return s, dict(gira=-24, centro=(0, .28, 0), vista=1.78, china=14)


def alchimista():
    s = Scena()
    _tavolo(s)
    s(LX, scat((0, .95, -.55), (1.20, .06, .20)), *[scat((x, .45, -.62), (.06, .52, .06)) for x in (-1.12, 1.12)])
    for x, m in ((-.92, "rosso"), (-.55, "gelo"), (-.18, "viola"), (.20, "tossico"), (.58, "fuoco"), (.95, "blu")):
        _pozione(s, (x, 1.0, -.52), m, .13)
    _pozione(s, (-.95, .04, .20), "rosso", .22)
    s(M("tossico", lucido=1, base=.1), sfera((.05, .42, .05), .24))
    s(M("bianco", lucido=1, base=-.12), filo([(.05, .64, .05), (.05, .86, .05), (.45, .84, .10), (.72, .42, .15)], [.07, .06, .05, .04]))
    s(FE, toro((.05, .22, .05), .16, .03), *[caps((.05 + x, .22, .05 + z), (.05 + x * 1.5, .03, .05 + z * 1.5), .025) for x, z in ((.14, .1), (-.14, .1), (0, -.15))])
    s(M("fuoco", luce=.72), elli((.05, .13, .06), (.05, .09, .05)))
    _pozione(s, (.76, .04, .16), "viola", .16)
    s(P, togli(cil((1.10, .15, .30), .16, .12, r2=.20), sfera((1.10, .34, .30), .17)), caps((1.06, .22, .3), (1.24, .50, .3), .045))
    s(M("carta"), sposta(scat((0, 0, 0), (.24, .02, .17)), (-.42, .06, .40), rot(0, 25, 0)))
    return s, dict(gira=-22, centro=(0, .18, 0), vista=1.60)


def rastrelliera():
    s = Scena()
    s(LX, scat((0, -.98, .20), (1.30, .09, .32)), scat((0, .55, -.05), (1.30, .08, .10)), scat((0, -.35, -.05), (1.30, .07, .10)))
    s(L, *[scat((x, -.10, -.10), (.10, 1.10, .10)) for x in (-1.22, 1.22)])
    s(OR, *[sfera((x, 1.08, -.1), .12) for x in (-1.22, 1.22)])
    # Spada, ascia, lancia, mazza e scudo.
    s(M("acciaio", lucido=.9), scat((-.82, .20, .12), (.085, .80, .025)), sposta(togli(elli((0, 0, 0), (.36, .34, .045)), sfera((-.42, 0, 0), .34)), (-.12, .92, .14)))
    s(OR, scat((-.82, -.62, .13), (.24, .05, .05)), sfera((-.82, -.92, .13), .08))
    s(M("cuoio"), caps((-.82, -.64, .13), (-.82, -.88, .13), .045))
    s(M("legno", "legno", base=.05), caps((-.26, -.90, .15), (-.26, 1.25, .12), .05), caps((.98, -.90, .15), (.98, 1.15, .12), .045))
    s(M("acciaio", lucido=.9), elli((.98, 1.40, .12), (.095, .34, .04)))
    s(M("rosso", "legnox", lucido=.3), sposta(taglia(sfera((0, 0, -.9), 1.06), scat((0, 0, .5), (.42, .52, .8), .15)), (.42, -.12, .16)))
    s(M("oro", lucido=.8), sfera((.42, -.12, .34), .13), sposta(togli(taglia(sfera((0, 0, -.9), 1.08), scat((0, 0, .5), (.45, .55, .8), .15)), scat((0, 0, .5), (.36, .46, .9), .12)), (.42, -.12, .16)))
    return s, dict(gira=-20, centro=(0, .10, 0), vista=1.68, china=10)


def camino():
    s = Scena()
    s(P, scat((0, -1.05, .20), (1.30, .12, .72)))
    cap = togli(scat((0, -.05, 0), (1.12, .95, .42), .04), scat((0, -.40, .30), (.68, .58, .50), .10), cil((0, .10, .3), .66, .5, asse=2))
    s(M("pietra", "pietra", base=.02), cap)
    s(M("roccia", "pietra", base=.12), *[specchio(scat((.92, -.72 + .37 * k, .40), (.22 + .04 * (k % 2), .165, .08), .04)) for k in range(5)], *[sposta(scat((0, .86, .40), (.125, .16, .08), .03), (0, .04, 0), rot(0, 0, a)) for a in (-60, -36, -12, 12, 36, 60)])
    s(LX, scat((0, .98, .12), (1.30, .09, .52), .03))
    s(P, scat((0, 1.42, -.08), (.70, .42, .28)))
    s(M("fuoco", luce=.10), scat((0, -.3, -.16), (.68, .70, .05)))
    s(L, sposta(cil((0, 0, 0), .12, .52, asse=0), (0, -.80, .22), rot(0, 14, 0)), sposta(cil((0, 0, 0), .12, .50, asse=0), (0, -.80, -.02), rot(0, -16, 0)), sposta(cil((0, 0, 0), .11, .46, asse=0), (0, -.62, .10), rot(0, 30, 8)))
    s(M("fuoco", luce=.55), filo([(-.28, -.62, .16), (-.38, -.30, .14), (-.24, .02, .12)], [.17, .13, .01]), filo([(.30, -.62, .16), (.40, -.32, .14), (.30, -.05, .12)], [.17, .12, .01]))
    s(M("fuoco", luce=.74), filo([(0, -.58, .22), (.06, -.18, .2), (-.04, .26, .16)], [.24, .18, .01]))
    s(M("carta", luce=.88), filo([(0, -.55, .38), (.02, -.28, .32), (0, -.08, .28)], [.13, .09, .01]))
    _candela(s, -1.0, 1.06, .2, .22)
    s(M("osso"), elli((.95, 1.24, .22), (.16, .16, .17)))
    s(NOTTE, *[sfera((x, 1.24, .38), .04) for x in (.89, 1.01)])
    return s, dict(gira=-16, centro=(0, .28, 0), vista=1.70, china=12)


def cavalletto():
    s = Scena()
    s(LX, scat((0, -.20, .52), (1.35, .10, .10)), scat((0, -.20, -.52), (1.35, .10, .10)), *[scat((x, -.18, 0), (.14, .05, .46)) for x in (-.72, -.36, 0, .36, .72)])
    s(L, *[scat((x, -.55, z), (.10, .50, .10)) for x in (-1.24, 1.24) for z in (-.52, .52)], *[scat((x, .08, z), (.09, .26, .09)) for x in (-1.24, 1.24) for z in (-.52, .52)])
    s(L, *[cil((x, .18, 0), .13, .56, asse=2) for x in (-1.24, 1.24)])
    s(M("legno", "legno", base=.08), *[caps((1.24 - np.sin(a) * .48, .18 - np.cos(a) * .48, .74), (1.24 + np.sin(a) * .48, .18 + np.cos(a) * .48, .74), .045) for a in np.radians([20, 80, 140])])
    s(FE, cil((1.24, .18, .72), .13, .07, asse=2))
    C = M("biondo", "ciocche", base=-.12)
    s(C, *[filo([(x * 1.18, .28, z), (x * .62, .02, z * .9)], .04) for x in (-1, 1) for z in (-.28, .28)], *[toro((x, .18, z), .14, .035, asse=2) for x in (-1.24, 1.24) for z in (-.32, -.24, .24, .32)])
    s(FE, *[toro((x * .56, .0, z), .10, .03, asse=0) for x in (-1, 1) for z in (-.26, .26)])
    s(M("rosso", luce=.12), elli((.1, -.125, .1), (.22, .015, .14)), elli((-.4, -.125, -.1), (.12, .015, .09)))
    return s, dict(gira=-26, centro=(0, -.20, 0), vista=1.62)


ELENCO = {"trono": trono, "statua": statua, "forziere": forziere, "tomba": tomba, "armadio": armadio, "specchio": specchio_, "fontana": fontana, "calderone": calderone, "cristalli": cristalli,
          "ossa": ossa, "letto": letto, "leva": leva, "vergine": vergine, "cerchio": cerchio, "barile": barile, "funghi": funghi, "tavolo": tavolo, "stregone": stregone, "libreria": libreria,
          "alchimista": alchimista, "rastrelliera": rastrelliera, "camino": camino, "cavalletto": cavalletto}


def fai(nome, lato=64):
    s, o = ELENCO[nome]()
    o = dict(vista=1.70, gira=-26, china=20, esposizione=.97) | o
    return scatta(s, lato, lato, **o)


if __name__ == "__main__":
    import sys, time
    from multiprocessing import Pool
    t = time.time()
    with Pool(8) as p:
        im = p.map(fai, sys.argv[2:] or list(ELENCO), chunksize=1)
    foglio(im, sys.argv[1], col=6, scala=4)
    print(round(time.time() - t, 1), "s")
