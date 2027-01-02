"""Gera cabecalhos de secao, divisor, barra de destaques e rota de progressao para o README / CurseForge.

Uso: python docs/ferramentas/banners_readme.py
"""
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

README_DIR = "docs/readme"
ITEMS_DIR = "common/src/main/resources/assets/somnium_insomnia_plane/textures/item"

NIGHT = (24, 20, 38)
PANEL = (37, 31, 58)
SLOT = (22, 18, 34)
EDGE = (96, 80, 146)
EDGE_SOFT = (74, 62, 114)
TEXT = (242, 237, 252)
SOFT = (188, 178, 218)
GOLD = (240, 196, 110)
GOLD_DIM = (182, 144, 78)


def load_font(name: str, size: int):
    return ImageFont.truetype(f"C:/Windows/Fonts/{name}", size)


def load_item_icon(filename: str, size: int = 48) -> Image.Image:
    path = os.path.join(ITEMS_DIR, filename)
    img = Image.open(path).convert("RGBA")
    return img.resize((size, size), Image.NEAREST)


def cover_crop(img: Image.Image, target_w: int, target_h: int) -> Image.Image:
    src_ratio = img.width / img.height
    dst_ratio = target_w / target_h
    if src_ratio > dst_ratio:
        new_h = target_h
        new_w = round(target_h * src_ratio)
    else:
        new_w = target_w
        new_h = round(target_w / src_ratio)
    resized = img.resize((new_w, new_h), Image.LANCZOS)
    left = (new_w - target_w) // 2
    top = (new_h - target_h) // 2
    return resized.crop((left, top, left + target_w, top + target_h))


def build_background(bg_spec, w: int, h: int) -> Image.Image:
    if isinstance(bg_spec, tuple):
        left_img = cover_crop(Image.open(os.path.join(README_DIR, bg_spec[0])).convert("RGBA"), w, h)
        right_img = cover_crop(Image.open(os.path.join(README_DIR, bg_spec[1])).convert("RGBA"), w, h)
        mask_arr = np.clip(np.linspace(-0.4, 1.4, w), 0.0, 1.0)
        mask = Image.fromarray((np.tile(mask_arr, (h, 1)) * 255).astype("uint8"), "L")
        bg = Image.composite(right_img, left_img, mask)
    else:
        bg = cover_crop(Image.open(os.path.join(README_DIR, bg_spec)).convert("RGBA"), w, h)
    return bg.filter(ImageFilter.GaussianBlur(2.2))


def draw_tracked_text(draw: ImageDraw.ImageDraw, cx: float, cy: float, text: str, font, fill, tracking: int = 4, shadow=None):
    widths = [draw.textlength(ch, font=font) for ch in text]
    total_w = sum(widths) + tracking * max(0, len(text) - 1)
    x = cx - total_w / 2
    for ch, cw in zip(text, widths):
        if shadow is not None:
            sx, sy, sc = shadow
            draw.text((x + sx, cy + sy), ch, fill=sc, font=font, anchor="lm")
        draw.text((x, cy), ch, fill=fill, font=font, anchor="lm")
        x += cw + tracking


def draw_diamond(draw: ImageDraw.ImageDraw, cx: float, cy: float, r: float, fill):
    draw.polygon([(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)], fill=fill)


def add_rounded_mask(img: Image.Image, radius: int) -> Image.Image:
    mask = Image.new("L", img.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, img.width - 1, img.height - 1), radius=radius, fill=255)
    out = Image.new("RGBA", img.size, (0, 0, 0, 0))
    out.paste(img, (0, 0), mask)
    return out


def make_section_header(filename: str, title: str, subtitle: str, bg_spec, accent: tuple, left_icon: str, right_icon: str):
    w, h = 1280, 132
    bg = build_background(bg_spec, w, h)

    # Horizontal twilight veil: darker in center for crisp typography, slightly clearer on sides
    xs = np.linspace(-1.0, 1.0, w)
    center_weight = np.exp(-2.6 * xs * xs)  # 1 in center, ~0.07 at edges
    alpha = (152 + 84 * center_weight).astype("uint8")  # 152..236
    veil_arr = np.zeros((h, w, 4), dtype="uint8")
    veil_arr[..., 0] = NIGHT[0]
    veil_arr[..., 1] = NIGHT[1]
    veil_arr[..., 2] = NIGHT[2]
    veil_arr[..., 3] = np.tile(alpha, (h, 1))
    canvas = Image.alpha_composite(bg, Image.fromarray(veil_arr, "RGBA"))

    # Subtle accent aura behind center title
    glow_layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    gdraw = ImageDraw.Draw(glow_layer)
    gdraw.ellipse((w // 2 - 340, -24, w // 2 + 340, h + 24), fill=(*accent, 42))
    gdraw.ellipse((54, 14, 174, h - 14), fill=(*accent, 36))
    gdraw.ellipse((w - 174, 14, w - 54, h - 14), fill=(*accent, 36))
    canvas = Image.alpha_composite(canvas, glow_layer.filter(ImageFilter.GaussianBlur(28)))

    # Clip to rounded card
    canvas = add_rounded_mask(canvas, radius=16)
    draw = ImageDraw.Draw(canvas)

    # Outer border + delicate inner gold frame
    draw.rounded_rectangle((2, 2, w - 3, h - 3), radius=15, outline=EDGE, width=2)
    draw.rounded_rectangle((8, 8, w - 9, h - 9), radius=11, outline=(*GOLD, 65), width=1)

    # Medallion slots with pixel-crisp item icons on left & right
    med_r = 34
    for mx, icon_name in ((114, left_icon), (w - 114, right_icon)):
        my = h // 2
        draw.rounded_rectangle((mx - med_r, my - med_r, mx + med_r, my + med_r), radius=12, fill=(*SLOT, 220), outline=EDGE, width=2)
        draw.rounded_rectangle((mx - med_r + 3, my - med_r + 3, mx + med_r - 3, my + med_r - 3), radius=9, outline=(*GOLD, 80), width=1)
        ic = load_item_icon(icon_name, 48)
        canvas.alpha_composite(ic, (mx - 24, my - 24))

    # Title & subtitle
    title_font = load_font("constanb.ttf", 40)
    sub_font = load_font("segoeuib.ttf", 14)

    draw_tracked_text(draw, w / 2, 48, title.upper(), title_font, TEXT, tracking=6, shadow=(0, 3, (10, 7, 18, 230)))
    draw_tracked_text(draw, w / 2, 95, subtitle.upper(), sub_font, GOLD, tracking=3, shadow=(0, 2, (10, 7, 18, 220)))

    # Ornamental lines flanking the subtitle
    sub_widths = [draw.textlength(ch, font=sub_font) for ch in subtitle.upper()]
    sub_total = sum(sub_widths) + 3 * max(0, len(subtitle) - 1)
    gap = 22
    line_y = 95
    left_end = max(188, int(w / 2 - sub_total / 2 - gap))
    right_start = min(w - 188, int(w / 2 + sub_total / 2 + gap))
    if left_end > 205:
        draw.line((185, line_y, left_end - 8, line_y), fill=(*GOLD_DIM, 165), width=1)
        draw_diamond(draw, left_end, line_y, 4, GOLD)
    if right_start < w - 205:
        draw_diamond(draw, right_start, line_y, 4, GOLD)
        draw.line((right_start + 8, line_y, w - 185, line_y), fill=(*GOLD_DIM, 165), width=1)

    out_path = os.path.join(README_DIR, filename)
    canvas.save(out_path, optimize=True)


def make_divider():
    w, h = 1280, 26
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    arr = np.zeros((h, w, 4), dtype="uint8")
    cy = h // 2
    xs = np.linspace(-1.0, 1.0, w)
    fade = np.clip(1.0 - np.abs(xs) ** 1.45, 0.0, 1.0)
    # Blend edge lilac to center gold
    center_gold = np.exp(-12.0 * xs * xs)
    for row in (cy - 1, cy):
        r = (EDGE[0] * (1 - center_gold) + GOLD[0] * center_gold).astype("uint8")
        g = (EDGE[1] * (1 - center_gold) + GOLD[1] * center_gold).astype("uint8")
        b = (EDGE[2] * (1 - center_gold) + GOLD[2] * center_gold).astype("uint8")
        a = (fade * (205 if row == cy else 90)).astype("uint8")
        arr[row, :, 0] = r
        arr[row, :, 1] = g
        arr[row, :, 2] = b
        arr[row, :, 3] = a
    # Clear small gap around central emblem
    arr[:, w // 2 - 22 : w // 2 + 23, 3] = 0
    img = Image.fromarray(arr, "RGBA")
    draw = ImageDraw.Draw(img)
    cx = w // 2
    # Center 4-point star emblem + flanking dots
    draw.polygon([(cx, cy - 9), (cx + 3, cy - 3), (cx + 9, cy), (cx + 3, cy + 3), (cx, cy + 9), (cx - 3, cy + 3), (cx - 9, cy), (cx - 3, cy - 3)], fill=GOLD)
    draw_diamond(draw, cx - 16, cy, 3, (*SOFT, 210))
    draw_diamond(draw, cx + 16, cy, 3, (*SOFT, 210))
    img.save(os.path.join(README_DIR, "divider.png"), optimize=True)


def make_highlights_strip():
    w, h = 1280, 152
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    cards = [
        ("4 BIOMES", "Dream & Nightmare realms\nwith original music", "astral_clock.png", (150, 190, 240)),
        ("14 MOBS · 7 BOSSES", "Unique rules & dedicated\nper-player loot chests", "weaver_spindle.png", (166, 108, 224)),
        ("20 STRUCTURES", "Towers, haunted manors,\ncrypts & secret clearings", "winding_key.png", (240, 196, 110)),
        ("100+ BLOCKS · 31 GOALS", "Mounts, Dream Journal &\ntime-bending artifacts", "twilight_wings.png", (232, 138, 120)),
    ]

    gap = 18
    card_w = (w - gap * 3) // 4
    title_f = load_font("segoeuib.ttf", 19)
    body_f = load_font("segoeui.ttf", 14)

    for i, (title, desc, icon_name, accent) in enumerate(cards):
        x0 = i * (card_w + gap)
        x1 = x0 + card_w
        card = Image.new("RGBA", (card_w, h), NIGHT)
        cdraw = ImageDraw.Draw(card)
        cdraw.rounded_rectangle((2, 2, card_w - 3, h - 3), radius=14, fill=PANEL, outline=EDGE, width=2)

        # Subtle top glow inside card
        gl = Image.new("RGBA", (card_w, h), (0, 0, 0, 0))
        ImageDraw.Draw(gl).ellipse((card_w // 2 - 90, -35, card_w // 2 + 90, 75), fill=(*accent, 52))
        card = Image.alpha_composite(card, gl.filter(ImageFilter.GaussianBlur(20)))
        card = add_rounded_mask(card, 14)
        cdraw = ImageDraw.Draw(card)
        cdraw.rounded_rectangle((2, 2, card_w - 3, h - 3), radius=14, outline=EDGE, width=2)
        cdraw.line((28, 3, card_w - 28, 3), fill=(*accent, 190), width=2)

        # Icon medallion
        cx = card_w // 2
        cdraw.rounded_rectangle((cx - 26, 14, cx + 26, 66), radius=10, fill=SLOT, outline=EDGE_SOFT, width=2)
        card.alpha_composite(load_item_icon(icon_name, 40), (cx - 20, 20))

        # Text
        cdraw.text((cx, 84), title, fill=GOLD, font=title_f, anchor="mm")
        for k, line in enumerate(desc.splitlines()):
            cdraw.text((cx, 110 + k * 20), line, fill=SOFT, font=body_f, anchor="mm")

        img.alpha_composite(card, (x0, 0))

    img.save(os.path.join(README_DIR, "highlights.png"), optimize=True)


def make_progression_path():
    w, h = 1280, 214
    canvas = Image.new("RGBA", (w, h), NIGHT)
    draw = ImageDraw.Draw(canvas)
    draw.rounded_rectangle((3, 3, w - 4, h - 4), radius=16, fill=PANEL, outline=EDGE, width=2)
    draw.rounded_rectangle((9, 9, w - 10, h - 10), radius=12, outline=(*GOLD, 55), width=1)

    hdr_f = load_font("constanb.ttf", 22)
    step_f = load_font("segoeuib.ttf", 15)
    sub_f = load_font("segoeui.ttf", 13)
    num_f = load_font("segoeuib.ttf", 12)

    draw_tracked_text(draw, w / 2, 32, "YOUR JOURNEY THROUGH THE INSOMNIA PLANE", hdr_f, GOLD, tracking=3)

    steps = [
        ("1", "STAY AWAKE", "3 nights +\nClock in bed", "astral_clock.png", (150, 190, 240)),
        ("2", "DREAM & LUNARITE", "Mine ore &\nbuild Bed", "lunarite_ingot.png", (160, 200, 245)),
        ("3", "NIGHTMARE", "Cross 600 blocks\nfor Umbrite", "umbrite_ingot.png", (195, 95, 130)),
        ("4", "WAKEFULNESS", "Smith endgame\nPlane gear", "wakefulness_crystal.png", (140, 125, 225)),
        ("5", "4 BOSSES", "Waker, Sandman,\nBogeyman, Weaver", "dream_hourglass.png", (240, 196, 110)),
        ("6", "MASTER SKY", "Twilight Wings\n& Astral Clock", "twilight_wings.png", (235, 145, 115)),
    ]

    margin_x = 92
    spacing = (w - 2 * margin_x) / (len(steps) - 1)
    node_y = 96

    # Connecting line with subtle chevrons
    draw.line((margin_x, node_y, w - margin_x, node_y), fill=EDGE, width=3)
    for i in range(len(steps) - 1):
        mid_x = margin_x + (i + 0.5) * spacing
        draw.polygon([(mid_x - 5, node_y - 6), (mid_x + 5, node_y), (mid_x - 5, node_y + 6)], fill=GOLD_DIM)

    for i, (num, label, desc, icon_name, accent) in enumerate(steps):
        cx = round(margin_x + i * spacing)
        # Glow behind node
        gl = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        ImageDraw.Draw(gl).ellipse((cx - 46, node_y - 46, cx + 46, node_y + 46), fill=(*accent, 52))
        canvas = Image.alpha_composite(canvas, gl.filter(ImageFilter.GaussianBlur(14)))
        draw = ImageDraw.Draw(canvas)

        # Node box
        r = 32
        draw.rounded_rectangle((cx - r, node_y - r, cx + r, node_y + r), radius=12, fill=SLOT, outline=accent, width=2)
        canvas.alpha_composite(load_item_icon(icon_name, 44), (cx - 22, node_y - 22))

        # Step badge pill
        draw.ellipse((cx + 18, node_y - 38, cx + 38, node_y - 18), fill=GOLD, outline=NIGHT, width=2)
        draw.text((cx + 28, node_y - 28), num, fill=NIGHT, font=num_f, anchor="mm")

        # Labels
        draw.text((cx, 146), label, fill=TEXT, font=step_f, anchor="mm")
        for k, line in enumerate(desc.splitlines()):
            draw.text((cx, 168 + k * 17), line, fill=SOFT, font=sub_f, anchor="mm")

    canvas = add_rounded_mask(canvas, 16)
    canvas.save(os.path.join(README_DIR, "progression-path.png"), optimize=True)


def main():
    headers = [
        ("header-getting-started.png", "Getting Started", "Three nights awake · One clock · A new dimension", "awakening-portal.jpg", (150, 190, 240), "spectral_hand_bell.png", "astral_clock.png"),
        ("header-biomes.png", "Biomes", "From serene cloud islands to the Broken Clock Abyss", ("biome-spectral-lavender-fields.jpg", "biome-paralysis-forest.jpg"), (166, 118, 224), "slumber_feather.png", "spectral_gear.png"),
        ("header-creatures.png", "Creatures & Companions", "14 new mobs · Ridable Mist Ram · Shoulder Owl · Patched Bear", "companions.jpg", (150, 190, 240), "cloud_saddle.png", "patched_bear.png"),
        ("header-structures.png", "Structures", "18 explorable landmarks · Towers, castles, manors & mazes", ("structure-dawn-tower.jpg", "structure-wardrobe-manor.jpg"), (240, 196, 110), "winding_key.png", "bogeyman_hanger.png"),
        ("header-bosses.png", "Bosses", "Four original encounters · Unique rules · Per-player loot", "nightmare-weaver-arena.jpg", (170, 96, 226), "weaver_spindle.png", "music_disc_insomnia.png"),
        ("header-dream-journal.png", "The Dream Journal", "37 discoverable pages · 9 loose story pages · Zero spoilers", "dream-journal.jpg", (230, 192, 128), "dream_journal.png", "loose_page.png"),
        ("header-items.png", "Items, Gear & Recipes", "Lunarite · Umbrite · Wakefulness · Time-bending artifacts", "gear.png", (150, 190, 240), "wakefulness_sword.png", "twilight_wings.png"),
        ("header-enchantments.png", "Enchantments", "4 treasure enchantments found only in the Insomnia Plane", "structure-inverted-pendulum-tower.jpg", (175, 115, 235), "wakefulness_helmet.png", "wakefulness_boots.png"),
        ("header-blocks.png", "Blocks & Furniture", "Over 90 building blocks · Functional decor · Interactive plushes", "blocks-manor-tower.png", (240, 196, 110), "dream_door.png", "spectral_gear.png"),
        ("header-advancements.png", "Advancements", "31 milestones guiding your journey across the Plane", "structure-broken-dial.jpg", (240, 196, 110), "return_pendulum.png", "dream_hourglass.png"),
        ("header-installing.png", "Installing & FAQ", "Fabric 26.4.1 · Client & Server · Compatibility", "biome-cloudgrove.jpg", (150, 190, 240), "lunarite_pickaxe.png", "umbrite_pickaxe.png"),
    ]
    for args in headers:
        make_section_header(*args)
    make_divider()
    make_highlights_strip()
    make_progression_path()
    print(f"Generated {len(headers)} headers + divider + highlights + progression-path in {README_DIR}/")


if __name__ == "__main__":
    main()
