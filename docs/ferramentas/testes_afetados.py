"""Os testes de jogo que uma mudança pode quebrar. Uso: python docs/ferramentas/testes_afetados.py <ramo ou commit de partida>
Ou uma parte da suíte inteira, para o workflow de release: python docs/ferramentas/testes_afetados.py --parte 1/2

Escreve as classes separadas por vírgula, para `-Paffected=`. Segue quem cita as classes mudadas, um nível de cada vez até DEPTH;
os registros ficam de fora, porque todos os citam. Dados mudados chamam os testes que dizem o nome do arquivo.
shortcut: não vê efeito indireto além disso; a suíte inteira roda ao fechar cada versão.
"""
import json
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
TESTS = ROOT / 'fabric/src/gametest'
LIST = TESTS / 'resources/fabric.mod.json'
DEPTH = 1
# Conferem listas inteiras (receitas, sons, páginas, conquistas, criaturas) e se os mixins entram: qualquer novidade os alcança.
ALWAYS = {'AdvancementGameTest', 'BootGameTest', 'JournalGameTest', 'NightmareBlocksGameTest', 'NightmareSpawnGameTest', 'ProgressionGameTest', 'SoundGameTest', 'ChestLootGameTest'}
HUBS = re.compile(r'/registry/|/client/|/Somnium\w*\.java$')


def git(*args): return subprocess.run(['git', '-C', str(ROOT), *args], capture_output=True, text=True, encoding='utf8', check=True).stdout.splitlines()


def words(path): return set(re.findall(r'\w+', path.read_text(encoding='utf8')))


def listed(): return [name.rsplit('.', 1)[1] for name in json.loads(LIST.read_text(encoding='utf8'))['entrypoints']['fabric-gametest']]


def affected(base):
    changed = git('diff', '--name-only', base) + git('ls-files', '--others', '--exclude-standard')
    if any(name.endswith('.gradle') or name.endswith('gradle.properties') and 'minecraft_version' in ''.join(git('diff', base, '--', name)) for name in changed):
        print('Mudou a montagem do projeto: confira se não é caso da suíte inteira.', file=sys.stderr)
    main = {path.stem: words(path) for path in (ROOT / 'common/src/main/java').rglob('*.java') if not HUBS.search(path.as_posix())}
    tests = {path.stem: words(path) for path in (TESTS / 'java').rglob('*.java')}
    reach = {Path(name).stem for name in changed if name.endswith('.java') and name.startswith('common/src/main') and not HUBS.search(name)}
    for _ in range(DEPTH): reach |= {name for name, said in main.items() if said & reach}
    data = {Path(name).stem for name in changed if '/data/somnium_insomnia_plane/' in name}
    touched = {Path(name).stem for name in changed if name.startswith('fabric/src/gametest/java')}
    return [name for name in listed() if name in ALWAYS or name in touched or tests[name] & (reach | data)]


if __name__ == '__main__':
    if len(sys.argv) == 3 and sys.argv[1] == '--parte':
        part, parts = map(int, sys.argv[2].split('/'))
        print(','.join(listed()[part - 1::parts]))
    elif len(sys.argv) == 2: print(','.join(affected(sys.argv[1])))
    else: sys.exit(__doc__)
