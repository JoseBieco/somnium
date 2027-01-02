"""O Diário de Sonhos: livro, abas, setas, item, desenhos dos lugares, textos e dados.

    python docs/ferramentas/diario.py [pasta com as fotos dos lugares] [pasta com as fotos de JournalClientTest, para os vultos]

Os desenhos saem de fotos do jogo, <lugar>.png, reduzidas e passadas a tinta sépia. Sem a pasta, ficam os que já existem.
"""
import json, math, os, random, sys
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageOps

ROOT = 'common/src/main/resources/'
ASSETS, DATA = ROOT + 'assets/somnium_insomnia_plane/', ROOT + 'data/somnium_insomnia_plane/'
GUI = ASSETS + 'textures/gui/journal/'
W, H = 320, 240
COVER, EDGE, PAGE, LINE = (86, 64, 120), (56, 40, 84), (240, 228, 206), (218, 203, 182)
TABS = [(143, 176, 230), (224, 138, 156), (240, 204, 132), (158, 196, 160)]


# Onde cada página solta espera, da primeira à última.
LOOSE = ['watchmaker_workshop', 'lavender_maze', 'allay_gazebo', 'empty_pen', 'locked_room', 'dawn_tower_rare', 'inverted_tower_final', 'manor_library']


def mix(a, b, t): return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def grain(size, color, amount, seed):
    r, im = random.Random(seed), Image.new('RGBA', size)
    for y in range(size[1]):
        for x in range(size[0]):
            k = 1 + (r.random() - .5) * amount
            im.putpixel((x, y), tuple(min(255, int(v * k)) for v in color) + (255,))
    return im


def book():
    im = Image.new('RGBA', (W, H))
    d = ImageDraw.Draw(im)
    x0, y0, x1, y1 = 14, 20, 296, 220
    im.paste(grain((x1 - x0, y1 - y0), COVER, .12, 1), (x0, y0))
    d.rectangle((x0, y0, x1 - 1, y1 - 1), outline=EDGE)
    for x in (x0, x1 - 1):
        for y in (y0, y1 - 1): im.putpixel((x, y), (0, 0, 0, 0))
    for side in (0, 1):
        px, py, qx, qy = x0 + 7 + side * 135, y0 + 7, x0 + 7 + side * 135 + 133, y1 - 7
        im.paste(grain((qx - px, qy - py), PAGE, .05, 3 + side), (px, py))
        for k in range(14): d.line((px + 6, 52 + k * 11, qx - 6, 52 + k * 11), fill=LINE)
        for j in range(9):  # a dobra
            x = qx - 1 - j if side == 0 else px + j
            for y in range(py, qy): im.putpixel((x, y), mix(im.getpixel((x, y))[:3], EDGE, .42 * (1 - j / 9)) + (255,))
        d.rectangle((px, py, qx - 1, qy - 1), outline=mix(PAGE, EDGE, .4))
    for y in range(y0 + 10, y1 - 10, 9): d.line((x0 + 139, y, x0 + 143, y + 3), fill=(224, 138, 156))  # costura
    for x in range(x0 + 4, x1 - 4, 6):
        for y in (y0 + 3, y1 - 4): d.line((x, y, x + 2, y), fill=(190, 170, 220))
    for q in range(2): d.ellipse((232 + q * 2, 184 + q, 254 + q * 2, 206 + q), outline=mix(PAGE, (150, 110, 80), .22 + .1 * q))  # xícara
    im.save(GUI + 'book.png')


def photo():
    im = Image.new('RGBA', (112, 114))
    d = ImageDraw.Draw(im)
    d.rectangle((1, 4, 110, 113), fill=(250, 242, 226), outline=(196, 178, 156))
    for x in (8, 80):  # fita adesiva
        d.rectangle((x, 0, x + 24, 8), fill=(236, 206, 150))
        for y in range(0, 9, 2): im.putpixel((x, y), (0, 0, 0, 0)); im.putpixel((x + 24, y), (0, 0, 0, 0))
    im.save(GUI + 'photo.png')


def tabs():
    for i, c in enumerate(TABS):
        im = grain((22, 30), c, .08, 20 + i)
        d = ImageDraw.Draw(im)
        d.rectangle((0, 0, 21, 29), outline=mix(c, (0, 0, 0), .45))
        for y in (0, 29): im.putpixel((21, y), (0, 0, 0, 0))
        ink, cx, cy = mix(c, (20, 16, 36), .72), 12, 15
        if i == 0:
            d.ellipse((cx - 4, cy - 2, cx + 4, cy + 4), fill=ink)
            for x in (cx - 4, cx + 3): d.rectangle((x, cy - 5, x + 1, cy - 1), fill=ink)
            for x in (cx - 2, cx + 2): im.putpixel((x, cy + 1), c + (255,))
        if i == 1:
            d.polygon((cx - 5, cy, cx, cy - 6, cx + 5, cy), fill=ink)
            d.rectangle((cx - 3, cy, cx + 3, cy + 5), fill=ink)
            d.rectangle((cx, cy + 2, cx, cy + 5), fill=c)
        if i == 2: d.polygon((cx - 5, cy + 4, cx - 5, cy - 4, cx - 2, cy, cx, cy - 5, cx + 2, cy, cx + 5, cy - 4, cx + 5, cy + 4), fill=ink)
        if i == 3:
            d.ellipse((cx - 3, cy - 6, cx + 3, cy), outline=ink)
            d.line((cx, cy, cx, cy + 6), fill=ink)
            d.line((cx, cy + 6, cx + 2, cy + 6), fill=ink); d.line((cx, cy + 4, cx + 2, cy + 4), fill=ink)
        im.save(GUI + f'tab_{i}.png')
    im = Image.new('RGBA', (64, 64))
    d = ImageDraw.Draw(im)
    for lit, ink in ((0, (122, 102, 128)), (1, (178, 70, 96))):
        y = 32 + lit * 16
        for k in range(5):
            d.line((5 + k, y + 7 - k, 5 + k, y + 8 + k), fill=ink)
            d.line((26 - k, y + 7 - k, 26 - k, y + 8 + k), fill=ink)
        d.rectangle((10, y + 7, 12, y + 8), fill=ink); d.rectangle((19, y + 7, 21, y + 8), fill=ink)
    im.save(GUI + 'parts.png')


def item():
    im = Image.new('RGBA', (16, 16))
    rows = ['................', '...cccccccccc...', '..cCCCCCCCCCCe..', '..cCsCsCsCsCCe..', '..cCCCCCCCCCCe..', '..cCCCCmmCCCCeb.', '..cCCCmmCCCCCeb.', '..cCCCmmCCCCCep.',
            '..cCCCmmmCmCCep.', '..cCCCCmmmCCCeg.', '..cCCCCCCCCCCeg.', '..cCsCsCsCsCCe..', '..cCCCCCCCCCCe..', '..cwwwwwwwwwwe..', '..eeeeeeeeeeee..', '................']
    ink = dict(c=(120, 94, 160), C=COVER, e=EDGE, s=(190, 170, 220), m=(240, 222, 170), w=(240, 228, 206), b=TABS[0], p=TABS[1], g=TABS[3])
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.': im.putpixel((x, y), ink[c] + (255,))
    im.save(ASSETS + 'textures/item/dream_journal.png')


def loose():
    """Uma folha rasgada, com linhas de escrita e um ponteiro de relógio."""
    im = Image.new('RGBA', (16, 16))
    rows = ['................', '...ppppppppp....', '...pPPPPPPPpp...', '...pPiiiiPPPpp..', '...pPPPPPPPPPp..', '...pPiiiiiiPPp..', '...pPPPPPPPPPp..', '...pPiiiPPmPPp..',
            '...pPPPPPmPPPp..', '...pPiiPPmmmPp..', '...pPPPPPPPPPp..', '...pPiiiiiPPPp..', '...pPPPPPPPPpp..', '...ppPPppPPp....', '....pp..ppp.....', '................']
    ink = dict(p=(196, 178, 156), P=PAGE, i=(122, 102, 128), m=(178, 70, 96))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.': im.putpixel((x, y), ink[c] + (255,))
    im.save(ASSETS + 'textures/item/loose_page.png')


def place(photo, name):
    """Nanquim e aguada: poucos tons de sépia, e o contorno escuro."""
    im = ImageOps.fit(Image.open(photo).convert('RGB'), (104, 102), Image.LANCZOS)
    gray = ImageOps.autocontrast(ImageOps.grayscale(im), cutoff=2)
    far = gray.filter(ImageFilter.GaussianBlur(14))
    # Metade do contraste vem da vizinhança: abre o detalhe das casas escuras sem mudar as claras.
    gray = ImageOps.autocontrast(ImageChops.add(ImageChops.subtract(gray, far, 1, 128), gray, 2, -10), cutoff=1)
    edge = ImageOps.grayscale(im).filter(ImageFilter.FIND_EDGES)
    base = [(66, 50, 84), (122, 96, 118), (176, 146, 140), (218, 196, 172), (248, 238, 220)]
    tones = [mix(base[k // 2], base[min(4, k // 2 + 1)], k % 2 / 2) for k in range(9)]
    out = Image.new('RGBA', im.size)
    for y in range(im.height):
        for x in range(im.width):
            v = gray.getpixel((x, y)) + ((x + y) % 2) * 8 - 4
            c = tones[max(0, min(8, int(v / 256 * 9)))]
            inner = 0 < x < im.width - 1 and 0 < y < im.height - 1
            if inner and edge.getpixel((x, y)) > 70: c = mix(c, tones[0], .55)
            border = min(x, y, im.width - 1 - x, im.height - 1 - y)
            if border < 5: c = mix((250, 242, 226), c, border / 5)
            out.putpixel((x, y), c + (255,))
    out.save(GUI + name + '.png')


def shadow(shot, name):
    """O vulto de uma criatura, tirado da foto da página dela na tela de 427×240, na escala 2."""
    im = Image.open(shot).convert('RGB').resize((427, 240), Image.NEAREST).crop((89, 55, 193, 157))
    paper, out = (250, 242, 226), Image.new('RGBA', im.size)
    for y in range(3, im.height):  # acima disso é a fita adesiva
        for x in range(im.width):
            if sum(abs(a - b) for a, b in zip(im.getpixel((x, y)), paper)) > 24: out.putpixel((x, y), (58, 44, 78, 255))
    os.makedirs(GUI + 'shadow', exist_ok=True)
    out.save(GUI + f'shadow/{name}.png')


def edit(path, change):
    with open(path, encoding='utf8') as f: data = json.load(f)
    change(data)
    write(path, data)


def write(path, data):
    with open(path, 'w', encoding='utf8', newline='\n') as f: f.write(json.dumps(data, ensure_ascii=False, indent=2) + '\n')


def data():
    for name in ('dream_journal', 'loose_page'):
        write(ASSETS + f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': f'somnium_insomnia_plane:item/{name}'}})
        write(ASSETS + f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'somnium_insomnia_plane:item/{name}'}})
    for number, chest in enumerate(LOOSE, 1):
        def page(loot):
            loot['pools'] = [p for p in loot['pools'] if p['entries'][0].get('name') != 'somnium_insomnia_plane:loose_page']
            loot['pools'].append({'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'somnium_insomnia_plane:loose_page', 'modifier': [{'type': 'minecraft:set_components', 'components': {'somnium_insomnia_plane:loose_page': number}}]}]})
        edit(DATA + f'loot_table/chests/{chest}.json', page)
    write(DATA + 'recipe/dream_journal.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ['minecraft:book', 'somnium_insomnia_plane:spectral_lavender', 'somnium_insomnia_plane:slumber_feather'], 'result': {'id': 'somnium_insomnia_plane:dream_journal'}})
    with open(DATA + 'advancement/recipes/owl_plush.json', encoding='utf8') as f: write(DATA + 'advancement/recipes/dream_journal.json', json.loads(f.read().replace('owl_plush', 'dream_journal')))
    def bed(loot):
        loot['pools'] = [p for p in loot['pools'] if p['entries'][0]['name'] != 'somnium_insomnia_plane:dream_journal']
        loot['pools'].append({'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'somnium_insomnia_plane:dream_journal'}], 'condition': {'type': 'minecraft:random_chance', 'chance': 0.35}})
    edit(DATA + 'loot_table/chests/forgotten_bed.json', bed)


def words():
    with open('docs/ferramentas/diario_textos.json', encoding='utf8') as f: texts = json.load(f)
    for i, lang in enumerate(('pt_br', 'en_us')):
        def change(data):
            for key in [k for k in data if k.startswith('journal.somnium_insomnia_plane.')]: del data[key]
            for key, pair in texts.items(): data[key] = pair[i]
        edit(ASSETS + f'lang/{lang}.json', change)


os.makedirs(GUI, exist_ok=True)
book(); photo(); tabs(); item(); loose(); data(); words()
if len(sys.argv) > 1:
    for file in sorted(os.listdir(sys.argv[1])): place(os.path.join(sys.argv[1], file), file[:-4])
if len(sys.argv) > 2:
    for file in os.listdir(sys.argv[2]):
        if '_vulto_' in file: shadow(os.path.join(sys.argv[2], file), file.split('_vulto_')[1][:-4])
