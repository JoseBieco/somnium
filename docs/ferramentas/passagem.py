"""Pálpebra da passagem entre a Superfície e o Plano. Rodar da raiz do projeto: python docs/ferramentas/passagem.py
É a de cima: cobre até 3/4 da altura no meio e tudo nas pontas. O jogo a vira para fazer a de baixo."""
from PIL import Image

W, H, DARK, RIM = 256, 128, (14, 9, 26), (48, 35, 74)
lid = Image.new('RGBA', (W, H))
for x in range(W):
    edge = H * (.75 + .25 * ((x + .5) / W * 2 - 1) ** 2)
    for y in range(H):
        far = edge - y
        # A borda se desfaz em três degraus, com um fio lilás antes do escuro.
        if far > 0: lid.putpixel((x, y), (*(RIM if 3 < far <= 5 else DARK), 90 if far <= 1.5 else 170 if far <= 3 else 235 if far <= 5 else 255))
lid.save('common/src/main/resources/assets/somnium_insomnia_plane/textures/gui/eyelid.png')
