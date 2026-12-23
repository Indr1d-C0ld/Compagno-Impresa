"""La tavolozza VGA dell'app: 256 colori, sedici scale da sedici toni, sei bit per canale come il DAC del 1987.

Le scale lunghe danno le sfumature dei giochi DOS in modo 13h senza bisogno di retinatura.
"""
import numpy as np

VGA = {
    "grigio": "000000 1c1b1c 494746 8c8882 e4dfd2", "ferro": "04060c 1a2230 42526a 8496b0 ecf4ff", "pelle": "0c0404 4a2014 98582f d29a64 ffe6be", "osso": "0c0804 40321e 86704a c8b27c fff6d0",
    "carta": "100804 4c3014 946830 cca058 f6e0a4", "bruno": "080402 2e1a0c 5e3a1c 94643a d4a676", "ruggine": "0c0402 481808 8c3a10 cc7024 ffc274", "rosso": "080002 44040a 8c1014 cc3024 ffa484",
    "fuoco": "200000 8c1400 e85800 ffb818 ffffcc", "oro": "0c0600 4a2c04 966410 daa424 fff698", "muschio": "040602 1e2410 4a5420 84904a d0d490", "verde": "000802 0c3210 1e6e20 5cac38 d4f684",
    "blu": "00000c 0c1444 1e3c94 4c80d8 bce6ff", "gelo": "00080c 04303c 0c7484 38c0cc e4ffff", "viola": "060008 2a103c 5e2a80 a05cc0 f2c4fa", "marcio": "040806 1e2a24 4a5c4e 849884 d8e0c8",
}
TONI = 16
# Le materie dei modelli: scala VGA, tono più scuro e più chiaro che possono toccare.
MATERIE = {
    "pelle": ("pelle", 1, 15), "chiara": ("pelle", 3, 15), "goblin": ("verde", 1, 14), "orco": ("muschio", 1, 14), "fimir": ("marcio", 1, 14), "osso": ("osso", 1, 15), "marcio": ("marcio", 1, 14),
    "bende": ("osso", 1, 13), "acciaio": ("ferro", 1, 15), "ferro": ("ferro", 0, 10), "oro": ("oro", 1, 15), "rame": ("ruggine", 1, 14), "cuoio": ("bruno", 1, 12), "legno": ("bruno", 1, 14),
    "rosso": ("rosso", 1, 15), "blu": ("blu", 1, 15), "verde": ("verde", 1, 13), "viola": ("viola", 1, 15), "bianco": ("grigio", 4, 15), "bruno": ("bruno", 0, 10), "ramato": ("ruggine", 1, 15),
    "biondo": ("oro", 2, 15), "grigio": ("grigio", 2, 15), "pietra": ("grigio", 1, 13), "roccia": ("ferro", 0, 11), "carta": ("carta", 2, 15), "fuoco": ("fuoco", 0, 15), "gelo": ("gelo", 0, 15),
    "tossico": ("verde", 2, 15), "gargoyle": ("ferro", 1, 11), "muschio": ("muschio", 1, 13),
}


def _esa(h):
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float) / 255


def _lab(c):
    l = np.where(c <= .04045, c / 12.92, ((c + .055) / 1.055) ** 2.4)
    m = np.array([[.4122214708, .5363325363, .0514459929], [.2119034982, .6806995451, .1073969566], [.0883024619, .2817188376, .6299787005]]) @ l
    return np.array([[.2104542553, .7936177850, -.0040720468], [1.9779984951, -2.4285922050, .4505937099], [.0259040371, .7827717662, -.8086757660]]) @ np.cbrt(m)


def _rgb(L):
    m = (np.array([[1, .3963377774, .2158037573], [1, -.1055613458, -.0638541728], [1, -.0894841775, -1.2914855480]]) @ L) ** 3
    l = np.array([[4.0767416621, -3.3077115913, .2309699292], [-1.2684380046, 2.6097574011, -.3413193965], [-.0041960863, -.7034186147, 1.7076147010]]) @ m
    l = np.clip(l, 0, 1)
    return np.where(l <= .0031308, l * 12.92, 1.055 * l ** (1 / 2.4) - .055)


def _costruisci():
    tav = []
    for s in VGA.values():
        punti = [_lab(_esa(h)) for h in s.split()]
        for k in range(TONI):
            t = k / (TONI - 1) * (len(punti) - 1)
            i = min(int(t), len(punti) - 2)
            sei = np.round(np.clip(_rgb(punti[i] * (1 - t + i) + punti[i + 1] * (t - i)), 0, 1) * 63).astype(int)
            tav.append([(v << 2) | (v >> 4) for v in sei])
    tav[0] = [0, 0, 0]
    return np.array(tav, np.uint8), {n: k * TONI for k, n in enumerate(VGA)}


TAV, INIZIO = _costruisci()
# Lo 0 è trasparente; il nero vero e proprio è il primo tono del ferro.
NERO = INIZIO["ferro"]


def tinta(materia, luce):
    """Indice per una materia illuminata da 0 (buio) a 1 (pieno)."""
    n, basso, alto = MATERIE.get(materia) or (materia, 0, TONI - 1)
    return (INIZIO[n] + np.clip(np.floor(basso + np.asarray(luce) * (alto - basso + .999)), basso, alto)).astype(int)


def ind(nome, tono):
    """Indice diretto: scala VGA e tono da 0 a 15."""
    return INIZIO[nome] + int(np.clip(tono, 0, TONI - 1))


def css():
    return {n: ["#%02x%02x%02x" % tuple(TAV[i + k]) for k in range(TONI)] for n, i in INIZIO.items()}
