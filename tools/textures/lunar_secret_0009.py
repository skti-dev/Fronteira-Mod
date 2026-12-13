"""Gera a 1ª versão das texturas do segredo da lua cheia (feature 0009).

Uso (na raiz do projeto):  python tools/textures/lunar_secret_0009.py [--preview arquivo.png]
Saída:
  textures/block/sealed_stone.png                 Pedra Selada: pedra clara em blocos, com fendas finas ciano
  textures/block/lunar_seal.png                   frente do Selo Lunar: lua cheia num anel de bronze
  textures/block/mural_pedestal_side_{dawn,zenith,dusk}.png   lateral do pedestal com o MESMO símbolo do fragmento
  textures/block/mural_pedestal_top.png           topo com o encaixe vazio
  textures/block/mural_pedestal_top_filled.png    topo com o fragmento encaixado (brilha)
  textures/block/true_mural.png                   frente do Mural Verdadeiro: glifos e a lua
  textures/item/lunar_pendant.png                 Pingente Lunar
Paleta e símbolos: os mesmos do tools/textures/items_0005.py (specs/system/arte.md).
Para refinar à mão, edite os PNGs e pare de rodar o script.
"""
import math
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from items_0005 import DAWN, DUSK, PALETTE, ZENITH, rgba, stamp, to_image  # noqa: E402

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "fronteira", "textures")
OUT_BLOCK = os.path.join(ROOT, "block")
OUT_ITEM = os.path.join(ROOT, "item")


def full(ch="S"):
    return [[ch for _ in range(16)] for _ in range(16)]


def block_image(grid):
    """Bloco: opaco, sem contorno."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = rgba(PALETTE[grid[y][x]])
    return img


def sealed_stone(seed=9001):
    """Blocos de pedra clara (2 fileiras de 8 de altura, juntas desencontradas) + fendas ciano finas."""
    rng = random.Random(seed)
    g = full("S")
    for y in range(16):
        for x in range(16):
            if rng.random() < 0.18:
                g[y][x] = "L" if rng.random() < 0.5 else "s"
    for x in range(16):  # juntas horizontais
        g[7][x] = "s"
        g[15][x] = "s"
    for y in range(0, 7):  # juntas verticais desencontradas
        g[y][4] = "s"
        g[y][12] = "s"
    for y in range(8, 15):
        g[y][0] = "s"
        g[y][8] = "s"
    for y in range(16):  # luz no topo de cada bloco
        for x in range(16):
            if y in (0, 8) and g[y][x] != "s":
                g[y][x] = "L"
    # fendas de energia: duas linhas finas em zigue-zague
    for (x, y) in ((1, 2), (2, 3), (2, 4), (3, 5), (9, 10), (10, 11), (10, 12), (11, 13), (13, 1), (14, 2)):
        g[y][x] = "c"
    for (x, y) in ((2, 3), (10, 11)):
        g[y][x] = "C"
    return g


def lunar_seal():
    g = sealed_stone(9002)
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - cx, y - cy)
            if 5.2 < r <= 6.8:
                light = (x - cx) + (y - cy) < -2
                dark = (x - cx) + (y - cy) > 3
                g[y][x] = "Y" if light else ("b" if dark else "B")
            elif 4.4 < r <= 5.2:
                g[y][x] = "d"
            elif r <= 4.4:
                g[y][x] = "W" if r <= 2.6 else "C"
    for (x, y) in ((6, 6), (9, 8), (7, 9)):  # crateras
        g[y][x] = "C"
    for (x, y) in ((7, 0), (8, 15), (0, 7), (15, 8)):  # marcas cardeais no anel
        g[y][x] = "b"
    return g


def pedestal_side(symbol):
    g = sealed_stone(9010)
    for x in range(16):  # faixas de bronze em cima e embaixo
        g[0][x] = "Y"
        g[1][x] = "B"
        g[14][x] = "B"
        g[15][x] = "b"
    for y in range(3, 13):  # painel rebaixado
        for x in range(3, 13):
            g[y][x] = "s" if x in (3, 12) or y in (3, 12) else "S"
    rows = len(symbol)
    stamp(g, symbol, 4, 4 + (8 - rows) // 2)
    return g


def pedestal_top(filled):
    g = sealed_stone(9011)
    for x in range(16):
        for y in (0, 15):
            g[y][x] = "B"
    for y in range(16):
        for x in (0, 15):
            g[y][x] = "B"
    for y in range(4, 12):  # encaixe
        for x in range(4, 12):
            edge = x in (4, 11) or y in (4, 11)
            if filled:
                g[y][x] = "b" if edge else ("W" if (x + y) % 5 == 0 else "C")
            else:
                g[y][x] = "b" if edge else "d"
    return g


def true_mural():
    g = full("S")
    rng = random.Random(9020)
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                g[y][x] = "B" if (x + y) % 2 == 0 else "b"
            elif rng.random() < 0.12:
                g[y][x] = "L"
    # lua cheia no alto
    for y in range(2, 7):
        for x in range(6, 11):
            if math.hypot(x - 8, y - 4) <= 2.3:
                g[y][x] = "W" if math.hypot(x - 7.5, y - 3.5) <= 1.2 else "C"
    # linhas de glifos
    for row, y in enumerate((8, 10, 12)):
        for x in range(2, 14):
            if (x * 3 + row * 5) % 7 not in (0, 4):
                g[y][x] = "c" if (x + row) % 3 else "C"
    return g


def lunar_pendant():
    g = [["." for _ in range(16)] for _ in range(16)]
    for i in range(5):  # cordão em V
        g[1 + i][3 + i] = "n"
        g[1 + i][12 - i] = "n"
    cx, cy = 7.5, 10.5
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - cx, y - cy)
            if r > 4.4:
                continue
            if r > 3.2:
                light = (x - cx) + (y - cy) < -1.5
                g[y][x] = "Y" if light else "B"
            else:
                # lua cheia com sombra de crescente
                g[y][x] = "c" if math.hypot(x - cx - 1.4, y - cy + 0.6) <= 1.6 and x > 8 else ("W" if r <= 1.6 else "C")
    return g


BLOCKS = {
    "sealed_stone": sealed_stone,
    "lunar_seal": lunar_seal,
    "mural_pedestal_side_dawn": lambda: pedestal_side(DAWN),
    "mural_pedestal_side_zenith": lambda: pedestal_side(ZENITH),
    "mural_pedestal_side_dusk": lambda: pedestal_side(DUSK),
    "mural_pedestal_top": lambda: pedestal_top(False),
    "mural_pedestal_top_filled": lambda: pedestal_top(True),
    "true_mural": true_mural,
}


def main():
    os.makedirs(OUT_BLOCK, exist_ok=True)
    images = {}
    for name, draw in BLOCKS.items():
        img = block_image(draw())
        img.save(os.path.join(OUT_BLOCK, name + ".png"))
        images[name] = img
        print("ok block", name)
    pendant = to_image(lunar_pendant())
    pendant.save(os.path.join(OUT_ITEM, "lunar_pendant.png"))
    images["lunar_pendant"] = pendant
    print("ok item lunar_pendant")
    if "--preview" in sys.argv:
        scale = 12
        sheet = Image.new("RGBA", (len(images) * (16 * scale + 8), 16 * scale), (110, 110, 110, 255))
        for i, img in enumerate(images.values()):
            sheet.alpha_composite(img.resize((16 * scale, 16 * scale), Image.NEAREST), (i * (16 * scale + 8), 0))
        index = sys.argv.index("--preview") + 1
        path = sys.argv[index] if index < len(sys.argv) else "preview.png"
        sheet.save(path)
        print("preview", path)


if __name__ == "__main__":
    main()
