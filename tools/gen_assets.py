"""Writes the mod's models, blockstates, loot tables, recipes, tags and Ponder schematics, and draws its
textures.

Run from the repository root: python tools/gen_assets.py
"""
import gzip
import json
import os
import struct

from PIL import Image

ID = 'create_astral_link'
RES = 'src/main/resources'
A = f'{RES}/assets/{ID}'
D = f'{RES}/data/{ID}'
BLOCKS = ['oxygen_ventilator', 'oxygen_charger', 'water_separator']
CASING = 'create:block/copper_casing'


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


# ---- textures: the 16x16 front of each machine, one character per pixel
PALETTE = {
    '.': (58, 48, 44), 'c': (196, 112, 78), 'C': (226, 148, 108), 'd': (140, 74, 54),
    'k': (34, 30, 30), 'g': (120, 124, 130), 'G': (176, 182, 190), 'w': (232, 240, 248),
    'b': (86, 156, 224), 'B': (150, 206, 248), 'o': (170, 226, 250),
}
FRONTS = {
    'oxygen_ventilator': [
        'CCCCCCCCCCCCCCCC',
        'CddddddddddddddC',
        'Cdkkkkkkkkkkkkdc',
        'CdkGGkkkkkkggkdc',
        'CdkGGGkkkkgggkdc',
        'CdkkGGGkkgggkkdc',
        'CdkkkGGggggkkkdc',
        'CdkkkkgwwgkkkkdC',
        'CdkkkkgwwgkkkkdC',
        'CdkkkggggGGkkkdc',
        'CdkkgggkkGGGkkdc',
        'CdkgggkkkkGGGkdc',
        'CdkggkkkkkkGGkdc',
        'Cdkkkkkkkkkkkkdc',
        'Cddddddddddddddc',
        'Cccccccccccccccc',
    ],
    'oxygen_charger': [
        'CCCCCCCCCCCCCCCC',
        'CddddddddddddddC',
        'Cd............dc',
        'Cd.gggggggggg.dc',
        'Cd.gkkkkkkkkg.dc',
        'Cd.gkkkkkkkkg.dc',
        'Cd.gkkkoBkkkg.dc',
        'Cd.gkkoBbbkkg.dC',
        'Cd.gkkBbbbkkg.dC',
        'Cd.gkkkbbkkkg.dc',
        'Cd.gkkkkkkkkg.dc',
        'Cd.gkkkkkkkkg.dc',
        'Cd.gggggggggg.dc',
        'Cd............dc',
        'Cddddddddddddddc',
        'Cccccccccccccccc',
    ],
    'water_separator': [
        'CCCCCCCCCCCCCCCC',
        'CddddddddddddddC',
        'Cd............dc',
        'Cd.....GG.....dc',
        'Cd....GkkG....dc',
        'Cd...GkbbkG...dc',
        'Cd..GkbBBbkG..dc',
        'Cd..GkbBBbkG..dC',
        'Cd..GkbbbbkG..dC',
        'Cd..GkbbbbkG..dc',
        'Cd...GkbbkG...dc',
        'Cd....GkkG....dc',
        'Cd.....GG.....dc',
        'Cd............dc',
        'Cddddddddddddddc',
        'Cccccccccccccccc',
    ],
}
for name, rows in FRONTS.items():
    image = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            image.putpixel((x, y), PALETTE[ch] + (255,))
    path = f'{A}/textures/block/{name}_front.png'
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path)


# ---- models: a casing body between two flanges, front to the north, tank to the south
def box(frm, to, textures):
    return {'from': frm, 'to': to, 'faces': {face: {'texture': tex} for face, tex in textures.items()}}


SIDES = ('east', 'west', 'up', 'down')
for name in BLOCKS:
    model = f'{ID}:block/{name}'
    write(f'{A}/models/block/{name}.json', {
        'parent': 'minecraft:block/block',
        'textures': {'casing': CASING, 'front': f'{ID}:block/{name}_front', 'particle': CASING},
        'elements': [
            box([0, 0, 0], [16, 16, 2], {'north': '#front', 'south': '#casing', **{s: '#casing' for s in SIDES}}),
            box([2, 2, 2], [14, 14, 14], {s: '#casing' for s in SIDES}),
            box([0, 0, 14], [16, 16, 16], {'north': '#casing', 'south': '#casing', **{s: '#casing' for s in SIDES}}),
        ],
    })
    write(f'{A}/models/item/{name}.json', {'parent': model})
    rotations = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270},
                 'up': {'x': 270}, 'down': {'x': 90}}
    write(f'{A}/blockstates/{name}.json', {'variants': {
        f'facing={facing}': {'model': model, **rotation} for facing, rotation in rotations.items()}})
    write(f'{D}/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{
        'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{ID}:{name}'}],
        'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})


# ---- recipes: the charger and the separator need steel, the ventilator desh (as in Ad Astra)
def shaped(name, top, plate, bottom):
    write(f'{D}/recipe/{name}.json', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc',
        'pattern': [' T ', 'PCP', ' B '],
        'key': {'T': {'item': top}, 'P': {'tag': plate}, 'C': {'item': 'create:copper_casing'},
                'B': {'item': bottom}},
        'result': {'id': f'{ID}:{name}', 'count': 1}})


shaped('oxygen_ventilator', 'create:propeller', 'ad_astra:desh_plates', 'ad_astra:oxygen_gear')
shaped('oxygen_charger', 'ad_astra:gas_tank', 'ad_astra:steel_plates', 'create:fluid_pipe')
shaped('water_separator', 'create:whisk', 'ad_astra:steel_plates', 'create:mechanical_pump')

# ---- tags
values = {'replace': False, 'values': [f'{ID}:{name}' for name in BLOCKS]}
write(f'{RES}/data/minecraft/tags/block/mineable/pickaxe.json', values)
write(f'{RES}/data/create/tags/block/wrench_pickup.json', values)


# ---- ponder schematics (layout shared with OxygenPonder.java): a 5x5 plate, the tank at (3, 1, 2), the
# machine on its west face, a shaft and a motor to the north of the machine
def nbt_str(text):
    data = text.encode()
    return struct.pack('>H', len(data)) + data


def tag(type_id, name, payload):
    return bytes([type_id]) + nbt_str(name) + payload


def t_int(name, value):
    return tag(3, name, struct.pack('>i', value))


def t_str(name, value):
    return tag(8, name, nbt_str(value))


def t_comp(name, body):
    return tag(10, name, body + b'\0')


def t_list(name, type_id, items):
    return tag(9, name, bytes([type_id]) + struct.pack('>i', len(items)) + b''.join(items))


def ints(values):
    return [struct.pack('>i', v) for v in values]


for name in BLOCKS:
    palette = [
        ('minecraft:white_concrete', {}),
        ('create:fluid_tank', {'top': 'true', 'bottom': 'true', 'shape': 'window'}),
        (f'{ID}:{name}', {'facing': 'west', 'axis_along_first': 'false'}),
        ('create:shaft', {'axis': 'z', 'waterlogged': 'false'}),
        ('create:creative_motor', {'facing': 'south'}),
    ]
    blocks = [((x, 0, z), 0) for x in range(5) for z in range(5)]
    blocks += [((3, 1, 2), 1), ((2, 1, 2), 2), ((2, 1, 1), 3), ((2, 1, 0), 4)]
    palette_tags = [
        t_str('Name', block) + (t_comp('Properties', b''.join(t_str(k, v) for k, v in props.items())) if props else b'')
        + b'\0' for block, props in palette]
    block_tags = [t_list('pos', 3, ints(pos)) + t_int('state', state) + b'\0' for pos, state in blocks]
    root = t_comp('', t_int('DataVersion', 3955) + t_list('size', 3, ints((5, 3, 5)))
                  + t_list('palette', 10, palette_tags) + t_list('blocks', 10, block_tags)
                  + t_list('entities', 0, []))
    path = f'{A}/ponder/{name}.nbt'
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(gzip.compress(root, mtime=0))
