"""Gera o greybox do Observatório Soterrado (feature 0007; Astrolábio desde a 0008; segredo da lua cheia desde a 0009): 3 templates `.nbt` encaixados por jigsaw.

Uso (na raiz do projeto):  python tools/structures/buried_observatory_0007.py [--out pasta]
Saída (padrão): src/main/resources/data/fronteira/structure/buried_observatory/{dome,halls,arena}.nbt

É um RASCUNHO funcional: medidas, jigsaws, baús e Vigias certos; visual simples na paleta dos Construtores.
A construção final substitui estes arquivos (ver specs/features/0007-observatorio-soterrado/troca-de-nbt.md).
Quando isso acontecer, pare de rodar este script (ele sobrescreveria os arquivos).

Coordenadas locais de cada peça: x = leste, y = cima, z = sul; (0,0,0) é o canto noroeste de baixo.
Só as posições definidas são colocadas no mundo: ar explícito escava o terreno; o resto do terreno fica intacto.

Regras de encaixe (conferidas no fim por verify()):
- jigsaw "para baixo" na camada y=0 da peça; "para cima" na última camada (senão o jogo rejeita o encaixe);
- todos com joint "aligned" (as peças mantêm a mesma rotação);
- a escada de mão fica sempre em (jigsaw.x, *, jigsaw.z - 1), presa ao bloco em z - 2: os trechos se alinham.
"""
import argparse
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(__file__))
from nbt import Byte, dumps, loads  # noqa: E402

DATA_VERSION = 4790  # Minecraft 26.1.2 (version.json → world_version)
DEFAULT_OUT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources",
                           "data", "fronteira", "structure", "buried_observatory")
POOL = "fronteira:buried_observatory/"

# Paleta dos Construtores (specs/system/arte.md): pedra clara, bronze (cobre), energia ciano.
FLOOR = "calcite"
BRICK = "stone_bricks"
CRACKED = "cracked_stone_bricks"
CHISELED = "chiseled_stone_bricks"
BRONZE = "weathered_cut_copper"
LIGHT = "sea_lantern"
GLASS = "cyan_stained_glass"
AIR = "air"

LADDER = ("ladder", {"facing": "south", "waterlogged": "false"})
RAIL = ("stone_brick_wall", {"up": "true", "north": "none", "south": "none", "east": "none",
                              "west": "none", "waterlogged": "false"})


class Template:
    def __init__(self, size):
        self.size = size
        self.cells = {}
        self.entities = []

    def set(self, x, y, z, block, props=None, nbt=None):
        sx, sy, sz = self.size
        if not (0 <= x < sx and 0 <= y < sy and 0 <= z < sz):
            raise ValueError(f"fora da peça: {(x, y, z)} em {self.size}")
        self.cells[(x, y, z)] = (block, dict(props or {}), nbt)

    def block(self, x, y, z, spec):
        """Atalho para tuplas (nome, propriedades)."""
        self.set(x, y, z, spec[0], spec[1])

    def jigsaw(self, x, y, z, orientation, name, target, pool, final_state):
        self.set(x, y, z, "jigsaw", {"orientation": orientation}, {
            "id": "minecraft:jigsaw",
            "name": name,
            "target": target,
            "pool": pool,
            "joint": "aligned",  # explícito: jigsaw vertical sem joint vira "rollable"
            "final_state": "minecraft:" + final_state,
            "placement_priority": 0,
            "selection_priority": 0,
        })

    def chest(self, x, y, z, facing, loot_table):
        self.set(x, y, z, "chest", {"facing": facing, "type": "single", "waterlogged": "false"},
                 {"id": "minecraft:chest", "LootTable": loot_table})

    def sentinel(self, x, y, z):
        # Persistência também é garantida em código (StoneSentinel.finalizeSpawn com STRUCTURE).
        self.entities.append({
            "pos": [x + 0.5, float(y), z + 0.5],
            "blockPos": [x, y, z],
            "nbt": {"id": "fronteira:stone_sentinel", "PersistenceRequired": Byte(1)},
        })

    def astrolabe(self, x, y, z):
        # Chefe da 0008: dorme aqui. A casa (centro da luta) é onde ele nasce; persistência também garantida em código.
        self.entities.append({
            "pos": [x + 0.5, float(y), z + 0.5],
            "blockPos": [x, y, z],
            "nbt": {"id": "fronteira:astrolabe", "PersistenceRequired": Byte(1)},
        })

    def to_nbt(self):
        def key(cell):
            name, props, _ = cell
            full = name if ":" in name else "minecraft:" + name  # blocos do mod já vêm com namespace
            return (full, tuple(sorted(props.items())))

        palette_keys = sorted({key(c) for c in self.cells.values()})
        index = {k: i for i, k in enumerate(palette_keys)}
        blocks = []
        for (x, y, z) in sorted(self.cells, key=lambda p: (p[1], p[2], p[0])):
            cell = self.cells[(x, y, z)]
            entry = {"pos": [x, y, z], "state": index[key(cell)]}
            if cell[2] is not None:
                entry["nbt"] = cell[2]
            blocks.append(entry)
        palette = []
        for name, props in palette_keys:
            entry = {"Name": name}
            if props:
                entry["Properties"] = dict(props)
            palette.append(entry)
        return {
            "size": list(self.size),
            "entities": self.entities,
            "blocks": blocks,
            "palette": palette,
            "DataVersion": DATA_VERSION,
        }


def wall_block(rng, cracked_chance=0.2):
    return CRACKED if rng.random() < cracked_chance else BRICK


LIGHT_GRID = 6  # luz no piso a cada 6 blocos: nenhum ponto do chão fica a mais de 6 blocos de uma (luz >= 8)


def light_floor_grid(t, cells, offset, skip=()):
    """Lanternas do mar no piso (y=0) em grade, só nas células de sala. Monstros só nascem com luz de bloco 0."""
    for (x, z) in cells:
        if (x - offset) % LIGHT_GRID == 0 and (z - offset) % LIGHT_GRID == 0 and (x, z) not in skip:
            t.set(x, 0, z, LIGHT)


# ---------------------------------------------------------------- cúpula (peça inicial)
def build_dome():
    """23×20×23. Piso em y=0 (3 abaixo do chão); o pé do jogador lá fora fica em y=4."""
    t = Template((23, 20, 23))
    rng = random.Random(70071)
    c = 11
    for x in range(23):
        for z in range(23):
            dx, dz = x - c, z - c
            d = math.hypot(dx, dz)
            if d > 10.5:
                continue
            # piso: calcita com anel de bronze e 4 luzes
            floor = FLOOR
            if 5.5 < d <= 6.5:
                floor = LIGHT if (dx == 0 or dz == 0) else BRONZE
            elif d <= 1.5:
                floor = CHISELED
            t.set(x, 0, z, floor)
            for y in range(1, 11):
                if d > 9.2:  # anel de parede (grosso o bastante para não ter frestas na diagonal)
                    if y == 10:
                        block = BRONZE
                    elif y == 1:
                        block = CHISELED
                    else:
                        block = wall_block(rng)
                    t.set(x, y, z, block)
                else:
                    t.set(x, y, z, AIR)
    # meia-esfera rachada (centro em y=10, raio ~10)
    for y in range(11, 20):
        dy = y - 10
        for x in range(23):
            for z in range(23):
                dx, dz = x - c, z - c
                r = math.sqrt(dx * dx + dy * dy + dz * dz)
                if r <= 9.2:
                    t.set(x, y, z, GLASS if y == 19 else AIR)  # óculo ciano no topo
                elif r <= 10.4:
                    big_crack = dx >= 3 and abs(dz) <= 2 and y >= 12  # rachadura grande a leste
                    if big_crack or rng.random() < 0.08:
                        t.set(x, y, z, AIR)
                    elif y == 19 and (abs(dx), abs(dz)) in ((3, 0), (0, 3)):
                        t.set(x, y, z, LIGHT)  # pontos de luz visíveis de longe
                    else:
                        t.set(x, y, z, BRONZE if y >= 17 else wall_block(rng, 0.3))
    # luzes no friso de bronze, uma por direção
    for (x, z) in ((c, 1), (c, 21), (1, c), (21, c)):
        t.set(x, 10, z, LIGHT)
    # portas norte e sul no nível do chão (y=4..6) + degraus internos até o piso
    for side, sign, facing in (("norte", -1, "north"), ("sul", 1, "south")):
        wall_z = c + sign * 10
        for x in range(c - 1, c + 2):
            for y in range(4, 7):
                t.set(x, y, wall_z, AIR)
            t.set(x, 7, wall_z, CHISELED)  # verga
            outside = wall_z + sign
            t.set(x, 3, outside, BRICK)  # soleira
            for y in range(4, 7):
                t.set(x, y, outside, AIR)
            for step in range(3):  # 3 degraus: y=3, 2, 1
                z = wall_z - sign * (step + 1)
                top = 3 - step
                for y in range(1, top):
                    t.set(x, y, z, BRICK)
                t.set(x, top, z, "stone_brick_stairs",
                      {"facing": facing, "half": "bottom", "shape": "straight", "waterlogged": "false"})
        for x in (c - 2, c + 2):  # luzes dos dois lados da porta: entrada visível e sem cantos escuros
            t.set(x, 5, wall_z, LIGHT)
    # poço: jigsaw no centro do piso, escada de mão logo ao norte, mureta em volta
    t.jigsaw(c, 0, c, "down_north", "minecraft:empty", "fronteira:halls", POOL + "halls", CHISELED)
    t.block(c, 0, c - 1, LADDER)
    for (x, z) in ((c - 1, c - 1), (c + 1, c - 1), (c - 1, c), (c, c), (c + 1, c)):
        t.block(x, 1, z, RAIL)
    return t


# ---------------------------------------------------------------- andar 1 (corredores)
HALL_ROOMS = [
    (15, 23, 15, 23),  # saguão central (x0, x1, z0, z1)
    (18, 20, 9, 14), (18, 20, 24, 29), (9, 14, 18, 20), (24, 29, 18, 20),  # corredores N, S, O, L
    (15, 23, 1, 8), (15, 23, 30, 37), (1, 8, 15, 23), (30, 37, 15, 23),  # salas N, S, O, L
]
CORRIDORS = HALL_ROOMS[1:5]


def build_halls():
    """39×9×39. Piso y=0, teto y=8. Jigsaw ↑ no centro do teto; jigsaw ↓ no piso da sala sul."""
    t = Template((39, 9, 39))
    rng = random.Random(70072)
    inside = set()
    for (x0, x1, z0, z1) in HALL_ROOMS:
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                inside.add((x, z))
    for x in range(39):
        for z in range(39):
            if (x, z) in inside:
                corridor = any(x0 <= x <= x1 and z0 <= z <= z1 for (x0, x1, z0, z1) in CORRIDORS)
                center_line = (x == 19 and (9 <= z <= 14 or 24 <= z <= 29)) or (z == 19 and (9 <= x <= 14 or 24 <= x <= 29))
                t.set(x, 0, z, BRONZE if (corridor and center_line) else FLOOR)
                for y in range(1, 8):
                    t.set(x, y, z, AIR)
                t.set(x, 8, z, BRICK)
            elif any((x + i, z + k) in inside for i in (-1, 0, 1) for k in (-1, 0, 1)):
                for y in range(9):
                    t.set(x, y, z, BRONZE if y == 5 else wall_block(rng))
    for (x, z) in ((16, 16), (22, 16), (16, 22), (22, 22), (19, 4), (19, 34), (4, 19), (34, 19),
                   (19, 11), (19, 27), (11, 19), (27, 19)):
        t.set(x, 8, z, LIGHT)
    light_floor_grid(t, inside, offset=1)
    # chegada da cúpula: jigsaw ↑ no teto, escada de mão presa a um pilar
    t.jigsaw(19, 8, 19, "up_north", "fronteira:halls", "minecraft:empty", "minecraft:empty", BRICK)
    for y in range(1, 8):
        t.set(19, y, 17, CHISELED if y % 3 == 1 else BRICK)
    for y in range(1, 9):
        t.block(19, y, 18, LADDER)
    # descida para a arena: jigsaw ↓ no piso da sala sul
    t.jigsaw(19, 0, 34, "down_north", "minecraft:empty", "fronteira:arena", POOL + "arena", CHISELED)
    t.block(19, 0, 33, LADDER)
    for (x, z) in ((18, 33), (20, 33), (19, 34)):
        t.block(x, 1, z, RAIL)
    # baús: um Fragmento de Mural garantido em cada
    t.chest(19, 1, 1, "south", "fronteira:chests/buried_observatory/dawn")
    t.chest(37, 1, 19, "west", "fronteira:chests/buried_observatory/zenith")
    t.chest(1, 1, 19, "east", "fronteira:chests/buried_observatory/dusk")
    # Vigias: um por sala, num canto (fora da linha de visão do saguão)
    for (x, z) in ((16, 3), (22, 35), (35, 16), (3, 22)):
        t.sentinel(x, 1, z)
    return t


# ---------------------------------------------------------------- andar 2 (arena)
ARENA_SHIFT = 9  # 0009: a peça cresce 9 blocos para o norte (Cofre Lunar atrás da parede norte)
SEALED = "fronteira:sealed_stone"
BARRIER = "barrier"
VAULT_INTERIOR = (range(10, 17), range(1, 5), range(1, 7))  # x, y, z do Cofre
CORRIDOR_INTERIOR = (range(12, 15), range(1, 4), range(7, 10))  # passa pela casca do Cofre (z=7) até a porta
SEAL_POS = (13, 2, 10)


def build_arena():
    """27×14×36. Sala circular raio 12 (centro z=22); poço da escada a noroeste; 3 nichos com Pedestais do Mural
    (0009); porta com o Selo Lunar na parede norte e o Cofre Lunar atrás, numa casca de Pedra Selada."""
    t = Template((27, 14, 27 + ARENA_SHIFT))
    rng = random.Random(70073)
    c = 13
    cz = c + ARENA_SHIFT
    for x in range(27):
        for z in range(ARENA_SHIFT, 27 + ARENA_SHIFT):
            dx, dz = x - c, z - cz
            d = math.hypot(dx, dz)
            if d > 12.5:
                continue
            floor = FLOOR
            if 2.5 < d <= 3.5:
                floor = BRONZE
            elif d <= 1.5:
                floor = CHISELED
            t.set(x, 0, z, floor)
            t.set(x, 13, z, BRICK)
            for y in range(1, 13):
                if d > 11.2:  # anel de parede (grosso o bastante para não ter frestas na diagonal)
                    t.set(x, y, z, BRONZE if y == 6 else wall_block(rng))
                else:
                    t.set(x, y, z, AIR)
    for k in range(8):  # anel de luzes no teto
        a = k * math.pi / 4
        t.set(c + round(8 * math.cos(a)), 13, cz + round(8 * math.sin(a)), LIGHT)
    # luz no piso em grade (o centro fica livre: é onde o Astrolábio dorme, 0008)
    arena_floor = [(x, z) for x in range(27) for z in range(ARENA_SHIFT, 27 + ARENA_SHIFT) if math.hypot(x - c, z - cz) <= 11.2]
    light_floor_grid(t, arena_floor, offset=c % LIGHT_GRID, skip={(c, cz)})
    # nichos leste, sul e oeste, cada um com o seu Pedestal do Mural no meio (0009)
    niches = ((25, cz, 26, cz, False, "dawn"), (13, cz + 12, 13, cz + 13, True, "zenith"), (1, cz, 0, cz, False, "dusk"))
    for (nx, nz, bx, bz, along_x, sun) in niches:
        for i in (-1, 0, 1):
            x, z = (nx + i, nz) if along_x else (nx, nz + i)
            bx_i, bz_i = (bx + i, bz) if along_x else (bx, bz + i)
            t.set(x, 0, z, CHISELED)
            for y in range(1, 4):
                t.set(x, y, z, AIR)
            t.set(x, 4, z, CHISELED)
            for y in range(0, 5):
                t.set(bx_i, y, bz_i, LIGHT if (i == 0 and y == 2) else CHISELED)
        t.set(nx, 1, nz, "fronteira:mural_pedestal", {"sun": sun, "filled": "false"})
    # poço da escada (x 2..4, z 2..4 + deslocamento) com paredes em volta, sem invadir o ar da arena
    for x in range(1, 6):
        for z in range(1 + ARENA_SHIFT, 6 + ARENA_SHIFT):
            border = x in (1, 5) or z in (1 + ARENA_SHIFT, 5 + ARENA_SHIFT)
            if border and math.hypot(x - c, z - cz) > 11.2:
                for y in range(14):
                    t.set(x, y, z, BRICK)
            elif not border:
                t.set(x, 0, z, FLOOR)
                for y in range(1, 13):
                    t.set(x, y, z, AIR)
                t.set(x, 13, z, BRICK)
    t.set(1, 6, 3 + ARENA_SHIFT, LIGHT)
    for (x, z) in ((5, 4), (4, 5), (5, 5)):  # porta do poço para a arena
        for y in range(1, 4):
            t.set(x, y, z + ARENA_SHIFT, AIR)
    t.jigsaw(3, 13, 3 + ARENA_SHIFT, "up_north", "fronteira:arena", "minecraft:empty", "minecraft:empty", BRICK)
    for y in range(1, 14):
        t.block(3, y, 2 + ARENA_SHIFT, LADDER)
    build_vault(t)
    t.astrolabe(c, 1, cz)  # o Astrolábio dorme no centro (0008)
    return t


def build_vault(t):
    """Cofre Lunar (0009). Casca inteira de Pedra Selada (inquebrável); o interior e o corredor ficam cheios de
    barreira até o selo abrir (nada de fruta do coro ou pérola do Ender para dentro). Nenhum bloco quebrável na casca."""
    # casca do Cofre: x 9..17, y 0..5, z 0..7
    for x in range(9, 18):
        for y in range(0, 6):
            for z in range(0, 8):
                t.set(x, y, z, SEALED)
    # casca do corredor: x 11..15, y 0..4, z 7..10 (z=10 é a frente, na parede da arena)
    for x in range(11, 16):
        for y in range(0, 5):
            for z in range(7, 11):
                t.set(x, y, z, SEALED)
    # interiores em barreira
    for xs, ys, zs in (VAULT_INTERIOR, CORRIDOR_INTERIOR):
        for x in xs:
            for y in ys:
                for z in zs:
                    t.set(x, y, z, BARRIER)
    # porta 3×3 no plano z=10: Pedra Selada em volta do Selo Lunar (frente para a arena = sul)
    for x in range(12, 15):
        for y in range(1, 4):
            t.set(x, y, 10, SEALED)
    sx, sy, sz = SEAL_POS
    t.set(sx, sy, sz, "fronteira:lunar_seal", {"facing": "south"}, {"id": "fronteira:lunar_seal"})
    # dentro do Cofre: luzes nos cantos e o Mural Verdadeiro na parede do fundo
    for (x, z) in ((10, 1), (16, 1), (10, 6), (16, 6)):
        t.set(x, 1, z, LIGHT)
    for x in (11, 15):
        t.set(x, 1, 1, CHISELED)
    t.set(13, 2, 0, "fronteira:true_mural", {"facing": "south"})


def verify_vault(data):
    """O segredo da 0009 está inteiro: 3 pedestais com entalhes distintos, 1 selo com a porta 3×3, 1 mural, casca sem
    ar por dentro e barreiras dentro do limite do código (SecretTuning.MAX_BARRIERS)."""
    palette = data["palette"]
    by_pos = {tuple(b["pos"]): palette[b["state"]] for b in data["blocks"]}
    suns = sorted(s["Properties"]["sun"] for s in by_pos.values() if s["Name"] == "fronteira:mural_pedestal")
    if suns != ["dawn", "dusk", "zenith"]:
        raise SystemExit(f"arena: pedestais errados {suns}")
    seals = [p for p, s in by_pos.items() if s["Name"] == "fronteira:lunar_seal"]
    murals = [p for p, s in by_pos.items() if s["Name"] == "fronteira:true_mural"]
    if seals != [SEAL_POS] or len(murals) != 1:
        raise SystemExit(f"arena: selo {seals} / murais {murals}")
    sx, sy, sz = SEAL_POS
    for p, s in by_pos.items():  # pedestais dentro do raio de busca do selo (SecretTuning.SEAL_SEARCH_RADIUS = 32), com folga
        if s["Name"] == "fronteira:mural_pedestal" and math.dist(p, SEAL_POS) > 28:
            raise SystemExit(f"arena: pedestal {p} longe demais do selo ({math.dist(p, SEAL_POS):.1f})")
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            if (dx or dy) and by_pos.get((sx + dx, sy + dy, sz), {}).get("Name") != "fronteira:sealed_stone":
                raise SystemExit("arena: porta 3×3 incompleta em volta do selo")
    barriers = 0
    for xs, ys, zs in (VAULT_INTERIOR, CORRIDOR_INTERIOR):
        for x in xs:
            for y in ys:
                for z in zs:
                    name = by_pos.get((x, y, z), {}).get("Name")
                    if name in (None, "minecraft:air"):
                        raise SystemExit(f"arena: ar dentro do Cofre em {(x, y, z)}")
                    barriers += name == "minecraft:barrier"
    if barriers > 512:
        raise SystemExit(f"arena: {barriers} barreiras (limite 512)")
    return barriers


# ---------------------------------------------------------------- conferência
def verify(name, data, expect_chests, expect_entities):
    sy = data["size"][1]
    palette = data["palette"]
    jigsaws = chests = 0
    for b in data["blocks"]:
        state = palette[b["state"]]
        if state["Name"] == "minecraft:jigsaw":
            jigsaws += 1
            orientation = state["Properties"]["orientation"]
            y = b["pos"][1]
            if orientation.startswith("down") and y != 0:
                raise SystemExit(f"{name}: jigsaw para baixo fora de y=0 ({b['pos']})")
            if orientation.startswith("up") and y != sy - 1:
                raise SystemExit(f"{name}: jigsaw para cima fora do topo ({b['pos']})")
            if b["nbt"]["joint"] != "aligned":
                raise SystemExit(f"{name}: jigsaw sem joint aligned")
        elif state["Name"] == "minecraft:chest":
            chests += 1
    if chests != expect_chests or len(data["entities"]) != expect_entities:
        raise SystemExit(f"{name}: {chests} baús / {len(data['entities'])} entidades (esperado {expect_chests}/{expect_entities})")
    return jigsaws


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--out", default=DEFAULT_OUT, help="pasta de saída dos .nbt")
    args = parser.parse_args()
    os.makedirs(args.out, exist_ok=True)
    pieces = (("dome", build_dome(), 0, 0), ("halls", build_halls(), 3, 4), ("arena", build_arena(), 0, 1))
    for name, template, chests, entities in pieces:
        raw = dumps(template.to_nbt())
        data = loads(raw)  # relê o que foi escrito, para conferir o arquivo real
        jigsaws = verify(name, data, chests, entities)
        extra = ""
        if name == "arena":
            extra = f"  barreiras {verify_vault(data)}"
        path = os.path.join(args.out, name + ".nbt")
        with open(path, "wb") as f:
            f.write(raw)
        print(f"{name}.nbt  tamanho {template.size}  blocos {len(data['blocks'])}  "
              f"paleta {len(data['palette'])}  jigsaws {jigsaws}  baús {chests}  entidades {entities}{extra}")


if __name__ == "__main__":
    main()
