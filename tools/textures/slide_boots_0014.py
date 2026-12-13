"""Gera a 1ª versão das texturas das Botas do Deslize (feature 0014).

Uso (na raiz do projeto):  python tools/textures/slide_boots_0014.py
Saída:
  textures/item/slide_boots.png                       ícone 16×16: bota de bronze, sola de arenito, veio ciano
  textures/entity/equipment/humanoid/slide_boots.png  no corpo (64×32): só a região das pernas (UV padrão do humanoide,
                                                      perna em (0,16): topo/fundo em y 16..19, lados em y 20..31)
Paleta: Construtores (tools/textures/items_0005.py) + arenito. Para refinar à mão, edite os PNGs e pare de rodar o script.
"""
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from items_0005 import PALETTE, rgba  # noqa: E402

C = {k: rgba(v) for k, v in PALETTE.items()}
C.update({"A": rgba("#E3D3A0"), "a": rgba("#D1BC82"), "r": rgba("#A8925A")})
ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "fronteira", "textures")

ICON = [
    "................",
    "................",
    "...bbbb.........",
    "...bYBb.........",
    "...bYBb.........",
    "...bYCb.........",
    "...bYBb.........",
    "...bYBbbbbb.....",
    "...bYBBBBBBb....",
    "...bBBBCCBBBb...",
    "...bBBBBBBBBb...",
    "...brrrrrrrrrb..",
    "...bAaAaAaAaAb..",
    "....bbbbbbbbb...",
    "................",
    "................",
]


def icon():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(ICON):
        for x, ch in enumerate(row):
            if ch != ".":
                px[x, y] = C[ch]
    return img


def worn():
    """Perna do humanoide: lados (x 0..15, y 20..31) e fundo (x 8..11, y 16..19). Bota = as 7 linhas de baixo."""
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    px = img.load()
    for x in range(16):
        for y in range(25, 32):
            if y == 31:
                ch = "r"  # sola
            elif y == 25:
                ch = "Y"  # borda de cima, bronze claro
            elif y == 28 and x % 4 in (1, 2):
                ch = "C"  # veio ciano
            else:
                ch = "B" if (x + y) % 3 else "b"
            px[x, y] = C[ch]
    for x in range(8, 12):
        for y in range(16, 20):
            px[x, y] = C["A" if (x + y) % 2 else "a"]  # sola por baixo
    return img


def main():
    out = {
        os.path.join(ROOT, "item", "slide_boots.png"): icon(),
        os.path.join(ROOT, "entity", "equipment", "humanoid", "slide_boots.png"): worn(),
    }
    for path, img in out.items():
        os.makedirs(os.path.dirname(path), exist_ok=True)
        img.save(path)
        print("ok", os.path.relpath(path, ROOT), img.size)


if __name__ == "__main__":
    main()
