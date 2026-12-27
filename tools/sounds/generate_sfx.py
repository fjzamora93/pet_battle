#!/usr/bin/env python3
"""Genera los efectos de sonido de las habilidades de combate: uno corto por cada habilidad que se
lanza (ver SoundEffect en core/audio/Music.kt y skillSound en CombatScreen).

Uso:
    python3 tools/sounds/generate_sfx.py            # todos
    python3 tools/sounds/generate_sfx.py fire_cone  # solo los que empiezan así

Escribe `<id de la habilidad>.wav` (mono, 16 bits, 22 050 Hz, menos de un segundo) en
composeApp/src/commonMain/composeResources/files/sounds/sfx/. Son sonidos sintetizados y
sencillos (ruido filtrado, tonos y envolventes), sin muestras externas, pero cada uno imita lo que
es su habilidad: la bola de fuego es un fogonazo, el murciélago chilla, los bichos zumban…
Necesita numpy y scipy.
"""
import os
import sys
import wave

import numpy as np
from scipy.signal import butter, lfilter

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
OUT = os.path.join(ROOT, "composeApp", "src", "commonMain", "composeResources", "files", "sounds", "sfx")
RATE = 22050
rng = np.random.default_rng(7)  # semilla fija: los ficheros salen siempre iguales


# --- Piezas básicas -------------------------------------------------------------------------

def n_of(d):
    return int(RATE * d)


def t_axis(d):
    return np.arange(n_of(d)) / RATE


def noise(d):
    return rng.uniform(-1, 1, n_of(d))


def lp(x, fc, order=2):
    """Paso bajo fijo."""
    b, a = butter(order, min(fc, RATE / 2 - 100) / (RATE / 2), "low")
    return lfilter(b, a, x)


def hp(x, fc, order=2):
    b, a = butter(order, fc / (RATE / 2), "high")
    return lfilter(b, a, x)


def bp(x, lo, hi, order=2):
    b, a = butter(order, [lo / (RATE / 2), min(hi, RATE / 2 - 100) / (RATE / 2)], "band")
    return lfilter(b, a, x)


def sweep_lp(x, fc):
    """Paso bajo de un polo con el corte variable (array): barridos de viento y fuego."""
    a = 1 - np.exp(-2 * np.pi * np.asarray(fc, dtype=float) / RATE)
    y = np.empty_like(x)
    acc = 0.0
    for i in range(len(x)):
        acc += a[i] * (x[i] - acc)
        y[i] = acc
    return y


def line(a, b, d):
    return np.linspace(a, b, n_of(d))


def env(d, attack=0.005, power=2.0):
    """Subida lineal en [attack] y caída curva hasta cero al final."""
    t = t_axis(d)
    up = np.clip(t / max(attack, 1e-4), 0, 1)
    down = (1 - np.clip((t - attack) / max(d - attack, 1e-4), 0, 1)) ** power
    return up * down


def decay(d, k):
    """Caída exponencial: [k] más alto, más seca."""
    return np.exp(-k * t_axis(d))


def phase(freq):
    """Fase acumulada para una frecuencia que puede variar (array o número)."""
    return 2 * np.pi * np.cumsum(freq) / RATE


def sine(freq, d):
    return np.sin(phase(np.broadcast_to(np.asarray(freq, dtype=float), (n_of(d),))))


def square(freq, d):
    return np.sign(sine(freq, d))


def saw(freq, d):
    ph = phase(np.broadcast_to(np.asarray(freq, dtype=float), (n_of(d),))) / (2 * np.pi)
    return 2 * (ph % 1) - 1


def glide(f0, f1, d, curve="exp"):
    """Frecuencia que va de f0 a f1 (exponencial o lineal)."""
    u = np.linspace(0, 1, n_of(d))
    return f0 * (f1 / f0) ** u if curve == "exp" else f0 + (f1 - f0) * u


def place(total, parts):
    """Mezcla trozos [(segundo de inicio, muestras, volumen)] en un sonido de [total] segundos."""
    out = np.zeros(n_of(total))
    for start, x, gain in parts:
        i = n_of(start)
        j = min(len(out), i + len(x))
        out[i:j] += x[: j - i] * gain
    return out


def echo(x, delay, feedback, times=3):
    """Ecos sencillos (para lo «mágico»: luz, prisma, juicio)."""
    out = np.concatenate([x, np.zeros(n_of(delay * times))])
    for k in range(1, times + 1):
        i = n_of(delay * k)
        out[i:i + len(x)] += x * feedback ** k
    return out


def crackle(d, density, lo=2000):
    """Chasquidos sueltos (brasas, chispas, grava)."""
    clicks = (rng.random(n_of(d)) < density) * rng.uniform(-1, 1, n_of(d))
    return hp(clicks, lo)


def chord(freqs, d, amps=None):
    amps = amps or [1.0] * len(freqs)
    return sum(sine(f, d) * a for f, a in zip(freqs, amps)) / sum(amps)


def bell(f, d, k=6.0):
    """Campanilla: fundamental con parciales inarmónicos que se apagan antes."""
    return (sine(f, d) * decay(d, k) + 0.5 * sine(f * 2.76, d) * decay(d, k * 1.6)
            + 0.25 * sine(f * 5.4, d) * decay(d, k * 2.5))


# --- Piezas de cada elemento ----------------------------------------------------------------

def whoosh(d, f0, f1, attack=0.1, power=1.5, q=(0.5, 2.0)):
    """Soplo: ruido con un paso de banda que barre de f0 a f1."""
    fc = glide(f0, f1, d)
    x = noise(d)

    def lp2(v, c):
        # Dos pasadas: corta más que un solo polo (si no, el viento sale siseante).
        return sweep_lp(sweep_lp(v, c), c)
    return (lp2(x, fc * q[1]) - lp2(x, fc * q[0])) * env(d, attack, power) * 1.5


def flame(d, f0=2500, f1=500, attack=0.04):
    """Llama: ruido grave que se abre y se cierra, con chasquidos de brasa."""
    fc = glide(f0, f1, d)
    body = sweep_lp(sweep_lp(noise(d), fc), fc) * env(d, attack, 1.5)
    # Chasquidos de brasa suaves y no muy agudos: el fuego es sobre todo el rugido grave.
    embers = lp(crackle(d, 0.004, 1500), 5000)
    return body * 2.5 + embers * env(d, 0.01, 1.0) * 0.25


def splash(d, bright=5000):
    return bp(noise(d), 700, bright) * env(d, 0.002, 4.0)


def bloop(f0, f1, d):
    return sine(glide(f0, f1, d), d) * env(d, 0.004, 3.0)


def zap(f0, f1, d):
    """Chispazo: cuadrada que cae de tono con chisporroteo."""
    t = t_axis(d)
    z = square(glide(f0, f1, d), d) * (0.6 + 0.4 * square(70, d))
    c = hp(noise(d), 3000) * (rng.random(len(t)) > 0.7)
    return (z * 0.35 + c * 0.5) * env(d, 0.002, 2.0)


def thud(f0, f1, d, grit=1.0):
    """Golpe de piedra: tono muy grave que cae más ruido sordo."""
    return sine(glide(f0, f1, d), d) * env(d, 0.003, 2.5) + lp(noise(d), 600) * env(d, 0.003, 3.5) * grit


def drone(f, d, wobble=0.0, detune=1.01):
    t = t_axis(d)
    vib = 1 + wobble * np.sin(2 * np.pi * 5 * t)
    return 0.6 * sine(f * vib, d) + 0.4 * sine(f * detune * vib, d)


def wet(d, f=180):
    """Chapoteo húmedo y grave (sangre)."""
    return lp(noise(d), 800) * env(d, 0.01, 3.0) + sine(glide(f, f * 0.45, d), d) * env(d, 0.01, 3.0) * 0.6


# --- Fuego ----------------------------------------------------------------------------------

def fire_burn():           # Bola de fuego (básica): «fuum» grave que sale lanzado
    d = 0.4
    return flame(d, 1800, 350, 0.02) + sine(glide(120, 60, d), d) * env(d, 0.01, 2.5) * 0.5


def fire_tongues():        # Lenguas de fuego: llamarada larga que ondula (sube y baja) y chisporrotea
    d = 0.6
    t = t_axis(d)
    body = flame(d, 2600, 700, 0.03) * (0.75 + 0.25 * np.sin(2 * np.pi * 7 * t))
    return body + lp(crackle(d, 0.006, 1500), 5000) * env(d, 0.02, 1.2) * 0.35


def fire_heat_laser():     # Láser de calor: zumbido eléctrico caliente que chisporrotea
    d = 0.5
    t = t_axis(d)
    hum = saw(glide(220, 180, d), d) * (0.7 + 0.3 * np.sin(2 * np.pi * 30 * t))
    return lp(hum, 2200) * env(d, 0.02, 1.2) * 0.6 + hp(noise(d), 4000) * env(d, 0.01, 1.5) * 0.35


def fire_cone():           # Aliento de fuego: rugido de lanzallamas sostenido
    d = 0.6
    roar = lp(noise(d), 900, 4) * (0.8 + 0.2 * np.sin(2 * np.pi * 9 * t_axis(d)))
    return (roar * 1.6 + lp(crackle(d, 0.006, 1500), 5000) * 0.25) * env(d, 0.06, 0.8)


def fire_tower():          # Torre de fuego: «bum» de columna de fuego que sube
    d = 0.7
    boom = sine(glide(90, 40, d), d) * env(d, 0.005, 2.5)
    rise = sweep_lp(noise(d), glide(300, 3500, d)) * env(d, 0.15, 1.2)
    return boom * 0.9 + rise * 1.2 + lp(crackle(d, 0.004, 1500), 5000) * env(d, 0.1, 1.0) * 0.25


def fire_purgatory():      # Purgatorio: llama que prende (chispa + «fuuf») y crepita
    d = 0.6
    return place(d, [(0, hp(noise(0.03), 3000) * env(0.03, 0.001, 2), 0.8), (0.02, flame(0.55, 600, 2600, 0.15), 1.0)])


# --- Agua -----------------------------------------------------------------------------------

def water_slow():          # Disparo de agua (básica): chorro (siseo que se abre) con burbuja
    d = 0.35
    jet = bp(noise(d), 1200, 6000) * env(d, 0.01, 1.5)
    return place(d, [(0, jet, 0.7), (0, bloop(500, 1400, 0.15), 0.6)])


def water_tide():          # Marea: ola que crece (rumor grave que sube) y rompe en espuma
    d = 0.75
    swell = sweep_lp(noise(0.5), glide(300, 1600, 0.5)) * env(0.5, 0.4, 0.4) * 2.2
    crash = bp(noise(0.4), 800, 7000) * env(0.4, 0.005, 2.5)
    return place(d, [(0, swell, 0.9), (0.38, crash, 0.7), (0.4, bloop(400, 900, 0.15), 0.3)])


def water_ice_needle():    # Aguja de hielo: tintineo de cristal con un silbido fino
    d = 0.45
    whistle = sine(glide(2600, 3400, d), d) * env(d, 0.01, 2.0) * 0.25
    return bell(2100, d, 9) * 0.7 + whistle + hp(noise(d), 6000) * env(d, 0.001, 8.0) * 0.3


def water_cone():          # Rociada: aspersor (siseo agudo con gotitas)
    d = 0.5
    hiss = bp(noise(d), 2500, 9000) * env(d, 0.03, 1.0)
    drops = place(d, [(rng.uniform(0, d - 0.08), bloop(rng.uniform(700, 1400), rng.uniform(1600, 2400), 0.06), 0.3) for _ in range(6)])
    return hiss * 0.6 + drops


def water_glaciation():    # Glaciación: el agua se congela (crujidos de hielo y brillo frío)
    d = 0.7
    cracks = crackle(d, 0.01, 3000) * env(d, 0.01, 1.2)
    shimmer = chord([1760, 2349, 2637], d) * env(d, 0.15, 1.5) * 0.3
    return cracks * 0.9 + shimmer + lp(noise(d), 500) * env(d, 0.01, 4) * 0.3


def water_frost_touch():   # Toque helado: dos virotes de hielo que salen (dos «tin» y silbido)
    d = 0.45
    return place(d, [(0, bell(2400, 0.3, 12), 0.6), (0.09, bell(2900, 0.3, 12), 0.5),
                     (0, sine(glide(3000, 1500, 0.3), 0.3) * env(0.3, 0.01, 2) * 0.2, 1.0)])


# --- Aire -----------------------------------------------------------------------------------

def air_gust():            # Ráfaga: soplo corto
    return whoosh(0.3, 600, 2500, 0.06) * 2.0


def air_blizzard():        # Ventisca: bumerán de viento helado que se aleja y vuelve («fiu-uu»), girando
    d = 0.7
    t = t_axis(d)
    # El tono sube al alejarse y baja al volver; el giro le da un batido.
    pitch = 1500 + 1500 * np.sin(np.pi * t / d)
    whirl = (0.6 + 0.4 * np.sin(2 * np.pi * 14 * t)) * env(d, 0.08, 1.2)
    return bp(noise(d), 1200, 6000) * whirl * 0.8 + sine(pitch, d) * whirl * 0.12


def air_gale():            # Vendaval: remolino que se forma, girando y subiendo
    d = 0.8
    t = t_axis(d)
    swirl = whoosh(d, 300, 2500, 0.4, 1.0) * (0.6 + 0.4 * np.sin(2 * np.pi * glide(3, 12, d) * t))
    return swirl * 2.0


def air_cone():            # Soplido: soplido de boca (aliento)
    d = 0.45
    return bp(noise(d), 400, 2200) * env(d, 0.08, 1.2) * 1.4


def air_cyclone():         # Mariposas (antes, Ciclón): viento que gira en una zona
    d = 0.6
    t = t_axis(d)
    return whoosh(d, 2500, 400, 0.05, 1.5) * (0.7 + 0.3 * np.sin(2 * np.pi * 8 * t)) * 2.0


def air_tornado():         # Tornado: aullido de viento grande y sostenido
    d = 0.8
    t = t_axis(d)
    howl = bp(noise(d), 250, 1500) * (0.7 + 0.3 * np.sin(2 * np.pi * 6 * t))
    whistle = sine(glide(500, 900, d), d) * 0.15
    return (howl * 1.6 + whistle) * env(d, 0.25, 1.0)


# --- Electricidad ---------------------------------------------------------------------------

def electric_bolt():       # Rayo: chispazo eléctrico
    return zap(1400, 220, 0.3)


def electric_spark():      # Chispazo: chispa pequeña y seca
    d = 0.15
    return hp(noise(d), 3500) * decay(d, 40) + square(glide(3000, 1500, d), d) * decay(d, 50) * 0.3


def air_megaspark():       # Megalochispa: gran descarga que crece y restalla
    d = 0.6
    buzz = square(glide(80, 160, d), d) * env(d, 0.3, 0.6) * 0.4
    return buzz + zap(2000, 150, d) * 0.9 + crackle(d, 0.03, 2500) * env(d, 0.2, 0.8) * 0.7


def electric_cone():       # Abanico eléctrico: zumbido que chisporrotea
    d = 0.5
    hum = square(120, d) * 0.3 + square(121.5, d) * 0.3
    return (lp(hum, 3000) + crackle(d, 0.04, 2500) * 0.9) * env(d, 0.02, 1.0)


def electric_storm():      # Tormenta eléctrica: restallido de trueno y retumbo
    d = 0.85
    crack = bp(noise(0.06), 800, 4000) * env(0.06, 0.001, 1)
    rumble = lp(noise(d), 220, 4) * env(d, 0.08, 1.4)
    return place(d, [(0, crack, 0.35), (0.03, rumble / max(np.max(np.abs(rumble)), 1e-9), 1.0)])


def air_chain_lightning():  # Relámpago en cadena: chispazos encadenados
    d = 0.55
    return place(d, [(0, zap(1800, 400, 0.18), 1.0), (0.14, zap(1600, 380, 0.18), 0.8),
                     (0.28, zap(1400, 350, 0.18), 0.65), (0.4, zap(1200, 300, 0.15), 0.5)])


# --- Tierra ---------------------------------------------------------------------------------

def earth_rock():          # Enraizar (básica): raíces que crujen como madera
    d = 0.55
    t = t_axis(d)
    creak = saw(glide(90, 140, d) * (1 + 0.08 * np.sin(2 * np.pi * 23 * t)), d)
    return bp(creak, 200, 1800) * env(d, 0.05, 1.3) * 0.9 + lp(noise(d), 400) * env(d, 0.01, 3) * 0.4


def earth_stone():         # Roca (corto alcance): piedras que chocan («clac»)
    d = 0.25
    clack = bp(noise(d), 1500, 4000) * decay(d, 45)
    return clack + thud(220, 90, d, 0.5) * 0.6


def earth_sand():          # Arenal: puñado de arena lanzado («fsshh» granulado)
    d = 0.5
    t = t_axis(d)
    # El brazo que lanza: un soplo corto y grave.
    throw = whoosh(0.22, 500, 1400, attack=0.05, power=2.0)
    # La arena: miles de granitos (chasquidos muy densos y agudos) que van perdiendo fuerza, con un
    # leve temblor de volumen, como un chorro que se deshace en el aire.
    grains = bp(crackle(d, 0.25, 2500), 3000, 9000)
    grains = grains / max(np.max(np.abs(grains)), 1e-9)
    flutter = 1 + 0.35 * np.sin(2 * np.pi * 17 * t) * np.sin(2 * np.pi * 5 * t)
    hiss = bp(noise(d), 2500, 7000) * 0.5
    sand = (grains + hiss) * flutter * env(d, 0.04, 1.6)
    return place(d, [(0, throw, 0.7), (0.02, sand, 0.55)])


def earth_cone():          # Esquirlas: grava que sale despedida
    d = 0.45
    gravel = lp(crackle(d, 0.03, 800), 4000) * env(d, 0.01, 1.5)
    return gravel / max(np.max(np.abs(gravel)), 1e-9) + lp(noise(d), 600) * env(d, 0.01, 2.5) * 0.8


def earth_bugs():          # Círculo de runas: piedras que se hincan una tras otra y un zumbido grave
    d = 0.75
    t = t_axis(d)
    hum = (np.sin(2 * np.pi * 110 * t) + 0.6 * np.sin(2 * np.pi * 165 * t)) * env(d, 0.15, 1.2) * 0.25
    return place(d, [(0, hum, 1.0), (0, thud(110, 50, 0.25), 1.0), (0.07, thud(130, 60, 0.22), 0.8),
                     (0.14, thud(95, 45, 0.3), 1.1), (0, lp(noise(0.4), 700) * env(0.4, 0.02, 1.8), 0.5)])


def earth_meteor_shower():  # Lluvia de meteoros: silbido que cae y retumbo
    d = 0.8
    fall = sine(glide(1600, 300, 0.5), 0.5) * env(0.5, 0.05, 0.5) * 0.3
    return place(d, [(0, fall, 1.0), (0, hp(noise(0.5), 3000) * env(0.5, 0.1, 0.8), 0.2), (0.45, thud(80, 35, 0.35), 1.3)])


# --- Luz ------------------------------------------------------------------------------------

def light_glare():         # Resplandor: campanilla brillante
    return bell(1320, 0.45, 7)


def light_flash():         # Destello: chispa de luz rápida («tiling»)
    d = 0.35
    return place(d, [(0, bell(1760, 0.3, 10), 0.6), (0.05, bell(2637, 0.3, 12), 0.5)])


def light_spear():         # Lanza de luz: láser que se carga (sube) y dispara
    d = 0.6
    charge = sine(glide(400, 1600, 0.45), 0.45) * env(0.45, 0.3, 0.3) * 0.5
    shot = sine(glide(2400, 1200, 0.15), 0.15) * env(0.15, 0.002, 1.5)
    return place(d, [(0, charge, 1.0), (0.45, shot, 0.8)])


def light_cone():          # Abanico de luz: acorde brillante que se abre
    d = 0.55
    return chord([880, 1109, 1319, 1760], d) * env(d, 0.1, 1.3) + hp(noise(d), 6000) * env(d, 0.1, 1.5) * 0.1


def light_judgment():      # Juicio: acorde solemne (mayor) con eco
    d = 0.6
    hit = chord([523, 659, 784, 1047], d, [1, 0.8, 0.8, 0.5]) * env(d, 0.01, 2.0)
    return echo(hit, 0.09, 0.4)


def light_prism():         # Prisma: glissando de cristal que sube
    d = 0.6
    notes = [1047, 1319, 1568, 2093, 2637]
    return echo(place(d, [(i * 0.06, bell(f, 0.35, 9), 0.5) for i, f in enumerate(notes)]), 0.07, 0.3, 2)


# --- Oscuridad ------------------------------------------------------------------------------

def darkness_shade():      # Sombra: susurro grave que baja
    d = 0.4
    return (sine(glide(220, 110, d), d) * 0.35 + lp(noise(d), 900) * 0.9) * env(d, 0.05, 1.8)


def darkness_orb():        # Orbe oscuro: pulso grave y redondo («wub»)
    d = 0.35
    t = t_axis(d)
    return sine(glide(160, 70, d), d) * (0.6 + 0.4 * np.sin(2 * np.pi * 18 * t)) * env(d, 0.01, 1.8)


def darkness_nightmare():  # Pesadilla: chillido de murciélago y aleteo
    d = 0.5
    t = t_axis(d)
    squeak = place(d, [(s, sine(glide(f, f * 1.4, 0.05), 0.05) * env(0.05, 0.003, 2), 0.5)
                       for s, f in ((0.0, 3200), (0.08, 3600), (0.17, 3000))])
    flutter = bp(noise(d), 300, 1500) * (0.5 + 0.5 * np.sign(np.sin(2 * np.pi * 16 * t))) * env(d, 0.02, 1.2)
    return squeak + flutter * 0.6


def darkness_cone():       # Aliento sombrío: exhalación grave que se apaga
    d = 0.55
    return (lp(noise(d), 700) * 1.3 + drone(70, d) * 0.3) * env(d, 0.08, 1.4)


def darkness_shadows():    # Tinieblas: zumbido inquietante que se hunde
    d = 0.75
    return (drone(glide(110, 55, d), d, 0.02, 1.06) * 0.6 + lp(noise(d), 400) * 0.6) * env(d, 0.15, 1.2)


def darkness_clone():      # Ejército espectral: susurro fantasma (sube y vuelve)
    d = 0.55
    fc = 500 + 1800 * np.sin(np.linspace(0, np.pi, n_of(d)))
    ghost = sweep_lp(noise(d), fc) - sweep_lp(noise(d), fc * 0.5)
    return ghost * env(d, 0.2, 1.2) * 2.0 + sine(glide(300, 240, d), d) * env(d, 0.2, 1.5) * 0.15


# --- Sangre ---------------------------------------------------------------------------------

def blood_leech():         # Sangría: chupetón húmedo
    return wet(0.3)


def blood_fang():          # Colmillo: mordisco (chasquido seco + húmedo)
    d = 0.3
    snap = bp(noise(0.03), 1500, 5000) * env(0.03, 0.001, 1)
    return place(d, [(0, snap, 1.0), (0.02, wet(0.25, 220), 0.7)])


def blood_charm():         # Encanto carmesí: latido de corazón («pum-pum») con brillo
    d = 0.6
    beat = sine(glide(70, 50, 0.12), 0.12) * env(0.12, 0.005, 2.5)
    sparkle = bell(1568, 0.4, 8) * 0.25
    return place(d, [(0, beat, 1.0), (0.18, beat, 0.8), (0.1, sparkle, 1.0)])


def blood_cone():          # Salpicadura: salpicón espeso
    d = 0.45
    return bp(noise(d), 300, 2500) * env(d, 0.005, 3.0) * 1.2 + wet(d, 160) * 0.5


def blood_hemorrhage():    # Hemorragia: borboteo de un charco
    d = 0.7
    bubbles = place(d, [(rng.uniform(0, d - 0.1), bloop(rng.uniform(120, 220), rng.uniform(260, 420), 0.08), 0.5) for _ in range(7)])
    return bubbles + lp(noise(d), 500) * env(d, 0.05, 1.5) * 0.4


def blood_vampirism():     # Vampirismo: virotes que salen con un siseo oscuro y una gota
    d = 0.5
    hiss = whoosh(0.35, 3000, 900, 0.02) * 1.5
    return place(d, [(0, hiss, 1.0), (0, sine(glide(200, 100, 0.35), 0.35) * env(0.35, 0.02, 2), 0.3),
                     (0.3, bloop(400, 900, 0.12), 0.5)])


SOUNDS = {name: fn for name, fn in globals().items() if callable(fn) and name.split("_")[0] in
          ("fire", "water", "air", "electric", "earth", "light", "darkness", "blood")}


def write(name, samples):
    # Normaliza a un pico de -6 dB (los efectos no deben tapar la música) y suaviza los extremos.
    samples = np.asarray(samples, dtype=float)
    samples = samples / max(np.max(np.abs(samples)), 1e-9) * 0.5
    fade = min(64, len(samples) // 4)
    samples[:fade] *= np.linspace(0, 1, fade)
    samples[-fade:] *= np.linspace(1, 0, fade)
    with wave.open(os.path.join(OUT, f"{name}.wav"), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes((samples * 32767).astype("<i2").tobytes())


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    only = sys.argv[1] if len(sys.argv) > 1 else ""
    done = [name for name, make in SOUNDS.items() if name.startswith(only) and write(name, make()) is None]
    print(f"{len(done)} efectos en {os.path.relpath(OUT, ROOT)}")
