"""Gera as 32 texturas da Bússola Estelar (feature 0010).

Uso (na raiz do projeto):  python tools/textures/star_compass_0010.py [--preview arquivo.png]
Saída: textures/item/star_compass_00.png ... star_compass_31.png,
       models/item/star_compass_00.json ... _31.json e items/star_compass.json
Mostrador de bronze com fundo escuro e marcas ciano nos 4 pontos; agulha-estrela ciano com cauda de pedra clara.

Convenção dos quadros (a mesma dos PNGs vanilla compass_NN, conferida na critique da 0010):
  16 = agulha para cima (alvo à frente), 24 = direita, 00 = baixo, 08 = esquerda; N cresce no sentido horário.
O items/star_compass.json usa a mesma tabela de limiares do compass.json vanilla.
Paleta: a mesma do tools/textures/items_0005.py (specs/system/arte.md).
"""
import json
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from items_0005 import blank, to_image  # noqa: E402

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "fronteira", "textures", "item")
FRAMES = 32
CENTER = (7.5, 7.5)
DIAL_RADIUS = 7.0
RING_INNER = 5.8
NEEDLE_LENGTH = 5.2
TAIL_LENGTH = 2.6


def direction(frame):
    """Vetor (x, y) na imagem (y para baixo): quadro 0 = baixo, girando no sentido horário."""
    phi = 2 * math.pi * frame / FRAMES
    return -math.sin(phi), math.cos(phi)


def dial():
    g = blank()
    cx, cy = CENTER
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            dist = math.hypot(dx, dy)
            if dist > DIAL_RADIUS:
                continue
            if dist > RING_INNER:
                # Anel de bronze com luz em cima à esquerda e sombra embaixo à direita.
                light = -(dx + dy) / max(dist, 1e-6)
                g[y][x] = "Y" if light > 0.55 else ("b" if light < -0.55 else "B")
            else:
                g[y][x] = "d"
    # Marcas ciano nos 4 pontos cardeais, por dentro do anel.
    for x, y in ((7, 2), (8, 2), (13, 7), (13, 8), (7, 13), (8, 13), (2, 7), (2, 8)):
        g[y][x] = "c"
    return g


def plot(g, dx, dy, length, ch, tip=None):
    """Risca do centro até `length` na direção (dx, dy); o último pixel pode ter outra cor (ponta)."""
    cx, cy = CENTER
    last = None
    steps = int(length * 10)
    for i in range(steps + 1):
        t = i / 10
        px, py = int(math.floor(cx + dx * t)), int(math.floor(cy + dy * t))
        if 0 <= px < 16 and 0 <= py < 16:
            g[py][px] = ch
            last = (px, py)
    if tip and last:
        g[last[1]][last[0]] = tip


def frame_grid(frame):
    g = dial()
    dx, dy = direction(frame)
    plot(g, -dx, -dy, TAIL_LENGTH, "S")
    plot(g, dx, dy, NEEDLE_LENGTH, "C", tip="W")
    # Eixo da agulha: 2×2 de bronze claro no centro.
    for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)):
        g[y][x] = "Y"
    return g


def write_models():
    """models/item/star_compass_NN.json + items/star_compass.json (mesma tabela de limiares do compass.json vanilla)."""
    assets = os.path.join(OUT, "..", "..")
    models = os.path.join(assets, "models", "item")
    for frame in range(FRAMES):
        model = {"parent": "minecraft:item/generated", "textures": {"layer0": f"fronteira:item/star_compass_{frame:02d}"}}
        with open(os.path.join(models, f"star_compass_{frame:02d}.json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(model, f, indent="\t")
            f.write("\n")
    # Valor 0 (alvo à frente) → quadro 16; cada limiar seguinte avança um quadro; o último volta ao 16.
    thresholds = [0.0] + [i + 0.5 for i in range(FRAMES)]
    entries = [
        {"model": {"type": "minecraft:model", "model": f"fronteira:item/star_compass_{(16 + i) % FRAMES:02d}"}, "threshold": t}
        for i, t in enumerate(thresholds)
    ]
    item = {
        "hand_animation_on_swap": False,
        "model": {
            "type": "minecraft:range_dispatch",
            "property": "minecraft:compass",
            "target": "lodestone",
            "scale": 32.0,
            "entries": entries,
        },
    }
    with open(os.path.join(assets, "items", "star_compass.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(item, f, indent="\t")
        f.write("\n")
    print(f"{FRAMES} modelos + items/star_compass.json")


def main():
    os.makedirs(OUT, exist_ok=True)
    write_models()
    images = []
    for frame in range(FRAMES):
        img = to_image(frame_grid(frame))
        img.save(os.path.join(OUT, f"star_compass_{frame:02d}.png"))
        images.append(img)
    print(f"{FRAMES} quadros em {os.path.normpath(OUT)}")

    if "--preview" in sys.argv:
        target = sys.argv[sys.argv.index("--preview") + 1]
        scale = 8
        sheet = Image.new("RGBA", (8 * 16 * scale, 4 * 16 * scale), (60, 60, 60, 255))
        for i, img in enumerate(images):
            big = img.resize((16 * scale, 16 * scale), Image.NEAREST)
            sheet.alpha_composite(big, ((i % 8) * 16 * scale, (i // 8) * 16 * scale))
        sheet.save(target)
        print(f"prévia em {target}")


if __name__ == "__main__":
    main()
