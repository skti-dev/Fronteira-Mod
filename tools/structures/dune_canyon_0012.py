"""Gera o greybox do Cânion das Dunas (feature 0012): 3 templates `.nbt` encaixados por jigsaw HORIZONTAL.

Uso (na raiz do projeto):  python tools/structures/dune_canyon_0012.py [--out pasta]
Saída (padrão): src/main/resources/data/fronteira/structure/dune_canyon/{gate,corridor,chamber}.nbt

É um RASCUNHO funcional: medidas, jigsaws, Respiradouros, baús e Coração certos; visual simples (arenito + a paleta dos
Construtores). A construção final substitui estes arquivos (ver specs/features/0012-canion-das-dunas/troca-de-nbt.md).
Quando isso acontecer, pare de rodar este script (ele sobrescreveria os arquivos).

Coordenadas locais: x = leste, y = cima, z = sul; (0,0,0) é o canto noroeste de baixo. Só as posições definidas são
colocadas no mundo: ar explícito escava o terreno; o resto do terreno fica intacto.

Encaixe (conferido no fim por verify()):
- portal --(sul)--> corredor --(sul)--> câmara. Todos os jigsaws horizontais ficam no PISO (y=0) e na face externa da
  peça para onde apontam; o par ligado fica com o piso na mesma altura.
- O jogo põe a peça nova com o jigsaw dela logo à frente do jigsaw da peça anterior, virado ao contrário.
"""
import argparse
import math
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from buried_observatory_0007 import Template  # noqa: E402
from nbt import dumps, loads  # noqa: E402

DEFAULT_OUT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources",
                           "data", "fronteira", "structure", "dune_canyon")
POOL = "fronteira:dune_canyon/"

SANDSTONE = "sandstone"
CUT = "cut_sandstone"
SMOOTH = "smooth_sandstone"
CHISELED = "chiseled_sandstone"
SAND = "sand"
STONE = "calcite"            # pedra clara dos Construtores
BRONZE = "weathered_cut_copper"
LIGHT = "sea_lantern"
AIR = "air"
VENT = "fronteira:sand_vent"
HEART = "fronteira:sand_heart"
LOOT = "fronteira:chests/dune_canyon/niche"

FEET = 10  # portal: pé do jogador no chão do deserto (start_height -9 + groundLevelDelta 1, ver o structure JSON)


def stairs(facing):
    return ("sandstone_stairs", {"facing": facing, "half": "bottom", "shape": "straight", "waterlogged": "false"})


def jigsaw_h(t, x, z, facing, name, target, pool, final_state):
    """Jigsaw horizontal no piso. A orientação é <face>_up (o topo do bloco para cima)."""
    t.jigsaw(x, 0, z, facing + "_up", name, target, pool, final_state)


# ---------------------------------------------------------------- portal (peça inicial)
def build_gate():
    """15×20×15. Praça no nível do deserto, 2 obeliscos com luz ciano, trincheira com escada descendo para o sul."""
    t = Template((15, 20, 15))
    # praça ao norte (chão do deserto em y=FEET-1) e um pouco de ar em cima para a duna não engolir a entrada
    for x in range(15):
        for z in range(0, 4):
            t.set(x, FEET - 1, z, CUT if (x + z) % 2 else SMOOTH)
            for y in range(FEET, FEET + 3):
                t.set(x, y, z, AIR)
    # obeliscos 2×2: base no fundo da peça, pedra clara, faixa de bronze, topo de bronze e luz (visível de longe e à noite)
    for ox in (1, 12):
        for x in (ox, ox + 1):
            for z in (1, 2):
                for y in range(0, 20):
                    if y < FEET - 1:
                        block = SANDSTONE
                    elif y in (FEET + 3, 17):
                        block = BRONZE
                    elif y == 18:
                        block = BRONZE
                    elif y == 19:
                        block = LIGHT
                    else:
                        block = STONE
                    t.set(x, y, z, block)
    # trincheira: interior x=5..9, paredes x=4 e x=10, de z=4 até z=14; aberta para o céu
    for z in range(4, 15):
        feet = max(1, FEET - (z - 4))  # desce 1 por bloco até o piso do corredor (pé em y=1)
        for x in range(4, 11):
            wall = x in (4, 10)
            for y in range(0, 20):
                if wall:
                    if y <= FEET:
                        lamp = (z % 4 == 2) and y == feet  # luz na parede, na altura do pé
                        t.set(x, y, z, LIGHT if lamp else (CUT if y == FEET else SANDSTONE))
                    else:
                        t.set(x, y, z, AIR)
                    continue
                if y < feet - 1:
                    t.set(x, y, z, SANDSTONE)
                elif y == feet - 1:
                    if feet > 1 and z < 14:
                        t.block(x, y, z, stairs("north"))  # sobe para o norte = quem anda para o sul desce
                    else:
                        t.set(x, y, z, SMOOTH)
                else:
                    t.set(x, y, z, AIR)
    # parede sul com a porta (5 largo × 5 alto) para dentro do corredor
    for x in range(4, 11):
        for y in range(1, FEET + 1):
            if 5 <= x <= 9 and y <= 5:
                continue
            t.set(x, y, 14, CHISELED if y == 6 else SANDSTONE)
    jigsaw_h(t, 7, 14, "south", "minecraft:empty", "fronteira:corridor", POOL + "corridor", SMOOTH)
    return t


# ---------------------------------------------------------------- corredor dos Respiradouros
# z de cada Respiradouro: 3 grupos de 4, atraso 0-1-2-3 na ordem do caminho (a onda anda para o sul)
VENT_GROUPS = ((6, 8, 10, 12), (17, 19, 21, 23), (28, 30, 32, 34))
CHESTS = ((6, 15, "west"), (0, 26, "east"))  # (x da parede, z, frente)


def build_corridor():
    """7×6×40. Piso y=0, interior x=1..5 e y=1..4, teto inteiro em y=5 (fresta deixaria a areia cair)."""
    t = Template((7, 6, 40))
    for z in range(40):
        for x in range(7):
            t.set(x, 0, z, SMOOTH if 1 <= x <= 5 else SANDSTONE)
            t.set(x, 5, z, CUT)
            for y in range(1, 5):
                t.set(x, y, z, SANDSTONE if x in (0, 6) else AIR)
        if z % 6 == 3:
            t.set(3, 0, z, LIGHT)  # luz no piso, no meio do corredor
            t.set(3, 5, z, LIGHT)  # e no teto
    for group in VENT_GROUPS:
        for delay, z in enumerate(group):
            west = delay % 2 == 0  # alterna as paredes
            x, facing = (0, "east") if west else (6, "west")
            t.set(x, 1, z, VENT, {"facing": facing, "delay": str(delay)})
            t.set(x, 2, z, BRONZE)  # moldura de bronze em cima da boca
    for x, z, facing in CHESTS:
        t.chest(x, 1, z, facing, LOOT)
        t.set(x, 2, z, CHISELED)
    jigsaw_h(t, 3, 0, "north", "fronteira:corridor", "minecraft:empty", "minecraft:empty", SMOOTH)
    jigsaw_h(t, 3, 39, "south", "minecraft:empty", "fronteira:chamber", POOL + "chamber", SMOOTH)
    return t


# ---------------------------------------------------------------- câmara do poço
CHAMBER_C = 13


def build_chamber():
    """27×14×27. Círculo de raio ~12,5; poço de areia em anel; Coração de Areia no centro; 12 de altura livre."""
    t = Template((27, 14, 27))
    c = CHAMBER_C
    for x in range(27):
        for z in range(27):
            d = math.hypot(x - c, z - c)
            if d > 13.4:
                continue
            if d > 12.4:  # parede
                for y in range(0, 14):
                    lamp = y == 3 and (x == c or z == c or abs(x - c) == abs(z - c))
                    t.set(x, y, z, LIGHT if lamp else (CUT if y in (1, 12) else SANDSTONE))
                continue
            if d <= 1.5:
                floor = CHISELED
            elif d <= 7.0 and d > 2.5:
                floor = SAND  # o poço
            elif 7.0 < d <= 8.0:
                floor = BRONZE  # aro do poço
            else:
                floor = SMOOTH
            t.set(x, 0, z, floor)
            for y in range(1, 13):
                t.set(x, y, z, AIR)
            t.set(x, 13, z, CUT)
    # luz no piso fora do poço (grade a cada 6) e um anel de luz no teto sobre o poço
    for x in range(27):
        for z in range(27):
            d = math.hypot(x - c, z - c)
            if 8.5 < d <= 12.0 and (x - c) % 6 == 0 and (z - c) % 6 == 0:
                t.set(x, 0, z, LIGHT)
            if 4.5 < d <= 5.5 and (x == c or z == c):
                t.set(x, 13, z, LIGHT)
    for (x, z) in ((c, c - 2), (c, c + 2), (c - 2, c), (c + 2, c)):
        t.set(x, 0, z, LIGHT)  # em volta do coração
    t.set(c, 1, c, HEART)
    # entrada ao norte (5 largo × 4 alto), atravessando a parede
    for z in range(0, 3):
        for x in range(c - 2, c + 3):
            if math.hypot(x - c, z - c) > 12.4:
                t.set(x, 0, z, SMOOTH)
                for y in range(1, 5):
                    t.set(x, y, z, AIR)
    jigsaw_h(t, c, 0, "north", "fronteira:chamber", "minecraft:empty", "minecraft:empty", SMOOTH)
    return t


# ---------------------------------------------------------------- conferência
def verify(name, data, expect):
    sx, sy, sz = data["size"]
    palette = data["palette"]
    count = {"jigsaw": 0, "chest": 0, "vent": 0, "heart": 0}
    floor_light = 0
    for b in data["blocks"]:
        state = palette[b["state"]]
        x, y, z = b["pos"]
        if state["Name"] == "minecraft:jigsaw":
            count["jigsaw"] += 1
            face = state["Properties"]["orientation"].split("_")[0]
            edge = {"north": z == 0, "south": z == sz - 1, "west": x == 0, "east": x == sx - 1,
                    "down": y == 0, "up": y == sy - 1}[face]
            if not edge:
                raise SystemExit(f"{name}: jigsaw {face} fora da face externa ({b['pos']})")
            if face in ("north", "south", "west", "east") and y != 0:
                raise SystemExit(f"{name}: jigsaw horizontal fora do piso ({b['pos']}): os pisos não se alinhariam")
        elif state["Name"] == "minecraft:chest":
            count["chest"] += 1
        elif state["Name"] == VENT:
            count["vent"] += 1
        elif state["Name"] == HEART:
            count["heart"] += 1
        elif state["Name"] == "minecraft:" + LIGHT:
            floor_light += 1
    for key, want in expect.items():
        if count[key] != want:
            raise SystemExit(f"{name}: {count[key]} {key} (esperado {want})")
    return count, floor_light


def verify_vents(t):
    """Cada Respiradouro precisa de 5 blocos livres (ar) à frente na altura da boca: o sopro não pode sair da parede."""
    for (x, y, z), (block, props, _) in t.cells.items():
        if block != VENT:
            continue
        step = 1 if props["facing"] == "east" else -1
        for i in range(1, 6):
            cell = t.cells.get((x + step * i, y, z))
            if i < 6 and (x + step * i) in range(1, 6) and (cell is None or cell[0] != AIR):
                raise SystemExit(f"corridor: Respiradouro em {(x, y, z)} com bloco na frente ({cell})")


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--out", default=DEFAULT_OUT, help="pasta de saída dos .nbt")
    args = parser.parse_args()
    os.makedirs(args.out, exist_ok=True)
    corridor = build_corridor()
    verify_vents(corridor)
    pieces = (
        ("gate", build_gate(), {"jigsaw": 1, "chest": 0, "vent": 0, "heart": 0}),
        ("corridor", corridor, {"jigsaw": 2, "chest": 2, "vent": 12, "heart": 0}),
        ("chamber", build_chamber(), {"jigsaw": 1, "chest": 0, "vent": 0, "heart": 1}),
    )
    for name, template, expect in pieces:
        raw = dumps(template.to_nbt())
        data = loads(raw)  # relê o que foi escrito, para conferir o arquivo real
        count, lights = verify(name, data, expect)
        with open(os.path.join(args.out, name + ".nbt"), "wb") as f:
            f.write(raw)
        print(f"{name}.nbt  tamanho {template.size}  blocos {len(data['blocks'])}  paleta {len(data['palette'])}  "
              f"jigsaws {count['jigsaw']}  baús {count['chest']}  respiradouros {count['vent']}  "
              f"coração {count['heart']}  luzes {lights}")


if __name__ == "__main__":
    main()
