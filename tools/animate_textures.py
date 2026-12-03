"""Builds animation strips (+ .mcmeta) for machine fronts and some items. Safe to re-run: frame 0 is the source.

author:      Victoriamangles
coding:      Victoriamangles
description: Textur-Animationen fuer Bloecke und Items
"""
import colorsys
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
VERSIONS = [ROOT / "Version Forge 1.20.1/src/main/resources", ROOT / "Version Forge 26.3/src/main/resources"]
ITEMS = ["pathogen_sample_viral", "pathogen_sample_bacterial", "pathogen_concentrate", "plasma_infected", "plasma_viral_high",
         "plasmid_syringe_filled", "serum_base", "vaccine", "cure_special", "bioagent_grenade_herpes",
         "bioagent_grenade_zombie", "bioagent_grenade_corona"]
FRAMES = 12


def lit(px):
    """Saturated, bright pixels count as lamps and screens."""
    r, g, b, a = px
    _, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    return a > 0 and s > .45 and v > .45


def brighten(px, amount):
    r, g, b, a = px
    f = (lambda c: int(c + (255 - c) * amount)) if amount >= 0 else (lambda c: int(c * (1 + amount)))
    return f(r), f(g), f(b), a


def block_frame(base, i, active):
    im = base.copy()
    px, (w, h) = im.load(), im.size
    wave = math.sin(i / FRAMES * math.tau)
    line = (i / FRAMES) * h
    for y in range(h):
        for x in range(w):
            if not lit(px[x, y]):
                continue
            if active:  # pulse plus a band running down the lit parts
                near = max(0, 1 - abs(y - line) / (h / 10))
                px[x, y] = brighten(px[x, y], min(.85, .12 * wave + .65 * near))
            else:  # slow standby breathing
                px[x, y] = brighten(px[x, y], -.35 * (.5 - .5 * math.cos(i / FRAMES * math.tau)))
    return im


def item_frame(base, i):
    """A glint sweeps diagonally during the first half, then a short rest."""
    im = base.copy()
    px, (w, h) = im.load(), im.size
    pos = i / (FRAMES / 2) * (w + h)
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if a == 0 or r + g + b < 150:
                continue
            near = max(0, 1 - abs(x + y - pos) / (w / 7)) if i < FRAMES / 2 else 0
            glow = .18 * math.sin(i / FRAMES * math.tau) if lit(px[x, y]) else 0
            px[x, y] = brighten(px[x, y], max(-.2, min(.8, .75 * near + glow)))
    return im


def write(path, make, frametime):
    base = Image.open(path).convert("RGBA")
    w = base.width
    base = base.crop((0, 0, w, w))
    strip = Image.new("RGBA", (w, w * FRAMES))
    for i in range(FRAMES):
        strip.paste(make(base, i), (0, i * w))
    strip.save(path)
    meta = {"animation": {"frametime": frametime, "interpolate": True}}
    path.with_name(path.name + ".mcmeta").write_text(json.dumps(meta), encoding="utf-8")


def draw_launcher(path):
    im = Image.new("RGBA", (32, 32))
    d = ImageDraw.Draw(im)
    edge = (20, 24, 30, 255)
    d.line((5, 24, 24, 5), fill=edge, width=10)
    d.line((6, 23, 23, 6), fill=(92, 108, 78, 255), width=7)
    d.line((6, 21, 21, 6), fill=(150, 170, 120, 255), width=2)
    d.line((21, 8, 26, 3), fill=edge, width=8)
    d.line((22, 7, 25, 4), fill=(255, 74, 61, 255), width=4)
    d.line((12, 19, 17, 28), fill=edge, width=5)
    d.line((13, 20, 17, 27), fill=(60, 66, 76, 255), width=3)
    d.line((9, 17, 15, 23), fill=(255, 176, 0, 255), width=2)
    d.rectangle((13, 11, 17, 15), fill=edge)
    d.rectangle((14, 12, 16, 14), fill=(46, 242, 200, 255))
    im.save(path)


for res in VERSIONS:
    tex = res / "assets/genesis/textures"
    launcher = tex / "item/bioagent_launcher.png"
    if Image.open(launcher).width == 16:
        draw_launcher(launcher)
    for p in tex.glob("block/*_front_active.png"):
        write(p, lambda b, i: block_frame(b, i, True), 3)
    for p in tex.glob("block/*_front.png"):
        write(p, lambda b, i: block_frame(b, i, False), 6)
    for name in ITEMS:
        p = tex / f"item/{name}.png"
        if p.exists():
            write(p, item_frame, 3)
    genes = sorted(tex.glob("item/gene_*.png"))
    for p in genes:
        if p.stem != "gene_material_raw":
            write(p, item_frame, 3)
    print(res.parent.parent.name, "animated")
