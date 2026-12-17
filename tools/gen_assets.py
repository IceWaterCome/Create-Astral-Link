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
write(f'{RES}/data/create/tags/block/wrench_pickup.json', values)

# ==== coke oven and blast furnace ====
BRICKS = {'coke_oven': 'coke_oven_bricks', 'blast_furnace': 'blast_bricks'}
STONE_BLOCKS = ['coke_oven_bricks', 'coke_oven', 'blast_bricks', 'blast_furnace', 'blast_furnace_blower',
                'coal_coke_block']


def noise(x, y, seed):
    """A repeatable pseudo-random number from 0 to 1 for a pixel."""
    n = (x * 374761393 + y * 668265263 + seed * 1274126177) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1103515245) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFF) / 255


def shade(color, factor):
    return tuple(max(0, min(255, round(c * factor))) for c in color)


def bricks(base, mortar, seed):
    """Rows of 8x3 bricks with one pixel of mortar, every other row shifted by half a brick."""
    image = Image.new('RGBA', (16, 16))
    for y in range(16):
        row = y // 4
        for x in range(16):
            column = (x + (4 if row % 2 else 0)) % 16
            if y % 4 == 3 or column % 8 == 7:
                color = shade(mortar, 0.9 + 0.2 * noise(x, y, seed))
            else:
                brick = row * 2 + column // 8
                color = shade(base, 0.82 + 0.22 * noise(brick, 7, seed) + 0.1 * noise(x, y, seed)
                              + (0.06 if y % 4 == 0 else 0))
            image.putpixel((x, y), color + (255,))
    return image


def with_door(image, frame, lit, seed):
    """Cuts an arched fire door into a brick texture."""
    image = image.copy()
    for y in range(5, 14):
        for x in range(4, 12):
            if y == 5 and x in (4, 11):
                continue
            edge = x in (4, 11) or y in (5, 13) or (y == 6 and x in (5, 10))
            if edge:
                color = shade(frame, 0.9 + 0.2 * noise(x, y, seed))
            elif lit:
                heat = (y - 6) / 7
                color = (255, round(120 + 110 * heat * noise(x, y, seed + 1)), round(30 + 60 * heat * noise(x, y, seed)))
                if y >= 11 and noise(x, y, seed + 2) > 0.5:
                    color = (255, 236, 150)
            else:
                color = shade((26, 22, 22), 0.8 + 0.6 * noise(x, y, seed))
                if y >= 11 and noise(x, y, seed + 2) > 0.55:
                    color = (52, 46, 44)
            image.putpixel((x, y), color + (255,))
    return image


def save(image, name):
    path = f'{A}/textures/{name}.png'
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path)


# ---- connected textures (Create's 8x8 omnidirectional sheet, as in create-pneumatic-link)
def framed(image, frame, top=False, bottom=False, left=False, right=False, corners=False):
    """A brick tile with a frame line on the given edges, or only frame dots in the four corners."""
    image = image.copy()
    for i in range(16):
        for edge, pos in ((top, (i, 0)), (bottom, (i, 15)), (left, (0, i)), (right, (15, i))):
            if edge:
                image.putpixel(pos, shade(frame, 0.9 + 0.2 * noise(pos[0], pos[1], 9)) + (255,))
    if corners:
        for pos in ((0, 0), (15, 0), (0, 15), (15, 15)):
            image.putpixel(pos, frame + (255,))
    return image


def omni_index(up, down, left, right, tl, tr, bl, br):
    """Create's AllCTTypes.OMNIDIRECTIONAL.getTextureIndex."""
    x = y = 0
    borders = (not up) + (not down) + (not left) + (not right)
    if up:
        x += 1
    if down:
        x += 2
    if left:
        y += 1
    if right:
        y += 2
    if borders == 0:
        if tr:
            x += 1
        if tl:
            x += 2
        if br:
            y += 2
        if bl:
            y += 1
    if borders == 1:
        if not right and (tl or bl):
            y = 4
            x = -1 + (1 if bl else 0) + (2 if tl else 0)
        if not left and (tr or br):
            y = 5
            x = -1 + (1 if br else 0) + (2 if tr else 0)
        if not down and (tl or tr):
            y = 6
            x = -1 + (1 if tl else 0) + (2 if tr else 0)
        if not up and (bl or br):
            y = 7
            x = -1 + (1 if bl else 0) + (2 if br else 0)
    if borders == 2 and ((up and left and tl) or (down and left and bl)
                         or (up and right and tr) or (down and right and br)):
        x += 3
    return x + 8 * y


def connected(plain, frame):
    """The single (framed) tile of a brick texture and its sheet of connected tiles."""
    single = framed(plain, frame, True, True, True, True)
    horizontal = framed(plain, frame, top=True, bottom=True)
    vertical = framed(plain, frame, left=True, right=True)
    inner = framed(plain, frame, corners=True)
    sheet = Image.new('RGBA', (128, 128))
    for bits in range(256):
        up, down, left, right, tl, tr, bl, br = [bool(bits >> i & 1) for i in range(8)]
        tile = Image.new('RGBA', (16, 16))
        # each 8x8 quarter comes from the source tile that fits its corner
        for qx, qy, v, h, d in ((0, 0, up, left, tl), (1, 0, up, right, tr), (0, 1, down, left, bl),
                                (1, 1, down, right, br)):
            source = single if not v and not h else horizontal if not v else vertical if not h \
                else inner if not d else plain
            box = (qx * 8, qy * 8, qx * 8 + 8, qy * 8 + 8)
            tile.paste(source.crop(box), box)
        index = omni_index(up, down, left, right, tl, tr, bl, br)
        sheet.paste(tile, (index % 8 * 16, index // 8 * 16))
    return single, sheet


def with_blower(image, seed):
    """Stamps a round air intake with a grille onto a brick texture."""
    image = image.copy()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 3.2:
                color = (150, 154, 158) if d < 1.6 else shade((30, 28, 30), 0.8 + 0.5 * noise(x, y, seed))
                if d >= 1.6 and (x in (7, 8) or y in (7, 8)):
                    color = (96, 100, 104)
            elif d < 4.6:
                color = shade((150, 154, 158), 0.85 + 0.25 * noise(x, y, seed))
            elif d < 5.5:
                color = shade((88, 92, 96), 0.9 + 0.2 * noise(x, y, seed))
            else:
                continue
            image.putpixel((x, y), color + (255,))
    return image


coke_bricks = bricks((184, 156, 112), (122, 104, 78), 1)
blast_bricks = bricks((98, 58, 50), (46, 32, 30), 2)
for plain, frame, name in ((coke_bricks, (92, 76, 54), 'coke_oven_bricks'), (blast_bricks, (30, 20, 20), 'blast_bricks')):
    single, sheet = connected(plain, frame)
    save(single, f'block/{name}')
    save(sheet, f'block/{name}_connected')
# the fronts carry no frame: they always sit inside a wall
save(with_door(coke_bricks, (96, 84, 70), False, 3), 'block/coke_oven_front')
save(with_door(coke_bricks, (96, 84, 70), True, 3), 'block/coke_oven_front_on')
save(with_door(blast_bricks, (130, 134, 140), False, 4), 'block/blast_furnace_front')
save(with_door(blast_bricks, (130, 134, 140), True, 4), 'block/blast_furnace_front_on')
save(with_blower(blast_bricks, 10), 'block/blast_furnace_blower_front')

# coal coke: a porous grey block, and a lump cut out of the same pattern
coke = Image.new('RGBA', (16, 16))
for y in range(16):
    for x in range(16):
        value = 0.55 + 0.5 * noise(x // 2, y // 2, 5) + 0.25 * noise(x, y, 6)
        color = shade((84, 86, 92), value)
        if noise(x, y, 7) > 0.88:
            color = (30, 30, 34)
        elif noise(x, y, 8) > 0.93:
            color = (158, 162, 170)
        coke.putpixel((x, y), color + (255,))
save(coke, 'block/coal_coke_block')
LUMP = [
    '................',
    '................',
    '......####......',
    '....########....',
    '...##########...',
    '..############..',
    '..#############.',
    '.##############.',
    '.##############.',
    '.#############..',
    '..############..',
    '..###########...',
    '...#########....',
    '....######......',
    '................',
    '................',
]
lump = Image.new('RGBA', (16, 16))
for y, row in enumerate(LUMP):
    for x, ch in enumerate(row):
        if ch == '#':
            outline = (y == 0 or LUMP[y - 1][x] == '.' or LUMP[y + 1][x] == '.'
                       or x == 0 or row[x - 1] == '.' or x == 15 or row[x + 1] == '.')
            pixel = coke.getpixel((x, y))[:3]
            lump.putpixel((x, y), (shade(pixel, 0.55) if outline else pixel) + (255,))
save(lump, 'item/coal_coke')

# coal coke dust and refractory mortar: a small heap, grey for the dust and clay-coloured for the mortar
HEAP = [
    '................',
    '................',
    '................',
    '................',
    '................',
    '.......##.......',
    '......####......',
    '.....######.....',
    '....########....',
    '...##########...',
    '..############..',
    '.##############.',
    '.##############.',
    '..############..',
    '................',
    '................',
]
for name, base, seed in (('coal_coke_dust', (92, 94, 100), 11), ('refractory_mortar', (150, 132, 118), 12)):
    heap = Image.new('RGBA', (16, 16))
    for y, row in enumerate(HEAP):
        for x, ch in enumerate(row):
            if ch == '#':
                outline = HEAP[y - 1][x] == '.' or HEAP[y + 1][x] == '.' or row[x - 1] == '.' or row[x + 1] == '.'
                color = shade(base, (0.6 if outline else 0.85) + 0.3 * noise(x, y, seed))
                if not outline and noise(x, y, seed + 1) > 0.85:
                    color = shade(base, 1.35)
                heap.putpixel((x, y), color + (255,))
    save(heap, f'item/{name}')
    write(f'{A}/models/item/{name}.json', {'parent': 'minecraft:item/generated',
                                           'textures': {'layer0': f'{ID}:item/{name}'}})

def cube(name, textures, parent='minecraft:block/cube_all'):
    write(f'{A}/models/block/{name}.json', {'parent': parent, 'textures': textures})


def simple_block(name):
    write(f'{A}/blockstates/{name}.json', {'variants': {'': {'model': f'{ID}:block/{name}'}}})
    write(f'{A}/models/item/{name}.json', {'parent': f'{ID}:block/{name}'})


for name in ('coke_oven_bricks', 'blast_bricks', 'coal_coke_block'):
    cube(name, {'all': f'{ID}:block/{name}'})
    simple_block(name)
for name, brick in BRICKS.items():
    for suffix in ('', '_on'):
        cube(name + suffix, {'top': f'{ID}:block/{brick}', 'side': f'{ID}:block/{brick}',
                             'front': f'{ID}:block/{name}_front{suffix}'}, 'minecraft:block/orientable')
    rotations = {'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270}}
    write(f'{A}/blockstates/{name}.json', {'variants': {
        f'facing={facing},lit={lit}': {'model': f'{ID}:block/{name}' + ('_on' if lit == 'true' else ''), **rotation}
        for facing, rotation in rotations.items() for lit in ('false', 'true')}})
    write(f'{A}/models/item/{name}.json', {'parent': f'{ID}:block/{name}'})
# the blower: bricks all round, the intake with the shaft on the side it faces
cube('blast_furnace_blower', {'top': f'{ID}:block/blast_bricks', 'side': f'{ID}:block/blast_bricks',
                              'front': f'{ID}:block/blast_furnace_blower_front'}, 'minecraft:block/orientable')
write(f'{A}/blockstates/blast_furnace_blower.json', {'variants': {
    f'facing={facing}': {'model': f'{ID}:block/blast_furnace_blower', **rotation} for facing, rotation in {
        'north': {}, 'east': {'y': 90}, 'south': {'y': 180}, 'west': {'y': 270},
        'up': {'x': 270}, 'down': {'x': 90}}.items()}})
write(f'{A}/models/item/blast_furnace_blower.json', {'parent': f'{ID}:block/blast_furnace_blower'})
for name in STONE_BLOCKS:
    write(f'{D}/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{
        'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{ID}:{name}'}],
        'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
write(f'{A}/models/item/coal_coke.json', {'parent': 'minecraft:item/generated',
                                          'textures': {'layer0': f'{ID}:item/coal_coke'}})
# creosote: the bucket is NeoForge's fluid container model, the block only needs a particle texture
write(f'{A}/models/item/creosote_bucket.json', {'parent': 'neoforge:item/bucket', 'loader': 'neoforge:fluid_container',
                                                'fluid': f'{ID}:creosote'})
write(f'{A}/models/block/creosote.json', {'textures': {'particle': 'minecraft:block/water_still'}})
write(f'{A}/blockstates/creosote.json', {'variants': {'': {'model': f'{ID}:block/creosote'}}})


# ---- crafting
def crafting(name, pattern, key, count=1, result=None):
    write(f'{D}/recipe/{name}.json', {
        'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': pattern,
        'key': {k: ({'tag': v[1:]} if v.startswith('#') else {'item': v}) for k, v in key.items()},
        'result': {'id': result or f'{ID}:{name}', 'count': count}})


crafting('coke_oven_bricks', ['CBC', 'BSB', 'CBC'],
         {'C': 'minecraft:clay_ball', 'B': 'minecraft:brick', 'S': '#c:sandstone/blocks'}, 4)
# Blast bricks need nothing from the Nether: coal coke is crushed, mixed into mortar, and that is crafted
crafting('blast_bricks', ['DBD', 'BMB', 'DBD'],
         {'D': 'minecraft:deepslate_bricks', 'B': 'minecraft:brick', 'M': f'{ID}:refractory_mortar'}, 4)
write(f'{D}/recipe/crushing/coal_coke.json', {
    'type': 'create:crushing', 'ingredients': [{'tag': 'c:coal_coke'}], 'processing_time': 150,
    'results': [{'id': f'{ID}:coal_coke_dust'}, {'chance': 0.25, 'id': f'{ID}:coal_coke_dust'}]})
write(f'{D}/recipe/milling/coal_coke.json', {
    'type': 'create:milling', 'ingredients': [{'tag': 'c:coal_coke'}], 'processing_time': 150,
    'results': [{'id': f'{ID}:coal_coke_dust'}]})
write(f'{D}/recipe/mixing/refractory_mortar.json', {
    'type': 'create:mixing',
    'ingredients': [{'tag': 'c:dusts/coal_coke'}, {'tag': 'c:dusts/coal_coke'},
                    {'item': 'minecraft:clay_ball'}, {'item': 'minecraft:clay_ball'},
                    {'type': 'neoforge:single', 'amount': 250, 'fluid': 'minecraft:water'}],
    'results': [{'count': 2, 'id': f'{ID}:refractory_mortar'}]})
crafting('coke_oven', ['BBB', 'BFB', 'BBB'], {'B': f'{ID}:coke_oven_bricks', 'F': 'minecraft:furnace'})
crafting('blast_furnace', ['BBB', 'BFB', 'BBB'], {'B': f'{ID}:blast_bricks', 'F': 'minecraft:blast_furnace'})
crafting('blast_furnace_blower', [' P ', 'BAB', ' S '],
         {'P': 'create:propeller', 'B': f'{ID}:blast_bricks', 'A': 'create:andesite_casing', 'S': 'create:shaft'})
crafting('coal_coke_block', ['CCC', 'CCC', 'CCC'], {'C': '#c:coal_coke'})
write(f'{D}/recipe/coal_coke_from_block.json', {
    'type': 'minecraft:crafting_shapeless', 'category': 'misc',
    'ingredients': [{'tag': 'c:storage_blocks/coal_coke'}], 'result': {'id': f'{ID}:coal_coke', 'count': 9}})


# ---- oven recipes (times in ticks)
def oven(kind, name, ingredients, result, time, fluid=0):
    recipe = {
        'type': f'{ID}:{kind}',
        'ingredients': [({'tag': i[1:]} if i.startswith('#') else {'item': i}) for i in ingredients],
        'result': {'id': result, 'count': 1}, 'time': time}
    if fluid:
        recipe['fluid'] = {'id': f'{ID}:creosote', 'amount': fluid}
    write(f'{D}/recipe/{kind}/{name}.json', recipe)


oven('coke_oven', 'coal_coke', ['minecraft:coal'], f'{ID}:coal_coke', 400, 250)
oven('coke_oven', 'coal_coke_block', ['minecraft:coal_block'], f'{ID}:coal_coke_block', 3200, 2250)
oven('coke_oven', 'charcoal', ['#minecraft:logs_that_burn'], 'minecraft:charcoal', 200, 125)
oven('blast_furnace', 'steel_ingot', ['#c:ingots/iron', '#c:coal_coke'], 'ad_astra:steel_ingot', 300)
oven('blast_furnace', 'steel_ingot_from_raw_iron', ['#c:raw_materials/iron', '#c:coal_coke'],
     'ad_astra:steel_ingot', 300)
oven('blast_furnace', 'steel_ingot_from_crushed_iron', ['create:crushed_raw_iron', '#c:coal_coke'],
     'ad_astra:steel_ingot', 300)
oven('blast_furnace', 'steel_block', ['#c:storage_blocks/iron', '#c:storage_blocks/coal_coke'],
     'ad_astra:steel_block', 2400)


# ---- tags and fuel values
def tag_file(path, values):
    write(f'{RES}/data/{path}.json', {'replace': False, 'values': values})


tag_file('minecraft/tags/block/mineable/pickaxe', [f'{ID}:{name}' for name in BLOCKS + STONE_BLOCKS])
tag_file('c/tags/item/coal_coke', [f'{ID}:coal_coke'])
tag_file('c/tags/item/dusts/coal_coke', [f'{ID}:coal_coke_dust'])
tag_file('c/tags/item/dusts', ['#c:dusts/coal_coke'])
tag_file('c/tags/item/storage_blocks/coal_coke', [f'{ID}:coal_coke_block'])
tag_file('c/tags/block/storage_blocks/coal_coke', [f'{ID}:coal_coke_block'])
tag_file('c/tags/item/storage_blocks', ['#c:storage_blocks/coal_coke'])
tag_file('c/tags/block/storage_blocks', ['#c:storage_blocks/coal_coke'])
tag_file('c/tags/fluid/creosote', [f'{ID}:creosote', f'{ID}:flowing_creosote'])
tag_file('c/tags/item/buckets/creosote', [f'{ID}:creosote_bucket'])
# Coal coke burns twice as long as coal
write(f'{RES}/data/neoforge/data_maps/item/furnace_fuels.json', {'values': {
    f'{ID}:coal_coke': {'burn_time': 3200}, f'{ID}:coal_coke_block': {'burn_time': 32000}}})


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


def write_schematic(name, size, palette, blocks):
    palette_tags = [
        t_str('Name', block) + (t_comp('Properties', b''.join(t_str(k, v) for k, v in props.items())) if props else b'')
        + b'\0' for block, props in palette]
    block_tags = [t_list('pos', 3, ints(pos)) + t_int('state', state) + b'\0' for pos, state in blocks]
    root = t_comp('', t_int('DataVersion', 3955) + t_list('size', 3, ints(size))
                  + t_list('palette', 10, palette_tags) + t_list('blocks', 10, block_tags)
                  + t_list('entities', 0, []))
    path = f'{A}/ponder/{name}.nbt'
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'wb') as f:
        f.write(gzip.compress(root, mtime=0))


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
    write_schematic(name, (5, 3, 5), palette, blocks)

# The brick structures stand on a 7x7 plate with their front to the north (layout shared with FurnacePonder.java).
# The coke oven has a fourth layer and a fluid tank in the middle of its back wall; the blast furnace a blower in its west wall
# with a shaft and a motor.
for name, height, layer in (('coke_oven', 4, 1), ('blast_furnace', 4, 0)):
    palette = [
        ('minecraft:white_concrete', {}),
        (f'{ID}:{BRICKS[name]}', {}),
        (f'{ID}:{name}', {'facing': 'north', 'lit': 'false'}),
        ('create:fluid_tank', {'top': 'true', 'bottom': 'true', 'shape': 'window'}),
        (f'{ID}:blast_furnace_blower', {'facing': 'west'}),
        ('create:shaft', {'axis': 'x', 'waterlogged': 'false'}),
        ('create:creative_motor', {'facing': 'east'}),
    ]
    blocks = [((x, 0, z), 0) for x in range(7) for z in range(7)]
    special = {(3, 1 + layer, 2): 2}
    if name == 'coke_oven':
        special[(3, 2, 4)] = 3
    else:
        special[(2, 2, 3)] = 4
        blocks += [((1, 2, 3), 5), ((0, 2, 3), 6)]
    for y in range(1, 1 + height):
        for x in range(2, 5):
            for z in range(2, 5):
                blocks.append(((x, y, z), special.get((x, y, z), 1)))
    write_schematic(name, (7, 1 + height, 7), palette, blocks)
