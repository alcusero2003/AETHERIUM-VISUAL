#!/usr/bin/env python3
"""Sintetiza los sonidos de la interfaz (clics de las 54 flechas, menús y compras).
Uso, desde la raíz del repositorio: python3 tools/make_sounds.py   (requiere numpy y ffmpeg)."""
import json, pathlib, subprocess, wave, tempfile, re
import numpy as np

SR = 44100
ROOT = pathlib.Path("client-fabric/src/main/resources/assets/aetherium")
OUT = ROOT / "sounds"
rng = np.random.default_rng(7)

def t(d): return np.arange(int(SR * d)) / SR
def env(x, decay, attack=0.003):
    s = np.arange(len(x)) / SR
    return x * np.minimum(1, s / attack) * np.exp(-s / decay)
def sine(f, d):
    f = np.broadcast_to(f, t(d).shape)
    return np.sin(2 * np.pi * np.cumsum(f) / SR)
def noise(d): return rng.uniform(-1, 1, len(t(d)))
def smooth(x, n): return np.convolve(x, np.ones(n) / n, mode="same")
def seq(*parts, gap=0.045):
    """Superpone las partes, cada una 'gap' segundos después de la anterior."""
    step = int(gap * SR)
    out = np.zeros(max(i * step + len(p) for i, p in enumerate(parts)))
    for i, p in enumerate(parts): out[i * step:i * step + len(p)] += p
    return out
def partials(f, d, ratios, decay):
    return sum(env(sine(f * r, d), decay / (1 + i * .5)) / (1 + i) for i, r in enumerate(ratios))
def sweep(f0, f1, d, decay): return env(sine(np.linspace(f0, f1, len(t(d))), d), decay)

# Un timbre por cada dibujo de partícula de las flechas.
TIMBRES = {
    "STAR": lambda f: seq(partials(f, .22, [1, 3], .07), partials(f * 1.5, .22, [1, 3], .07)),
    "PLUS": lambda f: env(np.sign(sine(f, .09)) * .5, .035),
    "HEART": lambda f: seq(sweep(f * .5, f * .45, .12, .05), sweep(f * .65, f * .55, .14, .05), gap=.09),
    "PAW": lambda f: seq(sweep(f, f * 1.7, .07, .03), sweep(f * 1.2, f * 2, .07, .03), gap=.07),
    "DIAMOND": lambda f: partials(f * 2, .3, [1, 2.76, 5.4], .09),
    "DOT": lambda f: sweep(f * 1.6, f * .6, .08, .025),
    "BUBBLE": lambda f: sweep(f * .6, f * 2.2, .13, .06),
    "FEATHER": lambda f: env(smooth(noise(.22), 9) * 1.6, .07, .05) + .35 * sweep(f, f * 1.4, .22, .08),
    "FLAME": lambda f: env(smooth(noise(.26), 4) * (rng.random(len(t(.26))) > .35), .09) + .5 * sweep(f * .35, f * .2, .26, .1),
    "LEAF": lambda f: seq(env(smooth(noise(.06), 3), .02), env(smooth(noise(.08), 3), .025), sweep(f, f * .8, .1, .04), gap=.03),
    "CROWN": lambda f: seq(*[partials(f * r, .2, [1, 2, 3], .06) for r in (1, 1.26, 1.5)], gap=.055),
    "MOON": lambda f: partials(f, .45, [1, 1.005, 2.01], .16),
    "GHOST": lambda f: env(sine(f * (1 + .09 * np.sin(2 * np.pi * 13 * t(.34))), .34), .12, .05),
    "BOLT": lambda f: env(np.sign(sine(np.linspace(f * 3, f * .4, len(t(.12))), .12)) * .45 + .3 * noise(.12), .04),
    "SNOW": lambda f: seq(*[partials(f * r, .15, [1, 4.1], .04) for r in (3, 2.4, 2, 2.7)], gap=.03),
    "TRIANGLE": lambda f: env(2 / np.pi * np.arcsin(sine(f, .16)), .06),
    "RUNE": lambda f: partials(f * .5, .5, [1, 1.47, 2.09, 2.56], .18),
    "CAT": lambda f: env(sine(f * np.concatenate([np.linspace(.9, 1.45, int(SR * .09)), np.linspace(1.45, .8, len(t(.24)) - int(SR * .09))]), .24) * .8
                         + .25 * sine(f * 2.6, .24), .11, .02),
}

def save(name, data):
    data = data / max(1e-6, np.abs(data).max()) * .7
    fade = min(len(data), 300)
    data[-fade:] *= np.linspace(1, 0, fade)
    path = OUT / f"{name}.ogg"
    path.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav") as tmp:
        with wave.open(tmp.name, "wb") as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
            w.writeframes((data * 32767).astype("<i2").tobytes())
        subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", tmp.name, "-c:a", "libvorbis", "-q:a", "4",
                        "-fflags", "+bitexact", "-flags:a", "+bitexact", str(path)], check=True)

java = pathlib.Path("client-fabric/src/main/java/com/aetherium/visual/client/CursorLayer.java").read_text()
shapes = re.findall(r's\("[^"]+", \d+, \d+, Motion\.\w+, Shape\.(\w+),', java)
assert len(shapes) == 54, len(shapes)
events = {}
def event(key, file):
    events[key] = {"sounds": [f"aetherium:{file}"]}

seen = {}
for i, shape in enumerate(shapes):
    # Las flechas con el mismo timbre quedan separadas en altura (una tercera menor cada una).
    n = seen.get(shape, 0); seen[shape] = n + 1
    f = 440 * 2 ** ((n * 3.4 - 4 + (i % 3) * .5) / 12)
    save(f"cursor/c{i:02d}", TIMBRES[shape](f))
    event(f"cursor.c{i:02d}", f"cursor/c{i:02d}")

bell = lambda f, d=.3: partials(f, d, [1, 2, 3.01], .09)
ui = {
    "server": seq(bell(880, .15), bell(1175, .2)),
    "open_menu": seq(*[bell(f) for f in (523, 659, 784, 1047)], gap=.06),
    "open_shop": seq(*[bell(f) for f in (784, 988, 784, 1175)], gap=.07),
    "open_library": seq(*[partials(f, .4, [1, 1.005, 2], .14) for f in (392, 494, 587)], gap=.08),
    "page": sweep(520, 1040, .11, .05) + .4 * env(smooth(noise(.11), 6), .03),
    "buy": seq(bell(1319, .12), bell(1760, .45), env(noise(.05), .012) * .3, bell(2093, .4), gap=.07),
    "error": seq(env(np.sign(sine(196, .14)) * .5, .07), env(np.sign(sine(147, .2)) * .5, .09), gap=.11),
}
for name, data in ui.items():
    save(f"ui/{name}", data)
    event(f"ui.{name}", f"ui/{name}")
(ROOT / "sounds.json").write_text(json.dumps(events, indent=2) + "\n")
print(len(events), "sonidos")
