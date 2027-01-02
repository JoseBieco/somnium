"""Ilustrações do README, a partir das fotos do ShowcaseClientTest.

python docs/ferramentas/vitrine.py <pasta com as fotos>   (grava em docs/readme)
A pasta tem ser_*_preto/branco.png, icones_*.png, icones.txt (página posição id) e as paisagens com o nome final.
"""
import glob
import json
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

IN, OUT = sys.argv[1] + '/', 'docs/readme/'
DATA, LANG = 'common/src/main/resources/data/somnium_insomnia_plane/', 'common/src/main/resources/assets/somnium_insomnia_plane/lang/en_us.json'
NIGHT, PANEL, SLOT, EDGE, TEXT, SOFT, GOLD = (24, 20, 38), (37, 31, 58), (22, 18, 34), (86, 72, 128), (238, 232, 250), (178, 168, 206), (240, 196, 110)
names = json.load(open(LANG, encoding='utf8'))


def font(size, bold=False): return ImageFont.truetype('C:/Windows/Fonts/' + ('segoeuib.ttf' if bold else 'segoeui.ttf'), size)


def cut(name):
    """A mesma foto sobre preto e sobre branco dá a cor e a transparência de cada ponto."""
    black, white = (np.asarray(Image.open(f'{IN}{name}_{c}.png').convert('RGB')).astype(float) for c in ('preto', 'branco'))
    alpha = np.clip(1 - (white - black).mean(axis=2) / 255, 0, 1)
    color = np.where(alpha[..., None] > .01, black / np.maximum(alpha[..., None], .01), 0)
    return Image.fromarray(np.dstack([np.clip(color, 0, 255), alpha * 255]).astype('uint8'), 'RGBA')


SHEETS = [cut(f'icones_{page}') for page in range(len(glob.glob(IN + 'icones_*_preto.png')))]
CELL = SHEETS[0].width / 16
SPOT = {line.split()[2]: (int(line.split()[0]), int(line.split()[1])) for line in open(IN + 'icones.txt', encoding='utf8')}


def icon(item, size=96):
    page, i = SPOT[item]
    x, y = (i % 16 + .5) * CELL, (i // 16 + .5) * CELL
    return SHEETS[page].crop((round(x) - 24, round(y) - 24, round(x) + 24, round(y) + 24)).resize((size, size), 0)


def creature(name, height, width=None):
    image = cut('ser_' + name)
    image = image.crop(image.point(lambda v: 255 if v > 12 else 0).getchannel('A').getbbox())
    scale = min(height / image.height, (width or 9999) / image.width)
    return image.resize((round(image.width * scale), round(image.height * scale)), Image.LANCZOS)


def label(item):
    space, path = item.split(':')
    return names.get(f'item.{space}.{path}') or names.get(f'block.{space}.{path}') or path.replace('_', ' ').title()


def panel(w, h, title=None):
    image = Image.new('RGBA', (w, h), NIGHT)
    draw = ImageDraw.Draw(image)
    draw.rounded_rectangle((4, 4, w - 5, h - 5), 14, PANEL, EDGE, 2)
    if title: draw.text((w / 2, 32), title, TEXT, font(26, True), 'mm')
    return image, draw


def slot(image, draw, x, y, item=None, size=84):
    draw.rounded_rectangle((x, y, x + size, y + size), 6, SLOT, EDGE, 2)
    if item: image.alpha_composite(icon(item, 72), (x + (size - 72) // 2 + 1, y + (size - 72) // 2 + 1))


def arrow(draw, x, y):
    draw.rectangle((x, y - 5, x + 36, y + 5), SOFT)
    draw.polygon(((x + 34, y - 17), (x + 58, y), (x + 34, y + 17)), SOFT)


def recipe(name): return json.load(open(f'{DATA}recipe/{name}.json', encoding='utf8'))


def crafting(name):
    data = recipe(name)
    result = data['result']['id']
    if 'ingredients' in data: data |= {'pattern': ['abc'[:len(data['ingredients'])]], 'key': dict(zip('abc', data['ingredients']))}
    rows = [row.ljust(3) for row in data['pattern']]
    rows = rows + ['   '] * (3 - len(rows))
    image, draw = panel(760, 346, label(result))
    for y, row in enumerate(rows):
        for x, key in enumerate(row): slot(image, draw, 32 + x * 90, 62 + y * 90, data['key'].get(key))
    arrow(draw, 318, 194)
    slot(image, draw, 392, 142, result, 104)
    amounts = {}
    for key in ''.join(rows).replace(' ', ''): amounts[data['key'][key]] = amounts.get(data['key'][key], 0) + 1
    top = 194 - len(amounts) * 23
    for i, (item, count) in enumerate(amounts.items()):
        image.alpha_composite(icon(item, 36), (514, top + i * 46 + 5))
        draw.text((558, top + i * 46 + 23), f'{count}× {label(item)}', TEXT, font(18), 'lm')
    image.convert('RGB').save(f'{OUT}recipe-{name.replace("_", "-")}.png', optimize=True)


def smithing(file, title, recipes):
    image, draw = panel(760, 84 + len(recipes) * 100, title)
    for i, name in enumerate(recipes):
        data, y = recipe(name), 62 + i * 100
        for k, part in enumerate(('template', 'base', 'addition')):
            slot(image, draw, 32 + k * 112, y, data[part] if isinstance(data[part], str) else data[part][0])
            if k: draw.text((32 + k * 112 - 14, y + 42), '+', SOFT, font(30, True), 'mm')
        arrow(draw, 364, y + 42)
        slot(image, draw, 438, y, data['result']['id'])
        draw.text((542, y + 42), label(data['result']['id']), TEXT, font(19), 'lm')
    image.convert('RGB').save(OUT + file, optimize=True)


def catalogue(file, title, items, columns=6):
    rows = -(-len(items) // columns)
    image, draw = panel(columns * 150 + 40, rows * 146 + 70, title)
    for i, item in enumerate(items):
        x, y = 20 + i % columns * 150, 58 + i // columns * 146
        image.alpha_composite(icon('somnium_insomnia_plane:' + item, 96), (x + 27, y))
        words, lines = label('somnium_insomnia_plane:' + item).split(), ['']
        for word in words:
            if draw.textlength((lines[-1] + ' ' + word).strip(), font(16)) > 140: lines.append('')
            lines[-1] = (lines[-1] + ' ' + word).strip()
        for k, line in enumerate(lines): draw.text((x + 75, y + 107 + k * 19), line, SOFT, font(16), 'mm')
    image.convert('RGB').save(OUT + file, optimize=True)


def glow(image, x, y, radius, color):
    light = Image.new('RGBA', image.size, (*color, 0))
    ImageDraw.Draw(light).ellipse((x - radius, y - radius * .8, x + radius, y + radius * .8), (*color, 90))
    image.alpha_composite(light.filter(ImageFilter.GaussianBlur(radius / 2.5)))


def portrait(name, color):
    image, draw = panel(400, 360)
    glow(image, 200, 175, 120, color)
    body = creature(name, 285, 350)
    image.alpha_composite(body, ((400 - body.width) // 2, (360 - body.height) // 2))
    image.convert('RGB').save(f'{OUT}mob-{name.replace("_", "-")}.png', optimize=True)


def gear():
    image, draw = panel(1640, 500)
    for i, (name, title) in enumerate((('lunarite', 'Lunarite armor and sword'), ('umbrite', 'Umbrite armor and sword'), ('vigilia', 'Wakefulness armor and sword'), ('manto', 'Cloud Mantle'), ('asas', 'Twilight Wings'))):
        x = 180 + i * 320
        glow(image, x, 230, 130, ((150, 180, 230), (190, 70, 90), (96, 120, 200), (170, 200, 240), (230, 130, 110))[i])
        body = creature(name, 390)
        image.alpha_composite(body, (x - body.width // 2, 30))
        draw.text((x, 456), title, TEXT, font(21, True), 'mm')
    image.convert('RGB').save(OUT + 'gear.png', optimize=True)


def photo(name):
    image = Image.open(f'{IN}{name}.png').convert('RGB')
    if name == 'nightmare-weaver-arena': image = image.crop((430, 130, 1230, 580))
    if name.split('-')[-1] in ('crypt', 'forest', 'arena', 'dial', 'abyss'):  # noite: clareia os meios-tons para quem vê a página numa tela comum
        image = image.point(lambda v: round(255 * (v / 255) ** (.62 if name.endswith('crypt') else .75)))
    image.resize((1280, 720), Image.LANCZOS).save(f'{OUT}{name}.jpg', quality=88, optimize=True)


def banner():
    image = Image.open(IN + 'biome-spectral-lavender-fields.png').convert('RGBA').crop((0, 180, 1600, 780))
    shade = Image.fromarray(np.dstack([np.full((600, 1600), c, 'uint8') for c in NIGHT] + [np.tile(np.linspace(150, 20, 600).astype('uint8')[:, None], (1, 1600))]), 'RGBA')
    image.alpha_composite(shade)
    for name, x, bottom, height in (('cloud_allay', 170, 520, 250), ('mist_ram', 420, 580, 230), ('paralysis_sentinel', 1250, 585, 340), ('pendulum_specter', 1455, 585, 350)):
        body = creature(name, height)
        image.alpha_composite(body, (x - body.width // 2, bottom - body.height))
    for dx, dy, color in ((5, 6, NIGHT), (0, 0, TEXT)):
        draw = ImageDraw.Draw(image)
        draw.text((800 + dx, 210 + dy), 'SOMNIUM', color, font(136, True), 'mm')
        draw.text((800 + dx * .5, 318 + dy * .5), 'I N S O M N I A   P L A N E', color if color == NIGHT else GOLD, font(38, True), 'mm')
    image.convert('RGB').save(OUT + 'banner.jpg', quality=90, optimize=True)


if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    for name in ('nightmare_bed', 'dream_catcher', 'spectral_hand_bell', 'dream_hourglass', 'return_pendulum', 'cloud_mantle', 'astral_clock', 'cloud_saddle', 'dream_journal'): crafting(name)
    smithing('smithing-wakefulness.png', 'Wakefulness gear (Lunarite or Umbrite base)', [f'wakefulness_{p}_smithing' for p in ('sword', 'pickaxe', 'axe', 'shovel', 'hoe', 'spear', 'helmet', 'chestplate', 'leggings', 'boots')])
    catalogue('ore-gear.png', 'Lunarite and Umbrite gear', [f'{m}_{p}' for m in ('lunarite', 'umbrite') for p in 'sword pickaxe axe shovel hoe spear helmet chestplate leggings boots'.split()], 5)
    smithing('smithing-twilight-wings.png', 'Twilight Wings (Smithing Table)', ['twilight_wings'])
    dream, para, brick = (lambda s: [f'dream_{x}' for x in s.split()]), (lambda s: [f'paralysis_{x}' for x in s.split()]), 'insomnia_brick'
    catalogue('blocks-dream.png', 'The Dream', dream('grass_block dirt stone log leaves sapling') + ['lunarite_ore', 'dense_cloud', 'dream_wool', 'dream_tall_grass', 'spectral_lavender', 'giant_spectral_lavender', 'light_strand'])
    catalogue('blocks-nightmare.png', 'The Nightmare', ['insomnia_stone', 'umbrite_ore', 'wakefulness_ore', 'time_sand', 'solid_mist', 'stone_gear', 'spectral_cobweb'] + para('log branch') + ['pale_fingers', 'sleepless_eye', 'clock_hand', 'weaver_head'])
    catalogue('blocks-building.png', 'Building sets', dream('planks stairs slab fence fence_gate door trapdoor button pressure_plate wood') + ['stripped_dream_log', 'stripped_dream_wood'] + para('planks stairs slab fence wood') + ['polished_insomnia_stone', 'insomnia_bricks', brick + '_stairs', brick + '_slab', brick + '_wall'])
    catalogue('blocks-manor-tower.png', 'The Manor and the Dawn Tower', 'striped_wallpaper faded_wallpaper torn_wallpaper patchwork letter_block checkered_tiles porcelain_tiles lit_window dawn_bricks dawn_brick_stairs dawn_brick_slab dawn_brick_wall chiseled_dawn_bricks dawn_pillar dawn_glass enamel_block brass_block brass_grate brass_trim brass_lamp clock_face'.split(), 7)
    catalogue('blocks-castle.png', 'The Sand Castle', 'castle_sand_bricks castle_sand_brick_stairs castle_sand_brick_slab castle_sand_brick_wall molded_castle_sand wet_castle_sand shell_lamp popsicle_planks'.split(), 8)
    catalogue('blocks-cathedral.png', 'The Still Cathedral', 'still_glass_sun still_glass_moon still_glass_eye cathedral_tracery still_candle suspended_dust ticking_drawer'.split(), 7)
    catalogue('blocks-lake-house.png', 'The Lake House', 'silver_frame pale_panel dusk_panel'.split(), 3)
    catalogue('furniture.png', 'Furniture and plushes', 'wardrobe bedside_table small_music_box picture_frame night_light alarm_clock bogeyman_hood painted_parasol sandman_nightcap watchmaker_loupes standing_mirror sandman_plush watchmaker_plush double_plush weaver_plush waker_plush bogeyman_plush mist_ram_plush owl_plush sentinel_plush'.split(), 8)
    catalogue('items-journey.png', 'What the new bosses and friends give', 'bogeyman_hanger winding_key sand_pouch echo_watch watchmaker_lens pocket_mirror hour_thread_armor_trim_smithing_template music_disc_vigil cloud_saddle slumber_feather patched_bear dream_journal loose_page'.split(), 8)
    catalogue('items-materials.png', 'Materials', ['raw_lunarite', 'lunarite_ingot', 'raw_umbrite', 'umbrite_ingot', 'wakefulness_crystal', 'wakefulness_essence', 'stellar_membrane', 'spectral_gear', 'weaver_spindle', 'music_disc_insomnia'])
    for name in ('cloud_allay', 'mist_ram', 'memory_firefly', 'pillow_owl', 'patched_bear', 'sleepwalker', 'sleepless_ram'): portrait(name, (150, 190, 240))
    for name in ('abyssal_phantom', 'crawling_phantom', 'distorted_vex', 'paralysis_sentinel', 'pendulum_specter', 'bark_eye', 'cuckoo', 'nightmare_weaver'): portrait(name, (150, 90, 210))
    gear()
    for path in glob.glob(IN + '*-*.png'): photo(os.path.basename(path)[:-4])
    if os.path.exists(IN + 'biome-spectral-lavender-fields.png'): banner()
    print(len(os.listdir(OUT)), 'imagens,', sum(os.path.getsize(OUT + f) for f in os.listdir(OUT)) // 1024, 'KB')
