"""Busti di eroi e mostri, 64×64."""
import numpy as np
from forma import *

M = Materia


def collo(r=.36, z=-.05):
    return caps((0, -.35, z), (0, -1.2, z - .15), r, r * 1.15)


def volto(s, pelle, occhio="blu", mascella=.56, naso=1.0, bocca=None, orecchie=1, sopr=None, grinta=.0, guance=0.0, trama="pelle", occhi=True, brillano=0.0, labbra=True, collo_r=.36):
    """Testa umana voltata verso chi guarda; l'origine è fra naso e nuca."""
    P = M(pelle, trama, lucido=.18)
    teschio = elli((0, .42, -.08), (.76, .86, .88))
    masc = elli((0, -.22, .14), (mascella, .52, .66))
    mento = sfera((0, -.52, .52), .2)
    zigomo = specchio(sfera((.42 + guance * .1, .08, .50), .23 + guance * .08))
    arcata = specchio(filo([(0, .50, .80), (.30, .56 + grinta * .12, .76), (.60, .46 + grinta * .1, .52)], .085))
    nas = fondi(.08, filo([(0, .46, .82), (0, .20, .98 + .05 * naso), (0, .04, 1.02 + .10 * naso)], [.075, .10, .115 * naso ** .5]), specchio(sfera((.09 * naso ** .5, .03, .92 + .06 * naso), .07 * naso ** .5)))
    testa = fondi(.14, teschio, masc, mento, zigomo, arcata)
    testa = scava(.10, testa, specchio(sfera((.31, .30, .98), .22)))
    testa = fondi(.07, testa, nas)
    if labbra:
        testa = togli(testa, specchio(caps((0, -.225, .86), (.19, -.235 - grinta * .05, .76), .022)))
    s(P, fondi(.12, testa, collo(collo_r)))
    if labbra:
        s(M(bocca or pelle, base=-.07 if bocca is None else -.05), specchio(fondi(.03, caps((0, -.19, .80), (.15, -.21, .74), .035), caps((0, -.275, .80), (.12, -.265, .745), .045))))
    if orecchie:
        s(P, specchio(scava(.05, elli((.80, .22, -.05), (.11, .24, .17)), sfera((.90, .24, .04), .10))))
    if occhi:
        s(M("bianco", base=.10), specchio(sfera((.30, .30, .625), .165)))
        s(M(occhio, luce=.45 + brillano), specchio(sfera((.285, .295, .745), .085)))
        s(M("ferro", luce=0.0), specchio(sfera((.285, .295, .805), .042)))
        s(P, specchio(taglia(sfera((.30, .30, .625), .19), piano((0, -1, -.25 + grinta * .1), -.50 - grinta * .01))))
    if sopr:
        s(M(sopr, "pelo"), specchio(filo([(.10, .47 - grinta * .10, .90), (.32, .57 + grinta * .06, .84), (.58, .50 + grinta * .1, .60)], [.05, .06, .03])))
    return s


def spalle(s, mat, larghe=1.55, alte=-1.42, r=.52, petto=.95):
    s(mat, fondi(.25, elli((0, -1.85, -.05), (petto, .85, .62)), specchio(elli((larghe - .42, alte, -.1), (r, r * .82, r)))))
    return s


def barbaro():
    s = Scena()
    volto(s, "pelle", "blu", mascella=.70, naso=1.25, sopr="bruno", grinta=1.0, guance=.6, collo_r=.54)
    C = M("bruno", "ciocche", lucido=.25)
    barba = fondi(.10, elli((0, -.24, .15), (.72, .55, .67)), sfera((0, -.56, .54), .23), specchio(caps((.62, .25, .25), (.60, -.3, .25), .16, .20)))
    s(M("bruno", "pelo", base=-.04), scava(.06, barba, elli((0, -.02, .95), (.40, .20, .42)), elli((0, -.235, .90), (.17, .055, .3)), specchio(sfera((.42, .20, .62), .36))))
    s(M("bruno", "pelo", base=-.04), specchio(caps((.03, -.125, .93), (.26, -.21, .80), .05, .045)))
    s(C, fondi(.08, togli(gonfia(elli((0, .46, -.14), (.76, .88, .88)), .10), scat((0, -.05, 1.0), (.64, .74, .7), .25)),
               *[specchio(filo([(x * .55, 1.15, .1 + z), (x * .92, .62, z), (x, -.1, z), (x * 1.12, -.75, z + .1), (x * 1.0, -1.3 - x * .2, z + .2)], [.12, .16, .17, .13, .02])) for x, z in ((.74, .34), (.90, .10), (1.02, -.16))],
               specchio(filo([(.70, .5, -.3), (1.10, -.4, -.35), (1.22, -1.1, -.2)], [.25, .26, .10]))))
    s(M("cuoio", lucido=.2), taglia(gonfia(elli((0, .46, -.14), (.76, .88, .88)), .135), scat((0, .74, 0), (2, .075, 2))))
    s(M("oro", lucido=.8), sfera((0, .74, .82), .10))
    spalle(s, M("pelle", "pelle", lucido=.3), 1.62, -1.32, .56, 1.0)
    P = M("legno", "ciocche")
    s(P, *[specchio(elli((x, -1.12 - abs(x - 1.1) * .22, z), (.30, .26, .30))) for x, z in ((.75, .25), (1.15, .22), (1.5, .05), (1.0, -.35), (1.6, -.3))])
    s(M("cuoio", lucido=.3), filo([(.9, -1.15, .45), (.2, -1.62, .68), (-.5, -2.1, .62)], .09))
    s(M("rosso", lucido=.1), filo([(-.40, .12, .80), (-.62, -.12, .62)], .025))
    # Impugnatura della spada dietro la spalla.
    s(M("cuoio", "legno"), caps((-1.15, -.6, -.75), (-1.50, .55, -.75), .085))
    s(M("oro", lucido=.8), sfera((-1.55, .72, -.75), .15), caps((-1.52, -.62, -.72), (-.78, -.40, -.72), .08))
    return s, dict(gira=-24)


def nano():
    s = Scena()
    volto(s, "pelle", "bruno", mascella=.66, naso=1.7, sopr="ramato", grinta=.4, guance=.8, collo_r=.5)
    B = M("ramato", "ciocche", lucido=.22)
    s(B, fondi(.16, elli((0, -.78, .42), (.66, .72, .50)), specchio(elli((.50, -.30, .34), (.26, .50, .42))), elli((0, -1.35, .55), (.42, .55, .34))),
      specchio(filo([(.03, -.10, 1.0), (.34, -.20, .92), (.60, -.44, .74), (.70, -.72, .66)], [.10, .12, .09, .03])))
    s(B, specchio(filo([(.40, -1.1, .80), (.44, -1.45, .86), (.40, -1.85, .82)], [.16, .17, .13])))
    s(M("oro", lucido=.8), specchio(toro((.43, -1.38, .85), .15, .05)))
    E = M("acciaio", "ruggine", lucido=.7)
    calotta = togli(gonfia(elli((0, .50, -.10), (.78, .84, .88)), .12), scat((0, -.40, .6), (2, .92, 3)))
    s(E, calotta, specchio(scava(.02, elli((.84, .16, .02), (.12, .46, .34)))))
    s(M("oro", lucido=.8), taglia(gonfia(elli((0, .50, -.10), (.78, .84, .88)), .16), scat((0, .60, 0), (2, .085, 2))),
      taglia(gonfia(elli((0, .50, -.10), (.78, .84, .88)), .16), scat((0, 1.0, .2), (.075, .6, 1.4))), caps((0, .62, .92), (0, .30, 1.02), .065), *[specchio(sfera((x, .60, z), .05)) for x, z in ((.45, .86), (.80, .48))])
    O = M("osso", "legnox", lucido=.35)
    s(O, specchio(filo([(.78, .82, -.05), (1.18, .92, 0), (1.42, 1.18, .05), (1.46, 1.52, .10)], [.20, .17, .11, .03])))
    spalle(s, M("ferro", "maglia", lucido=.5), 1.62, -1.35, .56, 1.0)
    s(M("acciaio", lucido=.8), specchio(elli((1.24, -1.18, 0), (.50, .32, .52))))
    s(M("oro", lucido=.8), specchio(toro((1.24, -1.26, 0), .49, .05)))
    return s, dict(gira=-22, centro=(0, .02, 0))


def elfo():
    s = Scena()
    volto(s, "chiara", "verde", mascella=.47, naso=.8, sopr="biondo", grinta=.35, orecchie=0, collo_r=.30)
    s(M("chiara", "pelle", lucido=.15), specchio(scava(.05, fondi(.08, elli((.78, .24, -.02), (.10, .22, .15)), caps((.82, .32, -.05), (1.18, .84, -.22), .10, .02)), caps((.90, .26, .06), (1.06, .62, -.04), .07, .02))))
    C = M("biondo", "ciocche", lucido=.35)
    s(C, fondi(.10, togli(gonfia(elli((0, .46, -.12), (.76, .88, .88)), .08), scat((0, -.02, 1.05), (.56, .66, .75), .28)),
               specchio(filo([(.28, 1.02, .62), (.62, .72, .50), (.72, .30, .38), (.70, -.40, .42), (.66, -1.2, .52), (.60, -1.7, .55)], [.13, .13, .09, .12, .12, .04])),
               specchio(filo([(.6, .3, -.5), (.86, -.6, -.45), (.95, -1.5, -.3)], [.25, .22, .10]))))
    s(M("oro", lucido=.9), taglia(gonfia(elli((0, .46, -.12), (.76, .88, .88)), .12), scat((0, .80, .3), (2, .04, 1.4))))
    s(M("verde", luce=.72), elli((0, .74, .86), (.07, .11, .06)))
    V_ = M("verde", "stoffa")
    spalle(s, V_, 1.45, -1.40, .48, .9)
    s(V_, fondi(.12, toro((0, -.98, -.05), .56, .20), caps((-.8, -1.1, .1), (.8, -1.1, .1), .2)))
    s(M("oro", lucido=.9), elli((0, -1.12, .66), (.14, .16, .08)), specchio(caps((.05, -1.12, .68), (.30, -1.02, .60), .035)))
    s(M("legno", "legno"), filo([(1.25, 1.55, -.7), (1.42, .9, -.7), (1.36, .1, -.7), (1.30, -.6, -.7)], [.03, .07, .08, .08]))
    s(M("bianco"), caps((1.22, 1.52, -.68), (.80, -1.2, -.7), .015))
    return s, dict(gira=22)


def mago():
    s = Scena()
    volto(s, "chiara", "gelo", mascella=.50, naso=1.25, sopr="grigio", grinta=.2, orecchie=0, brillano=.15, collo_r=.3)
    B = M("grigio", "ciocche", lucido=.12, base=.06)
    s(B, fondi(.14, elli((0, -.85, .44), (.46, .72, .38)), specchio(elli((.48, -.28, .30), (.20, .48, .36))), elli((0, -1.6, .55), (.30, .62, .26))),
      specchio(filo([(.03, -.10, .96), (.30, -.24, .86), (.46, -.62, .76), (.44, -.92, .74)], [.09, .11, .08, .03])),
      specchio(filo([(.66, .55, .20), (.82, 0, .10), (.90, -.8, .10), (.86, -1.4, .2)], [.15, .19, .17, .08])))
    C = M("blu", "stoffa")
    s(C, fondi(.08, cil((0, .80, -.05), 1.30, .045, asse=1), filo([(0, .85, -.08), (.02, 1.15, -.10), (.16, 1.50, -.18), (.42, 1.78, -.25)], [.80, .56, .30, .10])))
    s(M("oro", lucido=.8), togli(cil((0, .93, -.07), .84, .075), cil((0, .93, -.07), .5, .2)), sfera((0, .95, .78), .11))
    s(M("gelo", luce=.75), sfera((0, .95, .84), .075))
    s(M("oro", luce=.6), sfera((-.36, 1.22, .32), .05), sfera((.30, 1.38, .16), .04), sfera((-.12, 1.45, .22), .035))
    spalle(s, C, 1.42, -1.42, .50, .92)
    s(M("oro", lucido=.6), specchio(filo([(.36, -.92, .45), (.52, -1.4, .60), (.40, -2.0, .60)], .06)))
    s(M("legno", "legno"), caps((-1.30, -2.0, .2), (-1.30, .30, .1), .085), filo([(-1.30, .30, .1), (-1.58, .52, .1), (-1.50, .88, .1), (-1.22, .92, .1)], [.09, .08, .06, .03]))
    s(M("gelo", luce=.70), sfera((-1.30, .62, .12), .17))
    return s, dict(gira=20, centro=(0, .0, 0))


def eroe():
    s = Scena()
    volto(s, "pelle", "bruno", mascella=.52, naso=.95, sopr="bruno", grinta=.6, orecchie=0)
    C = M("roccia", "stoffa", base=.02)
    s(C, togli(fondi(.12, gonfia(elli((0, .44, -.16), (.80, .92, .90)), .20), caps((0, 1.2, -.5), (0, 1.05, -1.0), .35, .12)), elli((0, .16, 1.05), (.66, .92, .78))))
    spalle(s, C, 1.45, -1.40, .50, .95)
    s(C, fondi(.15, toro((0, -.90, -.05), .62, .24), caps((-.9, -1.15, .1), (.9, -1.15, .1), .26)))
    s(M("acciaio", lucido=.9), toro((0, -1.05, .82), .13, .04, asse=2), caps((-.06, -1.0, .86), (.12, -1.12, .86), .03))
    s(M("cuoio", lucido=.25), caps((-1.2, -1.15, .40), (.6, -2.1, .72), .09))
    s(M("cuoio", "legno"), caps((1.12, -.5, -.8), (1.38, .52, -.8), .08))
    s(M("acciaio", lucido=.8), sfera((1.43, .68, -.8), .14), caps((.72, -.42, -.78), (1.48, -.62, -.78), .07))
    return s, dict(gira=-20)


def denti(s, y, z, n=4, passo=.09, verso=-1, alto=.09, mat="osso", larg=.03):
    for k in range(n):
        x = passo * (k + .5)
        s(M(mat, lucido=.3, base=.05), specchio(caps((x, y, z - x * x * .55), (x, y + verso * alto, z - x * x * .55 + .01), larg, .008)))


def goblin():
    s = Scena()
    P = M("goblin", "pelle", lucido=.35)
    t = fondi(.14, elli((0, .30, -.05), (.72, .62, .70)), elli((0, -.10, .22), (.62, .40, .58)), sfera((0, -.38, .55), .20), specchio(sfera((.44, .02, .46), .26)),
              specchio(filo([(.02, .42, .72), (.34, .52, .70), (.64, .62, .40)], [.10, .11, .07])))
    t = scava(.08, t, specchio(sfera((.31, .26, .90), .20)))
    t = fondi(.06, t, filo([(0, .36, .72), (0, .16, .98), (0, -.10, 1.30), (0, -.22, 1.28)], [.09, .12, .11, .05]))
    t = togli(t, specchio(filo([(0, -.26, .86), (.28, -.22, .74), (.52, -.08, .56)], .045)))
    s(P, t, caps((0, -.3, -.1), (0, -1.2, -.2), .26, .32))
    s(P, specchio(scava(.05, fondi(.06, filo([(.62, .22, -.05), (1.05, .42, -.18), (1.52, .78, -.30)], [.20, .17, .02]), elli((1.0, .32, -.15), (.36, .18, .08))), filo([(.78, .28, .10), (1.10, .44, .0), (1.36, .66, -.14)], [.12, .11, .02]))))
    s(M("oro", lucido=.9), specchio(toro((1.22, .30, -.12), .09, .028, asse=2)))
    s(M("fuoco", luce=.72), specchio(sfera((.31, .25, .64), .145)))
    s(M("ferro"), specchio(elli((.295, .25, .775), (.026, .085, .04))))
    s(P, specchio(taglia(sfera((.31, .25, .64), .17), piano((-.30, -1, -.1), -.475))))
    denti(s, -.215, .84, 5, .10, -1, .10)
    denti(s, -.30, .80, 4, .11, 1, .08)
    s(M("cuoio", "ruggine", lucido=.2), fondi(.2, elli((0, -1.75, -.05), (.85, .72, .55)), specchio(sfera((.95, -1.42, -.1), .40))))
    s(M("ferro", "ruggine", lucido=.6), specchio(elli((.98, -1.22, -.05), (.42, .24, .42))), *[specchio(caps((x, -1.05, .02), (x * 1.08, -.72, .02), .07, .01)) for x in (.82, 1.12)])
    s(M("acciaio", "ruggine", lucido=.7), sposta(scat((0, 0, 0), (.11, .70, .03)), (-1.22, .02, .35), rot(0, 20, 14)))
    s(M("cuoio"), caps((-1.02, -.74, .35), (-.90, -1.4, .35), .08))
    return s, dict(gira=-22, centro=(0, -.18, 0), vista=1.62)


def teschio(s, mat, y=0.0, mascella=-.12, occhio=None):
    """Teschio umano; mascella è l'apertura della bocca."""
    t = fondi(.12, elli((0, .46, -.08), (.76, .80, .86)), elli((0, .02, .30), (.44, .34, .52)), specchio(sfera((.50, .14, .42), .19)), specchio(filo([(.04, .50, .80), (.32, .56, .78), (.62, .42, .50)], [.07, .09, .06])))
    t = scava(.05, t, specchio(elli((.30, .28, .86), (.20, .19, .36))), specchio(elli((.075, .00, .92), (.055, .13, .3))), specchio(sfera((.66, -.12, .42), .22)))
    s(mat, t)
    m = fondi(.08, filo([(.52, .02, .02), (.50, -.38, .10), (.26, -.56 + mascella * .4, .54), (0, -.60 + mascella * .5, .64)], [.09, .12, .12, .13]))
    s(mat, specchio(m))
    for k in range(4):
        x = .10 * (k + .5)
        z = .82 - x * x * .7
        s(mat, specchio(caps((x, -.20, z), (x, -.31, z), .044, .036)), specchio(caps((x, -.40 + mascella * .5, z - .04), (x, -.50 + mascella * .5, z - .06), .036, .042)))
    if occhio:
        s(M(occhio, luce=.80), specchio(sfera((.29, .27, .60), .075)))


def scheletro():
    s = Scena()
    O = M("osso", "ruggine", lucido=.15)
    teschio(s, O, occhio="fuoco")
    s(M("ferro", luce=0), sfera((0, -.10, .10), .40))
    s(O, *[cil((0, -.62 - k * .17, -.18), .15, .06, .05) for k in range(6)])
    s(O, specchio(filo([(.10, -1.16, .30), (.62, -1.02, .22), (1.20, -1.08, -.10)], [.07, .06, .09])), specchio(sfera((1.28, -1.16, -.1), .20)), specchio(caps((1.30, -1.2, -.1), (1.38, -2.2, 0), .11)))
    s(O, elli((0, -1.55, .42), (.10, .42, .06)))
    for k in range(4):
        y = -1.36 - k * .20
        s(O, specchio(filo([(.06, y, .44), (.42, y + .06, .42), (.78 + k * .03, y + .02, .10), (.72, y + .10, -.35)], [.045, .055, .055, .05])))
    s(M("rosso", "stoffa"), specchio(fondi(.1, filo([(1.25, -.98, .15), (1.62, -1.3, -.1), (1.75, -2.0, -.2)], [.13, .16, .2]))))
    s(M("acciaio", "ruggine", lucido=.7), sposta(scat((0, 0, 0), (.10, 1.1, .025)), (1.32, .62, -.6), rot(0, -10, -10)))
    s(M("oro", lucido=.7), caps((.92, -.42, -.6), (1.42, -.50, -.6), .06))
    return s, dict(gira=20, centro=(0, -.10, 0))


def zombie():
    s = Scena()
    P = M("marcio", "ruggine", lucido=.12)
    volto(s, "marcio", "biondo", mascella=.50, naso=.55, sopr=None, grinta=-.6, orecchie=1, trama="ruggine", occhi=False, labbra=False)
    bocca = elli((0, -.34, .80), (.22, .17, .4))
    s.pezzi[0] = (P, scava(.04, s.pezzi[0][1], bocca, sfera((.42, -.16, .70), .15)))
    s(M("rosso", base=-.18), elli((0, -.34, .52), (.24, .20, .2)), sfera((.40, -.16, .50), .13))
    denti(s, -.20, .86, 3, .10, -1, .08)
    denti(s, -.49, .80, 3, .11, 1, .07)
    s(M("osso", lucido=.2), *[caps((.36 + k * .05, -.10 - k * .012, .60 - k * .04), (.36 + k * .05, -.20, .60 - k * .04), .02) for k in range(3)])
    s(M("carta", luce=.86), specchio(sfera((.30, .28, .62), .16)))
    s(M("ferro"), sfera((-.29, .26, .775), .035), sfera((.33, .24, .775), .03))
    s(P, specchio(taglia(sfera((.30, .28, .62), .19), piano((.3, -1, -.1), -.40))))
    s(M("grigio", "ciocche", base=-.12), *[filo([(x, 1.22 - abs(x) * .3, .1), (x * 1.5, .9, .35), (x * 1.75, .35 - abs(x) * .4, .3)], [.05, .06, .015]) for x in (-.55, -.4, .30, .5)], *[filo([(x, 1.15, -.3), (x * 1.6, .4, -.4), (x * 1.7, -.5, -.3)], [.1, .12, .03]) for x in (-.6, .6)])
    spalle(s, M("cuoio", "stoffa"), 1.42, -1.50, .46, .88)
    s(M("bruno", "stoffa"), togli(specchio(fondi(.1, elli((.9, -1.45, .05), (.48, .36, .50)), elli((.5, -1.9, .3), (.4, .5, .4)))), sfera((-1.0, -1.25, .5), .24)))
    s(P, sfera((-1.0, -1.4, .12), .38))
    return s, dict(gira=-18, centro=(0, -.10, 0))


def orco():
    s = Scena()
    P = M("orco", "pelle", lucido=.35)
    t = fondi(.16, elli((0, .34, -.10), (.78, .74, .80)), elli((0, -.24, .20), (.74, .50, .64)), sfera((0, -.50, .56), .26), specchio(sfera((.50, .02, .46), .26)), specchio(filo([(0, .40, .82), (.32, .46, .82), (.66, .54, .46)], [.12, .15, .10])))
    t = scava(.07, t, specchio(sfera((.30, .22, .96), .17)))
    t = fondi(.06, t, elli((0, .06, .92), (.20, .16, .16)), specchio(sfera((.16, .02, .90), .10)))
    t = togli(t, specchio(sfera((.09, -.02, 1.06), .05)), specchio(filo([(0, -.28, .92), (.30, -.30, .82), (.52, -.20, .62)], .04)))
    s(P, t, caps((0, -.4, -.1), (0, -1.3, -.2), .56, .64))
    s(P, specchio(scava(.04, fondi(.05, elli((.86, .22, -.05), (.18, .20, .12)), caps((.9, .3, -.08), (1.20, .62, -.18), .10, .02)), elli((.94, .28, .05), (.10, .13, .08)))))
    s(M("osso", lucido=.5, base=.05), specchio(filo([(.34, -.36, .80), (.40, -.18, .92), (.42, .06, .90)], [.095, .08, .012])))
    denti(s, -.33, .90, 2, .10, 1, .08)
    s(M("fuoco", luce=.66), specchio(sfera((.29, .20, .72), .10)))
    s(M("ferro"), specchio(sfera((.28, .20, .815), .032)))
    s(M("oro", lucido=.9), toro((0, -.10, 1.05), .09, .028, asse=2), specchio(toro((1.02, .05, 0), .08, .025, asse=2)))
    s(M("ferro", "ciocche"), fondi(.06, *[caps((0, 1.05 - abs(z) * .12, z), (0, 1.52 - abs(z - .1) * .5, z - .15), .12, .05) for z in (.45, .2, -.05, -.3, -.55)]))
    s(M("rosso", luce=.42), filo([(-.42, .82, .62), (-.50, .30, .80), (-.52, -.12, .74)], [.03, .045, .03]))
    spalle(s, M("orco", "pelle", lucido=.35), 1.70, -1.30, .60, 1.05)
    F = M("ferro", "ruggine", lucido=.6)
    s(F, specchio(elli((1.32, -1.08, -.02), (.54, .36, .56))), *[specchio(caps((x, -.86, z), (x * 1.14, -.42, z), .10, .01)) for x, z in ((1.05, .12), (1.45, .06))])
    s(M("cuoio", lucido=.25), filo([(-1.0, -1.0, .5), (0, -1.55, .78), (.9, -2.0, .6)], .11))
    s(M("acciaio", lucido=.8), sfera((0, -1.50, .92), .12), sfera((-.52, -1.25, .75), .07), sfera((.45, -1.76, .82), .07))
    return s, dict(gira=22, centro=(0, .0, 0))


def abominio():
    s = Scena()
    P = M("fimir", "scaglie", lucido=.35)
    # Muso lungo da rettile e un occhio solo.
    t = fondi(.18, elli((0, .42, -.20), (.70, .66, .72)), filo([(0, .20, .30), (0, -.02, .80), (0, -.08, 1.20)], [.50, .40, .28]), specchio(sfera((.44, .10, .20), .30)), specchio(filo([(0, .86, .42), (.36, .74, .44), (.60, .46, .24)], [.12, .13, .08])))
    t = scava(.05, t, sfera((0, .52, .62), .27))
    t = togli(t, specchio(filo([(0, -.16, 1.60), (.24, -.16, 1.18), (.42, -.10, .70), (.52, .04, .30)], .035)), specchio(sfera((.12, .10, 1.42), .045)))
    s(P, t, fondi(.12, filo([(0, -.36, .20), (0, -.40, .70), (0, -.38, 1.05)], [.40, .32, .22])), caps((0, -.3, -.2), (0, -1.4, -.3), .44, .60))
    s(M("fuoco", luce=.68), sfera((0, .50, .42), .27))
    s(M("ferro"), elli((0, .50, .68), (.045, .15, .04)))
    s(M("bianco", luce=1), sfera((-.10, .60, .655), .035))
    for k in range(6):
        z = 1.34 - k * .14
        x = .14 + k * .052
        s(M("osso", lucido=.4, base=.06), specchio(caps((x, -.14, z), (x + .01, -.31, z + .02), .038, .008)))
    s(M("osso", "legnox", lucido=.35), specchio(filo([(.52, .74, -.1), (.86, .98, -.25), (1.05, 1.32, -.2), (1.02, 1.58, 0)], [.16, .13, .08, .015])), caps((0, .20, 1.10), (0, .50, 1.28), .09, .012), *[specchio(caps((.56 + .06 * k, .30 - .22 * k, -.05), (.84 + .06 * k, .32 - .26 * k, -.2), .08, .012)) for k in range(3)])
    spalle(s, P, 1.62, -1.34, .56, 1.0)
    s(M("ferro", "maglia", lucido=.5), taglia(gonfia(elli((0, -1.85, -.05), (1.0, .85, .62)), .06), piano((0, 1, .3), -1.25)))
    s(M("rame", "ruggine", lucido=.7), specchio(elli((1.22, -1.14, .02), (.50, .32, .52))), specchio(caps((1.3, -.95, .05), (1.55, -.5, .05), .1, .01)))
    return s, dict(gira=-32, centro=(0, -.02, .1))


def mummia():
    s = Scena()
    B = M("bende", "bende")
    t = fondi(.12, elli((0, .42, -.08), (.74, .84, .84)), elli((0, -.22, .16), (.50, .50, .60)), specchio(sfera((.42, .06, .46), .22)), elli((0, .12, .82), (.10, .18, .14)), specchio(filo([(0, .52, .76), (.32, .58, .74), (.6, .46, .5)], .08)))
    t = scava(.04, t, specchio(elli((.30, .29, .86), (.21, .12, .34))), elli((.04, -.28, .84), (.20, .055, .3)))
    s(B, t, caps((0, -.35, -.05), (0, -1.2, -.2), .34, .42))
    s(M("ferro", luce=0), sfera((0, .10, .12), .56))
    s(M("tossico", luce=.80), specchio(sfera((.29, .29, .60), .10)))
    spalle(s, B, 1.48, -1.38, .50, .95)
    s(M("bende", base=.08), filo([(.55, -.30, .45), (.85, -.60, .55), (.78, -1.1, .72), (.95, -1.6, .75)], [.05, .08, .07, .05]), filo([(-.70, .2, .1), (-1.0, -.2, .2), (-.95, -.7, .3)], [.05, .07, .04]))
    O = M("oro", "ruggine", lucido=.8)
    s(O, taglia(gonfia(elli((0, .42, -.08), (.74, .84, .84)), .06), scat((0, .80, 0), (2, .07, 2))), specchio(toro((0, -1.02, -.02), .64, .08)))
    s(O, filo([(0, .76, .80), (0, .98, .98), (0, 1.12, .94)], [.08, .07, .05]), elli((0, .90, .96), (.12, .13, .05)))
    s(M("blu", lucido=.8, base=.1), *[specchio(sfera((x, -1.03 - .06 * k, .66 - .14 * k), .08)) for k, x in enumerate((.0, .24, .45))])
    s(M("rosso", luce=.55), elli((0, .80, .84), (.05, .06, .03)))
    return s, dict(gira=18, centro=(0, -.06, 0))


def guerriero():
    s = Scena()
    F = M("ferro", "ruggine", lucido=.85, base=.05)
    el = fondi(.05, elli((0, .42, -.08), (.80, .92, .92)), elli((0, -.22, .16), (.66, .58, .72)))
    vis = [specchio(filo([(.12, .28, 1.3), (.50, .40, 1.05)], [.055, .06])), scat((0, -.22, 1.1), (.045, .34, .5), .01), *[specchio(scat((.16 + .12 * k, -.30, 1.0), (.022, .16, .5), .01)) for k in range(3)]]
    s(F, togli(el, *vis))
    s(M("ferro", luce=0), sfera((0, .18, 0), .72))
    s(M("fuoco", luce=.62), specchio(sfera((.30, .33, .72), .085)))
    s(M("rosso", lucido=.4), filo([(0, .98, .72), (0, 1.40, .20), (0, 1.34, -.40), (0, .85, -.95)], [.05, .13, .14, .1]))
    s(M("oro", lucido=.8), filo([(0, .62, .90), (0, .95, .76)], .06), specchio(filo([(.02, .56, .90), (.36, .62, .84), (.72, .52, .44)], .045)))
    s(F, specchio(filo([(.74, .66, -.10), (1.12, .82, -.10), (1.32, 1.18, 0), (1.22, 1.52, .15)], [.17, .15, .10, .015])))
    s(F, caps((0, -.4, -.1), (0, -1.1, -.15), .50, .55))
    spalle(s, F, 1.62, -1.36, .56, 1.02)
    s(F, specchio(elli((1.20, -1.10, 0), (.58, .34, .58))), specchio(elli((1.34, -1.34, .02), (.52, .26, .52))), *[specchio(caps((x, -.88, .1), (x * 1.16, -.36, .1), .11, .01)) for x in (1.0, 1.42)])
    s(M("oro", lucido=.8), specchio(toro((1.20, -1.16, 0), .57, .04)))
    s(M("rosso", luce=.52), elli((0, -1.52, .60), (.16, .20, .06)))
    s(M("oro", lucido=.7), toro((0, -1.52, .60), .20, .035, asse=2))
    return s, dict(gira=-20, centro=(0, -.02, 0))


def gargoyle():
    s = Scena()
    P = M("gargoyle", "pietra", lucido=.25, base=.03)
    t = fondi(.12, elli((0, .34, -.08), (.72, .70, .78)), elli((0, -.18, .30), (.58, .46, .60)), sfera((0, -.50, .60), .20), specchio(sfera((.46, .06, .48), .24)), specchio(filo([(0, .34, .90), (.30, .52, .80), (.66, .70, .40)], [.11, .13, .07])))
    t = scava(.06, t, specchio(sfera((.31, .28, .94), .19)))
    t = fondi(.05, t, elli((0, .02, .92), (.15, .12, .14)), specchio(sfera((.13, .0, .90), .08)))
    t = togli(t, specchio(filo([(0, -.24, .96), (.28, -.18, .84), (.50, -.02, .64)], .055)))
    s(P, t, caps((0, -.3, -.1), (0, -1.3, -.2), .46, .56))
    s(M("fuoco", luce=.74), specchio(sfera((.30, .27, .68), .12)))
    denti(s, -.18, .94, 5, .10, -1, .12)
    s(M("osso", lucido=.4), specchio(filo([(.30, -.34, .82), (.33, -.12, .92)], [.06, .01])))
    s(M("ferro", "legnox", lucido=.45, base=.1), specchio(filo([(.42, .86, .20), (.72, 1.18, .05), (1.02, 1.28, -.2), (1.22, 1.08, -.35), (1.18, .84, -.3)], [.20, .18, .14, .09, .02])))
    s(P, specchio(caps((.72, .30, -.05), (1.12, .52, -.25), .15, .02)))
    A = M("gargoyle", "pietra", base=-.02)
    s(A, specchio(fondi(.05, filo([(.9, -1.0, -.9), (1.45, .4, -1.1), (1.62, 1.25, -1.1)], [.16, .11, .04]), togli(elli((1.75, -.4, -1.15), (.70, 1.5, .06)), sfera((2.2, 1.0, -1.1), .62)))))
    spalle(s, P, 1.62, -1.30, .58, 1.0)
    s(P, specchio(elli((.42, -1.42, .42), (.44, .32, .24))))
    s(M("fuoco", luce=.5), filo([(-.12, -1.10, .60), (.04, -1.38, .66), (-.06, -1.60, .68), (.10, -1.95, .66)], [.02, .03, .03, .02]))
    return s, dict(gira=20, centro=(0, -.04, 0))


def stregone():
    s = Scena()
    volto(s, "marcio", "tossico", mascella=.44, naso=1.35, sopr="ferro", grinta=1.1, orecchie=0, brillano=.35, guance=-.4, bocca="viola", collo_r=.28)
    s(M("ferro", "ciocche", lucido=.3), specchio(caps((.03, -.13, .92), (.34, -.28, .78), .04, .012)), filo([(0, -.52, .70), (0, -.85, .84), (.02, -1.15, .80)], [.12, .09, .015]))
    C = M("viola", "stoffa", lucido=.05, base=-.07)
    s(C, togli(fondi(.10, gonfia(elli((0, .46, -.16), (.80, .94, .92)), .16), caps((0, 1.2, -.35), (0, 1.56, -.75), .32, .06)), elli((0, .12, 1.05), (.62, .96, .82))))
    s(C, specchio(togli(fondi(.06, elli((.80, -.62, -.30), (.72, .95, .16)), caps((1.0, 0, -.35), (1.35, .55, -.42), .22, .02)), sfera((.2, -.2, .3), .42))))
    s(M("oro", lucido=.8), specchio(filo([(.72, -1.35, .10), (1.12, -.4, -.16), (1.36, .55, -.36)], [.05, .045, .02])))
    spalle(s, C, 1.45, -1.42, .50, .92)
    s(M("oro", lucido=.9), taglia(gonfia(elli((0, .46, -.16), (.80, .94, .92)), .20), scat((0, .86, .5), (2, .045, 1.2))), toro((0, -1.28, .66), .17, .04, asse=2))
    s(M("tossico", luce=.72), sfera((0, -1.28, .68), .12), elli((0, .88, .82), (.07, .10, .05)))
    s(M("osso", lucido=.3), sfera((-1.32, .55, .15), .20), specchio(caps((0, -9, 0), (0, -9.1, 0), .01)))
    s(M("ferro"), sfera((-1.40, .57, .33), .06), sfera((-1.24, .57, .34), .06))
    s(M("legno", "legno"), caps((-1.32, -2.1, .1), (-1.32, .40, .1), .075))
    s(M("tossico", luce=.62), filo([(-1.32, .72, .1), (-1.38, 1.0, .1), (-1.28, 1.24, .1)], [.13, .09, .01]))
    return s, dict(gira=20, centro=(0, -.02, 0))


def signore():
    s = Scena()
    O = M("osso", "ruggine", lucido=.2, base=-.04)
    teschio(s, O, occhio="gelo", mascella=-.10)
    s(M("ferro", luce=0), sfera((0, -.05, .12), .42))
    N = M("ferro", "ruggine", lucido=.9, base=.08)
    s(N, togli(gonfia(elli((0, .46, -.10), (.76, .80, .86)), .12), scat((0, -.25, .7), (.62, .98, 1.0), .1)))
    for a in range(-75, 256, 30):
        r = np.radians(a)
        alt = .75 if a % 60 == 45 else .45
        s(M("oro", lucido=.9), caps((np.sin(r) * .80, .92, -.08 + np.cos(r) * .84), (np.sin(r) * 1.02, .98 + alt, -.1 + np.cos(r) * 1.0), .10, .012))
    s(M("oro", lucido=.9), togli(cil((0, .90, -.08), .92, .10), cil((0, .9, -.08), .74, .3)))
    s(M("rosso", luce=.62), elli((0, .92, .86), (.09, .09, .06)), specchio(sfera((.44, .92, .72), .055)))
    s(N, specchio(filo([(.86, .55, -.1), (1.20, .60, -.15), (1.46, .30, 0), (1.44, .0, .2)], [.16, .13, .09, .015])))
    spalle(s, N, 1.62, -1.38, .56, 1.0)
    s(N, specchio(elli((1.22, -1.08, 0), (.60, .36, .60))), *[specchio(caps((x, -.85, z), (x * 1.18, -.20 - x * .1, z), .11, .01)) for x, z in ((.88, -.1), (1.20, .1), (1.52, 0))])
    s(M("rosso", "stoffa"), specchio(elli((1.0, -1.2, -.72), (1.0, 1.6, .14))), specchio(caps((.55, -.55, -.35), (.95, -.1, -.5), .22, .06)))
    s(M("oro", lucido=.8), specchio(toro((1.22, -1.14, 0), .59, .045)), filo([(-.6, -1.2, .55), (0, -1.42, .72), (.6, -1.2, .55)], .055))
    s(M("gelo", luce=.68), elli((0, -1.52, .70), (.12, .16, .06)))
    return s, dict(gira=-18, centro=(0, .02, 0))


def astrale():
    s = Scena()
    G = M("gelo", "marmo", lucido=.6, base=-.04)
    el = fondi(.05, elli((0, .40, -.08), (.76, .92, .90)), elli((0, -.28, .22), (.50, .62, .64)), elli((0, .10, .70), (.10, .70, .30)))
    s(G, togli(el, specchio(filo([(.14, .26, 1.2), (.44, .40, 1.05), (.58, .50, .9)], [.06, .075, .02]))))
    s(M("bianco", luce=1), specchio(sfera((.32, .32, .70), .09)), elli((0, .74, .80), (.05, .09, .05)))
    s(M("viola", luce=0.05), sfera((0, .15, -.02), .70))
    s(M("acciaio", lucido=.9), specchio(filo([(.50, .95, .1), (.72, 1.35, -.15), (.66, 1.72, -.3)], [.10, .08, .01])), specchio(filo([(.72, .60, 0), (1.12, .88, -.2), (1.30, 1.32, -.35)], [.11, .08, .01])), filo([(0, 1.05, .62), (0, 1.52, .38)], [.09, .01]))
    V_ = M("viola", "stoffa", lucido=.2)
    s(V_, fondi(.12, toro((0, -.92, -.1), .60, .26), caps((-.9, -1.15, 0), (.9, -1.15, 0), .28)))
    spalle(s, V_, 1.45, -1.42, .50, .92)
    s(M("acciaio", lucido=.9), specchio(elli((1.20, -1.14, 0), (.46, .28, .48))), specchio(caps((1.3, -.95, 0), (1.62, -.45, -.1), .1, .01)))
    s(M("gelo", luce=.6), *[sfera((x, y, z), r) for x, y, z, r in ((-1.3, .9, -.4, .05), (-1.05, 1.4, -.5, .035), (1.45, .2, -.4, .04), (-1.5, .1, -.3, .035), (1.05, 1.55, -.6, .03))])
    s(M("gelo", luce=.75), filo([(-1.20, -1.9, .35), (-1.28, -.7, .35), (-1.32, .55, .35)], [.06, .055, .012]))
    s(M("acciaio", lucido=.9), caps((-1.52, -1.18, .38), (-.98, -1.12, .38), .06))
    return s, dict(gira=-20, centro=(0, .04, 0))


def sconosciuto():
    s = Scena()
    C = M("pietra", "stoffa", base=-.02)
    s(C, togli(fondi(.12, gonfia(elli((0, .44, -.16), (.80, .92, .90)), .22), caps((0, 1.25, -.5), (0, 1.15, -1.0), .32, .1)), elli((0, .14, 1.05), (.62, .90, .85))))
    s(M("ferro", luce=0), sfera((0, .2, -.05), .80))
    s(M("fuoco", luce=.70), specchio(elli((.27, .28, .74), (.11, .06, .05))))
    spalle(s, C, 1.48, -1.40, .52, .95)
    s(C, fondi(.15, toro((0, -.92, -.05), .64, .25), caps((-.9, -1.15, .1), (.9, -1.15, .1), .28)))
    return s, dict(gira=-14)


ELENCO = {f.__name__: f for f in (barbaro, nano, elfo, mago, eroe, goblin, scheletro, zombie, orco, abominio, mummia, guerriero, gargoyle, stregone, signore, astrale, sconosciuto)}


def fai(nome, lato=64):
    s, o = ELENCO[nome]()
    o = dict(vista=1.72, centro=(0, -.08, 0), esposizione=.95) | o
    return scatta(s, lato, lato, china=4, **o)


if __name__ == "__main__":
    import sys, time
    from multiprocessing import Pool
    t = time.time()
    nomi = sys.argv[2:] or list(ELENCO)
    with Pool(8) as p:
        im = p.map(fai, nomi)
    foglio(im, sys.argv[1], col=6, scala=4)
    print(round(time.time() - t, 1), "s")
