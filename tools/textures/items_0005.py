"""Gera a 1ª versão das texturas 16x16 da feature 0005 (Itens do MVP).

Uso (na raiz do projeto):  python tools/textures/items_0005.py [--preview]
Paleta: specs/system/arte.md (pedra clara + bronze + ciano dos Construtores).
Cada desenho é um mapa de caracteres (1 caractere = 1 pixel) ou uma forma calculada; o contorno escuro
é adicionado automaticamente em volta do que foi desenhado. Para refinar à mão, edite o PNG gerado
(Aseprite/LibreSprite/Pixelorama) e pare de rodar o script para esse item.
"""
import math
import os
import sys

from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "fronteira", "textures", "item")

PALETTE = {
    "L": "#E4DFD2",  # pedra, luz
    "S": "#C9C2B0",  # pedra clara
    "s": "#8E8676",  # pedra, sombra
    "Y": "#D9A25E",  # bronze, luz
    "B": "#B07A3B",  # bronze
    "b": "#6E4A22",  # bronze, sombra
    "C": "#5FE6E0",  # energia (ciano)
    "W": "#D8FFFD",  # energia, brilho
    "c": "#2C9C9A",  # energia, sombra
    "d": "#1F3B40",  # fenda/fundo escuro
    "k": "#4A4338",  # rachadura apagada
    "w": "#6B4A2B",  # madeira do cabo
    "n": "#DCDCDC",  # barbante
    "P": "#6B3FA0",  # corrupção
}
OUTLINE = (43, 38, 32, 255)


def rgba(hex_color):
    h = hex_color.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


def blank():
    return [["." for _ in range(16)] for _ in range(16)]


def from_map(rows):
    assert len(rows) == 16, len(rows)
    for r in rows:
        assert len(r) == 16, r
    return [list(r) for r in rows]


def stamp(grid, rows, ox, oy):
    """Desenha um mapa menor por cima (ignora '.')."""
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                grid[oy + y][ox + x] = ch


def to_image(grid, outline=True):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            ch = grid[y][x]
            if ch != ".":
                px[x, y] = rgba(PALETTE[ch])
    if outline:
        # Contorno: todo pixel vazio encostado (4 vizinhos) em algo desenhado vira contorno.
        filled = [[grid[y][x] != "." for x in range(16)] for y in range(16)]
        for y in range(16):
            for x in range(16):
                if filled[y][x]:
                    continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and filled[ny][nx]:
                        px[x, y] = OUTLINE
                        break
    return img


# ---------------------------------------------------------------- desenhos

def core_fragment():
    return from_map([
        "................",
        "................",
        "................",
        "........L.......",
        ".......LSs......",
        "......LSSSs.....",
        "......SSCSs.....",
        ".....LSCWCSs....",
        ".....SSSCSss....",
        "......SSCSs.....",
        "......sSSss.....",
        ".......sss......",
        "........s.......",
        "................",
        "................",
        "................",
    ])


def tablet():
    """Placa de pedra quebrada (base dos 3 fragmentos de mural)."""
    g = blank()
    right = [12, 12, 13, 13, 14, 14, 13, 14, 13, 12, 12]  # borda direita irregular (quebrada)
    for i, y in enumerate(range(2, 13)):
        for x in range(2, right[i] + 1):
            g[y][x] = "S"
        g[y][2] = "L"
        g[y][right[i]] = "s"
    for x in range(2, 13):
        g[2][x] = "L"
        g[12][x] = "s"
    return g


def mural(symbol):
    g = tablet()
    stamp(g, symbol, 4, 4)
    return g


DAWN = [  # sol nascendo sobre a linha do horizonte
    ".......",
    "...C...",
    ".C.C.C.",
    "..CCC..",
    ".CCWCC.",
    "bbbbbbb",
]
ZENITH = [  # estrela no alto
    "...C...",
    ".C.C.C.",
    "..CWC..",
    "CCWWWCC",
    "..CWC..",
    ".C.C.C.",
    "...C...",
]
DUSK = [  # lua crescente
    "..CCC..",
    ".CW....",
    "CC.....",
    "CW.....",
    "CC.....",
    ".CC....",
    "..CCC..",
]


def astrolabe_core():
    g = blank()
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - cx, y - cy)
            if r > 6.6:
                continue
            if r > 5.0:
                light = (x - cx) + (y - cy) < -2
                dark = (x - cx) + (y - cy) > 3
                g[y][x] = "Y" if light else ("b" if dark else "B")
            elif r > 3.6:
                g[y][x] = "d"
            else:
                g[y][x] = "C"
    # entalhes do anel (marcas de grau) e brilho do núcleo
    for x, y in ((7, 1), (14, 7), (8, 14), (1, 8)):
        g[y][x] = "b"
    for x, y in ((6, 6), (6, 7), (7, 6)):
        g[y][x] = "W"
    for x, y in ((9, 10), (10, 9)):
        g[y][x] = "c"
    return g


def breath_amulet():
    g = blank()
    # cordão em V
    for i in range(5):
        g[1 + i][3 + i] = "n"
        g[1 + i][12 - i] = "n"
    cx, cy = 7.5, 10.5
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - cx, y - cy)
            if r > 4.4:
                continue
            if r > 2.4:
                light = (x - cx) + (y - cy) < -1.5
                dark = (x - cx) + (y - cy) > 2.5
                g[y][x] = "Y" if light else ("b" if dark else "B")
            else:
                g[y][x] = "C"
    g[9][7] = "W"
    g[10][7] = "W"
    g[9][8] = "W"
    g[11][8] = "c"
    return g


def blade(charged):
    """Espada na diagonal (cabo embaixo à esquerda), com a fenda no meio da lâmina."""
    g = blank()
    # lâmina: linhas 0..8, centro x = 15 - y
    for y in range(0, 9):
        c = 15 - y
        for x, ch in ((c - 1, "L"), (c, "S"), (c + 1, "s")):
            if 0 <= x < 16:
                g[y][x] = ch
    # fenda: centro da lâmina, do meio até perto da ponta
    for y in range(2, 8):
        g[y][15 - y] = ("W" if y in (3, 6) else "C") if charged else "k"
    if charged:
        for y in (2, 4, 6):  # brilho vazando pela borda
            g[y][14 - y] = "W"
    # guarda (bronze), perpendicular à lâmina, cruzando o eixo em (6, 9)
    for i, (x, y) in enumerate(((4, 7), (5, 8), (6, 9), (7, 10), (8, 11))):
        g[y][x] = "Y" if i < 2 else ("B" if i < 4 else "b")
    # cabo de madeira com amarração de bronze
    for i, (x, y) in enumerate(((5, 10), (4, 11), (3, 12), (2, 13))):
        g[y][x] = "b" if i % 2 else "w"
    g[14][1] = "B"  # pomo
    g[15][0] = "b"
    return g


ITEMS = {
    "core_fragment": core_fragment,
    "mural_fragment_dawn": lambda: mural(DAWN),
    "mural_fragment_zenith": lambda: mural(ZENITH),
    "mural_fragment_dusk": lambda: mural(DUSK),
    "astrolabe_core": astrolabe_core,
    "breath_amulet": breath_amulet,
    "cleft_blade": lambda: blade(False),
    "cleft_blade_charged": lambda: blade(True),
}


def main():
    os.makedirs(OUT, exist_ok=True)
    images = {}
    for name, draw in ITEMS.items():
        img = to_image(draw())
        img.save(os.path.join(OUT, name + ".png"))
        images[name] = img
        print("ok", name)
    if "--preview" in sys.argv:
        # Folha de conferência ampliada (não vai para o jogo).
        scale = 12
        sheet = Image.new("RGBA", (len(images) * (16 * scale + 8), 16 * scale), (110, 110, 110, 255))
        for i, img in enumerate(images.values()):
            big = img.resize((16 * scale, 16 * scale), Image.NEAREST)
            sheet.alpha_composite(big, (i * (16 * scale + 8), 0))
        path = sys.argv[sys.argv.index("--preview") + 1] if len(sys.argv) > sys.argv.index("--preview") + 1 else "preview.png"
        sheet.save(path)
        print("preview", path)


if __name__ == "__main__":
    main()
