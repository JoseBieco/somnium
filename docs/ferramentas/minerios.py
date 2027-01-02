"""Gera os JSON da Lunarita e da Umbrita. Rodar da raiz do projeto, quantas vezes quiser: python docs/ferramentas/minerios.py
Tags e idiomas existentes só recebem o que falta."""
import json
import os

ASSETS, DATA = 'common/src/main/resources/assets/somnium_insomnia_plane/', 'common/src/main/resources/data/'
MINERALS = {'lunarite': ('Lunarita', 'Lunarite'), 'umbrite': ('Umbrita', 'Umbrite')}


def write(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf8', newline='\n') as file: file.write(json.dumps(content, indent=2, ensure_ascii=False) + '\n')


def read(path, default):
    if not os.path.exists(path): return default
    with open(path, encoding='utf8') as file: return json.load(file)


def tag(path, *ids):
    content = read(DATA + path, {'values': []})
    content['values'] += [i for i in ids if i not in content['values']]
    write(DATA + path, content)


def text(key, portuguese, english):
    for code, value in (('pt_br', portuguese), ('en_us', english)):
        path = ASSETS + f'lang/{code}.json'
        content = read(path, {})
        content[key] = value
        write(path, content)


def recipe(name, content, *unlocked_by):
    """A receita e o desbloqueio dela no livro."""
    write(DATA + f'somnium_insomnia_plane/recipe/{name}.json', content)
    criteria = {f'has_{i.split(":")[1]}': {'conditions': {'items': [{'items': i}]}, 'trigger': 'minecraft:inventory_changed'} for i in unlocked_by}
    criteria['has_the_recipe'] = {'conditions': {'recipes': f'somnium_insomnia_plane:{name}'}, 'trigger': 'minecraft:recipe_unlocked'}
    write(DATA + f'somnium_insomnia_plane/advancement/recipes/{name}.json', {'parent': 'minecraft:recipes/root', 'criteria': criteria, 'requirements': [list(criteria)], 'rewards': {'recipes': [f'somnium_insomnia_plane:{name}']}})


def item_model(name, parent='generated'):
    write(ASSETS + f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': f'somnium_insomnia_plane:item/{name}'}})
    write(ASSETS + f'models/item/{name}.json', {'parent': f'minecraft:item/{parent}', 'textures': {'layer0': f'somnium_insomnia_plane:item/{name}'}})


def block(name, drops):
    write(ASSETS + f'blockstates/{name}.json', {'variants': {'': {'model': f'somnium_insomnia_plane:block/{name}'}}})
    write(ASSETS + f'models/block/{name}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'somnium_insomnia_plane:block/{name}'}})
    write(ASSETS + f'items/{name}.json', {'model': {'type': 'minecraft:model', 'model': f'somnium_insomnia_plane:block/{name}'}})
    write(DATA + f'somnium_insomnia_plane/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [drops], 'random_sequence': f'somnium_insomnia_plane:blocks/{name}'})


def itself(name): return {'condition': {'type': 'minecraft:survives_explosion'}, 'entries': [{'type': 'minecraft:item', 'name': f'somnium_insomnia_plane:{name}'}], 'rolls': 1}


def ore_drops(ore, raw):
    return {'entries': [{'type': 'minecraft:alternatives', 'children': [
        {'type': 'minecraft:item', 'condition': 'minecraft:tool/can_silk_touch', 'name': f'somnium_insomnia_plane:{ore}'},
        {'type': 'minecraft:item', 'modifier': [{'type': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'}, {'type': 'minecraft:explosion_decay'}], 'name': f'somnium_insomnia_plane:{raw}'}]}], 'rolls': 1}


def materials(x, portuguese, english):
    ore, raw, ingot, metal, raw_block = f'{x}_ore', f'raw_{x}', f'{x}_ingot', f'{x}_block', f'raw_{x}_block'
    block(ore, ore_drops(ore, raw)); block(metal, itself(metal)); block(raw_block, itself(raw_block))
    item_model(raw); item_model(ingot)
    ids = [f'somnium_insomnia_plane:{b}' for b in (ore, raw_block, metal)]
    tag('minecraft/tags/block/mineable/pickaxe.json', *ids)
    tag('minecraft/tags/block/blocks_motion_no_leaves.json', *ids)
    tag(f'minecraft/tags/block/needs_{"stone" if x == "lunarite" else "iron"}_tool.json', *ids)
    for source in (raw, ore):
        for kind in ('smelting', 'blasting'):  # 200 nos dois: é o que o Ferro usa
            recipe(f'{ingot}_from_{kind}_{source}', {'type': f'minecraft:{kind}', 'cookingtime': 200, 'experience': 0.7, 'group': ingot, 'ingredient': f'somnium_insomnia_plane:{source}', 'result': {'id': f'somnium_insomnia_plane:{ingot}'}}, f'somnium_insomnia_plane:{source}')
    for small, big, back in ((ingot, metal, f'{ingot}_from_{metal}'), (raw, raw_block, f'{raw}_from_{raw_block}')):
        recipe(big, {'type': 'minecraft:crafting_shaped', 'category': 'building', 'key': {'#': f'somnium_insomnia_plane:{small}'}, 'pattern': ['###'] * 3, 'result': {'id': f'somnium_insomnia_plane:{big}'}}, f'somnium_insomnia_plane:{small}')
        recipe(back, {'type': 'minecraft:crafting_shapeless', 'group': small, 'ingredients': [f'somnium_insomnia_plane:{big}'], 'result': {'count': 9, 'id': f'somnium_insomnia_plane:{small}'}}, f'somnium_insomnia_plane:{big}')
    text(f'block.somnium_insomnia_plane.{ore}', f'Minério de {portuguese}', f'{english} Ore')
    text(f'block.somnium_insomnia_plane.{raw_block}', f'Bloco de {portuguese} Bruta', f'Block of Raw {english}')
    text(f'block.somnium_insomnia_plane.{metal}', f'Bloco de {portuguese}', f'Block of {english}')
    text(f'item.somnium_insomnia_plane.{raw}', f'{portuguese} Bruta', f'Raw {english}')
    text(f'item.somnium_insomnia_plane.{ingot}', f'Lingote de {portuguese}', f'{english} Ingot')


# peça: desenho da receita, tag do jogo, nome em português e em inglês
GEAR = {
    'helmet': (['XXX', 'X X'], 'head_armor', 'Elmo', 'Helmet'),
    'chestplate': (['X X', 'XXX', 'XXX'], 'chest_armor', 'Peitoral', 'Chestplate'),
    'leggings': (['XXX', 'X X', 'X X'], 'leg_armor', 'Calças', 'Leggings'),
    'boots': (['X X', 'X X'], 'foot_armor', 'Botas', 'Boots'),
    'sword': (['X', 'X', '#'], 'swords', 'Espada', 'Sword'),
    'pickaxe': (['XXX', ' # ', ' # '], 'pickaxes', 'Picareta', 'Pickaxe'),
    'axe': (['XX', 'X#', ' #'], 'axes', 'Machado', 'Axe'),
    'shovel': (['X', '#', '#'], 'shovels', 'Pá', 'Shovel'),
    'hoe': (['XX', ' #', ' #'], 'hoes', 'Enxada', 'Hoe'),
    'spear': (['  X', ' # ', '#  '], 'spears', 'Lança', 'Spear'),
}

WEAPON = ('fere mais os seres oníricos', 'hurts oneiric beings more')
TOOL = ('trabalha mais rápido', 'works faster')
TRUCE = {'lunarite': ('Acalma Sonâmbulos e Carneiros Insones', 'Calms Sleepwalkers and Sleepless Rams'), 'umbrite': ('Acalma Olhos da Casca e Cucos', 'Calms Bark Eyes and Cuckoos')}
ARMOR = ('protege dos seres oníricos', 'protects from oneiric beings')


def spear_model(name):
    """Um ícone no inventário e outro modelo, comprido, na mão."""
    item_model(name)
    write(ASSETS + f'models/item/{name}_in_hand.json', {'parent': 'minecraft:item/spear_in_hand', 'textures': {'layer0': f'somnium_insomnia_plane:item/{name}_in_hand'}})
    flat, held = ({'type': 'minecraft:model', 'model': f'somnium_insomnia_plane:item/{name}{end}'} for end in ('', '_in_hand'))
    write(ASSETS + f'items/{name}.json', {'model': {'type': 'minecraft:select', 'cases': [{'model': flat, 'when': ['gui', 'ground', 'fixed', 'on_shelf']}], 'fallback': held, 'property': 'minecraft:display_context'}, 'swap_animation_scale': 1.95})


def gear(x, portuguese, english):
    ingot = f'somnium_insomnia_plane:{x}_ingot'
    for piece, (pattern, family, name, english_name) in GEAR.items():
        key = {'X': ingot, '#': 'minecraft:stick'} if '#' in ''.join(pattern) else {'X': ingot}
        recipe(f'{x}_{piece}', {'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'key': key, 'pattern': pattern, 'result': {'id': f'somnium_insomnia_plane:{x}_{piece}'}}, ingot, f'somnium_insomnia_plane:raw_{x}')
        if piece == 'spear': spear_model(f'{x}_{piece}')
        else: item_model(f'{x}_{piece}', 'generated' if family.endswith('armor') else 'handheld')
        tag(f'minecraft/tags/item/{family}.json', f'somnium_insomnia_plane:{x}_{piece}')
        text(f'item.somnium_insomnia_plane.{x}_{piece}', f'{name} de {portuguese}', f'{english} {english_name}')
        where = ('No Pesadelo', 'In the Nightmare') if x == 'lunarite' else ('No Sonho', 'In the Dream')
        lines = [ARMOR] if family.endswith('armor') else [WEAPON] * (piece in ('sword', 'axe', 'spear')) + [TOOL] * (piece in ('pickaxe', 'axe', 'shovel', 'hoe'))
        for i, line in enumerate(lines, 1): text(f'item.somnium_insomnia_plane.{x}_{piece}.desc.{i}', f'{where[0]}, {line[0]}', f'{where[1]}, {line[1]}')
        if family.endswith('armor'): text(f'item.somnium_insomnia_plane.{x}_{piece}.desc.2', *TRUCE[x])
    tag('minecraft/tags/item/cluster_max_harvestables.json', f'somnium_insomnia_plane:{x}_pickaxe')
    tag(f'somnium_insomnia_plane/tags/item/repairs_{x}.json', ingot)
    write(ASSETS + f'equipment/{x}.json', {'layers': {layer: [{'texture': f'somnium_insomnia_plane:{x}'}] for layer in ('humanoid', 'humanoid_leggings')}})



SMITHED = {'axe': ('Machado', 'Axe', 'Fere mais os seres oníricos', 'Hurts oneiric beings more'), 'shovel': ('Pá', 'Shovel', 'Desfaz Areia do Tempo na hora', 'Breaks Time Sand instantly'),
           'hoe': ('Enxada', 'Hoe', None, None), 'spear': ('Lança', 'Spear', 'Fere mais os seres oníricos', 'Hurts oneiric beings more')}


def wakefulness():
    """As dez peças de Vigília saem de Lunarita ou Umbrita; quatro delas são da Entrega 7."""
    for piece, (_, family, _, _) in GEAR.items():
        name = f'wakefulness_{piece}'
        write(DATA + f'somnium_insomnia_plane/recipe/{name}_smithing.json', {'type': 'minecraft:smithing_transform', 'template': 'somnium_insomnia_plane:wakefulness_essence', 'base': [f'somnium_insomnia_plane:lunarite_{piece}', f'somnium_insomnia_plane:umbrite_{piece}'],
            'addition': 'somnium_insomnia_plane:wakefulness_crystal', 'result': {'id': f'somnium_insomnia_plane:{name}'}})
        if piece not in SMITHED: continue
        unlock = read(DATA + 'somnium_insomnia_plane/advancement/recipes/wakefulness_sword_smithing.json', None)
        write(DATA + f'somnium_insomnia_plane/advancement/recipes/{name}_smithing.json', json.loads(json.dumps(unlock).replace('wakefulness_sword', name)))
        portuguese, english, line, english_line = SMITHED[piece]
        text(f'item.somnium_insomnia_plane.{name}', f'{portuguese} de Vigília', f'Wakefulness {english}')
        if line: text(f'item.somnium_insomnia_plane.{name}.desc.1', line, english_line)
        if piece == 'spear': spear_model(name)
        else: item_model(name, 'handheld')
        tag(f'minecraft/tags/item/{family}.json', f'somnium_insomnia_plane:{name}')
        if piece in ('axe', 'spear'): tag('somnium_insomnia_plane/tags/item/wakefulness_weapons.json', f'somnium_insomnia_plane:{name}')
    for piece, line, english_line in (('helmet', 'Revela o Tecelão verdadeiro entre as cópias', 'Reveals the real Weaver among its copies'), ('leggings', 'A Teia Temporal não deixa você lento', 'The Temporal Web cannot slow you'),
                                      ('boots', 'Amortece ainda mais a Inversão de Gravidade', 'Softens Gravity Inversion falls even more')):
        text(f'item.somnium_insomnia_plane.wakefulness_{piece}.desc.2', line, english_line)
    tag('somnium_insomnia_plane/tags/block/wakefulness_shovel_instant.json', 'somnium_insomnia_plane:time_sand')
    path = DATA + 'somnium_insomnia_plane/advancement/spectral_awakening.json'
    forged = read(path, None)
    forged['criteria']['forged']['conditions']['recipes'] = [f'somnium_insomnia_plane:wakefulness_{piece}_smithing' for piece in GEAR]
    write(path, forged)
    text('advancements.somnium_insomnia_plane.spectral_awakening.description', 'Na Bancada de Ferraria, una Essência e Cristal de Vigília a uma peça de Lunarita ou Umbrita', 'At a Smithing Table, join Wakefulness Essence and Crystal to a Lunarite or Umbrite piece')


def veins(x, stone, count, biomes):
    write(DATA + f'somnium_insomnia_plane/worldgen/feature/{x}_ore.json', {'type': 'minecraft:ore', 'discard_chance_on_air_exposure': 0.0, 'size': 5, 'targets': [
        {'state': f'somnium_insomnia_plane:{x}_ore', 'target': {'predicate_type': 'minecraft:block_match', 'block': f'somnium_insomnia_plane:{stone}'}}]})
    write(DATA + f'somnium_insomnia_plane/worldgen/placed_feature/{x}_ore.json', {'feature': f'somnium_insomnia_plane:{x}_ore', 'placement': [{'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'},
        {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': 70}, 'max_inclusive': {'absolute': 170}}}, {'type': 'minecraft:biome'}]})
    for biome in biomes:  # no fim da etapa: os minérios que já estavam lá não mudam de lugar
        path = DATA + f'somnium_insomnia_plane/worldgen/biome/{biome}.json'
        content = read(path, None)
        if f'somnium_insomnia_plane:{x}_ore' not in content['features'][6]: content['features'][6].append(f'somnium_insomnia_plane:{x}_ore')
        write(path, content)


if __name__ == '__main__':
    tag('somnium_insomnia_plane/tags/worldgen/biome/dream.json', 'somnium_insomnia_plane:cloudgrove', 'somnium_insomnia_plane:spectral_lavender_fields')
    for mineral, names in MINERALS.items():
        materials(mineral, *names)
        gear(mineral, *names)
    wakefulness()
    veins('lunarite', 'dream_stone', 12, ('cloudgrove', 'spectral_lavender_fields'))
    veins('umbrite', 'insomnia_stone', 10, ('paralysis_forest', 'broken_clock_abyss'))
