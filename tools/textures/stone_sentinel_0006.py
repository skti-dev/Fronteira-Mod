"""Gera a 1ª versão das texturas do Vigia de Pedra (feature 0006).

Uso (na raiz do projeto):  python tools/textures/stone_sentinel_0006.py [--preview arquivo.png]
Saída:
  textures/entity/stone_sentinel/stone_sentinel.png       64x64, corpo (pedra clara + bronze, olhos apagados)
  textures/entity/stone_sentinel/stone_sentinel_eyes.png  64x64, só os olhos (camada emissiva, acesa no aviso)
  textures/item/stone_sentinel_spawn_egg.png               16x16, ovo
Paleta: specs/system/arte.md. As caixas (BOXES) espelham os texOffs/addBox do StoneSentinelModel.java:
mudou um, mude o outro. Para refinar à mão, edite os PNGs e pare de rodar o script.

Layout de UV de uma caixa (u, v, largura w, altura h, profundidade d), padrão do Minecraft:
  topo (u+d, v, w×d) · base (u+d+w, v, w×d)
  lateral (u, v+d, d×h) · frente (u+d, v+d, w×h) · outra lateral (u+d+w, v+d, d×h) · costas (u+2d+w, v+d, w×h)
"""
import os
import random
import sys

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "fronteira", "textures")
OUT_ENTITY = os.path.join(ROOT, "entity", "stone_sentinel")
OUT_ITEM = os.path.join(ROOT, "item")

PALETTE = {
    "L": "#E4DFD2",  # pedra, luz
    "S": "#C9C2B0",  # pedra clara
    "s": "#8E8676",  # pedra, sombra
    "k": "#4A4338",  # rachadura
    "Y": "#D9A25E",  # bronze, luz
    "B": "#B07A3B",  # bronze
    "b": "#6E4A22",  # bronze, sombra
    "C": "#5FE6E0",  # energia (ciano)
    "W": "#D8FFFD",  # energia, brilho
    "c": "#2C9C9A",  # energia apagada
    "d": "#1F3B40",  # fenda/fundo escuro
}
OUTLINE = (43, 38, 32, 255)

# (u, v, w, h, d) de cada caixa do modelo.
BOXES = {
    "head": (0, 0, 8, 8, 8),
    "body": (0, 16, 12, 14, 6),
    "right_arm": (32, 36, 4, 16, 4),
    "left_arm": (48, 36, 4, 16, 4),
    "right_leg": (0, 36, 4, 12, 4),
    "left_leg": (16, 36, 4, 12, 4),
}


def rgba(key):
    h = PALETTE[key].lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


def faces(box):
    u, v, w, h, d = box
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "side_a": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "side_b": (u + d + w, v + d, d, h),
        "back": (u + 2 * d + w, v + d, w, h),
    }


class Canvas:
    def __init__(self):
        self.img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))

    def px(self, x, y, key):
        self.img.putpixel((x, y), rgba(key))

    def rect(self, x, y, w, h, key):
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                self.px(xx, yy, key)

    def stone(self, x, y, w, h, rng, base="S"):
        """Pedra com manchas leves; borda de cima clara e de baixo escura (volume)."""
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                r = rng.random()
                key = "L" if r < 0.12 else "s" if r < 0.22 else base
                self.px(xx, yy, key)
        for xx in range(x, x + w):
            self.px(xx, y, "L")
            if h > 2:
                self.px(xx, y + h - 1, "s")

    def crack(self, points):
        for x, y in points:
            self.px(x, y, "k")


def body_texture():
    rng = random.Random(6)  # semente fixa: a textura sai igual toda vez
    c = Canvas()
    for box in BOXES.values():
        for name, (x, y, w, h) in faces(box).items():
            c.stone(x, y, w, h, rng, base="s" if name == "bottom" else "S")

    # Cabeça: topo de bronze, faixa de bronze na testa, viseira escura com os olhos apagados.
    head = faces(BOXES["head"])
    c.rect(*head["top"], "B")
    for name in ("side_a", "front", "side_b", "back"):
        x, y, w, _ = head[name]
        c.rect(x, y, w, 1, "Y")
        c.rect(x, y + 1, w, 1, "B")
    fx, fy, fw, _ = head["front"]
    c.rect(fx, fy + 3, fw, 2, "d")        # viseira
    for ex in (1, 2, 5, 6):                 # olhos (apagados; a camada emissiva acende por cima)
        c.px(fx + ex, fy + 3, "c")
        c.px(fx + ex, fy + 4, "c")
    c.px(fx + 3, fy + 6, "s")              # "boca" de pedra
    c.px(fx + 4, fy + 6, "s")

    # Tronco: placa de bronze no peito com núcleo ciano, cinto de bronze na cintura, espinha nas costas.
    body = faces(BOXES["body"])
    fx, fy, fw, fh = body["front"]
    c.rect(fx + 2, fy + 2, fw - 4, 6, "B")
    c.rect(fx + 2, fy + 2, fw - 4, 1, "Y")
    c.rect(fx + 2, fy + 7, fw - 4, 1, "b")
    c.rect(fx + 5, fy + 4, 2, 2, "C")      # núcleo
    c.px(fx + 5, fy + 4, "W")
    for name in ("side_a", "front", "side_b", "back"):
        x, y, w, h = body[name]
        c.rect(x, y + h - 2, w, 1, "B")
        c.rect(x, y + h - 1, w, 1, "b")
    bx, by, bw, bh = body["back"]
    c.rect(bx + bw // 2 - 1, by + 1, 2, bh - 3, "b")
    c.crack([(fx + 1, fy + 9), (fx + 2, fy + 10), (fx + 2, fy + 11), (fx + 9, fy + 9), (fx + 10, fy + 10)])

    # Braços: ombreira de bronze, pulseira de bronze, punho mais escuro.
    for arm in ("right_arm", "left_arm"):
        f = faces(BOXES[arm])
        c.rect(*f["top"], "B")
        for name in ("side_a", "front", "side_b", "back"):
            x, y, w, h = f[name]
            c.rect(x, y, w, 2, "Y")
            c.rect(x, y + 2, w, 1, "b")
            c.rect(x, y + 11, w, 1, "B")
            c.rect(x, y + 12, w, 1, "b")
            c.rect(x, y + h - 2, w, 2, "s")
        x, y, _, _ = f["front"]
        c.crack([(x + 1, y + 5), (x + 2, y + 6), (x + 2, y + 7)])

    # Pernas: joelheira de bronze, pé escuro.
    for leg in ("right_leg", "left_leg"):
        f = faces(BOXES[leg])
        for name in ("side_a", "front", "side_b", "back"):
            x, y, w, h = f[name]
            c.rect(x, y + 4, w, 1, "Y")
            c.rect(x, y + 5, w, 1, "B")
            c.rect(x, y + h - 1, w, 1, "k")
    return c.img


def eyes_texture():
    """Só os olhos; o resto transparente. A camada 'eyes' soma luz, então só o que é pintado brilha."""
    c = Canvas()
    fx, fy, _, _ = faces(BOXES["head"])["front"]
    for ex in (1, 2, 5, 6):
        c.px(fx + ex, fy + 3, "W")
        c.px(fx + ex, fy + 4, "C")
    return c.img


EGG = [
    "................",
    "......kkkk......",
    ".....kSSLSk.....",
    "....kSLLSSSk....",
    "....kSSBBSSk....",
    "...kSSSBYSSsk...",
    "...kSdddddSsk...",
    "...kSdCdCdSsk...",
    "..kSSSSSSSSssk..",
    "..kSBBSSSSBBsk..",
    "..kSSSSCWSSSsk..",
    "..kSSSSCCSSssk..",
    "...kSSBBBBSsk...",
    "...ksSSSSSssk...",
    "....kksssskk....",
    "......kkkk......",
]


def egg_texture():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(EGG):
        assert len(row) == 16, row
        for x, ch in enumerate(row):
            if ch == "k":
                img.putpixel((x, y), OUTLINE)
            elif ch != ".":
                img.putpixel((x, y), rgba(ch))
    return img


def main():
    os.makedirs(OUT_ENTITY, exist_ok=True)
    os.makedirs(OUT_ITEM, exist_ok=True)
    body = body_texture()
    eyes = eyes_texture()
    egg = egg_texture()
    body.save(os.path.join(OUT_ENTITY, "stone_sentinel.png"))
    eyes.save(os.path.join(OUT_ENTITY, "stone_sentinel_eyes.png"))
    egg.save(os.path.join(OUT_ITEM, "stone_sentinel_spawn_egg.png"))

    if "--preview" in sys.argv:
        # Folha de conferência ampliada (não vai para o jogo): corpo, corpo + olhos acesos, ovo.
        scale = 6
        lit = body.copy()
        lit.alpha_composite(eyes)
        tile = 64 * scale
        sheet = Image.new("RGBA", (tile * 2 + 16 * scale * 2 + 24, tile), (110, 110, 110, 255))
        sheet.alpha_composite(body.resize((tile, tile), Image.NEAREST), (0, 0))
        sheet.alpha_composite(lit.resize((tile, tile), Image.NEAREST), (tile + 8, 0))
        sheet.alpha_composite(egg.resize((16 * scale * 2, 16 * scale * 2), Image.NEAREST), (tile * 2 + 16, 0))
        idx = sys.argv.index("--preview")
        path = sys.argv[idx + 1] if len(sys.argv) > idx + 1 else "preview.png"
        sheet.save(path)
        print("preview", path)


if __name__ == "__main__":
    main()
