#!/usr/bin/env python3
"""Converts upstream's Ancient Library templates into 1.12.2 structure templates.

Usage: convert-library-templates.py UPSTREAM_STRUCTURE_DIR [OUTPUT_DIR]

UPSTREAM_STRUCTURE_DIR holds upstream's ancient_library_{desert,jungle,end}.nbt, the 1.21 files in
immersive-enchanting-upstream/src/main/resources/data/immersiveenchanting/structure. OUTPUT_DIR
defaults to this repo's src/main/resources/assets/immersiveenchanting/structures.

A block with no mapping stops the run with exit status 1 and names the block. The output has no
signs and empty shelves, and is the same bytes on every run. docs/fidelity.md lists the mapping.
Standard library only.
"""
import gzip
import os
import struct
import sys

LIBRARIES = ("desert", "jungle", "end")
DATA_VERSION = 1343
SHELF = "immersiveenchanting:chiseled_bookshelf"
SPAWNER_MOBS = {
    "desert": "minecraft:husk",
    "jungle": "minecraft:skeleton",
    "end": "minecraft:endermite",
}
# Template position of the End's middle wall post, dropped on purpose.
END_MIDDLE_POST = (9, 6, 8)
NEIGHBOURS = ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))
SIDES = ("north", "east", "south", "west")
STAIRS = ("facing", "half", "shape")
GATE = ("facing", "open", "powered", "in_wall")
NO_SIDES = {side: "false" for side in SIDES}
SCALARS = {1: ">b", 2: ">h", 3: ">i", 4: ">q", 5: ">f", 6: ">d"}
# Flower pot contents, and the item the pot's tile entity holds for each.
POT_ITEMS = {"cactus": "minecraft:cactus", "dead_bush": "minecraft:deadbush"}
# 1.12.2 pops a flower pot unless the block under it has a solid top: a top-solid state or a solid
# face up. These are the 1.12.2 blocks the libraries use that have one. Slabs are checked by half.
SOLID_TOP_BLOCKS = frozenset(
    "minecraft:" + name
    for name in (
        "planks", "hardened_clay", "stained_hardened_clay", "sandstone", "red_sandstone",
        "bookshelf", "glowstone", "lapis_block", "sand", "gravel", "stone", "obsidian",
        "end_stone", "purpur_block", "stonebrick", "cobblestone", "mossy_cobblestone",
        "prismarine", "sea_lantern", "end_bricks", "mob_spawner", "double_wooden_slab",
        "double_stone_slab", "double_stone_slab2", "purpur_double_slab",
    )
)
SLABS = frozenset(
    "minecraft:" + name for name in ("wooden_slab", "stone_slab", "stone_slab2", "purpur_slab")
)
FLOWER_POT = "minecraft:flower_pot"


class ConversionError(Exception):
    pass


# ---------------------------------------------------------------- NBT


class _Reader:
    def __init__(self, data):
        self.data = data
        self.pos = 0

    def unpack(self, fmt):
        (value,) = struct.unpack_from(fmt, self.data, self.pos)
        self.pos += struct.calcsize(fmt)
        return value

    def text(self):
        length = self.unpack(">H")
        raw = self.data[self.pos : self.pos + length]
        self.pos += length
        return raw.decode("utf-8")

    def payload(self, kind):
        """Plain Python values: compounds are dicts, lists are lists."""
        if kind in SCALARS:
            return self.unpack(SCALARS[kind])
        if kind == 8:
            return self.text()
        if kind == 9:
            inner = self.unpack(">b")
            return [self.payload(inner) for _ in range(self.unpack(">i"))]
        if kind == 10:
            compound = {}
            while True:
                child = self.unpack(">b")
                if child == 0:
                    return compound
                name = self.text()
                compound[name] = self.payload(child)
        if kind == 11:
            return [self.unpack(">i") for _ in range(self.unpack(">i"))]
        raise ValueError("unsupported NBT tag %d" % kind)


def read_nbt(path):
    with open(path, "rb") as source:
        data = gzip.decompress(source.read())
    reader = _Reader(data)
    if reader.unpack(">b") != 10:
        raise ValueError("%s is not a compound" % path)
    reader.text()
    return reader.payload(10)


# Written values are (tag id, payload) pairs; a compound's payload maps names to such pairs.


def write_nbt(root):
    out = bytearray()

    def put(fmt, *values):
        out.extend(struct.pack(fmt, *values))

    def text(value):
        raw = value.encode("utf-8")
        put(">H", len(raw))
        out.extend(raw)

    def payload(kind, value):
        if kind in SCALARS:
            put(SCALARS[kind], value)
        elif kind == 8:
            text(value)
        elif kind == 9:
            inner, items = value
            put(">bi", inner, len(items))
            for item in items:
                payload(inner, item)
        elif kind == 10:
            for name, (child, child_value) in value.items():
                put(">b", child)
                text(name)
                payload(child, child_value)
            put(">b", 0)
        else:
            raise ValueError("unsupported NBT tag %d" % kind)

    put(">b", 10)
    text("")
    payload(10, root)
    return gzip.compress(bytes(out), mtime=0)


def string(value):
    return (8, value)


def integer(value):
    return (3, value)


def short(value):
    return (2, value)


def compound(fields):
    return (10, fields)


def compound_list(items):
    return (9, (10, items))


def int_list(values):
    return (9, (3, list(values)))


# ---------------------------------------------------------------- block mapping

# A rule takes the upstream block's states and returns (1.12.2 name, 1.12.2 states).


def fixed(name, **state):
    return lambda props: (name, dict(state))


def copied(name, *keys, **state):
    """The block with the listed upstream states carried over, where upstream has them."""

    def rule(props):
        result = dict(state)
        result.update({key: props[key] for key in keys if key in props})
        return name, result

    return rule


def slab(single, double, variant, **double_state):
    def rule(props):
        kind = props.get("type", "bottom")
        if kind == "double":
            return double, dict(double_state, variant=variant)
        return single, {"variant": variant, "half": kind}

    return rule


def pot(contents):
    return fixed("minecraft:flower_pot", contents=contents, legacy_data="0")


def glass(color):
    return fixed("minecraft:stained_glass", color=color)


def pane(color):
    return copied("minecraft:stained_glass_pane", *SIDES, color=color)


def mossy_wall(props):
    """1.12.2 walls keep a boolean per side, so a side is on when upstream's side is not 'none'."""
    sides = {side: "false" if props.get(side, "none") == "none" else "true" for side in SIDES}
    return "minecraft:cobblestone_wall", dict(
        sides, up=props.get("up", "true"), variant="mossy_cobblestone"
    )


LEAVES = fixed("minecraft:leaves", variant="jungle", check_decay="false", decayable="false")
TRAPDOOR = copied("minecraft:trapdoor", "facing", "half", "open")
IRON_TRAPDOOR = copied("minecraft:iron_trapdoor", "facing", "half", "open")
END_ROD_UP = fixed("minecraft:end_rod", facing="up")
GLOWSTONE = fixed("minecraft:glowstone")
ACACIA_FENCE = fixed("minecraft:acacia_fence", **NO_SIDES)
NETHER_FENCE = fixed("minecraft:nether_brick_fence", **NO_SIDES)
IRON_BARS = fixed("minecraft:iron_bars", **NO_SIDES)


def shelf(props):
    """A shelf keeps its facing and is always empty; its books are never templated."""
    state = {"facing": props["facing"]}
    state.update({"slot_%d_occupied" % slot: "false" for slot in range(6)})
    return SHELF, state


# Shared by every library: 1.12.2 has the same block, or the closest one it has.
SHARED = {
    "air": fixed("minecraft:air"),
    "orange_candle": fixed("minecraft:air"),
    "black_candle": fixed("minecraft:air"),
    "purple_candle": fixed("minecraft:air"),
    "cave_vines": fixed("minecraft:air"),
    "cave_vines_plant": fixed("minecraft:air"),
    "sculk_vein": fixed("minecraft:air"),
    "bookshelf": fixed("minecraft:bookshelf"),
    "cobweb": fixed("minecraft:web"),
    "sand": fixed("minecraft:sand"),
    "gravel": fixed("minecraft:gravel"),
    "lapis_block": fixed("minecraft:lapis_block"),
    "cobblestone": fixed("minecraft:cobblestone"),
    "mossy_cobblestone": fixed("minecraft:mossy_cobblestone"),
    "end_stone": fixed("minecraft:end_stone"),
    "end_stone_bricks": fixed("minecraft:end_bricks"),
    "terracotta": fixed("minecraft:hardened_clay"),
    "blue_terracotta": fixed("minecraft:stained_hardened_clay", color="blue"),
    "oxidized_copper": fixed("minecraft:prismarine"),
    "pearlescent_froglight": fixed("minecraft:sea_lantern"),
    "spawner": fixed("minecraft:mob_spawner"),
    "chiseled_bookshelf": shelf,
    "stripped_oak_wood": fixed("minecraft:planks", variant="oak"),
    "stripped_birch_wood": fixed("minecraft:planks", variant="birch"),
    "stripped_dark_oak_wood": fixed("minecraft:planks", variant="dark_oak"),
    "acacia_planks": fixed("minecraft:planks", variant="acacia"),
    "birch_planks": fixed("minecraft:planks", variant="birch"),
    "spruce_planks": fixed("minecraft:planks", variant="spruce"),
    "acacia_slab": slab("minecraft:wooden_slab", "minecraft:double_wooden_slab", "acacia"),
    "birch_slab": slab("minecraft:wooden_slab", "minecraft:double_wooden_slab", "birch"),
    "spruce_slab": slab("minecraft:wooden_slab", "minecraft:double_wooden_slab", "spruce"),
    "birch_stairs": copied("minecraft:birch_stairs", *STAIRS),
    "smooth_sandstone": fixed("minecraft:sandstone", type="smooth_sandstone"),
    "smooth_sandstone_stairs": copied("minecraft:sandstone_stairs", *STAIRS),
    "smooth_sandstone_slab": slab(
        "minecraft:stone_slab", "minecraft:double_stone_slab", "sandstone", seamless="false"
    ),
    "cobblestone_slab": slab(
        "minecraft:stone_slab", "minecraft:double_stone_slab", "cobblestone", seamless="false"
    ),
    "mossy_cobblestone_slab": slab(
        "minecraft:stone_slab", "minecraft:double_stone_slab", "cobblestone", seamless="false"
    ),
    "end_stone_brick_slab": slab(
        "minecraft:stone_slab", "minecraft:double_stone_slab", "sandstone", seamless="false"
    ),
    "purpur_slab": slab("minecraft:purpur_slab", "minecraft:purpur_double_slab", "default"),
    "purpur_pillar": copied("minecraft:purpur_pillar", "axis"),
    "purpur_stairs": copied("minecraft:purpur_stairs", *STAIRS),
    "chorus_plant": copied("minecraft:chorus_plant", *SIDES, "up", "down"),
    "vine": copied("minecraft:vine", *SIDES, "up"),
    "ladder": copied("minecraft:ladder", "facing"),
    "end_rod": copied("minecraft:end_rod", "facing"),
    "oak_fence_gate": copied("minecraft:fence_gate", *GATE),
    "acacia_fence_gate": copied("minecraft:acacia_fence_gate", *GATE),
    "spruce_fence_gate": copied("minecraft:spruce_fence_gate", *GATE),
    "acacia_trapdoor": TRAPDOOR,
    "birch_trapdoor": TRAPDOOR,
    "spruce_trapdoor": TRAPDOOR,
    "crimson_trapdoor": TRAPDOOR,
    "bamboo_trapdoor": TRAPDOOR,
    "waxed_oxidized_copper_trapdoor": IRON_TRAPDOOR,
    "lightning_rod": IRON_BARS,
    "chain": IRON_BARS,
    "azalea_leaves": LEAVES,
    "flowering_azalea_leaves": LEAVES,
    "decorated_pot": pot("empty"),
    "potted_flowering_azalea_bush": pot("empty"),
    "potted_cactus": pot("cactus"),
    "blue_stained_glass": glass("blue"),
    "green_stained_glass": glass("green"),
    "magenta_stained_glass": glass("magenta"),
    "blue_stained_glass_pane": pane("blue"),
    "green_stained_glass_pane": pane("green"),
    "black_stained_glass_pane": pane("black"),
}

# Each biome's own swaps, checked before the shared mapping.
THEMED = {
    "desert": {
        "lantern": GLOWSTONE,
        "brick_wall": ACACIA_FENCE,
        "granite_wall": ACACIA_FENCE,
        "mud_brick_wall": ACACIA_FENCE,
        "red_sandstone_wall": ACACIA_FENCE,
        "mud_brick_slab": slab(
            "minecraft:stone_slab2",
            "minecraft:double_stone_slab2",
            "red_sandstone",
            seamless="false",
        ),
        "potted_flowering_azalea_bush": pot("dead_bush"),
        "oxidized_copper": fixed("minecraft:stained_hardened_clay", color="cyan"),
    },
    "jungle": {
        "lantern": GLOWSTONE,
        "crimson_planks": fixed("minecraft:planks", variant="jungle"),
        "stripped_crimson_hyphae": fixed("minecraft:planks", variant="jungle"),
        "crimson_slab": slab("minecraft:wooden_slab", "minecraft:double_wooden_slab", "jungle"),
        "crimson_stairs": copied("minecraft:jungle_stairs", *STAIRS),
        "polished_blackstone_bricks": fixed("minecraft:stonebrick", variant="mossy_stonebrick"),
        "mud_brick_wall": mossy_wall,
        "stone_brick_wall": mossy_wall,
        "mossy_stone_brick_wall": mossy_wall,
        "tuff_brick_wall": mossy_wall,
    },
    "end": {
        "lantern": END_ROD_UP,
        "soul_lantern": END_ROD_UP,
        "chain": END_ROD_UP,
        "tinted_glass": glass("purple"),
        "sculk": fixed("minecraft:obsidian"),
        "amethyst_block": fixed("minecraft:purpur_block"),
        "deepslate_bricks": fixed("minecraft:end_bricks"),
        "deepslate_brick_slab": slab(
            "minecraft:purpur_slab", "minecraft:purpur_double_slab", "default"
        ),
        "deepslate_brick_wall": NETHER_FENCE,
        "polished_blackstone_brick_wall": NETHER_FENCE,
        "oak_fence_gate": NETHER_FENCE,
        "bamboo_fence_gate": NETHER_FENCE,
        "crimson_stairs": copied("minecraft:purpur_stairs", *STAIRS),
    },
}


def convert_block(biome, name, props):
    rule = THEMED[biome].get(name) or SHARED.get(name)
    if rule is None:
        raise ConversionError("no mapping for block minecraft:%s in the %s library" % (name, biome))
    return rule(props)


# ---------------------------------------------------------------- conversion


def dropped_posts(biome, names):
    """The End's wall posts next to a fence gate, and its middle post, are dropped."""
    if biome != "end":
        return set()
    dropped = {END_MIDDLE_POST}
    for (x, y, z), name in names.items():
        if name.endswith("_fence_gate"):
            for dx, dy, dz in NEIGHBOURS:
                near = (x + dx, y + dy, z + dz)
                if names.get(near, "").endswith("_wall"):
                    dropped.add(near)
    return dropped


def tile_entity(biome, name, state):
    if name == "minecraft:mob_spawner":
        mob = SPAWNER_MOBS[biome]
        return compound(
            {
                "id": string("minecraft:mob_spawner"),
                "SpawnData": compound({"id": string(mob)}),
                "SpawnPotentials": compound_list(
                    [{"Entity": compound({"id": string(mob)}), "Weight": integer(1)}]
                ),
                "SpawnCount": short(4),
                "SpawnRange": short(4),
                "Delay": short(20),
                "MinSpawnDelay": short(200),
                "MaxSpawnDelay": short(800),
                "MaxNearbyEntities": short(6),
                "RequiredPlayerRange": short(16),
            }
        )
    if name == SHELF:
        return compound({"id": string(SHELF)})
    if name == "minecraft:flower_pot" and state.get("contents") in POT_ITEMS:
        return compound(
            {
                "id": string("minecraft:flower_pot"),
                "Item": string(POT_ITEMS[state["contents"]]),
                "Data": integer(0),
            }
        )
    return None


def has_solid_top(name, state):
    if name in SOLID_TOP_BLOCKS:
        return True
    return name in SLABS and state.get("half") == "top"


def fix_pot_support(cells):
    """Makes every block under a flower pot one that holds the pot in 1.12.2.

    A bottom slab takes its top half, which has the same look as a slab on the ground. An empty
    pot under a pot (upstream's decorated pot) becomes terracotta. Any other block is an error, so
    a new library cannot ship a pot that pops off.
    """
    for pos in sorted(cells):
        name, state = cells[pos]
        if name != FLOWER_POT:
            continue
        below = (pos[0], pos[1] - 1, pos[2])
        if below not in cells:
            raise ConversionError("the flower pot at %s has no block under it" % (pos,))
        under_name, under_state = cells[below]
        if under_name == FLOWER_POT:
            if under_state.get("contents") != "empty":
                raise ConversionError("a flower pot at %s stands on a pot with contents" % (pos,))
            cells[below] = ("minecraft:hardened_clay", {})
        elif under_name in SLABS and under_state.get("half") == "bottom":
            cells[below] = (under_name, dict(under_state, half="top"))
        elif not has_solid_top(under_name, under_state):
            raise ConversionError(
                "the flower pot at %s stands on %s, which has no solid top in 1.12.2: add a swap"
                % (pos, under_name)
            )


def convert_library(biome, path):
    root = read_nbt(path)
    upstream_palette = root["palette"]
    states = []
    for entry in upstream_palette:
        name = entry["Name"].split(":", 1)[1]
        props = entry.get("Properties", {})
        states.append((name, convert_block(biome, name, props)))
    names = {
        tuple(block["pos"]): states[block["state"]][0] for block in root["blocks"]
    }
    dropped = dropped_posts(biome, names)

    palette = []
    index = {}

    def palette_id(name, state):
        key = (name, tuple(sorted(state.items())))
        if key not in index:
            index[key] = len(palette)
            palette.append((name, state))
        return index[key]

    cells = {}
    for block in root["blocks"]:
        pos = tuple(block["pos"])
        _, (new_name, state) = states[block["state"]]
        if pos in dropped:
            new_name, state = "minecraft:air", {}
        cells[pos] = (new_name, state)
    fix_pot_support(cells)

    blocks = []
    for block in root["blocks"]:
        pos = tuple(block["pos"])
        new_name, state = cells[pos]
        entry = {"pos": int_list(pos), "state": integer(palette_id(new_name, state))}
        nbt = tile_entity(biome, new_name, state)
        if nbt is not None:
            entry["nbt"] = nbt
        blocks.append(entry)

    palette_nodes = []
    for name, state in palette:
        node = {"Name": string(name)}
        if state:
            node["Properties"] = compound({key: string(value) for key, value in state.items()})
        palette_nodes.append(node)

    return {
        "size": int_list(root["size"]),
        "DataVersion": integer(DATA_VERSION),
        "palette": compound_list(palette_nodes),
        "blocks": compound_list(blocks),
        "entities": compound_list([]),
    }


def main(argv):
    if len(argv) not in (2, 3):
        print(__doc__.split("\n\n")[0], file=sys.stderr)
        return 2
    source_dir = argv[1]
    repo = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    target_dir = argv[2] if len(argv) == 3 else os.path.join(
        repo, "src", "main", "resources", "assets", "immersiveenchanting", "structures"
    )
    outputs = {}
    try:
        for biome in LIBRARIES:
            name = "ancient_library_%s.nbt" % biome
            outputs[name] = write_nbt(convert_library(biome, os.path.join(source_dir, name)))
    except ConversionError as error:
        print("error: %s" % error, file=sys.stderr)
        return 1
    os.makedirs(target_dir, exist_ok=True)
    for name, data in outputs.items():
        with open(os.path.join(target_dir, name), "wb") as target:
            target.write(data)
        print("wrote %s" % name)
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
