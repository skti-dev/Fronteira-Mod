"""Gera a 1ª versão das texturas do Astrolábio (feature 0008).

Uso (na raiz do projeto):  python tools/textures/astrolabe_0008.py
Saída:
  textures/entity/astrolabe/astrolabe.png       128x64, núcleo (pedra escura + fendas) e anéis de bronze
  textures/entity/astrolabe/astrolabe_glow.png  128x64, camada emissiva: núcleo ciano e runas nos anéis
  textures/entity/astrolabe/astrolabe_beam.png  16x16, faixa do feixe (brilho no meio, some nas bordas)
  textures/item/astral_orb.png                  16x16, Esfera Astral (aparência do projétil)
Paleta: specs/system/arte.md. As caixas (BOXES) espelham os texOffs/addBox do AstrolabeModel.java:
mudou um, mude o outro. Para refinar à mão, edite os PNGs e pare de rodar o script.

Layout de UV de uma caixa (u, v, largura w, altura h, profundidade d): ocupa (2d + 2w) × (d + h) a partir de (u, v).
"""
import math
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "fronteira", "textures")
OUT_ENTITY = os.path.join(ROOT, "entity", "astrolabe")
OUT_ITEM = os.path.join(ROOT, "item")


def hex_rgb(value, alpha=255):
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


BRONZE_LIGHT = hex_rgb("#D9A25E")
BRONZE = hex_rgb("#B07A3B")
BRONZE_DARK = hex_rgb("#6E4A22")
CYAN = hex_rgb("#5FE6E0")
CYAN_BRIGHT = hex_rgb("#D8FFFD")
CYAN_DIM = hex_rgb("#2C9C9A")
DARK = hex_rgb("#1F3B40")
STONE_DARK = hex_rgb("#4A4338")

# (u, v, w, h, d) de cada caixa do modelo.
CORE = (0, 0, 10, 10, 10)
RING_BARS = [
    # anel A (r=10): barras de 20 de largura, laterais de 16 de altura
    (0, 36, 20, 2, 2), (0, 40, 20, 2, 2), (110, 0, 2, 16, 2), (110, 20, 2, 16, 2),
    # anel B (r=13)
    (0, 28, 26, 2, 2), (0, 32, 26, 2, 2), (90, 0, 2, 22, 2), (100, 0, 2, 22, 2),
    # anel C (r=16)
    (0, 20, 32, 2, 2), (0, 24, 32, 2, 2), (70, 0, 2, 28, 2), (80, 0, 2, 28, 2),
]


def box_rect(box):
    u, v, w, h, d = box
    return u, v, 2 * d + 2 * w, d + h


def fill_box(img, box, pick):
    u, v, width, height = box_rect(box)
    for y in range(v, v + height):
        for x in range(u, u + width):
            img.putpixel((x, y), pick(x - u, y - v))


def main():
    rng = random.Random(80081)
    os.makedirs(OUT_ENTITY, exist_ok=True)
    base = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
    glow = Image.new("RGBA", (128, 64), (0, 0, 0, 0))

    # Núcleo: pedra escura com fendas; no brilho, ciano forte com centro branco.
    def core_base(x, y):
        r = rng.random()
        if r < 0.12:
            return DARK
        return STONE_DARK if r < 0.55 else hex_rgb("#5A5246")

    def core_glow(x, y):
        # cada face 10×10: centro mais claro
        fx, fy = x % 10, y % 10
        dist = math.hypot(fx - 4.5, fy - 4.5)
        if dist < 2.2:
            return CYAN_BRIGHT
        if dist < 4.2:
            return CYAN
        return CYAN_DIM if rng.random() < 0.6 else (0, 0, 0, 0)

    fill_box(base, CORE, core_base)
    fill_box(glow, CORE, core_glow)

    # Anéis: bronze com variação; no brilho, "runas" ciano esparsas.
    for bar in RING_BARS:
        def bar_base(x, y):
            r = rng.random()
            if r < 0.15:
                return BRONZE_DARK
            return BRONZE_LIGHT if r > 0.8 else BRONZE

        def bar_glow(x, y):
            return CYAN if rng.random() < 0.12 else (0, 0, 0, 0)

        fill_box(base, bar, bar_base)
        fill_box(glow, bar, bar_glow)

    base.save(os.path.join(OUT_ENTITY, "astrolabe.png"))
    glow.save(os.path.join(OUT_ENTITY, "astrolabe_glow.png"))

    # Feixe: branco; alfa máximo no meio da largura (v), some nas bordas. A cor vem dos vértices.
    beam = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        alpha = max(0.0, 1.0 - abs(y - 7.5) / 8.0) ** 1.5
        for x in range(16):
            beam.putpixel((x, y), (255, 255, 255, int(255 * alpha)))
    beam.save(os.path.join(OUT_ENTITY, "astrolabe_beam.png"))

    # Esfera Astral (item 16×16): disco ciano com núcleo branco.
    orb = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            dist = math.hypot(x - 7.5, y - 7.5)
            if dist <= 2.2:
                orb.putpixel((x, y), CYAN_BRIGHT)
            elif dist <= 4.4:
                orb.putpixel((x, y), CYAN)
            elif dist <= 5.6:
                orb.putpixel((x, y), CYAN_DIM)
    orb.save(os.path.join(OUT_ITEM, "astral_orb.png"))

    # Lente Orbital (relíquia, 16×16): aro de bronze com lente ciano e um anel cruzando.
    lens = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            dist = math.hypot(x - 7.5, y - 7.5)
            if dist <= 4.2:
                lens.putpixel((x, y), CYAN_BRIGHT if (x - 6) ** 2 + (y - 6) ** 2 <= 2 else CYAN)
            elif dist <= 5.6:
                lens.putpixel((x, y), BRONZE_LIGHT if y < 8 else BRONZE)
            elif dist <= 6.6:
                lens.putpixel((x, y), BRONZE_DARK)
    for i in range(16):  # anel orbital na diagonal
        for x, y in ((i, 15 - i), (i, 14 - i)):
            if 0 <= y < 16 and math.hypot(x - 7.5, y - 7.5) > 5.0 and lens.getpixel((x, y))[3] == 0:
                lens.putpixel((x, y), BRONZE)
    lens.save(os.path.join(OUT_ITEM, "orbital_lens.png"))

    # Ícone do efeito Cicatriz da Órbita (18×18): órbita roxa (cor de cicatriz) com um ponto ciano.
    out_effect = os.path.join(ROOT, "mob_effect")
    os.makedirs(out_effect, exist_ok=True)
    scar = hex_rgb("#6B3FA0")
    scar_light = hex_rgb("#9B6FD0")
    icon = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    for y in range(18):
        for x in range(18):
            # elipse inclinada (órbita)
            u = (x - 8.5) * 0.8 + (y - 8.5) * 0.6
            v = -(x - 8.5) * 0.6 + (y - 8.5) * 0.8
            e = (u / 7.5) ** 2 + (v / 3.8) ** 2
            if 0.62 <= e <= 1.0:
                icon.putpixel((x, y), scar_light if v < 0 else scar)
            if math.hypot(x - 8.5, y - 8.5) <= 2.0:
                icon.putpixel((x, y), CYAN)
    icon.putpixel((14, 5), CYAN_BRIGHT)
    icon.putpixel((15, 5), CYAN)
    icon.save(os.path.join(out_effect, "orbit_scar.png"))
    print("texturas do Astrolábio geradas")


if __name__ == "__main__":
    main()
