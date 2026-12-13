"""Gera a 1ª versão das texturas do Cânion das Dunas (feature 0012).

Uso (na raiz do projeto):  python tools/textures/dune_canyon_0012.py
Saída (textures/block/):
  sand_vent.png        frente do Respiradouro: boca escura num aro de bronze, borda ciano apagada
  sand_vent_side.png   lados: arenito em faixas, com rebite de bronze
  sand_vent_top.png    topo/fundo: arenito liso
  sand_heart.png       Coração de Areia, lados: arenito com veios ciano
  sand_heart_top.png   Coração de Areia, topo: anéis concêntricos com o centro ciano
Paleta: a dos Construtores (tools/textures/items_0005.py) + tons de arenito. Para refinar à mão, edite os PNGs e pare
de rodar o script.
"""
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from items_0005 import PALETTE, rgba  # noqa: E402

COLORS = dict(PALETTE)
COLORS.update({
    "A": "#E3D3A0",  # arenito, luz
    "a": "#D1BC82",  # arenito
    "r": "#A8925A",  # arenito, sombra
})

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "fronteira", "textures", "block")


def full(ch):
    return [[ch for _ in range(16)] for _ in range(16)]


def image(grid):
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = rgba(COLORS[grid[y][x]])
    return img


def sandstone(seed, bands=True):
    rng = random.Random(seed)
    g = full("a")
    for y in range(16):
        for x in range(16):
            if rng.random() < 0.16:
                g[y][x] = "A" if rng.random() < 0.55 else "r"
    if bands:
        for x in range(16):
            g[4][x] = "r"
            g[11][x] = "r"
    return g


def sand_vent():
    """Aro de bronze 12×12, boca escura 6×6 no meio, borda interna ciano apagada (o brilho vem das partículas)."""
    g = sandstone(1201)
    for y in range(2, 14):
        for x in range(2, 14):
            edge = y in (2, 13) or x in (2, 13)
            g[y][x] = "b" if edge else "B"
    for y in range(3, 13):  # luz no alto e à esquerda do aro
        g[y][3] = "Y" if y < 8 else "B"
    for x in range(3, 13):
        g[3][x] = "Y"
    for y in range(5, 11):
        for x in range(5, 11):
            edge = y in (5, 10) or x in (5, 10)
            g[y][x] = "c" if edge else "d"
    for x in (2, 13):  # rebites
        g[2][x] = "b"
        g[13][x] = "b"
    return g


def sand_vent_side():
    g = sandstone(1202)
    g[7][7] = "B"
    g[7][8] = "Y"
    g[8][7] = "b"
    g[8][8] = "B"
    return g


def sand_vent_top():
    return sandstone(1203, bands=False)


def sand_heart():
    """Arenito com veios ciano descendo (a energia que mexe o poço)."""
    g = sandstone(1204, bands=False)
    rng = random.Random(1205)
    for start in (3, 9, 13):
        x = start
        for y in range(16):
            g[y][x] = "C" if y % 5 else "W"
            if rng.random() < 0.35:
                x = max(1, min(14, x + rng.choice((-1, 1))))
    return g


def sand_heart_top():
    g = full("a")
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5))
            if d > 6.5:
                g[y][x] = "r"
            elif d > 5:
                g[y][x] = "A"
            elif d > 3.5:
                g[y][x] = "B"
            elif d > 2:
                g[y][x] = "c"
            else:
                g[y][x] = "W" if d < 1 else "C"
    return g


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, fn in (("sand_vent", sand_vent), ("sand_vent_side", sand_vent_side), ("sand_vent_top", sand_vent_top),
                     ("sand_heart", sand_heart), ("sand_heart_top", sand_heart_top)):
        image(fn()).save(os.path.join(OUT, name + ".png"))
        print("ok", name)


if __name__ == "__main__":
    main()
