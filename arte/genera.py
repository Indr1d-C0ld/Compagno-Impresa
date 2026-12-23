"""Genera tutta la pixel art dell'app in public/arte e la tavolozza per i fogli di stile.

  python3 arte/genera.py            solo i file che mancano
  python3 arte/genera.py tutto      tutto da capo
  python3 arte/genera.py orco letto scena   soltanto quelli
"""
import json
import os
import sys
import time
from multiprocessing import Pool

os.environ.setdefault("OMP_NUM_THREADS", "1")
import numpy as np
from PIL import Image

import arredi
import fondi
import ritratti
import simboli
from forma import NERO, foglio, salva, scatta
from tavolozza import TAV, css

QUI = os.path.dirname(os.path.abspath(__file__))
FUORI = os.path.join(QUI, "..", "public", "arte")


# Ogni disegno si rifà alla misura in cui si vede: un pixel è sempre un pixel, mai ingrandito né rimpicciolito.
LATI = {"ritratti": (64, 40, 24), "arredi": (64, 40), "icone": (16, 40), "dadi": (24, 16)}


def uno(a):
    tipo, nome, lato = a
    if tipo == "ritratti":
        return ritratti.fai(nome, lato)
    if tipo == "arredi":
        return arredi.fai(nome, lato)
    if tipo == "icone":
        s, o = simboli.icone()[nome]
        return scatta(s, lato, lato, ss=6 if lato == 16 else 4, retino=.3, linee=1, **o)
    if tipo == "dadi":
        s = simboli.giro(int(nome[4:])) if nome.startswith("giro") else simboli.dado(nome)
        return scatta(s, lato, lato, vista=1.18, gira=-13, china=13, ss=6 if lato == 16 else 4, retino=.3, linee=0)
    if tipo == "segni":
        n, p = nome.split("-")
        return simboli.segni(n, p == "pieno")
    return fondi.FONDI[nome]()


def file(v):
    """La prima misura di ogni tipo porta il nome nudo, le altre il numero."""
    tipo, nome, lato = v
    return os.path.join(FUORI, tipo, nome + ("" if lato == LATI.get(tipo, (0,))[0] else f"-{lato}") + ".png")


def elenco():
    nomi = {"ritratti": ritratti.ELENCO, "arredi": arredi.ELENCO, "icone": simboli.icone(), "dadi": ("teschio", "bianco", "nero", "1", "2", "3", "4", "5", "6", "giro0", "giro1", "giro2", "giro3")}
    voci = [(t, n, l) for t, ns in nomi.items() for l in LATI[t] for n in ns]
    voci += [("segni", f"{n}-{s}", 0) for n in simboli.SEGNI for s in ("pieno", "vuoto")]
    return voci + [("fondi", n, 0) for n in fondi.FONDI]


def icona_android():
    """L'icona adattiva dell'app Android: pietra dietro, dado davanti, sagoma per i temi. Un pixel del disegno vale 4 a 432×432."""
    dove = os.path.join(QUI, "..", "android", "app", "src", "main", "res", "drawable-xxxhdpi")
    if not os.path.isdir(dove):
        return
    lato = 108
    pietra = np.tile(fondi.muro(), (2, 2))[:lato, :lato]
    dado = np.zeros((lato, lato), np.uint8)
    m = (lato - 84) // 2
    dado[m:m + 84, m:m + 84] = scatta(simboli.dado("teschio"), 84, 84, vista=1.55, gira=-20, china=18, retino=.3, linee=0)
    chiaro = TAV[dado].astype(int).sum(-1)
    for nome, rgba in (
        ("icona_sfondo", np.dstack([TAV[pietra], np.full((lato, lato), 255)])),
        ("icona_dado", np.dstack([TAV[dado], (dado > 0) * 255])),
        ("icona_sagoma", np.dstack([np.full((lato, lato, 3), 255), ((dado > 0) & (chiaro > 330)) * 255])),
    ):
        im = Image.fromarray(rgba.astype(np.uint8), "RGBA")
        im.resize((lato * 4, lato * 4), Image.NEAREST).save(os.path.join(dove, nome + ".png"), optimize=True)


def main():
    chiesti = sys.argv[1:]
    t = time.time()
    voci = [v for v in elenco() if "tutto" in chiesti or v[1] in chiesti or v[0] in chiesti or (not chiesti and not os.path.exists(file(v)))]
    fa_scena = "tutto" in chiesti or "scena" in chiesti or (not chiesti and not os.path.exists(os.path.join(FUORI, "soglia.png")))
    for d in ("ritratti", "arredi", "icone", "dadi", "segni", "fondi"):
        os.makedirs(os.path.join(FUORI, d), exist_ok=True)
    with Pool(int(os.environ.get("PROCESSI", "10"))) as p:
        for v, im in zip(voci, p.imap(uno, voci, chunksize=1)):
            salva(im, file(v))
        if fa_scena:
            salva(fondi.scena(p), os.path.join(FUORI, "soglia.png"), False)
    if not chiesti or "tutto" in chiesti or "insegna" in chiesti:
        salva(fondi.insegna(), os.path.join(FUORI, "insegna.png"))
        salva(fondi.cursore(), os.path.join(FUORI, "cursore.png"))
    # Icona dell'app: il dado col teschio su pietra.
    if fa_scena or "icona" in chiesti:
        f = fondi.muro()[:64, :64].copy()
        d = scatta(simboli.dado("teschio"), 64, 64, vista=1.55, gira=-20, china=18, retino=.3, linee=0)
        f[d > 0] = d[d > 0]
        im = Image.fromarray(f, "P")
        im.putpalette(TAV.ravel().tolist())
        for n in (192, 512):
            im.resize((n, n), Image.NEAREST).save(os.path.join(FUORI, f"icona-{n}.png"), optimize=True)
        icona_android()
    c = css()
    with open(os.path.join(QUI, "..", "src", "ui", "tavolozza.css"), "w") as fo:
        fo.write("/* Generato da arte/genera.py: la tavolozza VGA della pixel art, sedici scale da sedici toni. */\n:root {\n" + "".join("  " + " ".join(f"--{n}-{k}: {v};" for k, v in enumerate(vs)) + "\n" for n, vs in c.items()) + "}\n")
    with open(os.path.join(QUI, "..", "src", "ui", "tavolozza.json"), "w") as fo:
        json.dump(c, fo, separators=(",", ":"))
    print(len(voci), "immagini", "+ scena" if fa_scena else "", round(time.time() - t, 1), "s")


if __name__ == "__main__":
    main()
