"""Gera a 1ª versão das texturas da Maré de Areia (feature 0013).

Uso (na raiz do projeto):  python tools/textures/sand_tide_0013.py [--preview arquivo.png]
Saída:
  textures/entity/sand_tide/sand_tide.png       corpo (128×128): anéis de arenito com faixa de bronze, máscara de bronze
  textures/entity/sand_tide/sand_tide_glow.png  camada emissiva: olhos e veios ciano (o resto transparente)
  textures/item/tide_core.png                   Núcleo da Maré
  textures/mob_effect/tide_scar.png             ícone da Cicatriz da Maré (18×18)
  textures/block/sand_heart_spent.png           Coração de Areia vencido (veios apagados)
O mapa de UV segue o SandTideModel (texOffs): mudou um, mude o outro.
Para refinar à mão, edite os PNGs e pare de rodar o script.
"""
import argparse
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from items_0005 import PALETTE, rgba, stamp, to_image  # noqa: E402

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "fronteira", "textures")
C = {k: rgba(v) for k, v in PALETTE.items()}
C.update({"A": rgba("#E3D3A0"), "a": rgba("#D1BC82"), "r": rgba("#A8925A")})
CLEAR = (0, 0, 0, 0)

# (u, v, w, h, d) de cada caixa: anéis 0..3, rosto, queixo. Igual ao SandTideModel.createLayer.
RINGS = [(0, 0, 28, 6, 28), (0, 34, 24, 6, 24), (0, 64, 20, 6, 20), (0, 90, 16, 6, 16)]
FACE = (80, 64, 16, 16, 4)
CHIN = (80, 90, 12, 4, 4)


def box_regions(u, v, w, h, d):
    """Faces de uma caixa no layout do Minecraft: topo, fundo e a fileira de lados (esq., frente, dir., trás)."""
    return {
        "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
        "sides": (u, v + d, 2 * d + 2 * w, h), "front": (u + d, v + d, w, h),
    }


def fill(px, rect, fn):
    x0, y0, w, h = rect
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            px[x, y] = fn(x - x0, y - y0)


def body(seed=1301):
    rng = random.Random(seed)
    img = Image.new("RGBA", (128, 128), CLEAR)
    px = img.load()

    def sand(_x, _y):
        roll = rng.random()
        return C["A"] if roll < 0.12 else C["r"] if roll < 0.24 else C["a"]

    for (u, v, w, h, d) in RINGS:
        reg = box_regions(u, v, w, h, d)
        fill(px, reg["top"], sand)
        fill(px, reg["bottom"], lambda x, y: C["r"])
        fill(px, reg["sides"], lambda x, y: C["Y"] if y == 0 else C["b"] if y == 5 else (C["B"] if y == 1 else sand(x, y)))
        # veios: marcas a cada 6 px na fileira do meio (acendem na camada emissiva)
        x0, y0, sw, _ = reg["sides"]
        for x in range(x0 + 2, x0 + sw, 6):
            px[x, y0 + 3] = C["c"]
    for box in (FACE, CHIN):
        reg = box_regions(*box)
        for key in ("top", "bottom", "sides"):
            fill(px, reg[key], lambda x, y: C["B"] if (x + y) % 5 else C["b"])
    # rosto: bronze com moldura, olhos fundos e boca rasgada
    fx, fy, fw, fh = box_regions(*FACE)["front"]
    for y in range(fh):
        for x in range(fw):
            edge = x in (0, fw - 1) or y in (0, fh - 1)
            px[fx + x, fy + y] = C["b"] if edge else (C["Y"] if y < 3 else C["B"])
    for ex in (3, 10):
        for y in range(5, 8):
            for x in range(ex, ex + 3):
                px[fx + x, fy + y] = C["d"]
    for x in range(4, 12):
        px[fx + x, fy + 12] = C["d"]
    return img


def glow():
    img = Image.new("RGBA", (128, 128), CLEAR)
    px = img.load()
    fx, fy, _, _ = box_regions(*FACE)["front"]
    for ex in (3, 10):
        for y in range(5, 8):
            for x in range(ex, ex + 3):
                px[fx + x, fy + y] = C["W"] if (x - ex == 1 and y == 6) else C["C"]
    for (u, v, w, h, d) in RINGS:
        x0, y0, sw, _ = box_regions(u, v, w, h, d)["sides"]
        for x in range(x0 + 2, x0 + sw, 6):
            px[x, y0 + 3] = C["C"]
    return img


TIDE_CORE = [
    "................",
    "......aaaa......",
    "....aaAAAAaa....",
    "...aAAccccAAa...",
    "..aAAcCCCCcAAa..",
    "..aAcCWWWWCcAa..",
    ".aAAcCWWWWCcAAa.",
    ".aAAcCCWWCCcAAa.",
    ".aAAAcCCCCcAAAa.",
    "..aAAAccccAAAa..",
    "..raAAAAAAAAar..",
    "...rraAAAAarr...",
    "....r.rraa.r....",
    ".....r..r..r....",
    "......r....r....",
    "................",
]

SCAR = [
    "..................",
    "..................",
    "......aaaaaa......",
    "....aaAAAAAAaa....",
    "...aAA......AAa...",
    "..aA..rrrrrr..Aa..",
    "..aA.r......r.Aa..",
    ".aA.r..rrrr..r.Aa.",
    ".aA.r.r....r.r.Aa.",
    ".aA.r.r.rr.r.r.Aa.",
    ".aA.r..r..r..r.Aa.",
    "..aA.r..rr..r.Aa..",
    "..aA..r....r..Aa..",
    "...aAA.rrrr.AAa...",
    "....aaAAAAAAaa....",
    "......aaaaaa......",
    "..................",
    "..................",
]


def grid_image(rows):
    h, w = len(rows), len(rows[0])
    img = Image.new("RGBA", (w, h), CLEAR)
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                px[x, y] = C[ch]
    return img


def heart_spent(seed=1204):
    """Coração apagado: o mesmo arenito do 0012, veios de bronze escuro no lugar do ciano."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            roll = rng.random()
            px[x, y] = C["A"] if roll < 0.09 else C["r"] if roll < 0.16 else C["a"]
    rng = random.Random(1205)
    for start in (3, 9, 13):
        x = start
        for y in range(16):
            px[x, y] = C["b"] if y % 5 else C["k"]
            if rng.random() < 0.35:
                x = max(1, min(14, x + rng.choice((-1, 1))))
    return img


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--preview", help="salva uma folha ampliada para conferir")
    args = parser.parse_args()
    out = {
        os.path.join(ROOT, "entity", "sand_tide", "sand_tide.png"): body(),
        os.path.join(ROOT, "entity", "sand_tide", "sand_tide_glow.png"): glow(),
        os.path.join(ROOT, "item", "tide_core.png"): grid_image(TIDE_CORE),
        os.path.join(ROOT, "mob_effect", "tide_scar.png"): grid_image(SCAR),
        os.path.join(ROOT, "block", "sand_heart_spent.png"): heart_spent(),
    }
    for path, img in out.items():
        os.makedirs(os.path.dirname(path), exist_ok=True)
        img.save(path)
        print("ok", os.path.relpath(path, ROOT), img.size)
    if args.preview:
        sheet = Image.new("RGBA", (128 * 4 + 16 * 8 + 18 * 8 + 16 * 8 + 40, 512), (40, 40, 40, 255))
        x = 0
        for img in out.values():
            scale = 4 if img.size[0] == 128 else 8
            big = img.resize((img.size[0] * scale, img.size[1] * scale), Image.NEAREST)
            sheet.paste(big, (x, 0), big)
            x += big.size[0] + 10
        sheet.save(args.preview)


if __name__ == "__main__":
    main()
